package bossbot3;

import battlecode.common.*;

/**
 * Baby-rat behaviour: food's runBabyRat structure, re-implemented.
 * Turn order: carried handling -> mine cooldown -> decide state ->
 * decide destination -> face heard enemy -> combat check (reachable
 * enemy in 3 moves, or cats) -> micro if combat, else nav to
 * destination -> end-of-turn attack/courier/drop -> facing.
 * No combat before the state decision — ever. No SOS defence pull
 * (blob constraint #4 — the army never abandons its work to walk at
 * a stale heard location); a rat near a distressed king RETURNS
 * (food's decideState branch), which walks it to the king as a
 * courier, not as a defender.
 */
public class BabyRat {

    public static void run() throws GameActionException {
        if (G.rc.isBeingCarried() || G.rc.isBeingThrown()) return;
        if (G.roundNum % 100 == 0 && G.myID % 5 == 0) {
            System.out.println("[RAT3 r" + G.roundNum + "] id=" + G.myID + " state=" + G.state
                + " raw=" + G.rc.getRawCheese() + " loc=" + G.myLoc
                + " king=" + G.nearestKingLoc() + " dest=" + G.destination
                + " diff=" + G.teamDiff + " enemyD=" + G.nearestEnemyDist
                + " catD=" + G.nearestCatDist + " mines=" + G.mineCount + " sym=" + G.symmetry
                + " turns[micro=" + G.diagMicroTurns + " flee=" + G.diagFleeTurns
                + " nav=" + G.diagNavTurns + " goTo=" + G.diagGoToCalls
                + " moved=" + G.diagMoved + " blocked=" + G.diagBlockedTurns + "]");
        }

        // Carrying a rat: an ENEMY goes to micro (throw logic); an ALLY
        // is a taxi fare — walk it home and drop it near the king.
        RobotInfo carried = G.rc.getCarrying();
        if (carried != null) {
            if (carried.getTeam() == G.myTeam) {
                MapLocation king = G.nearestKingLoc();
                if (king != null) {
                    if (G.myLoc.distanceSquaredTo(king) <= 18) {
                        if (tryDropAllyNearKing()) {
                            G.ferrying = false;
                            Micro.faceFightDirection();
                            return;
                        }
                    }
                    Nav.goTo(king);
                }
                Micro.faceFightDirection();
                return;
            }
            Micro.doMicro();
            return;
        }

        // Mine cooldown (food): arrived at the chosen mine and no
        // cheese seen within 6 of it for 20 rounds → it is dry.
        if (G.chosenMine != null && G.arrivedAtChosenMine &&
            G.roundNum - G.lastCheeseSeenRound >= 20) {
            G.cooldownMine(G.chosenMine, 100);
            G.chosenMine = null;
            G.arrivedAtChosenMine = false;
        }
        if (G.chosenMine != null &&
            G.myLoc.distanceSquaredTo(G.chosenMine) <= 2) {
            G.arrivedAtChosenMine = true;
        }

        // Form location (step (d)): a COLLECT rat adopts the shared
        // form point as its ratKingCenter. formLoc is null in step (a)
        // (formation disabled), so this is a no-op until step (d).
        if (G.state == G.COLLECT && G.ratKingCenter == null && G.formLoc != null) {
            G.ratKingCenter = G.formLoc;
            G.reachedRatKingCenter = -1;
        }

        // 1. State decision.
        G.updateTeamCounts();
        int nextState = StateUpdater.decide();
        if (nextState != G.state) {
            StateUpdater.clearDestination();
            G.state = nextState;
        }
        StateUpdater.decideDestination();

        // 2. Face a heard enemy (food): turn toward a freshly-heard
        // enemy location so the next sense() sees it.
        if (G.sensedEnemies.length == 0) {
            if (Micro.heardEnemyLoc != null && G.roundNum - Micro.heardEnemyRound <= 2 &&
                G.myLoc.distanceSquaredTo(Micro.heardEnemyLoc) <= 8 && G.rc.canTurn()) {
                Direction to = G.myLoc.directionTo(Micro.heardEnemyLoc);
                if (G.rc.canTurn(to)) G.rc.turn(to);
            } else if (G.lastSeenEnemyLoc != null && G.rc.canTurn()) {
                Direction to = G.myLoc.directionTo(G.lastSeenEnemyLoc);
                if (G.rc.canTurn(to)) G.rc.turn(to);
            }
        } else {
            int nearestDist = Integer.MAX_VALUE;
            for (RobotInfo e : G.sensedEnemies) {
                int d = G.myLoc.distanceSquaredTo(e.location);
                if (d < nearestDist) {
                    nearestDist = d;
                    G.lastSeenEnemyLoc = e.location;
                }
            }
        }

        // 3. Combat check (food): cats, or an enemy reachable in 3 moves.
        boolean shouldEnterCombat = G.sensedCats.length > 0 ||
            (G.catLastSeenLoc != null && G.catLastSeenLoc.isWithinDistanceSquared(G.myLoc, 16)
                && G.roundNum - G.catLastSeenRound <= Micro.CAT_FORGET_ROUNDS);
        if (G.sensedEnemies.length > 0 && !shouldEnterCombat) {
            for (RobotInfo e : G.sensedEnemies) {
                if (Nav.canReachEnemyInMoves(e.location, 3)) {
                    shouldEnterCombat = true;
                    break;
                }
            }
        }

        if (shouldEnterCombat) {
            G.diagMicroTurns++;
            tryDropAllyInCombat();
            Micro.doMicro();
            return;
        }

        // 4. Flee cats that are getting close (not while assembling).
        // Never flee a cat while enemy rats are near — the fight comes
        // first. After round 1900 stop fleeing (cat damage is points).
        if (G.ratKingCenter == null && G.nearestCat != null && G.nearestCatDist <= 25 &&
            G.roundNum < 1900 &&
            !(G.nearestEnemy != null && G.nearestEnemyDist <= 25)) {
            G.diagFleeTurns++;
            Direction away = G.myLoc.directionTo(G.nearestCat.location).opposite();
            MapLocation flee = G.myLoc.add(away).add(away).add(away);
            flee = new MapLocation(Math.max(0, Math.min(G.mapW - 1, flee.x)),
                                   Math.max(0, Math.min(G.mapH - 1, flee.y)));
            Nav.goTo(flee);
            Micro.faceFightDirection();
            return;
        }

        // 5. Station transfer (M95 as a core rule, no r300 gate): a rat
        // already within transfer range (dist² <= 9) of a king, carrying
        // raw cheese, hands it over — then runs its normal behaviour.
        // No trip, no state change, no movement or bite displaced.
        int m95raw = G.rc.getRawCheese();
        if (m95raw > 0) {
            MapLocation m95king = G.nearestKingLoc();
            if (m95king != null && G.myLoc.distanceSquaredTo(m95king) <= 9) {
                MapLocation m95dest = (G.nearestAllyKing != null)
                    ? G.nearestAllyKing.location : m95king;
                if (G.rc.canTransferCheese(m95dest, m95raw)) {
                    G.rc.transferCheese(m95dest, m95raw);
                }
            }
        }

        // 6. Behaviour for the decided state — or guard duty: the 3
        // nearest ally babies to the king, within 12 tiles, guard it
        // (step b). No assignment, no SOS pull — only rats already near
        // the king; as the king moves the nearest set rotates.
        G.diagNavTurns++;
        if (isGuard()) {
            runGuard();
        } else {
            switch (G.state) {
                case G.BUILD_KING: runBuildKing(); break;
                case G.RETURN: runReturn(); break;
                case G.COLLECT: runCollect(); break;
                case G.FIND_KING: runFindKing(); break;
                case G.EXPLORE:
                default: runExplore(); break;
            }
        }

        // 7. End-of-turn attack / courier / drop (food's tail).
        if (G.rc.isActionReady()) {
            Micro.doAttack();
            tryCheeseCourier();
            tryDropAllyNearKing();
        }

        // 8. End-turn facing (C37 discipline).
        Micro.faceFightDirection();

        // Baby-initiated formation (food) — DISABLED in step (a).
        // Step (d) enables food's trigger (bank + mine + allies).
        maybeCallForKing();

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

    static void maybeCallForKing() throws GameActionException {
        // Step (a): formation DISABLED. Food's trigger (bank, mine,
        // >3 sensed allies, clear 3x3) is step (d). The king-side
        // backup is disabled too — formLoc stays null.
        return;
    }

    static boolean sharedHasMine(MapLocation m) throws GameActionException {
        int mc = G.rc.readSharedArray(Comms.S_MINE_COUNT);
        int enc = Comms.encodeLoc(m);
        for (int i = 0; i < mc; i++)
            if (G.rc.readSharedArray(Comms.S_MINES + i) == enc) return true;
        return false;
    }

    /**
     * Standing guard (step b, revised after -b3s4): one of the 3 nearest
     * ally babies to the nearest ally king, within 12 tiles — BUT ONLY
     * WHILE A THREAT IS NEAR THE KING (sensed enemy, fresh heard enemy,
     * or the king's SOS within 20 tiles). The -b3s4 always-on guard
     * TRAPPED THE PIPELINE: newborns spawn 2 tiles from the king, are
     * instantly among the 3 nearest, and never leave — they hold near
     * the barren corner with raw=0 while mine discovery collapses
     * (mines=1, sym=0 @r100, transA=0 for 150 rounds on the A side).
     * The guard set only turned over when new rats spawned nearer,
     * and spawning stalls during a siege (the king bites every turn,
     * acted=true blocks trySpawn). A threat-gated guard forms the
     * instant a threat is sensed (the nearest rats are already there)
     * and releases the pipeline the moment the threat passes.
     */
    static boolean isGuard() {
        MapLocation king = G.nearestKingLoc();
        if (king == null) return false;
        boolean threatNear = false;
        if (G.nearestEnemy != null &&
            G.nearestEnemy.location.distanceSquaredTo(king) <= 400) threatNear = true;
        if (!threatNear && Micro.heardEnemyLoc != null &&
            G.roundNum - Micro.heardEnemyRound <= 3 &&
            Micro.heardEnemyLoc.distanceSquaredTo(king) <= 400) threatNear = true;
        if (!threatNear && G.kingSOS) threatNear = true;
        if (!threatNear) return false;
        int myD = G.myLoc.distanceSquaredTo(king);
        if (myD > 144) return false;
        int nearer = 0;
        for (RobotInfo a : G.sensedAllies) {
            if (a.type != UnitType.BABY_RAT) continue;
            if (a.location.distanceSquaredTo(king) < myD) {
                if (++nearer >= 3) return false;
            }
        }
        return true;
    }

    /** Guard duty: bring cheese home when full; otherwise stay with
     * the king (follow it when it moves, collect cheese near it). */
    static void runGuard() throws GameActionException {
        if (G.state == G.RETURN) { runReturn(); return; }
        MapLocation king = G.nearestKingLoc();
        if (king == null) { runCollect(); return; }
        int d = G.myLoc.distanceSquaredTo(king);
        if (d > 36) {
            Nav.goTo(king);
            tryPickUp();
            return;
        }
        tryPickUp();
        MapLocation cheese = nearestCheeseNear(king, 100);
        if (cheese != null && !G.myLoc.isWithinDistanceSquared(cheese, 2)) {
            Nav.goTo(cheese);
            tryPickUp();
            return;
        }
        // Hold position near the king; facing handled by the caller.
    }

    /** Best visible cheese tile within distSq of `centre` (amount beats distance). */
    static MapLocation nearestCheeseNear(MapLocation centre, int distSq) {
        MapLocation best = null;
        int bestScore = -1;
        for (MapInfo mi : G.sensedInfos) {
            int amt = mi.getCheeseAmount();
            if (amt <= 0) continue;
            MapLocation l = mi.getMapLocation();
            if (!l.isWithinDistanceSquared(centre, distSq)) continue;
            int d = G.myLoc.distanceSquaredTo(l);
            int score = amt * 100 - d;
            if (score > bestScore) { bestScore = score; best = l; }
        }
        return best;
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

    static boolean cheeseWithin(int distSq) {
        for (MapInfo mi : G.sensedInfos) {
            if (mi.getCheeseAmount() > 0 &&
                G.myLoc.distanceSquaredTo(mi.getMapLocation()) <= distSq) return true;
        }
        return false;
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

    /** Cheese courier (food): COLLECT, 0 raw, no enemies/cats, king far — ferry a rich ally home. */
    static boolean tryCheeseCourier() throws GameActionException {
        if (!G.rc.isActionReady()) return false;
        if (G.state != G.COLLECT) return false;
        if (G.rc.getRawCheese() > 0) return false;
        if (G.sensedEnemies.length > 0 || G.sensedCats.length > 0) return false;
        MapLocation king = G.nearestKingLoc();
        if (king == null || G.myLoc.distanceSquaredTo(king) <= 32) return false;
        for (RobotInfo a : G.sensedAllies) {
            if (a.type == UnitType.BABY_RAT && a.cheeseAmount >= 100 &&
                G.myLoc.isAdjacentTo(a.location) && G.rc.canCarryRat(a.location)) {
                G.rc.carryRat(a.location);
                G.ferrying = true;
                G.state = G.RETURN;
                StateUpdater.clearDestination();
                StateUpdater.setDestination(king, false);
                return true;
            }
        }
        return false;
    }

    /** Drop a carried ally near the king (food: dist² <= 18). */
    static boolean tryDropAllyNearKing() throws GameActionException {
        if (G.rc.getCarrying() == null) return false;
        if (G.rc.getCarrying().getTeam() != G.myTeam) return false;
        MapLocation king = G.nearestKingLoc();
        if (king == null) return false;
        if (G.myLoc.distanceSquaredTo(king) > 18) return false;
        Direction toKing = G.myLoc.directionTo(king);
        Direction[] tries = {toKing, toKing.rotateLeft(), toKing.rotateRight(),
            toKing.rotateLeft().rotateLeft(), toKing.rotateRight().rotateRight(),
            toKing.rotateLeft().rotateLeft().rotateLeft(),
            toKing.rotateRight().rotateRight().rotateRight(), toKing.opposite()};
        for (Direction d : tries) {
            if (d != Direction.CENTER && G.rc.canDropRat(d)) {
                G.rc.dropRat(d);
                return true;
            }
        }
        return false;
    }

    /** In combat while carrying an ally fare: drop it so I can fight. */
    static boolean tryDropAllyInCombat() throws GameActionException {
        if (G.rc.getCarrying() == null) return false;
        if (G.rc.getCarrying().getTeam() != G.myTeam) return false;
        Direction away = G.myDir;
        if (G.nearestEnemy != null) {
            away = G.myLoc.directionTo(G.nearestEnemy.location).opposite();
        }
        Direction[] tries = {away, away.rotateLeft(), away.rotateRight(),
            away.rotateLeft().rotateLeft(), away.rotateRight().rotateRight(),
            away.opposite()};
        for (Direction d : tries) {
            if (d != Direction.CENTER && G.rc.canDropRat(d)) {
                G.rc.dropRat(d);
                G.ferrying = false;
                return true;
            }
        }
        return false;
    }

    /** COLLECT: go to the destination (visible cheese or chosen mine); pick up on arrival. */
    static void runCollect() throws GameActionException {
        tryPickUp();
        if (G.destination != null) {
            Nav.goTo(G.destination);
            tryPickUp();
            return;
        }
        MapLocation mine = StateUpdater.findMine();
        if (mine != null) {
            Nav.goTo(mine);
            return;
        }
        Nav.goTo(G.getUnexploredLocation());
    }

    /** FIND_KING: go to the destination (enemy king loc or a possible spawn). */
    static void runFindKing() throws GameActionException {
        if (G.destination != null) {
            Nav.goTo(G.destination);
            tryPickUp();
            return;
        }
        Nav.goTo(G.getUnexploredLocation());
    }

    /** EXPLORE: go to the destination (an unvisited tile). */
    static void runExplore() throws GameActionException {
        if (G.destination != null) {
            Nav.goTo(G.destination);
            tryPickUp();
            return;
        }
        Nav.goTo(G.getUnexploredLocation());
    }

    /**
     * RETURN (GST shuttle): go to the nearest king; transfer on arrival.
     * Collect up to 100 on the way back (food: pick up while returning
     * when raw < 100).
     */
    static void runReturn() throws GameActionException {
        if (G.rc.getRawCheese() < 100) tryPickUp();
        MapLocation king = G.nearestKingLoc();
        if (king == null) { G.state = G.COLLECT; return; }
        int dist = G.myLoc.distanceSquaredTo(king);
        if (dist <= 9) {
            MapLocation dest = king;
            if (G.nearestAllyKing != null) dest = G.nearestAllyKing.location;
            int raw = G.rc.getRawCheese();
            if (raw > 0 && G.rc.canTransferCheese(dest, raw)) {
                G.rc.transferCheese(dest, raw);
                G.state = G.COLLECT;
                return;
            }
            Nav.goTo(king);
            return;
        }
        Nav.goTo(king);
    }

    /** BUILD_KING: assemble at formLoc; centre rat upgrades when it can. */
    static void runBuildKing() throws GameActionException {
        if (G.formLoc == null) { G.state = G.COLLECT; return; }
        if (G.myLoc.equals(G.formLoc)) {
            if (G.rc.canBecomeRatKing()) {
                try {
                    G.rc.becomeRatKing();
                } catch (GameActionException e) {
                    System.out.println("[BECOME-FAIL r" + G.roundNum + "] id=" + G.myID
                        + " " + e.getType() + " " + e.getMessage());
                }
                return;
            }
            return;
        }
        if (G.myLoc.distanceSquaredTo(G.formLoc) <= 2) return;
        boolean centreOccupied = false;
        for (RobotInfo r : G.sensedAllies)
            if (r.location.equals(G.formLoc)) { centreOccupied = true; break; }
        int d = G.myLoc.distanceSquaredTo(G.formLoc);
        if (!centreOccupied) { Nav.goTo(G.formLoc); return; }
        if (d <= 18) {
            MapLocation slot = pickFormSlot();
            if (slot != null) { Nav.goTo(slot); return; }
            return;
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
            if (G.tile[x][y] == 2) continue;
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
