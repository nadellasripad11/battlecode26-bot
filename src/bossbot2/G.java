package bossbot2;

import battlecode.common.*;

/**
 * Shared per-robot state for bossbot2 (full rewrite).
 * Own code throughout. The architecture's core bet: the army is ONE body
 * (a tight blob around a king-published rally point) that always faces
 * the enemy side — massing before sensing (C37).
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

    // ---- modes ----
    public static final int MARCH = 0;
    public static final int RETURN = 1;
    public static final int FIGHT = 2;
    public static final int DEFEND = 3;
    public static final int FORM = 4;
    public static final int CAT = 5;
    public static int state = MARCH;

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

    // ---- symmetry: 0 unknown, 1 rotate, 2 flipX, 3 flipY (wall/mine vote only) ----
    public static int symmetry = 0;
    public static boolean candRot = true, candFlipX = true, candFlipY = true;

    public static MapLocation enemyKingLoc = null;
    public static int enemyKingLastSeen = -1;
    public static MapLocation startKingLoc = null;

    // ---- mines (local knowledge) + local threat ----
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
    public static MapLocation formLoc = null;
    public static MapLocation avgEnemyLoc = null;

    // ---- phalanx: king-published rally point + blob state ----
    public static MapLocation rallyLoc = null;
    public static int rallyRound = -1;
    public static int rallyMineIdx = -1;
    // Baby-side sticky harvest mine (screen-10 fix): the mine the blob
    // is currently harvesting + consecutive dry rounds at it. See
    // Phalanx.updateHarvestMine().
    public static MapLocation harvestMineLoc = null;
    public static int harvestDryRounds = 0;
    /** Rounds with no cheese sensed within 6 of the rally point. */
    public static int rallyDryTurns = 0;
    /** My station offset around the rally point (assigned by id). */
    public static int stationDX = 0, stationDY = 0;

    // ---- baby rat memory ----
    public static MapLocation target = null;
    public static int carryingTurns = 0;
    public static boolean justDug = false;
    public static boolean squeakedThisTurn = false;
    public static int defendForcedUntil = -1;
    public static int formIgnoreUntil = -1;
    public static int buildKingSince = -1;
    public static boolean ferrying = false;
    /** Last round I saw cheese anywhere (for the dry-mine trigger). */
    public static int lastCheeseSeenRound = -1;

    // ---- team-count info (GST bold/retreat inputs; sensed + Presence) ----
    public static int teamAllies = 0, teamAllyHP = 0, teamEnemies = 0, teamEnemyHP = 0;
    public static int teamDiff = 0;
    public static double teamHealthRatio = 1.0;
    public static MapLocation teamEnemyLoc = null;
    public static int presCount = 0;
    public static MapLocation[] presLoc = new MapLocation[16];
    public static int[] presHP = new int[16];
    public static boolean[] presIsEnemy = new boolean[16];

    // ---- micro exhaust (3Mice): leave micro after 12 stalled turns ----
    public static int microStallTurns = 0;
    public static int microCooldownUntil = -1;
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
        // Station offset: 8 slots on a radius-2/3 disc around the rally point.
        // Screen-17 S3 (Small radius 4) REVERTED — net Small -101 vs s14
        // (GST +55 but sprint -162): the wider disc DID lift the bank
        // early (sprint ab cheese 457@r125 vs s14's 37) but trans
        // FLATLINED at 130 after r125 — the blob sat defending the king
        // (babies10=14 at the king, 10 tiles from the mine) and starved
        // together (king HP 600→80, cheese 752→77 by r200; babies 16→6).
        // Wider stations did not fix collection; they let the blob drift
        // off the mine into a defensive crouch. Back to radius 2.
        int s = Math.abs(myID) % 8;
        int[][] off = {{0, 0}, {2, 0}, {-2, 0}, {0, 2}, {0, -2}, {2, 2}, {-2, -2}, {2, -2}};
        stationDX = off[s][0];
        stationDY = off[s][1];
    }

    /** Refresh per-turn state: location, sensing, map model, symmetry. */
    public static void sense() throws GameActionException {
        myLoc = rc.getLocation();
        myDir = rc.getDirection();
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

        boolean sawCheese = false;
        for (MapInfo mi : sensedInfos) {
            MapLocation l = mi.getMapLocation();
            int x = l.x, y = l.y;
            if (x < 0 || y < 0 || x >= mapW || y >= mapH) continue;
            if (mi.isWall()) tile[x][y] = 2;
            else if (mi.isDirt()) tile[x][y] = 3;
            else tile[x][y] = 1;
            if (mi.hasCheeseMine()) addMine(l);
            if (mi.getCheeseAmount() > 0) sawCheese = true;
        }
        if (sawCheese) lastCheeseSeenRound = roundNum;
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

    public static boolean modelPassable(int x, int y) {
        if (!onMap(x, y)) return false;
        byte t = tile[x][y];
        return t != 2;
    }

    public static boolean modelDirt(int x, int y) {
        return onMap(x, y) && tile[x][y] == 3;
    }

    /**
     * GST team-counted fight inputs: sensed counts + Presence squeaks
     * (deduped by location against sensed robots) + a fresh heard enemy.
     * Call after listen(). Kings count as +1 unit in diff but their HP
     * must NOT dominate the ratio (only baby-rat HP counts).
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

    /** GST bold/retreat decision on team totals. */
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
        if (teamAllies <= 2 && teamDiff < 0) return true;
        return teamDiff <= -2;
    }

    /** Distressed king within 25 forces the whole nearby squad bold (GST). */
    public static boolean distressedKingNear() {
        return sosActive && sosLoc != null &&
            myLoc.distanceSquaredTo(sosLoc) <= 625;
    }

    /** My station around the rally point (clamped to the map). */
    public static MapLocation myStation() {
        if (rallyLoc == null) return null;
        int x = Math.max(0, Math.min(mapW - 1, rallyLoc.x + stationDX));
        int y = Math.max(0, Math.min(mapH - 1, rallyLoc.y + stationDY));
        return new MapLocation(x, y);
    }
}
