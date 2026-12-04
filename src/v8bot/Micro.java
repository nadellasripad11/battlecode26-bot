package v8bot;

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
        // Food's engagement discipline (sprint2bot Globals): adjacency to an
        // enemy rat is BAD by default (-100/-50, worse vs higher-HP rats).
        // Closing in is only worth it for a ratnap (+700), a finish (+400),
        // a plain bite (+200), protecting our king (+1000/+500) or hitting
        // the enemy king (+500/+200). My old scorer did the opposite (+40
        // to walk into bite range) and fed the spawn death-spiral.
        int s = 0;
        int myHP = G.rc.getHealth();
        boolean actionReady = G.rc.isActionReady();
        MapLocation ownKing = G.nearestAllyKing != null ? G.nearestAllyKing.location : G.nearestKingLoc();
        // Enemies
        for (RobotInfo e : G.sensedEnemies) {
            int d = cand.distanceSquaredTo(e.location);
            if (e.type == UnitType.RAT_KING) {
                int bd = kingBodyDist(cand, e.location);
                if (bd <= 2) s += 500; // adjacent to king body: can bite it
                else if (bd <= 8) s += 200; // one tile from king body
            } else {
                // Adjacency is bad by default — EXCEPT during king SOS, when
                // food drops these penalties entirely: defenders must close
                // and fight instead of standing off while the king dies.
                if (!G.sosActive) {
                    if (d <= 2) {
                        s -= 100;
                        if (e.health > myHP) s -= 150;
                    } else if (d <= 8) {
                        s -= 50;
                        if (e.health > myHP) s -= 100;
                    }
                }
                if (actionReady) {
                    if (d <= 2) {
                        if (facingAway(e, cand)) s += 700; // ratnap
                        else if (e.health <= 10) s += 400; // finish with a bite
                        else s += 200; // plain bite
                    }
                }
                // Protect our own king: closing on an enemy that threatens it.
                if (ownKing != null && actionReady) {
                    int kd = e.location.distanceSquaredTo(ownKing);
                    if (kd <= 13 && d <= 2) s += 1000;
                    else if (kd <= 20 && d <= 2) s += 500;
                }
                // Intercept pull: drift toward an enemy that threatens our
                // king, so defenders are in position before SOS fires (food's
                // rats always have a destination pull; mine had none, so the
                // avoidance made rats refuse to close and the rush walked past).
                if (ownKing != null && e.location.distanceSquaredTo(ownKing) <= 20) {
                    s -= (int) (8 * Math.sqrt(d));
                }
            }
            if (d == 0) s -= 500;
        }
        // v4 (in v8): attack pull (food's destination pull, x15, toward the
        // enemy). A rat that switched to attacker must CLOSE to bite range,
        // where the bite/ratnap/finish bonuses take over. Without this the
        // widened trigger just makes rats hover at 4 tiles: avoidance
        // pushes them off and nothing pulls them in. Only for rats that
        // are supposed to fight (foraging/DEFEND) — RETURN rats must not
        // chase while carrying cheese.
        if (G.nearestEnemy != null &&
            (G.state == G.EXPLORE || G.state == G.COLLECT || G.state == G.DEFEND)) {
            int nd = cand.distanceSquaredTo(G.nearestEnemy.location);
            s -= (int) (15 * Math.sqrt(nd));
        }
        // Cats: stay out of the path and pounce range. Food: -2000 adjacent,
        // -800 one tile, /4 when the cat is not looking at the square.
        // v8 late-game cat play (SPAARK counter #5): from round 1900 the
        // avoidance is divided by 20 (mirroring SPAARK's 20x cat-damage
        // value) and a pull toward the nearest cat is added, so rats close
        // to bite range instead of fleeing. Cat damage is 50% of the points
        // score in coop — the biggest swingable lever in the last 100 rounds.
        int catW = G.roundNum >= 1900 ? 20 : 1;
        for (RobotInfo c : G.sensedCats) {
            int d = cand.distanceSquaredTo(c.location);
            boolean looking = catSees(c, cand);
            if (d <= 2) s += (looking ? -2000 : -500) / catW;
            else if (d <= 8) s += (looking ? -800 : -200) / catW;
            if (inCatPath(c, cand)) s -= 200 / catW;
        }
        if (G.roundNum >= 1900 && G.nearestCat != null) {
            int cd = cand.distanceSquaredTo(G.nearestCat.location);
            s -= (int) (15 * Math.sqrt(cd));
        }
        // Allies: support good (food: +75 adjacent, +25 one tile, baby rats only).
        for (RobotInfo a : G.sensedAllies) {
            if (a.type != UnitType.BABY_RAT) continue;
            int d = cand.distanceSquaredTo(a.location);
            if (d <= 2) s += 75;
            else if (d <= 8) s += 25;
        }
        // Strafe penalty: moving somewhere we cannot turn to face (food -100).
        if (dir != Direction.CENTER && G.myDir != dir && !G.rc.canTurn(dir)) s -= 100;
        // Prefer squares closer to our king when defending.
        if (G.sosActive && G.sosLoc != null) {
            s -= cand.distanceSquaredTo(G.sosLoc) / 4;
        }
        // Small penalty for moving (prefer staying when equal).
        if (dir != Direction.CENTER) s -= 2;
        return s;
    }

    /** Min distance-squared from cand to any of the 9 tiles of a king body. */
    static int kingBodyDist(MapLocation cand, MapLocation kingCenter) {
        int best = Integer.MAX_VALUE;
        for (int dx = -1; dx <= 1; dx++)
            for (int dy = -1; dy <= 1; dy++) {
                int d = cand.distanceSquaredTo(kingCenter.translate(dx, dy));
                if (d < best) best = d;
            }
        return best;
    }

    /** Is the candidate square inside the cat's 90-degree vision cone? */
    static boolean catSees(RobotInfo cat, MapLocation cand) {
        Direction to = cat.location.directionTo(cand);
        Direction cd = cat.direction;
        return to == cd || to == cd.rotateLeft() || to == cd.rotateRight();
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
        int bestRatnap = Integer.MIN_VALUE;
        for (RobotInfo e : G.sensedEnemies) {
            if (e.type != UnitType.BABY_RAT) continue;
            if (!G.myLoc.isAdjacentTo(e.location)) continue;
            if (!G.rc.canCarryRat(e.location)) continue;
            if (facingAway(e, G.myLoc) && ratnapScore(e) > bestRatnap) { bestRatnap = ratnapScore(e); best = e; }
        }
        if (best != null) { G.rc.carryRat(best.location); return; }
        // 2) Ratnap by HP.
        best = null;
        bestRatnap = Integer.MIN_VALUE;
        for (RobotInfo e : G.sensedEnemies) {
            if (e.type != UnitType.BABY_RAT) continue;
            if (!G.myLoc.isAdjacentTo(e.location)) continue;
            if (!G.rc.canCarryRat(e.location)) continue;
            if (ratnapScore(e) > bestRatnap) { bestRatnap = ratnapScore(e); best = e; }
        }
        if (best != null) { G.rc.carryRat(best.location); return; }
        // 3) Attack enemy king (spend a little cheese in king fights when rich).
        for (RobotInfo e : G.sensedEnemies) {
            if (e.type == UnitType.RAT_KING && G.rc.canAttack(e.location)) {
                int extra = e.health - 10; // bite damage 10
                if (extra > 0 && G.rc.getGlobalCheese() > 600)
                    G.rc.attack(e.location, cheeseForExtraDamage(Math.min(extra, 5)));
                else
                    G.rc.attack(e.location);
                return;
            }
        }
        // 4) Finish a lethal enemy: spend cheese only when the kill is close
        // (food's table: X extra damage costs (X-1)^2+1 cheese).
        for (RobotInfo e : G.sensedEnemies) {
            if (e.type == UnitType.BABY_RAT && G.rc.canAttack(e.location)) {
                int extra = e.health - 10;
                if (extra <= 0) { G.rc.attack(e.location); return; }
                if (extra <= 3 && G.rc.getGlobalCheese() > 150) {
                    G.rc.attack(e.location, cheeseForExtraDamage(extra));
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
        // 5b) Late game: bite an adjacent cat (only if no rat attack was
        // available above). Cat damage is 50% of the coop points score, and
        // a rat eaten at r1950 costs nothing — 10 dmg per bite per rat is
        // the biggest swingable points lever in the last 100 rounds.
        if (G.roundNum >= 1900) {
            for (RobotInfo c : G.sensedCats) {
                if (G.rc.canAttack(c.location)) { G.rc.attack(c.location); return; }
            }
        }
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

    /** Ratnap target value: prefer higher-HP rats, and rats threatening our king (food). */
    static int ratnapScore(RobotInfo e) {
        int sc = e.health;
        MapLocation ownKing = G.nearestAllyKing != null ? G.nearestAllyKing.location : G.nearestKingLoc();
        if (ownKing != null && e.location.distanceSquaredTo(ownKing) <= 20) sc += 500;
        return sc;
    }

    /** Cheese for X extra damage: (X-1)^2+1 (food's table). */
    static int cheeseForExtraDamage(int extraDamage) {
        if (extraDamage <= 0) return 0;
        return (extraDamage - 1) * (extraDamage - 1) + 1;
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
