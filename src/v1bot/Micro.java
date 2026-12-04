package v1bot;

import battlecode.common.*;

/** XSquare-style 9-move micro scorer + food's attack priority + throwing. */
public class Micro {
    public static MapLocation heardEnemyLoc = null;
    public static int heardEnemyRound = -1;

    /** Run combat for this turn. Returns true if we acted in combat. */
    public static boolean doMicro() throws GameActionException {
        // Carried/thrown rats can only squeak/sense.
        if (G.rc.isBeingCarried() || G.rc.isBeingThrown()) return true;

        // If carrying an enemy, try to throw it at something valuable.
        if (G.rc.getCarrying() != null) {
            G.carryingTurns++;
            if (tryThrow()) return true;
            if (G.carryingTurns >= 8) {
                // Last resort: throw toward the nearest enemy, else drop.
                Direction d = G.myLoc.directionTo(G.nearestEnemy != null ? G.nearestEnemy.location : G.myLoc);
                if (G.rc.canTurn(d)) G.rc.turn(d);
                if (G.rc.canThrowRat()) { G.rc.throwRat(); G.carryingTurns = 0; return true; }
            }
        } else {
            G.carryingTurns = 0;
        }

        // Score the 9 candidate squares and move to the best.
        int bestScore = Integer.MIN_VALUE;
        Direction bestDir = null;
        boolean bestStay = false;
        for (int k = -1; k < 8; k++) {
            Direction dir = k < 0 ? Direction.CENTER : G.DIRS[k];
            MapLocation cand = k < 0 ? G.myLoc : G.myLoc.add(dir);
            if (k >= 0 && !G.rc.canMove(dir) && !G.modelPassable(cand.x, cand.y)) continue;
            if (k >= 0 && !G.rc.canMove(dir)) continue; // occupied / wall
            int s = scoreSquare(cand, dir);
            if (s > bestScore) { bestScore = s; bestDir = dir; bestStay = (k < 0); }
        }
        if (!bestStay && bestDir != null && G.rc.isMovementReady()) {
            if (bestDir != G.myDir && G.rc.canTurn(bestDir)) G.rc.turn(bestDir);
            if (G.rc.canMove(bestDir)) {
                G.rc.move(bestDir);
                G.myLoc = G.rc.getLocation();
                G.myDir = G.rc.getDirection();
            }
        }

        // Attack in priority order.
        doAttack();

        // Squeak enemy locations (micro info) when safe from cats.
        if (!G.squeakedThisTurn && G.nearestCat == null && G.sensedEnemies.length > 0) {
            MapLocation e1 = G.sensedEnemies[0].location;
            MapLocation e2 = G.sensedEnemies.length > 1 ? G.sensedEnemies[1].location : null;
            Comms.squeakEnemies(e1, e2);
        }
        return true;
    }

    static int scoreSquare(MapLocation cand, Direction dir) {
        int s = 0;
        // Enemies
        for (RobotInfo e : G.sensedEnemies) {
            int d = cand.distanceSquaredTo(e.location);
            if (e.type == UnitType.RAT_KING) {
                if (d <= 2) s += 60; // in bite range of king
                if (d <= 8) s += 20;
            } else {
                if (d <= 2) {
                    s += 40; // can bite
                    if (e.health <= 10) s += 80; // can finish
                    // ratnap opportunity: enemy facing away from us
                    if (facingAway(e, cand)) s += 70;
                    else if (e.health < G.rc.getHealth()) s += 30;
                }
                if (d <= 8) s += 10;
                // Cardinal trap: ending cardinally adjacent lets the enemy
                // move+ratnap us next turn (our cone covers at most 3 of 5 tiles).
                if (d == 1) s -= 40;
            }
            if (d == 0) s -= 500;
        }
        // Cats: stay out of the path and pounce range.
        for (RobotInfo c : G.sensedCats) {
            int d = cand.distanceSquaredTo(c.location);
            if (d <= 13) s -= 150; // pounce range
            if (inCatPath(c, cand)) s -= 200;
            if (d <= 25) s -= 40;
        }
        // Allies: support good, clumping bad.
        int alliesNear = 0;
        for (RobotInfo a : G.sensedAllies) {
            int d = cand.distanceSquaredTo(a.location);
            if (d <= 9) alliesNear++;
            if (d <= 2) s -= 15;
        }
        if (G.sensedEnemies.length > 0) s += Math.min(alliesNear, 4) * 10;
        // Prefer squares closer to our king when defending.
        if (G.sosActive && G.sosLoc != null) {
            s -= cand.distanceSquaredTo(G.sosLoc) / 4;
        }
        // Small penalty for moving (prefer staying when equal).
        if (dir != Direction.CENTER) s -= 2;
        return s;
    }

    /** Is the square in the 2-3 tiles directly in front of the cat? */
    static boolean inCatPath(RobotInfo cat, MapLocation cand) {
        Direction cd = cat.direction;
        MapLocation p = cat.location;
        for (int i = 1; i <= 3; i++) {
            p = p.add(cd);
            if (p.equals(cand)) return true;
        }
        return false;
    }

    /** Enemy facing away from the candidate square (ratnap by position). */
    static boolean facingAway(RobotInfo e, MapLocation from) {
        Direction away = from.directionTo(e.location);
        Direction ed = e.direction;
        return ed == away || ed == away.rotateLeft() || ed == away.rotateRight();
    }

    static void doAttack() throws GameActionException {
        if (!G.rc.isActionReady()) return;
        // 1) Ratnap by position (enemy facing away).
        RobotInfo best = null;
        for (RobotInfo e : G.sensedEnemies) {
            if (e.type != UnitType.BABY_RAT) continue;
            if (!G.myLoc.isAdjacentTo(e.location)) continue;
            if (!G.rc.canCarryRat(e.location)) continue;
            if (facingAway(e, G.myLoc) && (best == null || e.health > best.health)) best = e;
        }
        if (best != null) { G.rc.carryRat(best.location); return; }
        // 2) Ratnap by HP.
        best = null;
        for (RobotInfo e : G.sensedEnemies) {
            if (e.type != UnitType.BABY_RAT) continue;
            if (!G.myLoc.isAdjacentTo(e.location)) continue;
            if (!G.rc.canCarryRat(e.location)) continue;
            if (best == null || e.health > best.health) best = e;
        }
        if (best != null) { G.rc.carryRat(best.location); return; }
        // 3) Attack enemy king.
        for (RobotInfo e : G.sensedEnemies) {
            if (e.type == UnitType.RAT_KING && G.rc.canAttack(e.location)) {
                G.rc.attack(e.location);
                return;
            }
        }
        // 4) Finish a lethal enemy (spend a little cheese if needed).
        for (RobotInfo e : G.sensedEnemies) {
            if (e.type == UnitType.BABY_RAT && G.rc.canAttack(e.location)) {
                if (e.health <= 10) { G.rc.attack(e.location); return; }
                if (e.health <= 13 && G.rc.getGlobalCheese() > 200 && G.rc.canAttack(e.location, 10)) {
                    G.rc.attack(e.location, 10);
                    return;
                }
            }
        }
        // 5) Attack the lowest-HP adjacent enemy.
        best = null;
        for (RobotInfo e : G.sensedEnemies) {
            if (e.type != UnitType.BABY_RAT) continue;
            if (!G.rc.canAttack(e.location)) continue;
            if (best == null || e.health < best.health) best = e;
        }
        if (best != null) { G.rc.attack(best.location); return; }
        // 6) No attack available: place a defensive rat trap next to enemies.
        if (G.rc.getNumberRatTraps() < 25 && G.rc.getGlobalCheese() > 100) {
            MapLocation trapAt = null;
            int trapScore = -1;
            for (int k = 0; k < 8; k++) {
                MapLocation cand = G.myLoc.add(G.DIRS[k]);
                if (!G.rc.canPlaceRatTrap(cand)) continue;
                int sc = 0;
                for (RobotInfo e : G.sensedEnemies)
                    if (cand.isWithinDistanceSquared(e.location, 2)) sc++;
                if (sc > trapScore) { trapScore = sc; trapAt = cand; }
            }
            if (trapAt != null && trapScore > 0) G.rc.placeRatTrap(trapAt);
        }
    }

    /** Try to throw the carried enemy rat at a cat, enemy, or wall. */
    static boolean tryThrow() throws GameActionException {
        if (!G.rc.canThrowRat()) return false;
        int bestScore = 0;
        Direction bestDir = null;
        for (int k = 0; k < 8; k++) {
            Direction dir = G.DIRS[k];
            int sc = scoreThrow(dir);
            if (sc > bestScore) { bestScore = sc; bestDir = dir; }
        }
        if (bestDir != null && bestScore >= 40) {
            if (bestDir != G.myDir && G.rc.canTurn(bestDir)) G.rc.turn(bestDir);
            if (G.rc.canThrowRat()) {
                G.rc.throwRat();
                G.carryingTurns = 0;
                return true;
            }
        }
        return false;
    }

    /** Simulate the throw ray: 8 tiles max, stops at first blocked/occupied tile. */
    static int scoreThrow(Direction dir) throws GameActionException {
        MapLocation p = G.myLoc;
        for (int step = 1; step <= 8; step++) {
            MapLocation next = p.add(dir);
            if (!G.onMap(next.x, next.y)) return 10; // wall hit: damages thrown rat
            if (G.rc.canSenseLocation(next)) {
                MapInfo info = G.rc.senseMapInfo(next);
                if (info.isWall()) return 10;
                RobotInfo rb = G.rc.senseRobotAtLocation(next);
                if (rb != null) {
                    if (rb.type == UnitType.CAT) return 100; // cat eats it, sleeps 2 turns
                    if (rb.team == G.enemyTeam) return 40;   // damages enemy + thrown rat
                    return -50; // would hit an ally
                }
            } else if (!G.modelPassable(next.x, next.y)) {
                return 10;
            }
            p = next;
        }
        // Clean landing: bad unless it lands near enemies (it will fight there).
        for (RobotInfo e : G.sensedEnemies)
            if (p.isWithinDistanceSquared(e.location, 9)) return 20;
        return -10;
    }
}
