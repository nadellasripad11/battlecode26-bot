package v8bot;

import battlecode.common.*;

/** Rat-king behaviour: spawn, move, form new kings, defend, heartbeat. */
public class RatKing {
    static int[] aliveStale = new int[5];
    static int prevAliveBits = -1;
    static int formSetRound = -1;
    static int kingsAtFormSet = 1;
    static int formCooldownUntil = -1;
    static boolean initialized = false;

    public static void run() throws GameActionException {
        if (G.roundNum % 100 == 0) {
            System.out.println("[KING r" + G.roundNum + "] cheese=" + G.rc.getGlobalCheese()
                + " ratCost=" + G.rc.getCurrentRatCost() + " kings=" + countKings()
                + " form=" + G.formLoc + " loc=" + G.myLoc
                + " catD=" + G.nearestCatDist + " enemyD=" + G.nearestEnemyDist);
        }
        if (!initialized) {
            initialized = true;
            Comms.claimKingIndex();
            Comms.writeStartKingPos();
            System.out.println("[NEWKING r" + G.roundNum + "] id=" + G.myID
                + " hp=" + G.rc.getHealth() + " loc=" + G.myLoc
                + " cheese=" + G.rc.getGlobalCheese());
        }
        Comms.writeKingPos();
        Comms.toggleAliveBit();
        Comms.kingListen();
        cleanupDeadKings();

        // ---- defence: bite adjacent enemies first ----
        // v8 bodyguard trigger (SPAARK counter #1): SOS fires earlier —
        // when 2+ enemies are within vision (dist^2<=25), not only when one
        // is adjacent (<=8). A lone scout at 4 tiles does not pull the field
        // home; a real rush does, a few rounds before it reaches the king.
        boolean acted = false;
        if (G.nearestEnemy != null && (G.nearestEnemyDist <= 8 ||
            (G.sensedEnemies.length >= 2 && G.nearestEnemyDist <= 25))) {
            Comms.setSOS(true);
            if (G.rc.isActionReady() && G.rc.canAttack(G.nearestEnemy.location)) {
                G.rc.attack(G.nearestEnemy.location);
                acted = true;
            }
        } else {
            Comms.setSOS(false);
        }

        // v5 (in v8): king collects cheese itself (SPAARK counter #3 —
        // king-side economy). Cheese the king picks up goes straight to
        // global (no shuttle, no carrying slowdown), and the king sits on
        // a mine, so the cheese spawning adjacent to its body is free
        // income. Pickup costs no action (SPAARK calls it twice a turn
        // without gating on action readiness), so it never blocks
        // spawning/traps. Called again after movement to catch
        // newly-adjacent cheese.
        collectCheese();

        // ---- cat trap: cooperation only, cat closing on the king ----
        // Traps go TWO steps out: the 1-step ring is the king's own 3x3
        // body, so the old 1-step placement could never succeed (dead code).
        if (!acted && G.rc.isCooperation() && G.nearestCat != null && G.nearestCatDist <= 25 &&
            G.rc.getNumberCatTraps() < 10 && G.rc.getGlobalCheese() > 150) {
            Direction toward = G.myLoc.directionTo(G.nearestCat.location);
            if (placeTrap2Out(toward, false)) acted = true;
        }

        // ---- defensive rat trap when enemies press the king ----
        // Trigger at the vision edge (dist^2 25), not just adjacent (8):
        // the rush walks into the trap before it reaches the king. The
        // king's bite alone cannot hold 12+ rushers (r59 deaths). But
        // trapping must not starve spawns: trap only when the king is
        // already at its spawn target, or the enemy is adjacent (emergency).
        int trapCost = G.rc.getCurrentRatCost();
        int trapAlive = ((trapCost - 10) / 10) * 4;
        int trapArea = G.mapW * G.mapH;
        int trapTarget = Math.max(12, Math.min(20, 10 + trapArea / 300));
        if (G.rc.getGlobalCheese() < 600) trapTarget = 8;
        if (!acted && G.nearestEnemy != null && G.nearestEnemyDist <= 25 &&
            (G.nearestEnemyDist <= 8 || trapAlive >= trapTarget) &&
            G.rc.getNumberRatTraps() < 25 && G.rc.getGlobalCheese() > 100) {
            Direction toward = G.myLoc.directionTo(G.nearestEnemy.location);
            if (placeTrap2Out(toward, true)) acted = true;
        }

        manageFormation();

        // Formation census from the king's 360-degree vision.
        if (G.formLoc != null && G.roundNum % 20 == 0) {
            int in3x3 = 0;
            RobotInfo[] direct = G.rc.senseNearbyRobots();
            for (RobotInfo r : direct)
                if (r.team == G.myTeam && r.type == UnitType.BABY_RAT && r.location.isWithinDistanceSquared(G.formLoc, 2)) in3x3++;
            StringBuilder slots = new StringBuilder();
            for (int i = 0; i < 12; i++) slots.append(G.rc.readSharedArray(i)).append(",");
            System.out.println("[FORMKING r" + G.roundNum + "] form=" + G.formLoc
                + " ratsIn3x3=" + in3x3 + " kings=" + countKings()
                + " sensed=" + direct.length + " allies=" + G.sensedAllies.length
                + " slots=" + slots);
        }

        // ---- spawn ----
        if (!acted && G.rc.isActionReady()) trySpawn();

        // ---- movement: flee cats first, else drift to a mine / centre ----
        moveKing();

        // Pick up cheese adjacent to the new position (see v5 note above).
        collectCheese();
    }

    /** Pick up all cheese on any sensed tile we can reach (SPAARK's king). */
    static void collectCheese() throws GameActionException {
        for (MapInfo mi : G.sensedInfos) {
            if (mi.getCheeseAmount() > 0 && G.rc.canPickUpCheese(mi.getMapLocation())) {
                G.rc.pickUpCheese(mi.getMapLocation());
            }
        }
    }

    /** Clear shared-array slots of kings whose heartbeat bit stopped toggling. */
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

    /** Set/clear the formation point: first new king on a discovered mine. */
    static void manageFormation() throws GameActionException {
        int maxKings = G.roundNum >= 1200 ? 2 : 5;
        int kings = countKings();
        if (G.formLoc != null) {
            // New king appeared, or the form is stale -> clear it. A stuck
            // form starves the economy (rats assemble instead of collecting),
            // so abandon it fast and cool down before trying again.
            if (kings > kingsAtFormSet || G.roundNum - formSetRound > 120) {
                Comms.writeFormLoc(null);
                formSetRound = -1;
                if (kings <= kingsAtFormSet) formCooldownUntil = G.roundNum + 100;
            }
            return;
        }
        if (G.roundNum < formCooldownUntil) return;
        if (kings >= maxKings) return;
        // Delayed formation (food's gates): no new king before round 100, and
        // only with a real cheese bank. Forming at r40-60 with 150 cheese
        // pulled 7 rats off defence exactly when the first rush arrives
        // (r53/r60 king deaths in batches 1-2). Food: round>=100, cheese
        // after the 50-cost >= (kings+1.5)*600, known mines > kings*2.
        // v8 second-king race (SPAARK counter #4): when the bank is RICH
        // (global cheese > 2500) the gates loosen — round 100 -> 75 and the
        // cheese gate (kings+1.5)*600 -> (kings+1)*600 — so a second king
        // comes up early while we can still spare 7 rats + defenders. The
        // ratCost>=40 gate below still requires ~12 rats alive, so a rich
        // bank with a thin army does not form.
        int rich = G.rc.getGlobalCheese() > 2500 ? 1 : 0;
        if (G.roundNum < (rich == 1 ? 75 : 100)) return;
        if (G.rc.getGlobalCheese() - 50 < (int) ((kings + 1.5 - 0.5 * rich) * 600)) return;
        int knownMines = Math.max(G.mineCount, G.sharedMineCount);
        if (knownMines <= kings * 2) return;
        // Do not form until we have enough rats to spare 7 for the new king
        // and still defend: ratCost >= 40 means ~12 rats alive.
        if (G.rc.getCurrentRatCost() < 40) return;
        if (G.mineCount == 0) return;
        // Pick the known mine CLOSEST to one of my kings (safe to form on:
        // rats assemble without crossing contested ground), but not so close
        // the 3x3s overlap, and far from the enemy king when we know it.
        MapLocation best = null;
        int bestScore = -1;
        for (int i = 0; i < G.mineCount; i++) {
            MapLocation m = G.mines[i];
            if (!clear3x3(m)) continue;
            int nearKing = 999999;
            for (int k = 0; k < 5; k++)
                if (G.kingLocs[k] != null)
                    nearKing = Math.min(nearKing, m.distanceSquaredTo(G.kingLocs[k]));
            if (nearKing < 36) continue; // 3x3s would overlap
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
                if (G.tile[x][y] == 2) return false; // wall blocks formation
            }
        return true;
    }

    /** Place a rat (rat=true) or cat trap two steps out from the king's
     *  centre, trying the given direction then its neighbours. Two steps
     *  because the 1-step ring is the king's own body. Returns true if a
     *  trap was placed. */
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

    /** Spawn a baby rat toward the most useful direction. */
    static void trySpawn() throws GameActionException {
        int cost = G.rc.getCurrentRatCost();
        int aliveRats = ((cost - 10) / 10) * 4; // estimate from spawn cost curve
        int area = G.mapW * G.mapH;
        int target = Math.max(12, Math.min(20, 10 + area / 300));
        // Cheese discipline (food's rule): below ~600 cheese, only maintain a
        // minimum of 8 rats. Spawning down to a 60-cheese reserve starves the
        // kings (upkeep) and leaves nothing for traps or a new king.
        if (G.rc.getGlobalCheese() < 600) target = 8;
        if (aliveRats >= target) return;
        int reserve = (aliveRats >= 8) ? 150 : 60;
        if (G.rc.getGlobalCheese() - cost < reserve) return; // keep a reserve

        // Preferred spawn direction: toward enemies (defence), else nearest mine, else centre.
        Direction pref = null;
        if (G.nearestEnemy != null) pref = G.myLoc.directionTo(G.nearestEnemy.location);
        else {
            MapLocation mine = G.nearestMine();
            if (mine != null) pref = G.myLoc.directionTo(mine);
            else pref = G.myLoc.directionTo(new MapLocation(G.mapW / 2, G.mapH / 2));
        }
        // Try directions in order: pref, prefL, prefR, prefLL, prefRR, ...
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
            // The king is 3x3: its 1-step ring is INSIDE itself. Spawn tiles
            // are TWO steps out (diagonal 2-step = dist^2 8 = build radius).
            MapLocation loc = G.myLoc.add(d).add(d);
            if (G.rc.canBuildRat(loc)) {
                G.rc.buildRat(loc);
                return;
            }
        }
    }

    /** Move: flee a cat perpendicular to its path; kite away from enemy rats;
     *  else drift toward a mine/centre. */
    static void moveKing() throws GameActionException {
        if (!G.rc.isMovementReady()) return;
        if (G.nearestCat != null && G.nearestCatDist <= 36) {
            // Perpendicular to the cat's path gives two escape chances.
            Direction catDir = G.nearestCat.direction;
            Direction perpL = catDir.rotateLeft().rotateLeft();
            Direction perpR = catDir.rotateRight().rotateRight();
            MapLocation lLoc = G.myLoc.add(perpL);
            MapLocation rLoc = G.myLoc.add(perpR);
            int dL = lLoc.distanceSquaredTo(G.nearestCat.location);
            int dR = rLoc.distanceSquaredTo(G.nearestCat.location);
            Direction flee = dL > dR ? perpL : perpR;
            // Prefer the perpendicular that also moves away from the cat.
            if (G.rc.canMove(flee)) {
                Nav.executeMove(flee);
                return;
            }
            Direction away = G.myLoc.directionTo(G.nearestCat.location).opposite();
            if (G.rc.canMove(away)) { Nav.executeMove(away); return; }
        }
        // Kite away from enemy rats (food's rule): a king that stands still
        // dies in ~5 rounds to a 12-rat focus. Move away, and spawn a rat
        // toward the enemy so the defence grows as we retreat.
        if (G.nearestEnemy != null && G.nearestEnemyDist <= 18) {
            if (G.rc.isActionReady() && G.rc.getGlobalCheese() > 150) {
                Direction toEnemy = G.myLoc.directionTo(G.nearestEnemy.location);
                MapLocation spawnLoc = G.myLoc.add(toEnemy).add(toEnemy);
                if (G.rc.canBuildRat(spawnLoc)) G.rc.buildRat(spawnLoc);
            }
            Direction away = G.nearestEnemy.location.directionTo(G.myLoc);
            boolean kited = false;
            if (G.rc.canMove(away)) { Nav.executeMove(away); kited = true; }
            else if (G.rc.canMove(away.rotateLeft())) { Nav.executeMove(away.rotateLeft()); kited = true; }
            else if (G.rc.canMove(away.rotateRight())) { Nav.executeMove(away.rotateRight()); kited = true; }
            // v7: retreat trap-drop (SPAARK counter #1 — traps on the
            // retreat). The run() trap block often doesn't fire while
            // kiting (not at spawn target / enemy not adjacent), so the
            // king used to retreat without leaving anything behind. Drop
            // a rat trap on the pursuit path: 2 steps out toward the enemy
            // from the king's NEW position (G.myLoc is stale after the
            // move, so refresh it first), i.e. on/near the tile just
            // vacated. Only when the action is still free (the kite spawn
            // above didn't use it) and the bank can afford it.
            if (kited) {
                G.myLoc = G.rc.getLocation();
                if (G.rc.isActionReady() && G.rc.getGlobalCheese() > 100 &&
                    G.rc.getNumberRatTraps() < 25) {
                    Direction toward = G.myLoc.directionTo(G.nearestEnemy.location);
                    placeTrap2Out(toward, true);
                }
                return;
            }
        }
        // Nearest mine that is NOT the form mine: the form ground is contested
        // by design (the enemy wants it too). The king stays on safe ground.
        MapLocation mine = null;
        int bd = 999999;
        for (int i = 0; i < G.mineCount; i++) {
            if (G.formLoc != null && G.mines[i].equals(G.formLoc)) continue;
            int d = G.myLoc.distanceSquaredTo(G.mines[i]);
            if (d < bd) { bd = d; mine = G.mines[i]; }
        }
        MapLocation dest = null;
        if (mine != null && G.myLoc.distanceSquaredTo(mine) > 25) dest = mine;
        // Only drift to the centre once we are established (2+ kings or late):
        // early on the centre is contested and the king walks into the enemy.
        else if (G.roundNum >= 300) dest = new MapLocation(G.mapW / 2, G.mapH / 2);
        if (dest != null) Nav.goTo(dest);
    }
}
