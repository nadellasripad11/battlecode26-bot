package v9bot;

import battlecode.common.*;

/** Baby-rat behaviour: 5-state economy/explore/formation machine. */
public class BabyRat {
    static int formIgnoreUntil = -1;
    static int buildKingSince = -1;
    static int lastExplorePick = -1;

    public static void run() throws GameActionException {
        if (G.rc.isBeingCarried() || G.rc.isBeingThrown()) return;
        if (G.roundNum % 100 == 0 && G.myID % 5 == 0) {
            System.out.println("[RAT r" + G.roundNum + "] id=" + G.myID + " state=" + G.state
                + " raw=" + G.rc.getRawCheese() + " loc=" + G.myLoc
                + " king=" + G.nearestKingLoc() + " form=" + G.formLoc
                + " enemyD=" + G.nearestEnemyDist
                + " catD=" + G.nearestCatDist + " mines=" + G.mineCount + " sym=" + G.symmetry
                + " turns[micro=" + G.diagMicroTurns + " flee=" + G.diagFleeTurns
                + " nav=" + G.diagNavTurns + " goTo=" + G.diagGoToCalls
                + " moved=" + G.diagMoved + " blocked=" + G.diagBlockedTurns + "]");
        }

        // Carrying an enemy: micro decides the throw; otherwise keep working.

        // While assembling a king near the form point, do not get pulled
        // into skirmishes: only fight when an enemy is adjacent or a cat is
        // right on top of us. Otherwise the ring never fills.
        boolean assembling = G.state == G.BUILD_KING && G.formLoc != null &&
            G.myLoc.distanceSquaredTo(G.formLoc) <= 18;
        // v4 (in v8): dynamic role switching (SPAARK counter #2). A foraging
        // rat (EXPLORE/COLLECT) that senses an enemy switches to attacker at
        // the vision edge (dist^2<=20, i.e. anything sensed) instead of
        // foraging past it — SPAARK's rats do exactly this, which is why
        // their foragers all converge on a fight. RETURN rats keep the
        // tight range (they deliver first) and assembling BUILD_KING rats
        // keep microRange 2 (the ring must fill).
        boolean foraging = G.state == G.EXPLORE || G.state == G.COLLECT;
        int microRange = assembling ? 2 : (foraging ? 20 : 9);
        int catMicroRange = assembling ? 8 : 17;

        // Outnumbered and away from the king: run home instead of feeding the
        // enemy. A rat that dies with its cheese (or before collecting any)
        // costs the team the spawn cheese and the income. Near a king, stand
        // and fight — the king and nearby rats can help.
        // v9 rally fix (diagnosed in v8's SPAARK r244 loss): the old rule
        // only fired at nE >= nA+2, so a lone rat facing 2 enemies (1v2)
        // fell through to the micro check and CHARGED them (v4's x15 pull)
        // and died alone. Between r100-200 that bled ~6 rats, cheese
        // 1177->82, and the broke king died. Now ANY local outnumbering
        // (nE > nA, nE>=2) away from the king rallies home instead — the
        // rat fights at the king with the defence mass, not alone in the
        // field. Even fights (nE==nA) still micro with the pull.
        int nE = G.sensedEnemies.length, nA = G.sensedAllies.length;
        MapLocation homeKing = G.nearestKingLoc();
        boolean farFromKing = homeKing == null ||
            G.myLoc.distanceSquaredTo(homeKing) > 25;
        if (G.nearestEnemy != null && nE > nA && nE >= 2 && farFromKing) {
            if (homeKing != null) { Nav.goTo(homeKing); return; }
        }

        // Combat takes priority when enemies/cats are close.
        if ((G.nearestEnemy != null && G.nearestEnemyDist <= microRange) ||
            (G.nearestCat != null && G.nearestCatDist <= catMicroRange)) {
            G.diagMicroTurns++;
            Micro.doMicro();
            return;
        }

        // Flee cats that are getting close (not while assembling). After
        // round 1900 stop fleeing: cat damage is 50% of the points score
        // in coop, and a rat eaten in the last 100 rounds costs nothing
        // (see the late-game cat play in Micro).
        if (!assembling && G.nearestCat != null && G.nearestCatDist <= 25 && G.roundNum < 1900) {
            G.diagFleeTurns++;
            Direction away = G.myLoc.directionTo(G.nearestCat.location).opposite();
            MapLocation flee = G.myLoc.add(away).add(away).add(away);
            flee = new MapLocation(Math.max(0, Math.min(G.mapW - 1, flee.x)),
                                   Math.max(0, Math.min(G.mapH - 1, flee.y)));
            Nav.goTo(flee);
            return;
        }

        // Anti-ratnap facing (food's habit): a rat facing its enemy cannot
        // be ratnapped from behind. Enemies sensed but beyond micro range
        // mean we are about to do our task with our back possibly to them,
        // so face the nearest enemy first. Turning has its own cooldown and
        // does not cost the action; Nav still moves without re-facing.
        if (G.nearestEnemy != null && G.rc.isTurningReady()) {
            Direction toEnemy = G.myLoc.directionTo(G.nearestEnemy.location);
            if (toEnemy != Direction.CENTER && toEnemy != G.myDir && G.rc.canTurn(toEnemy)) {
                G.rc.turn(toEnemy);
                G.myDir = G.rc.getDirection();
            }
        }

        updateState();
        G.diagNavTurns++;
        switch (G.state) {
            case G.BUILD_KING: runBuildKing(); break;
            case G.DEFEND: runDefend(); break;
            case G.RETURN: runReturn(); break;
            case G.COLLECT: runCollect(); break;
            default: runExplore(); break;
        }

        // Report info to the king when allies are nearby to hear us.
        if (!G.squeakedThisTurn && G.sensedAllies.length > 0 &&
            G.sensedEnemies.length == 0 && G.sensedCats.length == 0) {
            if (G.symmetry != 0) {
                int shared = G.rc.readSharedArray(Comms.S_SYMMETRY);
                if (shared == 0) { Comms.squeakSymmetry(); return; }
            }
            for (int i = 0; i < G.mineCount; i++) {
                if (!sharedHasMine(G.mines[i])) { Comms.squeakMine(G.mines[i]); return; }
            }
        }
    }

    static boolean sharedHasMine(MapLocation m) throws GameActionException {
        int mc = G.rc.readSharedArray(Comms.S_MINE_COUNT);
        int enc = Comms.encodeLoc(m);
        for (int i = 0; i < mc; i++)
            if (G.rc.readSharedArray(Comms.S_MINES + i) == enc) return true;
        return false;
    }

    static void updateState() throws GameActionException {
        int raw = G.rc.getRawCheese();
        // Defend a king under attack — this outranks formation. A king that
        // dies while rats are off forming a new one loses the game.
        if (G.sosActive && G.sosLoc != null &&
            G.myLoc.distanceSquaredTo(G.sosLoc) <= 625) {
            G.state = G.DEFEND;
            return;
        }
        if (G.state == G.DEFEND && (!G.sosActive || G.sosLoc == null)) G.state = G.EXPLORE;
        // Formation takes priority when we are close enough to help.
        if (G.formLoc != null && G.roundNum > formIgnoreUntil &&
            G.myLoc.distanceSquaredTo(G.formLoc) <= 900) {
            if (G.state != G.BUILD_KING) buildKingSince = G.roundNum;
            G.state = G.BUILD_KING;
            return;
        }
        if (G.state == G.BUILD_KING) {
            if (G.formLoc == null || G.roundNum - buildKingSince > 60) {
                formIgnoreUntil = G.roundNum + 100;
                G.state = G.EXPLORE;
                return;
            }
        }
        // Economy.
        if (raw >= 40) { G.state = G.RETURN; return; }
        if (G.state == G.RETURN) {
            if (raw == 0) G.state = G.EXPLORE;
            return;
        }
        if (nearestCheese() != null) { G.state = G.COLLECT; return; }
        if (G.state == G.COLLECT) G.state = G.EXPLORE;
    }

    /** Best visible cheese tile (amount beats distance). */
    static MapLocation nearestCheese() {
        MapLocation best = null;
        int bestScore = -1;
        for (MapInfo mi : G.sensedInfos) {
            int amt = mi.getCheeseAmount();
            if (amt <= 0) continue;
            MapLocation l = mi.getMapLocation();
            int d = G.myLoc.distanceSquaredTo(l);
            int score = amt * 100 - d;
            if (score > bestScore) { bestScore = score; best = l; }
        }
        return best;
    }

    /** Pick up cheese from the best adjacent tile (or our own tile). */
    static void tryPickUp() throws GameActionException {
        if (!G.rc.isActionReady()) return;
        int raw = G.rc.getRawCheese();
        if (raw >= 100) return;
        MapLocation best = null;
        int bestAmt = 0;
        for (MapInfo mi : G.sensedInfos) {
            int amt = mi.getCheeseAmount();
            if (amt <= 0) continue;
            MapLocation l = mi.getMapLocation();
            if (!G.myLoc.isWithinDistanceSquared(l, 2)) continue;
            if (amt > bestAmt) { bestAmt = amt; best = l; }
        }
        if (best != null && G.rc.canPickUpCheese(best)) {
            int take = Math.min(bestAmt, 100 - raw);
            if (take > 0) G.rc.pickUpCheese(best, take);
        }
    }

    static void runExplore() throws GameActionException {
        tryPickUp();
        MapLocation cheese = nearestCheese();
        if (cheese != null) { Nav.goTo(cheese); return; }
        // No cheese visible: station at a known mine (cheese spawns there),
        // spread across mines by id so rats don't all pile on one. Only
        // wander to a random frontier point when no mine is known yet.
        if (G.target == null || G.myLoc.distanceSquaredTo(G.target) <= 4 ||
            G.roundNum - lastExplorePick > 50) {
            G.target = (G.mineCount > 0)
                ? G.mines[Math.abs(G.myID) % G.mineCount]
                : pickExploreTarget();
            lastExplorePick = G.roundNum;
        }
        Nav.goTo(G.target);
    }

    static MapLocation pickExploreTarget() {
        // Deterministic pseudo-random from ID + round.
        int seed = G.myID * 7919 + G.roundNum * 31 + G.turnCount;
        seed = (seed ^ (seed >> 13)) * 1274126177;
        seed ^= seed >> 16;
        int rx = Math.abs(seed) % G.mapW;
        int ry = Math.abs(seed / 7 + 13) % G.mapH;
        // Bias toward the enemy side only once established (2+ kings or late);
        // early on, rats stay on our side collecting instead of feeding the enemy.
        if (G.symmetry != 0 && G.enemyKingLoc != null && G.roundNum >= 300 &&
            (Math.abs(seed) % 2 == 0)) {
            rx = (G.enemyKingLoc.x + rx) / 2;
            ry = (G.enemyKingLoc.y + ry) / 2;
        }
        return new MapLocation(rx, ry);
    }

    static void runCollect() throws GameActionException {
        MapLocation cheese = nearestCheese();
        if (cheese == null) { G.state = G.EXPLORE; runExplore(); return; }
        if (G.myLoc.isWithinDistanceSquared(cheese, 2)) {
            tryPickUp();
            // Grabbed what we can; if still cheese here and room, stay.
            if (G.rc.getRawCheese() < 100) {
                MapLocation more = nearestCheese();
                if (more != null && G.myLoc.isWithinDistanceSquared(more, 2)) return;
            }
        }
        Nav.goTo(cheese);
    }

    static void runReturn() throws GameActionException {
        // Grab cheese on the way back while we have room.
        if (G.rc.getRawCheese() < 100) tryPickUp();
        MapLocation king = G.nearestKingLoc();
        if (king == null) { G.state = G.EXPLORE; return; }
        if (G.myLoc.isWithinDistanceSquared(king, 9)) {
            // Transfer to the king (use the sensed king tile when possible).
            MapLocation dest = king;
            if (G.nearestAllyKing != null) dest = G.nearestAllyKing.location;
            int raw = G.rc.getRawCheese();
            if (raw > 0 && G.rc.canTransferCheese(dest, raw)) {
                G.rc.transferCheese(dest, raw);
                G.state = G.EXPLORE;
                return;
            }
            // Within range but can't transfer to that tile: step closer.
            Nav.goTo(king);
            return;
        }
        Nav.goTo(king);
    }

    // v8 bodyguard (SPAARK counter #1): a DEFEND rat does not run ONTO the
    // king — it runs to the INTERCEPT point, 2 steps from the king toward
    // the enemy it senses, so the rush has to fight through the defender
    // before it can bite the king. No enemy sensed: fall back to the king.
    static void runDefend() throws GameActionException {
        if (G.sosLoc == null) { G.state = G.EXPLORE; return; }
        MapLocation dest = G.sosLoc;
        if (G.nearestEnemy != null) {
            Direction d = G.sosLoc.directionTo(G.nearestEnemy.location);
            int ix = Math.max(0, Math.min(G.mapW - 1, G.sosLoc.x + 2 * d.dx));
            int iy = Math.max(0, Math.min(G.mapH - 1, G.sosLoc.y + 2 * d.dy));
            dest = new MapLocation(ix, iy);
        }
        if (G.myLoc.distanceSquaredTo(dest) > 9) {
            Nav.goTo(dest);
        } else if (G.nearestEnemy != null) {
            Micro.doMicro();
        }
    }

    static void runBuildKing() throws GameActionException {
        if (G.formLoc == null) { G.state = G.EXPLORE; return; }
        // Gather: tell nearby rats where to assemble (once).
        if (!G.squeakedThisTurn && G.turnCount % 5 == 0) Comms.squeakBecomeKing(G.formLoc);
        if (G.myLoc.equals(G.formLoc)) {
            if (G.roundNum % 10 == 0) {
                int allies = 0;
                StringBuilder sb = new StringBuilder();
                for (RobotInfo r : G.sensedAllies)
                    if (r.type == UnitType.BABY_RAT && r.location.isWithinDistanceSquared(G.formLoc, 2)) allies++;
                for (int dx = -1; dx <= 1; dx++)
                    for (int dy = -1; dy <= 1; dy++)
                        sb.append(G.tile[G.formLoc.x + dx][G.formLoc.y + dy]);
                System.out.println("[FORM r" + G.roundNum + "] centre id=" + G.myID
                    + " alliesIn3x3=" + allies + " canBecome=" + G.rc.canBecomeRatKing()
                    + " tiles=" + sb + " cheese=" + G.rc.getGlobalCheese());
            }
            if (G.rc.canBecomeRatKing()) {
                try {
                    G.rc.becomeRatKing();
                    System.out.println("[BECOME-OK r" + G.roundNum + "] id=" + G.myID
                        + " typeNow=" + G.rc.getType() + " hp=" + G.rc.getHealth()
                        + " loc=" + G.myLoc);
                } catch (GameActionException e) {
                    System.out.println("[BECOME-FAIL r" + G.roundNum + "] id=" + G.myID
                        + " " + e.getType() + " " + e.getMessage());
                }
                return;
            }
            // Centre occupied by us but not enough rats yet: wait.
            return;
        }
        // Already standing in the 3x3 (on a ring tile): wait for the rest.
        if (G.myLoc.distanceSquaredTo(G.formLoc) <= 2) return;
        // Centre looks free (no sensed ally on it): go take it — we may be
        // first, or the centre rat died. Otherwise take a free ring slot.
        boolean centreOccupied = false;
        for (RobotInfo r : G.sensedAllies)
            if (r.location.equals(G.formLoc)) { centreOccupied = true; break; }
        int d = G.myLoc.distanceSquaredTo(G.formLoc);
        if (!centreOccupied) { Nav.goTo(G.formLoc); return; }
        if (d <= 18) {
            MapLocation slot = pickFormSlot();
            if (slot != null) { Nav.goTo(slot); return; }
            return; // ring full as far as we can see: wait
        }
        Nav.goTo(G.formLoc);
    }

    /** Nearest ring tile around the form point not occupied by a sensed ally. */
    static MapLocation pickFormSlot() {
        MapLocation best = null;
        int bestD = Integer.MAX_VALUE;
        for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) {
            if (dx == 0 && dy == 0) continue;
            int x = G.formLoc.x + dx, y = G.formLoc.y + dy;
            if (!G.onMap(x, y)) continue;
            if (G.tile[x][y] == 2) continue; // wall
            MapLocation t = new MapLocation(x, y);
            boolean occupied = false;
            for (RobotInfo r : G.sensedAllies)
                if (r.location.equals(t)) { occupied = true; break; }
            if (occupied) continue;
            int dist = G.myLoc.distanceSquaredTo(t);
            if (dist < bestD) { bestD = dist; best = t; }
        }
        return best;
    }
}
