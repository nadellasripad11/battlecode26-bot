package bossbot;

import battlecode.common.*;

/**
 * Rat-king behaviour: spawn, move, form new kings, defend, heartbeat.
 * Phase 1: keep-list mechanisms (king-on-mine, king collects cheese,
 * 2-step traps, retreat trap-drop, kite-spawn, SOS/heartbeat, dead-king
 * cleanup) + food's HAIR-TRIGGER SOS (ANY sensed enemy or cat within 16
 * sets SOS — v9 waited for 2+ enemies, too late). Phase 3 replaces
 * manageFormation/trySpawn with the 3-trigger formation race + Sustain
 * spawning. Own code; numbers cited from food/SPAARK/GST postmortems.
 */
public class RatKing {
    static int[] aliveStale = new int[5];
    static int prevAliveBits = -1;
    static int formSetRound = -1;
    static int kingsAtFormSet = 1;
    static int formCooldownUntil = -1;
    static boolean initialized = false;
    /** M28: enemy rats within ~25 of this king, computed in run(). */
    static int massNearKing = 0;
    /** M32: baby rats within 10 / 25 of this king + army centroid. */
    static int alliesNear10 = 0;
    static int babiesNear25 = 0;
    static MapLocation armyCentroid = null;

    public static void run() throws GameActionException {
        if (G.roundNum % 100 == 0) {
            System.out.println("[KING r" + G.roundNum + "] cheese=" + G.rc.getGlobalCheese()
                + " hp=" + G.rc.getHealth()
                + " ratCost=" + G.rc.getCurrentRatCost() + " kings=" + countKings()
                + " form=" + G.formLoc + " loc=" + G.myLoc
                + " catD=" + G.nearestCatDist + " enemyD=" + G.nearestEnemyDist);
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
        // The whole field turns defender with one bit; babies within 16 of
        // an SOS king are forced to RETURN/DEFEND for 2 rounds.
        boolean threatened = (G.nearestEnemy != null && G.nearestEnemyDist <= 256) ||
            (G.nearestCat != null && G.nearestCatDist <= 256);
        Comms.setSOS(threatened);
        // Avg-enemy location for rescuers (GST slots 46-47, guarded).
        if (threatened) {
            MapLocation ae = G.nearestEnemy != null ? G.nearestEnemy.location
                : (G.nearestCat != null ? G.nearestCat.location : null);
            if (ae != null) Comms.writeAvgEnemy(ae);
        }

        // ---- M28 fortress: enemy MASS (2+ rats) within ~25 of the king.
        // Sets the fortress bit (S_SOS bit 5+idx); babies rally whole-army
        // to this king while it is set. Cleared the turn the mass leaves.
        int massNear = 0;
        for (RobotInfo e : G.sensedEnemies) {
            if ((e.type == UnitType.BABY_RAT || e.type == UnitType.RAT_KING)
                    && G.myLoc.distanceSquaredTo(e.location) <= 625) massNear++;
        }
        massNearKing = massNear;
        Comms.setFortress(massNear >= 2);

        // ---- M32 anchor geometry: allies within 10/25 + army centroid ----
        int a10 = 0, b25 = 0, cx = 0, cy = 0, n = 0;
        for (RobotInfo a : G.sensedAllies) {
            if (a.type == UnitType.BABY_RAT) {
                int d = G.myLoc.distanceSquaredTo(a.location);
                if (d <= 100) a10++;
                if (d <= 625) b25++;
                cx += a.location.x; cy += a.location.y; n++;
            }
        }
        alliesNear10 = a10;
        babiesNear25 = b25;
        armyCentroid = n > 0 ? new MapLocation(cx / n, cy / n) : null;

        // ---- M28 diag: every 25 rounds, king + army geometry ----
        if (G.roundNum % 25 == 0) {
            int enemyD = G.nearestEnemyDist == Integer.MAX_VALUE ? -1
                : (int) Math.sqrt(G.nearestEnemyDist);
            System.out.println("[FORT r" + G.roundNum + "] king=" + G.myLoc
                + " hp=" + G.rc.getHealth() + " cheese=" + G.rc.getGlobalCheese()
                + " enemyD=" + enemyD + " mass25=" + massNear
                + " babies10=" + alliesNear10 + " babies25=" + babiesNear25
                + " centroid=" + (armyCentroid != null ? armyCentroid.x + "," + armyCentroid.y : "-1,-1")
                + " n=" + n);
        }

        // ---- defence: bite adjacent enemies first ----
        boolean acted = false;
        if (!acted && G.nearestEnemy != null && G.nearestEnemyDist <= 8) {
            if (G.rc.isActionReady() && G.rc.canAttack(G.nearestEnemy.location)) {
                G.rc.attack(G.nearestEnemy.location);
                acted = true;
            }
        }

        collectCheese();

        // ---- cat trap: cooperation only, cat closing on the king (2 steps out) ----
        if (!acted && G.rc.isCooperation() && G.nearestCat != null && G.nearestCatDist <= 25 &&
            G.rc.getNumberCatTraps() < 10 && G.rc.getGlobalCheese() > 150) {
            Direction toward = G.myLoc.directionTo(G.nearestCat.location);
            if (placeTrap2Out(toward, false)) acted = true;
        }

        // ---- defensive rat trap when enemies press the king ----
        int trapCost = G.rc.getCurrentRatCost();
        int trapAlive = ((trapCost - 10) / 10) * 4;
        int trapArea = G.mapW * G.mapH;
        int trapTarget = Math.max(12, Math.min(20, 10 + trapArea / 300));
        if (G.rc.getGlobalCheese() < 600) trapTarget = 8;
        // M12: before r150, gate the king's defensive traps on an enemy
        // within 8 tiles. The GST r210 game laid 21 traps by r100 while
        // the army went 16->8 — each trap costs the spawn action. The rat
        // trap carpet (cap 8) already covers early midfield traps.
        if (!acted && G.nearestEnemy != null && G.nearestEnemyDist <= 25 &&
            (G.nearestEnemyDist <= 8 || (G.roundNum >= 150 && trapAlive >= trapTarget)) &&
            G.rc.getNumberRatTraps() < 25 && G.rc.getGlobalCheese() > 100) {
            Direction toward = G.myLoc.directionTo(G.nearestEnemy.location);
            if (placeTrap2Out(toward, true)) acted = true;
        }

        manageFormation();

        if (!acted && G.rc.isActionReady()) trySpawn();

        moveKing();
        collectCheese();
    }

    static void collectCheese() throws GameActionException {
        for (MapInfo mi : G.sensedInfos) {
            if (mi.getCheeseAmount() > 0 && G.rc.canPickUpCheese(mi.getMapLocation())) {
                G.rc.pickUpCheese(mi.getMapLocation());
            }
        }
    }

    static void cleanupDeadKings() throws GameActionException {
        int alive = G.rc.readSharedArray(Comms.S_ALIVE);
        if (prevAliveBits < 0) { prevAliveBits = alive; return; }
        for (int i = 0; i < 5; i++) {
            int bit = (alive >> i) & 1;
            int prev = (prevAliveBits >> i) & 1;
            if (bit == prev) aliveStale[i]++;
            else aliveStale[i] = 0;
            if (aliveStale[i] >= 3 && G.kingLocs[i] != null && i != G.myKingIndex) {
                Comms.clearDeadKing(i);
                aliveStale[i] = 0;
            }
        }
        prevAliveBits = alive;
    }

    static int countKings() {
        int n = 0;
        for (int i = 0; i < 5; i++) if (G.kingLocs[i] != null) n++;
        return n;
    }

    /** Nearest allied king other than this one (M7 fortress clustering). */
    static MapLocation nearestOtherKing() {
        MapLocation best = null;
        int bd = 999999;
        for (int i = 0; i < 5; i++) {
            if (G.kingLocs[i] == null || i == G.myKingIndex) continue;
            if (G.kingLocs[i].equals(G.myLoc)) continue;
            int d = G.myLoc.distanceSquaredTo(G.kingLocs[i]);
            if (d < bd) { bd = d; best = G.kingLocs[i]; }
        }
        return best;
    }

    /**
     * Phase 1 formation (v9-equivalent gates). Phase 3 replaces this with
     * the 3-trigger race (chief-directed economic + baby-initiated +
     * emergency) + the v8 rich-bank loosening as the floor.
     */
    static void manageFormation() throws GameActionException {
        // M7: late 3rd king on Large maps when the bank can afford it (GST
        // caps 2 small / 3 large; engine max is 5). The r1810 loss had a
        // 3,755 bank and no 3rd king could form (cap was 2 after r1200).
        int area = G.mapW * G.mapH;
        int maxKings = G.roundNum >= 1200
            ? (area > 2500 && G.rc.getGlobalCheese() > 3000 ? 3 : 2)
            : 5;
        int kings = countKings();
        if (G.formLoc != null) {
            if (kings > kingsAtFormSet || G.roundNum - formSetRound > 120) {
                Comms.writeFormLoc(null);
                formSetRound = -1;
                if (kings <= kingsAtFormSet) formCooldownUntil = G.roundNum + 100;
            }
            return;
        }
        if (G.roundNum < formCooldownUntil) return;
        if (kings >= maxKings) return;
        if (G.roundNum < 100) return;
        if (G.rc.getGlobalCheese() - 50 < (int) ((kings + 1.5) * 600)) return;
        int knownMines = Math.max(G.mineCount, G.sharedMineCount);
        if (knownMines <= kings * 2) return;
        if (G.rc.getCurrentRatCost() < 40) return;
        if (G.mineCount == 0) return;
        MapLocation best = null;
        int bestScore = -1;
        for (int i = 0; i < G.mineCount; i++) {
            MapLocation m = G.mines[i];
            if (!clear3x3(m)) continue;
            int nearKing = 999999;
            for (int k = 0; k < 5; k++)
                if (G.kingLocs[k] != null)
                    nearKing = Math.min(nearKing, m.distanceSquaredTo(G.kingLocs[k]));
            if (nearKing < 36) continue;
            int score = 1000 - Math.min(1000, nearKing);
            if (G.enemyKingLoc != null)
                score += Math.min(400, m.distanceSquaredTo(G.enemyKingLoc));
            if (score > bestScore) { bestScore = score; best = m; }
        }
        if (best != null) {
            Comms.writeFormLoc(best);
            formSetRound = G.roundNum;
            kingsAtFormSet = kings;
        }
    }

    static boolean clear3x3(MapLocation c) {
        if (c.x <= 0 || c.y <= 0 || c.x >= G.mapW - 1 || c.y >= G.mapH - 1) return false;
        for (int dx = -1; dx <= 1; dx++)
            for (int dy = -1; dy <= 1; dy++) {
                int x = c.x + dx, y = c.y + dy;
                if (!G.onMap(x, y)) return false;
                if (G.tile[x][y] == 2) return false;
            }
        return true;
    }

    /**
     * SPAARK flee package (M10): trap + dirt toward the threat, twice per
     * turn — before and after the flee move. Cat-trap + dirt vs cats.
     * Each placement attempts the trap first, then dirt only if the action
     * is still ready (shared vs separate cooldowns are both handled).
     */
    static boolean fleeScreen(Direction toward, boolean ratTrap) throws GameActionException {
        if (toward == Direction.CENTER) return false;
        boolean placed = false;
        if (G.rc.isActionReady()) {
            if (ratTrap) {
                if (G.rc.getNumberRatTraps() < 25 && G.rc.getGlobalCheese() > 100)
                    placed = placeTrap2Out(toward, true);
            } else {
                if (G.rc.getNumberCatTraps() < 10 && G.rc.getGlobalCheese() > 150)
                    placed = placeTrap2Out(toward, false);
            }
        }
        if (G.rc.isActionReady() && G.rc.getDirt() > 0) {
            MapLocation at = G.myLoc.add(toward).add(toward);
            if (G.rc.canPlaceDirt(at)) { G.rc.placeDirt(at); placed = true; }
        }
        return placed;
    }

    static boolean placeTrap2Out(Direction toward, boolean rat) throws GameActionException {
        Direction[] tries = {toward, toward.rotateLeft(), toward.rotateRight(),
            toward.rotateLeft().rotateLeft(), toward.rotateRight().rotateRight()};
        for (Direction d : tries) {
            MapLocation at = G.myLoc.add(d).add(d);
            if (rat ? G.rc.canPlaceRatTrap(at) : G.rc.canPlaceCatTrap(at)) {
                if (rat) G.rc.placeRatTrap(at); else G.rc.placeCatTrap(at);
                return true;
            }
        }
        return false;
    }

    /**
     * Phase 1 spawn (food's fixed-reserve rule). Phase 3 replaces this with
     * SPAARK Sustain (rolling-average cost gate) + surplus tiers.
     */
    static void trySpawn() throws GameActionException {
        int cost = G.rc.getCurrentRatCost();
        int aliveRats = ((cost - 10) / 10) * 4;
        // M2 (C2 correction): food's surplus spawn tiers — the area cap is
        // GONE. The army scales with banked cheese: 16 base, 22 above 2000,
        // 32 above 2500, 42 above 3800. Below 600 cheese hold at 8 (the
        // starvation guard — never spawn the king into a zero bank).
        // M33 REVERTED (2026-12-04 ~04:50 EST): lowered thresholds (22/1200,
        // 32/1800, 42/2500) never fired — our bank at r200 was 700-1065,
        // below even 1200, while GST's was 3200+. The deadlock is a
        // COLLECTION gap (16 rats pinned in DEFEND never collect), not a
        // threshold gap. Deaths got faster on 3 of 4 screen games.
        int cheese = G.rc.getGlobalCheese();
        int target = 16;
        if (cheese > 3800) target = 42;
        else if (cheese > 2500) target = 32;
        else if (cheese > 2000) target = 22;
        if (cheese < 600) target = 8;
        if (aliveRats >= target) return;
        // M5c: during the early clash (r75-150) hold the bank at 300 instead
        // of spending it on replacements that die too; fight with the
        // survivors, reinforce the survivor mass after.
        // REVERTED after fix-1 screen (GST r183/r264 vs r210/r277): holding
        // the bank cost us the clash. Reserve back to 150/60.
        int reserve = (aliveRats >= 8) ? 150 : 60;
        if (cheese - cost < reserve) return;

        Direction pref = null;
        if (G.nearestEnemy != null) pref = G.myLoc.directionTo(G.nearestEnemy.location);
        else {
            MapLocation mine = G.nearestMine();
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
            MapLocation loc = G.myLoc.add(d).add(d);
            if (G.rc.canBuildRat(loc)) {
                G.rc.buildRat(loc);
                return;
            }
        }
    }

    /**
     * M71 gate: not Small (area > 900), bounded r75–400 window, army ≥ 16,
     * bank > 300, enemy king sensed within 50 rounds, HP ≥ 300. Gate
     * ADJUSTED from the design (bank > 2000, round ≥ 100): our bank is
     * 535 by r100 vs GST, so the design gate can never fire and the
     * screen would be null. The advance window this gives is ~r75–130
     * (the bank collapses below 300 after the trade) — exactly the trade
     * window the idea targets. Any off-condition resumes the M32 anchor.
     */
    static boolean m71Advance() throws GameActionException {
        if (G.mapW * G.mapH <= 900) return false;
        if (G.roundNum < 75 || G.roundNum >= 400) return false;
        if (G.rc.getHealth() < 300) return false;
        if (G.rc.getGlobalCheese() <= 300) return false;
        int cost = G.rc.getCurrentRatCost();
        int aliveRats = ((cost - 10) / 10) * 4;
        if (aliveRats < 16) return false;
        if (G.enemyKingLoc == null) return false;
        if (G.roundNum - G.enemyKingLastSeen > 50) return false;
        return true;
    }

    /** Move: flee a cat perpendicular to its path; kite away from enemy rats;
     *  else drift toward a mine/centre. */
    static void moveKing() throws GameActionException {
        if (!G.rc.isMovementReady()) return;
        if (G.nearestCat != null && G.nearestCatDist <= 36) {
            // M10: cat-trap + dirt toward the cat BEFORE the flee move.
            fleeScreen(G.myLoc.directionTo(G.nearestCat.location), false);
            Direction catDir = G.nearestCat.direction;
            Direction perpL = catDir.rotateLeft().rotateLeft();
            Direction perpR = catDir.rotateRight().rotateRight();
            MapLocation lLoc = G.myLoc.add(perpL);
            MapLocation rLoc = G.myLoc.add(perpR);
            int dL = lLoc.distanceSquaredTo(G.nearestCat.location);
            int dR = rLoc.distanceSquaredTo(G.nearestCat.location);
            Direction flee = dL > dR ? perpL : perpR;
            if (G.rc.canMove(flee)) {
                Nav.executeMove(flee);
                // M10: and again AFTER the move.
                fleeScreen(G.myLoc.directionTo(G.nearestCat.location), false);
                return;
            }
            Direction away = G.myLoc.directionTo(G.nearestCat.location).opposite();
            if (G.rc.canMove(away)) {
                Nav.executeMove(away);
                fleeScreen(G.myLoc.directionTo(G.nearestCat.location), false);
                return;
            }
        }
        if (G.nearestEnemy != null && G.nearestEnemyDist <= 18) {
            Direction toEnemy = G.myLoc.directionTo(G.nearestEnemy.location);
            // M71 king-advance with the formation: gated advance toward
            // the enemy king's last sensed location (see m71Advance).
            // Overrides the kite below while gated on — the advance IS the
            // move. The pin (BUILD_KING ring), M48 guard and traps ride
            // with the king; only the king's destination changes.
            if (m71Advance()) {
                Nav.goTo(G.enemyKingLoc);
                return;
            }
            // M10: trap + dirt toward the enemy BEFORE the kite move.
            fleeScreen(toEnemy, true);
            if (G.rc.isActionReady() && G.rc.getGlobalCheese() > 150) {
                MapLocation spawnLoc = G.myLoc.add(toEnemy).add(toEnemy);
                if (G.rc.canBuildRat(spawnLoc)) G.rc.buildRat(spawnLoc);
            }
            Direction away = G.nearestEnemy.location.directionTo(G.myLoc);
            boolean kited = false;
            if (G.rc.canMove(away)) { Nav.executeMove(away); kited = true; }
            else if (G.rc.canMove(away.rotateLeft())) { Nav.executeMove(away.rotateLeft()); kited = true; }
            else if (G.rc.canMove(away.rotateRight())) { Nav.executeMove(away.rotateRight()); kited = true; }
            if (kited) {
                G.myLoc = G.rc.getLocation();
                // M10: trap + dirt toward the enemy AFTER the kite move.
                fleeScreen(G.myLoc.directionTo(G.nearestEnemy.location), true);
                return;
            }
        }
        MapLocation mine = null;
        int bd = 999999;
        for (int i = 0; i < G.mineCount; i++) {
            if (G.formLoc != null && G.mines[i].equals(G.formLoc)) continue;
            int d = G.myLoc.distanceSquaredTo(G.mines[i]);
            if (d < bd) { bd = d; mine = G.mines[i]; }
        }
        // M7 fortress: after r1500, cluster kings together so one mass
        // defends all of them (r1810: 2 kings died ~20 rounds apart while
        // 18 babies were elsewhere). This outranks the mine/centre drift.
        if (G.roundNum >= 1500) {
            MapLocation other = nearestOtherKing();
            if (other != null && G.myLoc.distanceSquaredTo(other) > 625) {
                Nav.goTo(other);
                return;
            }
        }
        // M32 anchor (replaces the M28 hold): two-way convergence with
        // the army. On a mass threat, move TOWARD the army centroid (or
        // the nearest other king if no babies are sensed) — never hold
        // alone while the army is elsewhere (the r98 rush-kill shape).
        // With no threat, never drift forward without mass: the king only
        // advances (mine/centre) with >= 8 allies within 10; otherwise it
        // closes toward the centroid instead. (The M7 cluster above is
        // defensive consolidation, not gated.)
        MapLocation anchor = armyCentroid != null ? armyCentroid : nearestOtherKing();
        if (massNearKing >= 2) {
            if (anchor != null && G.myLoc.distanceSquaredTo(anchor) > 25) Nav.goTo(anchor);
            return;
        }
        if (alliesNear10 < 8) {
            if (anchor != null && G.myLoc.distanceSquaredTo(anchor) > 25) Nav.goTo(anchor);
            return;
        }
        MapLocation dest = null;
        if (mine != null && G.myLoc.distanceSquaredTo(mine) > 25) dest = mine;
        else if (G.roundNum >= 300) dest = new MapLocation(G.mapW / 2, G.mapH / 2);
        if (dest != null) Nav.goTo(dest);
    }
}
