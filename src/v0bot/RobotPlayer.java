package v0bot;

import battlecode.common.*;
import java.util.Random;

/**
 * v1bot — Sripad's first real bot (BC26 practice).
 * Simple on purpose: rats find cheese, bring it home to the king,
 * king builds more rats. King shares its location on the shared array
 * so rats always know where home is. Transferable skills for BC27:
 * shared-array comms, greedy pathing, flee-from-threat, economy loop.
 */
public class RobotPlayer {
    static int turnCount = 0;
    static final Random rng = new Random(6147);
    static final Direction[] directions = {
        Direction.NORTH, Direction.NORTHEAST, Direction.EAST, Direction.SOUTHEAST,
        Direction.SOUTH, Direction.SOUTHWEST, Direction.WEST, Direction.NORTHWEST,
    };

    // Per-robot memory (statics are per-robot in Battlecode).
    static MapLocation lastCheese = null;
    static MapLocation lastMine = null;
    static Direction exploreDir = null;
    static int stuckTurns = 0;

    public static void run(RobotController rc) throws GameActionException {
        while (true) {
            turnCount += 1;
            try {
                if (rc.getType() == UnitType.RAT_KING) {
                    runKing(rc);
                } else {
                    runRat(rc);
                }
            } catch (GameActionException e) {
                System.out.println("GameActionException");
                e.printStackTrace();
            } catch (Exception e) {
                System.out.println("Exception");
                e.printStackTrace();
            } finally {
                Clock.yield();
            }
        }
    }

    static void runKing(RobotController rc) throws GameActionException {
        MapLocation me = rc.getLocation();
        // Share king location so rats can find home. Slot 2 = valid flag.
        rc.writeSharedArray(0, me.x);
        rc.writeSharedArray(1, me.y);
        rc.writeSharedArray(2, 1);

        // Pick up any cheese right next to us.
        for (MapInfo info : rc.senseNearbyMapInfos()) {
            if (info.getCheeseAmount() > 0 && rc.canPickUpCheese(info.getMapLocation())) {
                rc.pickUpCheese(info.getMapLocation());
            }
        }
        // Bite any enemy dumb enough to stand next to the king.
        RobotInfo[] enemies = rc.senseNearbyRobots(GameConstants.RAT_KING_ATTACK_DISTANCE_SQUARED, rc.getTeam().opponent());
        for (RobotInfo e : enemies) {
            if (rc.canAttack(e.getLocation())) {
                rc.attack(e.getLocation());
                break;
            }
        }
        // Build rats while we can afford it. CAP the army (~12 rats) and keep
        // a 100-cheese reserve: the king eats 2 cheese/turn and LOSES HEALTH
        // when the stockpile hits 0, so spending down to 15 starves him.
        // NOTE: the king is 3x3, so build tiles are TWO steps out from its
        // location (the 1-step ring is inside the king itself).
        int babyRats = 0;
        for (RobotInfo f : rc.senseNearbyRobots()) {
            if (f.getTeam() == rc.getTeam() && f.getType() == UnitType.BABY_RAT) babyRats++;
        }
        int cost = rc.getCurrentRatCost();
        while (babyRats < 12 && rc.getGlobalCheese() > cost + 100) {
            boolean built = false;
            for (Direction d : directions) {
                MapLocation loc = me.add(d).add(d);
                if (rc.canBuildRat(loc)) {
                    rc.buildRat(loc);
                    babyRats++;
                    System.out.println("KING built rat, global cheese now " + rc.getGlobalCheese());
                    built = true;
                    break;
                }
            }
            if (!built) break;
            cost = rc.getCurrentRatCost();
        }
        // No rats yet and cheese in sight: go get it ourselves so the
        // economy can start even before the first rat exists.
        if (babyRats == 0) {
            MapLocation bestCheese = null;
            int bestDist = Integer.MAX_VALUE;
            for (MapInfo info : rc.senseNearbyMapInfos()) {
                if (info.getCheeseAmount() > 0) {
                    int d = me.distanceSquaredTo(info.getMapLocation());
                    if (d < bestDist) { bestDist = d; bestCheese = info.getMapLocation(); }
                }
            }
            if (bestCheese != null) moveToward(rc, bestCheese);
        }
    }

    static void runRat(RobotController rc) throws GameActionException {
        MapLocation me = rc.getLocation();

        // If our king is gone and we can afford it, become the new king.
        if (turnCount > 50 && rc.canBecomeRatKing()) {
            RobotInfo[] friends = rc.senseNearbyRobots(-1, rc.getTeam());
            boolean kingAlive = false;
            for (RobotInfo f : friends) {
                if (f.getType() == UnitType.RAT_KING) { kingAlive = true; break; }
            }
            if (!kingAlive && rc.getGlobalCheese() > GameConstants.RAT_KING_UPGRADE_CHEESE_COST) {
                rc.becomeRatKing();
                return;
            }
        }

        // Flee cats: they kill rats. Nearest cat within ~3 tiles -> run away.
        RobotInfo[] nearby = rc.senseNearbyRobots();
        RobotInfo nearestCat = null;
        int nearestCatDist = Integer.MAX_VALUE;
        RobotInfo nearestEnemy = null;
        int nearestEnemyDist = Integer.MAX_VALUE;
        for (RobotInfo r : nearby) {
            int d = me.distanceSquaredTo(r.getLocation());
            if (r.getType() == UnitType.CAT && d < nearestCatDist) {
                nearestCat = r; nearestCatDist = d;
            }
            if (r.getTeam() == rc.getTeam().opponent() && d < nearestEnemyDist) {
                nearestEnemy = r; nearestEnemyDist = d;
            }
        }
        if (nearestCat != null && nearestCatDist <= 10) {
            Direction away = me.directionTo(nearestCat.getLocation()).opposite();
            moveToward(rc, me.add(away).add(away));
            return;
        }

        // Bite an adjacent enemy rat if we can.
        if (nearestEnemy != null && rc.canAttack(nearestEnemy.getLocation())) {
            rc.attack(nearestEnemy.getLocation());
        }

        // Scan what we can see: cheese on the ground, and mines.
        MapLocation bestCheese = null;
        int bestCheeseDist = Integer.MAX_VALUE;
        MapLocation bestMine = null;
        int bestMineDist = Integer.MAX_VALUE;
        for (MapInfo info : rc.senseNearbyMapInfos()) {
            MapLocation loc = info.getMapLocation();
            int d = me.distanceSquaredTo(loc);
            if (info.getCheeseAmount() > 0 && d < bestCheeseDist) {
                bestCheese = loc; bestCheeseDist = d;
            }
            if (info.hasCheeseMine() && d < bestMineDist) {
                bestMine = loc; bestMineDist = d;
            }
        }
        if (bestCheese != null) lastCheese = bestCheese;
        if (bestMine != null) lastMine = bestMine;

        // Carrying cheese -> go home and hand it to the king.
        if (rc.getRawCheese() > 0) {
            MapLocation kingLoc = readKingLoc(rc);
            if (kingLoc != null) {
                if (rc.canTransferCheese(kingLoc, rc.getRawCheese())) {
                    rc.transferCheese(kingLoc, rc.getRawCheese());
                    System.out.println("RAT " + rc.getID() + " delivered cheese, team global now " + rc.getGlobalCheese());
                    return;
                }
                moveToward(rc, kingLoc);
                return;
            }
            // No king loc known: wander toward spawn side and hope to sense him.
            explore(rc);
            return;
        }

        // Not carrying: grab cheese we can reach, else head for it / a mine.
        if (bestCheese != null && rc.canPickUpCheese(bestCheese)) {
            rc.pickUpCheese(bestCheese);
            System.out.println("RAT " + rc.getID() + " picked up cheese at " + bestCheese + ", carrying " + rc.getRawCheese());
            return;
        }
        if (lastCheese != null) {
            // Cheese may be gone by the time we arrive; if we get there and
            // see nothing, forget it next turn via the fresh scan above.
            if (me.distanceSquaredTo(lastCheese) <= 2 && bestCheese == null) lastCheese = null;
            else { moveToward(rc, lastCheese); return; }
        }
        if (bestMine != null) { moveToward(rc, bestMine); return; }
        if (lastMine != null) { moveToward(rc, lastMine); return; }
        explore(rc);
    }

    static MapLocation readKingLoc(RobotController rc) throws GameActionException {
        if (rc.readSharedArray(2) != 1) return null;
        return new MapLocation(rc.readSharedArray(0), rc.readSharedArray(1));
    }

    /** Greedy step toward target: try directions in order of distance gained. */
    static void moveToward(RobotController rc, MapLocation target) throws GameActionException {
        MapLocation me = rc.getLocation();
        if (me.equals(target)) return;
        Direction best = null;
        int bestDist = Integer.MAX_VALUE;
        for (Direction d : directions) {
            MapLocation next = me.add(d);
            if (!rc.onTheMap(next)) continue;
            int dist = next.distanceSquaredTo(target);
            if (dist < bestDist) { bestDist = dist; best = d; }
        }
        // Try best-first, then the rest, so a blocked best step doesn't freeze us.
        if (best != null && rc.canMove(best)) {
            rc.move(best);
            stuckTurns = 0;
            return;
        }
        for (Direction d : directions) {
            if (d == best) continue;
            MapLocation next = me.add(d);
            if (!rc.onTheMap(next)) continue;
            if (next.distanceSquaredTo(target) < me.distanceSquaredTo(target) && rc.canMove(d)) {
                rc.move(d);
                stuckTurns = 0;
                return;
            }
        }
        stuckTurns++;
        if (stuckTurns > 3) { // truly stuck: turn and try a random open direction
            stuckTurns = 0;
            Direction d = directions[rng.nextInt(8)];
            if (rc.canMove(d)) rc.move(d);
        }
    }

    /** Wander in a persistent direction; change it when blocked. */
    static void explore(RobotController rc) throws GameActionException {
        if (exploreDir == null) exploreDir = directions[(rc.getID() & 7)];
        if (rc.canMove(exploreDir)) {
            rc.move(exploreDir);
        } else {
            exploreDir = directions[rng.nextInt(8)];
            if (rc.canMove(exploreDir)) rc.move(exploreDir);
        }
    }
}
