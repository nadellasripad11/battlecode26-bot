package bossbot3;

import battlecode.common.*;

/**
 * Rat-king behaviour: GST cost-gated spawn, collect, SOS via
 * the SHARED array (not squeak — cats hunt squeaks), bite adjacent
 * enemies, rat traps when pressed, and (step b) flee-early on first
 * sensed / heard / felt threat plus a standing guard (baby-side).
 *
 * NOT in step (b): formation management (step d — manageFormation is
 * a no-op and writeFormLoc is never called), the P1/anchor in any
 * form (there is no rally, no anchor point, no stay-home rule), and
 * any king-collects-at-mines march (leave-corner died in step (a)).
 * The king's job in (b) is: spawn, flee early, publish what it knows.
 *
 * Spawn numbers are GST's (RKHeadquarter, read firsthand): cheese>=80
 * AND (ratCost<=36/40 OR distress with cheese-cost>=600 OR cheese>=2000
 * after r100 OR cheese>=667 after r1900), even rounds only, reserve
 * 60 (cheap rats) / 150 (expensive rats).
 */
public class RatKing {
    static boolean initialized = false;
    static int formSetRound = -1;
    static int kingsAtFormSet = 1;
    static int formCooldownUntil = -1;
    static int prevHP = -1;

    static int prevAliveBits = -1;
    static int[] aliveStale = new int[5];

    public static void run() throws GameActionException {
        if (G.roundNum % 50 == 0) {
            System.out.println("[KING3 r" + G.roundNum + "] cheese=" + G.rc.getGlobalCheese()
                + " hp=" + G.rc.getHealth()
                + " ratCost=" + G.rc.getCurrentRatCost() + " kings=" + countKings()
                + " form=" + G.formLoc + " loc=" + G.myLoc
                + " mines=" + G.mineCount + " sharedMines=" + G.sharedMineCount
                + " catD=" + G.nearestCatDist + " enemyD=" + G.nearestEnemyDist
                + " heard=" + Micro.heardEnemyLoc);
        }
        if (!initialized) {
            initialized = true;
            Comms.claimKingIndex();
            Comms.writeStartKingPos();
        }
        Comms.writeKingPos();
        Comms.toggleAliveBit();
        Comms.kingListen();
        cleanupDeadKings();

        // ---- hair-trigger SOS (food): ANY sensed enemy or cat within 16.
        // Via the shared array — cats hunt squeaks, so SOS never squeaks.
        boolean threatened = (G.nearestEnemy != null && G.nearestEnemyDist <= 256) ||
            (G.nearestCat != null && G.nearestCatDist <= 256);
        Comms.setSOS(threatened);
        if (threatened) {
            MapLocation ae = G.nearestEnemy != null ? G.nearestEnemy.location
                : (G.nearestCat != null ? G.nearestCat.location : null);
            if (ae != null) Comms.writeAvgEnemy(ae);
        }

        // ---- spawn priority (step b revision): the king gets ONE action
        // per turn, and the bite below sets acted=true — so during a
        // siege the king bites every turn and NEVER spawns (round-6 H-D
        // finding; the -b3s4 benchbot game: king biting from ~r35, army
        // 12->3, king dead r54, zero reinforcements). Every 4th round
        // the spawn goes FIRST, so reinforcements arrive even mid-siege.
        if (G.roundNum % 4 == 0 && G.rc.isActionReady()) trySpawn();

        // ---- defence: bite adjacent enemies first ----
        boolean acted = false;
        if (!acted && G.nearestEnemy != null && G.nearestEnemyDist <= 8) {
            if (G.rc.isActionReady() && G.rc.canAttack(G.nearestEnemy.location)) {
                G.rc.attack(G.nearestEnemy.location);
                acted = true;
            }
        }

        collectCheese();

        // ---- cat trap: cooperation only, cat closing on the king ----
        if (!acted && G.rc.isCooperation() && G.nearestCat != null && G.nearestCatDist <= 25 &&
            G.rc.getNumberCatTraps() < 10 && G.rc.getGlobalCheese() > 150) {
            Direction toward = G.myLoc.directionTo(G.nearestCat.location);
            if (placeTrap2Out(toward, false)) acted = true;
        }

        // ---- defensive rat trap when enemies press the king ----
        if (!acted && G.nearestEnemy != null && G.nearestEnemyDist <= 25 &&
            (G.nearestEnemyDist <= 8 || G.roundNum >= 150) &&
            G.rc.getNumberRatTraps() < 25 && G.rc.getGlobalCheese() > 100) {
            Direction toward = G.myLoc.directionTo(G.nearestEnemy.location);
            if (placeTrap2Out(toward, true)) acted = true;
        }

        // Step (d) only. In step (a) this is a no-op: formLoc stays null.
        manageFormation();

        if (!acted && G.rc.isActionReady()) trySpawn();

        // ---- flee early (step b): the king dies BLIND — its 90-degree
        // cone misses attackers outside it (hp falls while enemyD reads
        // 999999). Trigger on ANY of: (a) an enemy it senses itself,
        // (b) a heard enemy loc, fresh (<=3 rounds) and within 25 tiles
        // (babies' squeaks, relayed toward the king), (c) a blind bite
        // (HP dropped since last turn, nothing sensed). Flee away from
        // the threat and toward the mass; with no known loc (blind
        // bite), run toward the army centroid — the mass is safe.
        // This replaces the adjacent-only kite (dist^2<=8), which fired
        // after the king was already being bitten.
        int hp = G.rc.getHealth();
        MapLocation threat = null;
        if (G.nearestEnemy != null) {
            threat = G.nearestEnemy.location;
        } else if (Micro.heardEnemyLoc != null &&
                   G.roundNum - Micro.heardEnemyRound <= 3 &&
                   G.myLoc.distanceSquaredTo(Micro.heardEnemyLoc) <= 625) {
            threat = Micro.heardEnemyLoc;
        }
        boolean blindBite = prevHP >= 0 && hp < prevHP && G.nearestEnemy == null;
        if ((threat != null || blindBite) && G.rc.isMovementReady()) {
            Direction best = null;
            int bestScore = Integer.MIN_VALUE;
            for (Direction d : G.DIRS) {
                MapLocation t = G.myLoc.add(d);
                if (!G.onMap(t.x, t.y)) continue;
                if (!G.rc.canMove(d)) continue;
                int score;
                if (threat != null) {
                    score = t.distanceSquaredTo(threat) * 10;
                    if (G.armyCentroid != null) score -= t.distanceSquaredTo(G.armyCentroid);
                } else {
                    score = (G.armyCentroid != null) ? -t.distanceSquaredTo(G.armyCentroid) : 0;
                }
                if (score > bestScore) { bestScore = score; best = d; }
            }
            if (best != null) G.rc.move(best);
        }
        prevHP = hp;
    }

    /** GST cost-gated spawn (bossbot2's proven version). */
    static void trySpawn() throws GameActionException {
        int cost = G.rc.getCurrentRatCost();
        int aliveRats = ((cost - 10) / 10) * 4;
        int cheese = G.rc.getGlobalCheese();
        int area = G.mapW * G.mapH;
        int costThreshold = (area <= 529) ? 36 : 40;
        boolean inDistress = G.sosActive;
        boolean gate = cheese >= 80 &&
            (cost <= costThreshold || (inDistress && cheese - cost >= 600) ||
             (cheese >= 2000 && G.roundNum > 100) ||
             (cheese >= 667 && G.roundNum > 1900));
        if (!gate) return;
        if (G.roundNum % 2 != 0 && G.turnCount > 5) return;
        int reserve = (aliveRats >= 8) ? 150 : 60;
        if (cheese - cost < reserve) return;

        Direction pref = null;
        if (G.nearestEnemy != null) pref = G.myLoc.directionTo(G.nearestEnemy.location);
        else {
            MapLocation mine = G.nearestMineTo(G.myLoc);
            if (mine != null) pref = G.myLoc.directionTo(mine);
            else pref = G.myLoc.directionTo(new MapLocation(G.mapW / 2, G.mapH / 2));
        }
        Direction[] order = new Direction[8];
        order[0] = pref;
        order[1] = pref.rotateLeft();
        order[2] = pref.rotateRight();
        order[3] = pref.rotateLeft().rotateLeft();
        order[4] = pref.rotateRight().rotateRight();
        order[5] = pref.rotateLeft().rotateLeft().rotateLeft();
        order[6] = pref.rotateRight().rotateRight().rotateRight();
        order[7] = pref.opposite();
        for (Direction d : order) {
            // TWO tiles out: the engine builds rats at distance 2, not
            // adjacent — add(d) alone fails canBuildRat every round.
            MapLocation loc = G.myLoc.add(d).add(d);
            if (G.rc.canBuildRat(loc)) {
                G.rc.buildRat(loc);
                return;
            }
        }
    }

    /** Collect cheese on adjacent tiles (kings carry up to 100 raw). */
    static void collectCheese() throws GameActionException {
        if (!G.rc.isActionReady()) return;
        int raw = G.rc.getRawCheese();
        if (raw >= 100) return;
        for (MapInfo mi : G.sensedInfos) {
            int amt = mi.getCheeseAmount();
            if (amt <= 0) continue;
            MapLocation l = mi.getMapLocation();
            if (!G.myLoc.isWithinDistanceSquared(l, 2)) continue;
            if (G.rc.canPickUpCheese(l)) {
                G.rc.pickUpCheese(l, Math.min(amt, 100 - raw));
                return;
            }
        }
    }

    /** Place a trap 2 tiles out in `dir` (food/bossbot2 shape). */
    static boolean placeTrap2Out(Direction dir, boolean ratTrap) throws GameActionException {
        MapLocation t = G.myLoc.add(dir).add(dir);
        if (!G.onMap(t.x, t.y)) return false;
        if (ratTrap) {
            if (G.rc.canPlaceRatTrap(t)) { G.rc.placeRatTrap(t); return true; }
        } else {
            if (G.rc.canPlaceCatTrap(t)) { G.rc.placeCatTrap(t); return true; }
        }
        return false;
    }

    static int countKings() throws GameActionException {
        int n = 0;
        for (int i = 0; i < 5; i++)
            if (G.rc.readSharedArray(Comms.S_KINGS + i) != 0) n++;
        return n;
    }

    /**
     * Clear king slots whose alive bit has not TOGGLED for 6+ turns.
     * The alive bit is a heartbeat TOGGLE (flips every turn), so a bit
     * reading 0 on one turn means nothing by itself — the slot is only
     * stale if the bit stops changing. (The first version cleared any
     * slot whose bit read 0, which deleted the king's OWN position
     * every other turn — countKings() read 0 at r100 in the canary.)
     */
    static void cleanupDeadKings() throws GameActionException {
        int alive = G.rc.readSharedArray(Comms.S_ALIVE);
        if (prevAliveBits < 0) { prevAliveBits = alive; return; }
        for (int i = 0; i < 5; i++) {
            int bit = (alive >> i) & 1;
            int prevBit = (prevAliveBits >> i) & 1;
            if (bit == prevBit) aliveStale[i]++;
            else aliveStale[i] = 0;
            if (aliveStale[i] > 5 && G.rc.readSharedArray(Comms.S_KINGS + i) != 0) {
                G.rc.writeSharedArray(Comms.S_KINGS + i, 0);
                int sos = G.rc.readSharedArray(Comms.S_SOS);
                G.rc.writeSharedArray(Comms.S_SOS, sos & ~(1 << i));
            }
        }
        prevAliveBits = alive;
    }

    /**
     * Formation management — DISABLED in step (a). Step (d) enables
     * food's trigger as the king-side BACKUP to baby initiation:
     * bank >= (kings + 1.5) * 600, round >= 100, no form set yet, and a
     * cooldown since the last form. Until then formLoc stays null and
     * no baby ever enters BUILD_KING.
     */
    static void manageFormation() throws GameActionException {
        return;
    }
}
