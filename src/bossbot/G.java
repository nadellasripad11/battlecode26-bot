package bossbot;

import battlecode.common.*;

/**
 * Shared per-robot state for bossbot (full rewrite, FINAL_BOSS_SPEC §3).
 * Own code throughout; mechanisms cited from GST/food/SPAARK/3Mice
 * postmortems and repos are re-implemented here, never pasted.
 */
public class G {
    public static RobotController rc;
    public static MapLocation myLoc;
    public static Direction myDir;
    public static int myID;
    public static UnitType myType;
    public static Team myTeam;
    public static Team enemyTeam;
    public static int mapW, mapH;
    public static int roundNum;
    public static int turnCount = 0;

    // ---- modes (food's small state machine + ATTACK/CAT) ----
    public static final int EXPLORE = 0;
    public static final int COLLECT = 1;
    public static final int RETURN = 2;
    public static final int BUILD_KING = 3;
    public static final int DEFEND = 4;
    public static final int ATTACK = 5;
    public static final int CAT = 6;
    public static int state = EXPLORE;

    // ---- sensed this turn ----
    public static RobotInfo[] sensedRobots = new RobotInfo[0];
    public static RobotInfo[] sensedEnemies = new RobotInfo[0];
    public static RobotInfo[] sensedAllies = new RobotInfo[0];
    public static RobotInfo[] sensedCats = new RobotInfo[0];
    public static MapInfo[] sensedInfos = new MapInfo[0];
    public static RobotInfo nearestEnemy = null;
    public static RobotInfo nearestEnemyKing = null;
    public static RobotInfo nearestCat = null;
    public static RobotInfo nearestAllyKing = null;
    public static int nearestEnemyDist = 999999;
    public static int nearestEnemyKingDist = 999999;
    public static int nearestCatDist = 999999;
    public static int allyRatCount = 0;
    public static int enemyRatCount = 0;

    // ---- map model: 0 unknown, 1 passable, 2 wall, 3 dirt ----
    public static byte[][] tile;
    public static boolean mapInit = false;

    // ---- symmetry: 0 unknown, 1 rotate, 2 flipX, 3 flipY ----
    public static int symmetry = 0;
    public static boolean candRot = true, candFlipX = true, candFlipY = true;

    public static MapLocation enemyKingLoc = null;
    public static int enemyKingLastSeen = -1;
    public static MapLocation startKingLoc = null;

    // ---- mines (local knowledge) + local threat (GST idea, our code) ----
    public static MapLocation[] mines = new MapLocation[53];
    public static int[] mineThreat = new int[53];
    public static int mineCount = 0;
    public static int sharedMineCount = 0;

    // ---- kings (from shared array) ----
    public static MapLocation[] kingLocs = new MapLocation[5];
    public static int myKingIndex = -1;
    public static int aliveBitsPrev = -1;
    public static int aliveBitsStaleTurns = 0;
    public static boolean sosActive = false;
    public static MapLocation sosLoc = null;
    /** M28: an enemy MASS (2+ rats) is within ~25 of a king — whole-army rally. */
    public static boolean fortressActive = false;
    public static MapLocation fortressLoc = null;
    public static MapLocation formLoc = null;
    public static MapLocation avgEnemyLoc = null;

    // ---- baby rat memory ----
    public static MapLocation target = null;
    public static int carryingTurns = 0;
    public static int exploreRound = -1;
    public static boolean justDug = false;
    public static boolean squeakedThisTurn = false;
    public static int lastExplorePick = 0;
    public static int defendForcedUntil = -1;
    public static int formIgnoreUntil = -1;
    public static int buildKingSince = -1;

    // ---- team-count info (GST bold/retreat decision inputs) ----
    // REVERTED Phase 2 (2026-12-03 ~20:56 EST): the Presence network
    // regressed the gateway 4-6 -> 3-7. Likely mechanism: in micro the
    // Presence squeak displaced the SQ_ENEMY rally squeak (one squeak per
    // turn per robot), so the shared attack target stopped propagating.
    // Counts are sensed-only again (Phase 1 behavior, gateway 4-6, restored
    // exactly by determinism). Presence send removed from Micro as well.
    // REVERTED Phase 2 (2026-12-03 ~20:56 EST): the Presence network
    // regressed the gateway 4-6 -> 3-7. Likely mechanism: in micro the
    // Presence squeak displaced the SQ_ENEMY rally squeak (one squeak per
    // turn per robot), so the shared attack target stopped propagating.
    // Counts are sensed-only again (Phase 1 behavior, gateway 4-6, restored
    // exactly by determinism). Presence send removed from Micro as well.
    // M75 (round 25) re-enabled squeak counts via a slot-safe mesh send —
    // DEAD: kill lost (finalsbot L r366), Small net -89 rounds, GST
    // Medium ab -34. True counts make rats fight MORE cautiously, and
    // cautious = passive = the mass grinds you down. Back to sensed-only.
    public static boolean countsFromSqueaks = false;
    public static int teamAllies = 0, teamAllyHP = 0, teamEnemies = 0, teamEnemyHP = 0;
    public static int teamDiff = 0;
    public static double teamHealthRatio = 1.0;
    public static MapLocation teamEnemyLoc = null;
    // Presence reports folded from squeaks this turn (max 16, deduped by loc)
    public static int presCount = 0;
    public static MapLocation[] presLoc = new MapLocation[16];
    public static int[] presHP = new int[16];
    public static boolean[] presIsEnemy = new boolean[16];

    // ---- micro exhaust (Phase 4, 3Mice): stall out of unwinnable micro ----
    public static int microStallTurns = 0;
    public static int microCooldownUntil = -1;
    // ---- bricked cat (Phase 6, 3Mice): a cat that never moves stops costing us ----
    public static MapLocation fleeCatLoc = null;
    public static int fleeCatTurns = 0;
    public static MapLocation brickedCatLoc = null;

    // diagnostics
    public static int diagMicroTurns = 0;
    public static int diagFleeTurns = 0;
    public static int diagNavTurns = 0;
    public static int diagBlockedTurns = 0;
    public static int diagGoToCalls = 0;
    public static int diagMoved = 0;

    public static final Direction[] DIRS = Direction.allDirections();

    public static void init(RobotController r) {
        rc = r;
        myID = rc.getID();
        myType = rc.getType();
        myTeam = rc.getTeam();
        enemyTeam = myTeam.opponent();
        mapW = rc.getMapWidth();
        mapH = rc.getMapHeight();
        if (!mapInit) {
            tile = new byte[mapW][mapH];
            mapInit = true;
        }
    }

    /** Refresh per-turn state: location, sensing, map model, symmetry. */
    public static void sense() throws GameActionException {
        myLoc = rc.getLocation();
        myDir = rc.getDirection();
        // Refresh the type every turn: a baby rat can become a king mid-game.
        myType = rc.getType();
        roundNum = rc.getRoundNum();
        turnCount++;
        squeakedThisTurn = false;
        presCount = 0;

        sensedRobots = rc.senseNearbyRobots();
        sensedInfos = rc.senseNearbyMapInfos();

        int nE = 0, nA = 0, nC = 0;
        nearestEnemy = null; nearestEnemyKing = null; nearestCat = null; nearestAllyKing = null;
        nearestEnemyDist = 999999; nearestEnemyKingDist = 999999; nearestCatDist = 999999;
        allyRatCount = 0; enemyRatCount = 0;
        for (RobotInfo rb : sensedRobots) {
            if (rb.type == UnitType.CAT) {
                nC++;
                int d = myLoc.distanceSquaredTo(rb.location);
                if (d < nearestCatDist) { nearestCatDist = d; nearestCat = rb; }
            } else if (rb.team == enemyTeam) {
                nE++;
                enemyRatCount++;
                int d = myLoc.distanceSquaredTo(rb.location);
                if (d < nearestEnemyDist) { nearestEnemyDist = d; nearestEnemy = rb; }
                if (rb.type == UnitType.RAT_KING && d < nearestEnemyKingDist) {
                    nearestEnemyKingDist = d; nearestEnemyKing = rb;
                }
            } else {
                nA++;
                if (rb.type == UnitType.BABY_RAT) allyRatCount++;
                if (rb.type == UnitType.RAT_KING) {
                    if (nearestAllyKing == null ||
                        myLoc.distanceSquaredTo(rb.location) < myLoc.distanceSquaredTo(nearestAllyKing.location))
                        nearestAllyKing = rb;
                }
            }
        }
        sensedEnemies = new RobotInfo[nE];
        sensedAllies = new RobotInfo[nA];
        sensedCats = new RobotInfo[nC];
        int ie = 0, ia = 0, ic = 0;
        for (RobotInfo rb : sensedRobots) {
            if (rb.type == UnitType.CAT) sensedCats[ic++] = rb;
            else if (rb.team == enemyTeam) sensedEnemies[ie++] = rb;
            else sensedAllies[ia++] = rb;
        }

        for (MapInfo mi : sensedInfos) {
            MapLocation l = mi.getMapLocation();
            int x = l.x, y = l.y;
            if (x < 0 || y < 0 || x >= mapW || y >= mapH) continue;
            if (mi.isWall()) tile[x][y] = 2;
            else if (mi.isDirt()) tile[x][y] = 3;
            else tile[x][y] = 1;
            if (mi.hasCheeseMine()) addMine(l);
        }
        updateMineThreat();
        updateSymmetry();
    }

    public static void addMine(MapLocation l) {
        for (int i = 0; i < mineCount; i++)
            if (mines[i].equals(l)) return;
        if (mineCount < mines.length) {
            mines[mineCount] = l;
            mineThreat[mineCount] = 0;
            mineCount++;
        }
    }

    /** Local mine threat: sensed enemies + cats within 41 of the mine (GST idea). */
    public static void updateMineThreat() {
        for (int i = 0; i < mineCount; i++) {
            int t = 0;
            for (RobotInfo e : sensedEnemies)
                if (mines[i].distanceSquaredTo(e.location) <= 41) t++;
            for (RobotInfo c : sensedCats)
                if (mines[i].distanceSquaredTo(c.location) <= 41) t++;
            mineThreat[i] = t;
        }
    }

    public static int threatOf(MapLocation m) {
        for (int i = 0; i < mineCount; i++)
            if (mines[i].equals(m)) return mineThreat[i];
        return 0;
    }

    public static boolean knownMine(MapLocation l) {
        for (int i = 0; i < mineCount; i++)
            if (mines[i].equals(l)) return true;
        return false;
    }

    /** Symmetric counterpart of a location under the known symmetry. */
    public static MapLocation symLoc(MapLocation l) {
        if (symmetry == 1) return new MapLocation(mapW - 1 - l.x, mapH - 1 - l.y);
        if (symmetry == 2) return new MapLocation(mapW - 1 - l.x, l.y);
        if (symmetry == 3) return new MapLocation(l.x, mapH - 1 - l.y);
        return null;
    }

    /** Eliminate symmetry candidates that contradict sensed tiles (wall/mine only vote). */
    public static void updateSymmetry() {
        if (symmetry != 0) return;
        for (MapInfo mi : sensedInfos) {
            MapLocation l = mi.getMapLocation();
            byte t = tile[l.x][l.y];
            if (t == 0) continue;
            if (candRot) {
                MapLocation s = new MapLocation(mapW - 1 - l.x, mapH - 1 - l.y);
                if (s.x >= 0 && s.y >= 0 && s.x < mapW && s.y < mapH && tile[s.x][s.y] != 0 && tile[s.x][s.y] != t)
                    candRot = false;
            }
            if (candFlipX) {
                MapLocation s = new MapLocation(mapW - 1 - l.x, l.y);
                if (s.x >= 0 && s.y >= 0 && s.x < mapW && s.y < mapH && tile[s.x][s.y] != 0 && tile[s.x][s.y] != t)
                    candFlipX = false;
            }
            if (candFlipY) {
                MapLocation s = new MapLocation(l.x, mapH - 1 - l.y);
                if (s.x >= 0 && s.y >= 0 && s.x < mapW && s.y < mapH && tile[s.x][s.y] != 0 && tile[s.x][s.y] != t)
                    candFlipY = false;
            }
        }
        int remaining = (candRot ? 1 : 0) + (candFlipX ? 1 : 0) + (candFlipY ? 1 : 0);
        if (remaining == 1) {
            symmetry = candRot ? 1 : (candFlipX ? 2 : 3);
            if (startKingLoc != null) {
                enemyKingLoc = symLoc(startKingLoc);
                enemyKingLastSeen = roundNum;
            }
            int mc = mineCount;
            for (int i = 0; i < mc; i++) {
                MapLocation s = symLoc(mines[i]);
                if (s != null) addMine(s);
            }
        }
    }

    /** Nearest known king location (shared array), or nearest sensed king. */
    public static MapLocation nearestKingLoc() {
        MapLocation best = null;
        int bd = 999999;
        for (int i = 0; i < 5; i++) {
            if (kingLocs[i] == null) continue;
            int d = myLoc.distanceSquaredTo(kingLocs[i]);
            if (d < bd) { bd = d; best = kingLocs[i]; }
        }
        if (nearestAllyKing != null) {
            int d = myLoc.distanceSquaredTo(nearestAllyKing.location);
            if (d < bd) best = nearestAllyKing.location;
        }
        return best;
    }

    /** Nearest known mine, or null. */
    public static MapLocation nearestMine() {
        MapLocation best = null;
        int bd = 999999;
        for (int i = 0; i < mineCount; i++) {
            int d = myLoc.distanceSquaredTo(mines[i]);
            if (d < bd) { bd = d; best = mines[i]; }
        }
        return best;
    }

    public static boolean onMap(int x, int y) {
        return x >= 0 && y >= 0 && x < mapW && y < mapH;
    }

    /** Tile passability from the local model (unknown counts as passable). */
    public static boolean modelPassable(int x, int y) {
        if (!onMap(x, y)) return false;
        byte t = tile[x][y];
        return t != 2;
    }

    public static boolean modelDirt(int x, int y) {
        return onMap(x, y) && tile[x][y] == 3;
    }

    /**
     * GST team-counted fight inputs. Phase 1: sensed counts only (plus a fresh
     * heard enemy, Phase 2 wires it). Phase 2: squeak-augmented via Presence
     * reports, deduped by location against sensed robots. Call after listen().
     *
     * FIX (Phase 1 diag, bossbot vs benchbot DefaultSmall r374): HP counts
     * include ONLY baby rats. The king's 500 HP used to sit in allyHP, so
     * healthRatio read ~40 even when outnumbered and shouldBold() was
     * almost always true. Kings still count as +1 unit in diff (they fight),
     * but their HP must not dominate the ratio.
     */
    public static void updateTeamCounts() {
        int allies = 0, allyHP = 0, enemies = 0, enemyHP = 0;
        for (RobotInfo a : sensedAllies) {
            if (a.type == UnitType.BABY_RAT) {
                allies++;
                allyHP += a.health;
            } else if (a.type == UnitType.RAT_KING) {
                allies++;
            }
        }
        // Ourselves: we are an ally in the fight too.
        allies++;
        try { allyHP += rc.getHealth(); } catch (Exception e) { allyHP += 20; }
        for (RobotInfo e : sensedEnemies) {
            if (e.type == UnitType.BABY_RAT) {
                enemies++;
                enemyHP += e.health;
            } else if (e.type == UnitType.RAT_KING) {
                enemies++;
            }
        }
        MapLocation eLoc = nearestEnemy != null ? nearestEnemy.location : null;
        if (countsFromSqueaks) {
            for (int i = 0; i < presCount; i++) {
                MapLocation pl = presLoc[i];
                boolean seen = false;
                for (RobotInfo r : sensedRobots)
                    if (r.location.equals(pl)) { seen = true; break; }
                if (seen) continue;
                if (presIsEnemy[i]) {
                    enemies++;
                    enemyHP += presHP[i];
                    if (eLoc == null) eLoc = pl;
                } else {
                    allies++;
                    allyHP += presHP[i];
                }
            }
        }
        // A fresh heard enemy (SQ_ENEMY) counts when nothing is sensed.
        if (enemies == 0 && Micro.heardEnemyLoc != null &&
            roundNum - Micro.heardEnemyRound <= 2) {
            enemies = 1;
            enemyHP = 20;
            eLoc = Micro.heardEnemyLoc;
        }
        teamAllies = allies;
        teamAllyHP = allyHP;
        teamEnemies = enemies;
        teamEnemyHP = enemyHP;
        teamDiff = allies - enemies;
        teamHealthRatio = enemyHP <= 0 ? 99.0 : ((double) allyHP) / enemyHP;
        teamEnemyLoc = eLoc;
    }

    /** M5b: ~1 in 4 rats (by id) is a reserve forager that never fights.
     *  REVERTED after fix-1 screen (GST faster death): returns false, so
     *  every rat fights. Parked for a possible retry once the clash is won. */
    public static boolean isReserveForager() {
        return false;
    }

    /** GST bold/retreat decision on team totals (spec §4 Phase 1.3). */
    public static boolean shouldBold() {
        if (teamEnemies == 0) return true;
        if (teamDiff >= 2) return true;
        if (teamHealthRatio > 2.0) return true;
        if (teamEnemies == 1 && nearestEnemyKing != null) return true;
        return false;
    }

    public static boolean shouldRetreat() {
        if (teamEnemies == 0) return false;
        try {
            if (rc.getRawCheese() >= 40) return true;
        } catch (Exception e) { /* ignore */ }
        // FIX (Phase 1 diag): GST's -2 threshold assumes TRUE
        // (squeak-augmented) counts. With sensed-only counts a small squad
        // that is outnumbered AT ALL (1v2, diff -1) must rally home — it
        // has no mass to fight with. A big squad keeps the -2 threshold.
        if (teamAllies <= 2 && teamDiff < 0) return true;
        return teamDiff <= -2;
    }

    /** Distressed king within 25 forces the whole nearby squad bold (GST). */
    public static boolean distressedKingNear() {
        return sosActive && sosLoc != null &&
            myLoc.distanceSquaredTo(sosLoc) <= 625;
    }
}
