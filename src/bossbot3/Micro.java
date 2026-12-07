package bossbot3;

import battlecode.common.*;

/**
 * Food's heuristic 9-move micro (finalsbot RobotPlayer
 * calculateMoveHeuristics + getBestMove), re-implemented in our code —
 * never pasted. Constants from finalsbot Globals.java.
 *
 * Score order per move: ratnap-by-position +50 > ratnap-by-HP +35 >
 * attack-king +30 > finish +20 > attack +10; enemy-proximity
 * penalties (adj -10, one-tile -5, higher-HP adj -15 / one-tile -10)
 * HALVED at 2:1 allies (multiplier 1/ratio when ratio > 2) and
 * INVERTED near a distressed king (kingSOS: proximity becomes a
 * bonus); cat penalties (adj -200 / one-tile -80, /10 when the cat
 * isn't looking); dirt tile -60, strafe -5, cardinal-enemy -5,
 * destination pull -3*sqrt(dist); standing still 0.
 *
 * Attack order (food finals, same as our bossbot2 Micro.doAttack):
 * ratnap-by-position -> ratnap-by-HP -> attack king -> finish ->
 * attack -> cat -> rat trap. Throw = GST hold rule.
 */
public class Micro {
    public static MapLocation heardEnemyLoc = null;
    public static int heardEnemyRound = -1;

    public static RobotInfo justThrew = null;
    public static int justThrewRound = -9999;
    /** Rounds a just-thrown rat stays a bonus target (food's THRESHOLD_FOR_JUST_THREW). */
    public static final int JUST_THREW_ROUNDS = 10;
    /** Rounds a last-seen cat location stays in the heuristic (food's CAT_FORGET_ROUNDS). */
    public static final int CAT_FORGET_ROUNDS = 50;

    // ---- food's heuristic constants (finalsbot Globals.java) ----
    public static final int H_MIN = -99999;
    public static final int H_DIRT_TILE = -60;
    public static final int H_CAT_ADJACENT = -200;
    public static final int H_CAT_ONE_TILE = -80;
    public static final int H_CAT_NOT_LOOKING_DIVIDER = 10;
    public static final int H_CAT_PREVIOUS = -50;
    public static final int H_ENEMY_RAT_ADJACENT = -10;
    public static final int H_ENEMY_RAT_ONE_TILE = -5;
    public static final int H_ENEMY_RAT_ADJACENT_HIGHER_HP = -15;
    public static final int H_ENEMY_RAT_ONE_TILE_HIGHER_HP = -10;
    public static final int H_HEALTH_DEFICIT_MULTIPLIER = 0;
    public static final int H_IS_ENEMY_RAT_CARDINAL = -5;
    public static final int H_ENEMY_KING_ADJACENT = 50;
    public static final int H_ENEMY_KING_ONE_TILE = 20;
    public static final int H_RATNAP_POSITION_BONUS = 50;
    public static final int H_RATNAP_HP_BONUS = 35;
    public static final int H_ATTACK_KING_BONUS = 30;
    public static final int H_FINISHER_ATTACK_BONUS = 20;
    public static final int H_READY_ATTACK_BONUS = 10;
    public static final int H_ENEMY_RAT_ADJACENT_JUST_THREW = 15;
    public static final int H_ENEMY_RAT_ONE_TILE_JUST_THREW = 5;
    public static final int H_DESTINATION_MULTIPLIER = 3;
    public static final int H_STANDING_STILL = 0;
    public static final int H_STRAFE_PENALTY = -5;

    static int[] scores = new int[9];
    static int[] actionScores = new int[9];
    static boolean[] canRatnapAfterMove = new boolean[9];
    static boolean[] impassable = new boolean[9];

    /** Food's combat turn: attack from here, move by heuristic, attack again. */
    public static void doMicro() throws GameActionException {
        if (G.rc.isBeingCarried() || G.rc.isBeingThrown()) return;

        if (G.rc.getCarrying() != null) {
            G.carryingTurns++;
            if (tryThrow()) return;
            if (G.carryingTurns >= 8) {
                MapLocation king = G.nearestAllyKing != null ? G.nearestAllyKing.location : G.nearestKingLoc();
                Direction d = king != null ? king.directionTo(G.myLoc) : G.myDir;
                if (d == Direction.CENTER) d = G.myDir;
                if (G.rc.canTurn(d)) G.rc.turn(d);
                if (G.rc.canThrowRat()) { G.rc.throwRat(); G.carryingTurns = 0; return; }
            }
        } else {
            G.carryingTurns = 0;
        }

        // Attack from the current tile first (an adjacent target now
        // beats a better tile next turn).
        doAttack();

        Direction bestDir = getBestMove();
        int bestIdx = 0;
        Direction[] allDirs = Direction.values();
        for (int i = 0; i < 9; i++)
            if (allDirs[i] == bestDir) { bestIdx = i; break; }

        // Food: if the best move offers no ratnap and the action is
        // still ready, place a trap first, then re-pick the move
        // without action scores.
        if (!canRatnapAfterMove[bestIdx] && G.rc.isActionReady()) {
            if (placeTrapIfWorthwhile()) {
                bestDir = getBestMoveWithoutActionScores();
            }
        }

        if (bestDir != Direction.CENTER && G.rc.isMovementReady()) {
            if (bestDir != G.myDir && G.rc.canTurn(bestDir)) G.rc.turn(bestDir);
            if (G.rc.canMove(bestDir)) {
                G.rc.move(bestDir);
                G.myLoc = G.rc.getLocation();
                G.myDir = G.rc.getDirection();
            } else if (G.rc.isActionReady()) {
                // Dig through dirt toward the chosen tile (food's rule).
                MapLocation digLoc = G.myLoc.add(bestDir);
                if (G.rc.canRemoveDirt(digLoc)) {
                    G.rc.removeDirt(digLoc);
                    G.tile[digLoc.x][digLoc.y] = 1;
                    if (G.rc.canMove(bestDir)) {
                        G.rc.move(bestDir);
                        G.myLoc = G.rc.getLocation();
                        G.myDir = G.rc.getDirection();
                    }
                }
            }
        }

        // Attack again from the new tile, then collect while fighting
        // (R1 lesson: trans flatlines the moment the fight starts if
        // the action idles — GST's trans keeps growing THROUGH fights).
        doAttack();
        BabyRat.tryPickUp();

        // GST Presence squeak in micro (skip when a cat is sensed —
        // cats hear squeaks and hunt the source).
        if (!G.squeakedThisTurn && G.nearestCat == null && G.sensedEnemies.length > 0) {
            Comms.squeakPresence(G.sensedEnemies[0].location, G.sensedEnemies[0].health);
        }
        faceFightDirection();
    }

    /** Food's calculateMoveHeuristics, re-implemented. */
    public static void calculateMoveHeuristics() throws GameActionException {
        Direction[] allDirs = Direction.values(); // N, NE, E, SE, S, SW, W, NW, CENTER
        for (int i = 0; i < 9; i++) {
            Direction dir = allDirs[i];
            if (dir != Direction.CENTER && !G.rc.canMove(dir)) {
                impassable[i] = true;
            } else {
                impassable[i] = false;
            }
        }

        for (int i = 0; i < 9; i++) {
            Direction dir = allDirs[i];
            MapLocation newLoc = G.myLoc.add(dir);

            boolean isDirtTile = false;
            if (impassable[i]) {
                if (G.rc.isActionReady()
                        && G.rc.getGlobalCheese() > 600
                        && G.onMap(newLoc.x, newLoc.y)
                        && G.tile[newLoc.x][newLoc.y] == 3) {
                    isDirtTile = true;
                } else {
                    scores[i] = H_MIN;
                    actionScores[i] = 0;
                    canRatnapAfterMove[i] = false;
                    continue;
                }
            }

            int score = 0;
            if (isDirtTile) score = H_DIRT_TILE;

            if (dir == Direction.CENTER) {
                score += H_STANDING_STILL;
            } else if (G.myDir != dir && !G.rc.isTurningReady()) {
                score += H_STRAFE_PENALTY;
            }

            if (!G.kingSOS) {
                if (G.sensedCats.length > 0) {
                    for (RobotInfo cat : G.sensedCats) {
                        MapLocation catLoc = cat.location;
                        if (isLocationAdjacentToCat(newLoc, catLoc)) {
                            score += catCanSeeLocation(cat, newLoc)
                                    ? H_CAT_ADJACENT
                                    : H_CAT_ADJACENT / H_CAT_NOT_LOOKING_DIVIDER;
                        } else if (isLocationOneTileFromCat(newLoc, catLoc)) {
                            score += catCanSeeLocation(cat, newLoc)
                                    ? H_CAT_ONE_TILE
                                    : H_CAT_ONE_TILE / H_CAT_NOT_LOOKING_DIVIDER;
                        }
                    }
                } else if (G.catLastSeenLoc != null
                        && G.roundNum - G.catLastSeenRound <= CAT_FORGET_ROUNDS) {
                    Direction catDir = G.myLoc.directionTo(G.catLastSeenLoc);
                    if (dir == catDir) {
                        score += H_CAT_PREVIOUS;
                    } else if (catDir != null &&
                            (dir == catDir.rotateLeft() || dir == catDir.rotateRight())) {
                        score += H_CAT_PREVIOUS / 2;
                    }
                }
            }

            int adj = 0, one = 0, adjHigherHP = 0, oneHigherHP = 0;
            boolean isCardinalEnemy = false;
            boolean canAttackEnemyKing = false;
            boolean canRatnapByPosition = false;
            boolean canRatnapByHP = false;
            boolean canAttack = false;
            boolean canFinish = false;

            for (RobotInfo enemy : G.sensedEnemies) {
                if (enemy.type == UnitType.RAT_KING) {
                    if (isAdjacentToRatKing(newLoc, enemy.location)) {
                        score += H_ENEMY_KING_ADJACENT;
                        canAttackEnemyKing = true;
                    } else if (isWithinOneTileFromRatKing(newLoc, enemy.location)) {
                        score += H_ENEMY_KING_ONE_TILE;
                    }
                } else if (enemy.type == UnitType.BABY_RAT) {
                    if (newLoc.isAdjacentTo(enemy.location) && G.rc.isActionReady()) {
                        if (isRatnappableByPosition(enemy, newLoc)) {
                            canRatnapByPosition = true;
                        } else if (isRatnappableByHP(enemy)) {
                            canRatnapByHP = true;
                        } else {
                            canAttack = true;
                            int wouldInvest = cheeseForAttack(enemy);
                            if (10 + extraDamageFromCheese(wouldInvest) >= enemy.health) {
                                canFinish = true;
                            }
                        }
                    }

                    int distSq = newLoc.distanceSquaredTo(enemy.location);
                    boolean justThrewThis = justThrew != null && enemy.getID() == justThrew.getID()
                            && G.roundNum - justThrewRound <= JUST_THREW_ROUNDS;
                    if (distSq <= 2) {
                        if (justThrewThis) {
                            score += H_ENEMY_RAT_ADJACENT_JUST_THREW;
                        } else {
                            adj++;
                            if (enemy.health > G.rc.getHealth()) adjHigherHP++;
                            if (distSq <= 1) isCardinalEnemy = true;
                        }
                    } else if (distSq <= 8) {
                        Direction toTarget = G.myLoc.directionTo(enemy.location);
                        Direction left = toTarget.rotateLeft();
                        Direction right = toTarget.rotateRight();
                        if (impassable[toTarget.ordinal()] && impassable[left.ordinal()]
                                && impassable[right.ordinal()]) {
                            continue;
                        }
                        if (justThrewThis) {
                            score += H_ENEMY_RAT_ONE_TILE_JUST_THREW;
                        } else {
                            one++;
                            if (enemy.health > G.rc.getHealth()) oneHigherHP++;
                        }
                    }
                }
            }

            if (!G.kingSOS) {
                double ratio = G.sensedEnemies.length == 0 ? 99.0
                    : ((double) (G.sensedAllies.length + 1)) / G.sensedEnemies.length;
                double multiplier = 1.0;
                if (ratio > 2) multiplier = 1.0 / ratio;
                score += (int) (adj * H_ENEMY_RAT_ADJACENT * multiplier);
                score += (int) (one * H_ENEMY_RAT_ONE_TILE * multiplier);
                score += (int) (adjHigherHP * H_ENEMY_RAT_ADJACENT_HIGHER_HP * multiplier);
                score += (int) (oneHigherHP * H_ENEMY_RAT_ONE_TILE_HIGHER_HP * multiplier);
            } else {
                score -= adj * H_ENEMY_RAT_ADJACENT;
                score -= one * H_ENEMY_RAT_ONE_TILE;
            }

            if (adj > 0 || one > 0) {
                score -= (G.rc.getType().getHealth() - G.rc.getHealth()) * H_HEALTH_DEFICIT_MULTIPLIER;
            }

            int actionScore = 0;
            if (G.rc.isActionReady()) {
                if (canRatnapByPosition) actionScore = H_RATNAP_POSITION_BONUS;
                else if (canRatnapByHP) actionScore = H_RATNAP_HP_BONUS;
                else if (canAttackEnemyKing) actionScore = H_ATTACK_KING_BONUS;
                else if (canFinish) actionScore = H_FINISHER_ATTACK_BONUS;
                else if (canAttack) actionScore = H_READY_ATTACK_BONUS;
                score += actionScore;
            }
            actionScores[i] = actionScore;
            canRatnapAfterMove[i] = canRatnapByPosition || canRatnapByHP;

            if (!isCardinalEnemy) score -= H_IS_ENEMY_RAT_CARDINAL;

            if (G.destination != null) {
                score -= (int) Math.sqrt(newLoc.distanceSquaredTo(G.destination)) * H_DESTINATION_MULTIPLIER;
            }

            scores[i] = score;
        }
    }

    public static Direction getBestMove() throws GameActionException {
        calculateMoveHeuristics();
        Direction[] allDirs = Direction.values();
        int bestIndex = 0;
        int bestScore = scores[0];
        for (int i = 1; i < 9; i++) {
            if (scores[i] > bestScore) {
                bestScore = scores[i];
                bestIndex = i;
            }
        }
        return allDirs[bestIndex];
    }

    public static Direction getBestMoveWithoutActionScores() {
        Direction[] allDirs = Direction.values();
        int bestIndex = 0;
        int bestScore = scores[0] - actionScores[0];
        for (int i = 1; i < 9; i++) {
            int adjustedScore = scores[i] - actionScores[i];
            if (adjustedScore > bestScore) {
                bestScore = adjustedScore;
                bestIndex = i;
            }
        }
        return allDirs[bestIndex];
    }

    /** Rat-trap placement when the action would otherwise idle (food's handleTrapPlacement shape). */
    static boolean placeTrapIfWorthwhile() throws GameActionException {
        if (!G.rc.isActionReady()) return false;
        if (G.rc.getNumberRatTraps() >= 25 || G.rc.getGlobalCheese() <= 100) return false;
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
        if (trapAt != null && trapScore > 0) {
            G.rc.placeRatTrap(trapAt);
            return true;
        }
        return false;
    }

    // ---- helpers (food's Helpers.java, re-implemented) ----

    static boolean catCanSeeLocation(RobotInfo cat, MapLocation targetLoc) {
        Direction oppositeFacing = targetLoc.directionTo(cat.location);
        Direction catDir = cat.direction;
        if (oppositeFacing == null || catDir == null) return false;
        return oppositeFacing == catDir || oppositeFacing == catDir.rotateLeft()
            || oppositeFacing == catDir.rotateRight();
    }

    static MapLocation[] catBodyTiles(MapLocation catLoc) {
        return UnitType.CAT.getAllTypeLocations(catLoc);
    }

    static boolean isLocationAdjacentToCat(MapLocation loc, MapLocation catLoc) {
        for (MapLocation t : catBodyTiles(catLoc)) {
            if (loc.isWithinDistanceSquared(t, 2)) return true;
        }
        return false;
    }

    static boolean isLocationOneTileFromCat(MapLocation loc, MapLocation catLoc) {
        for (MapLocation t : catBodyTiles(catLoc)) {
            int distSq = loc.distanceSquaredTo(t);
            if (distSq >= 3 && distSq <= 8) return true;
        }
        return false;
    }

    static MapLocation[] kingBodyTiles(MapLocation kingLoc) {
        return UnitType.RAT_KING.getAllTypeLocations(kingLoc);
    }

    static boolean isAdjacentToRatKing(MapLocation loc, MapLocation kingLoc) {
        for (MapLocation t : kingBodyTiles(kingLoc)) {
            if (loc.isWithinDistanceSquared(t, 2)) return true;
        }
        return false;
    }

    static boolean isWithinOneTileFromRatKing(MapLocation loc, MapLocation kingLoc) {
        for (MapLocation t : kingBodyTiles(kingLoc)) {
            int distSq = loc.distanceSquaredTo(t);
            if (distSq >= 3 && distSq <= 8) return true;
        }
        return false;
    }

    static boolean isRatnappableByPosition(RobotInfo target, MapLocation fromLoc) {
        if (target == null || fromLoc == null) return false;
        if (target.type != UnitType.BABY_RAT) return false;
        Direction targetFacing = target.direction;
        if (targetFacing == null) return true;
        Direction toUs = target.location.directionTo(fromLoc);
        if (toUs == null || toUs == Direction.CENTER) return true;
        if (toUs == targetFacing || toUs == targetFacing.rotateLeft()
                || toUs == targetFacing.rotateRight()) return false;
        return true;
    }

    static boolean isRatnappableByHP(RobotInfo target) {
        if (target == null) return false;
        if (target.type != UnitType.BABY_RAT) return false;
        return G.rc.getHealth() > target.health;
    }

    static boolean facesLoc(MapLocation from, Direction dir, MapLocation to) {
        Direction d = from.directionTo(to);
        return d == dir || d == dir.rotateLeft() || d == dir.rotateRight();
    }

    static boolean facingAway(RobotInfo e, MapLocation from) {
        Direction away = from.directionTo(e.location);
        Direction ed = e.direction;
        return ed == away || ed == away.rotateLeft() || ed == away.rotateRight();
    }

    /** Direction toward a ratnappable adjacent enemy (for end-turn facing), or null. */
    static Direction findRatnapDirection(MapLocation fromLoc) {
        for (RobotInfo e : G.sensedEnemies) {
            if (e.type != UnitType.BABY_RAT) continue;
            if (!fromLoc.isAdjacentTo(e.location)) continue;
            if (!G.rc.canCarryRat(e.location)) continue;
            if (isRatnappableByPosition(e, fromLoc) || isRatnappableByHP(e)) {
                return fromLoc.directionTo(e.location);
            }
        }
        return null;
    }

    /**
     * Facing discipline (C37 fix): end the turn facing, in priority
     * order, (1) a ratnappable adjacent enemy, (2) the nearest sensed
     * enemy, (3) the average/heard enemy location, (4) the destination,
     * (5) the map centre. The vision cone is already covering the
     * approach when the next turn's sense() runs.
     */
    static void faceFightDirection() throws GameActionException {
        if (!G.rc.isTurningReady()) return;
        Direction want = findRatnapDirection(G.myLoc);
        if (want == null && G.nearestEnemy != null) {
            want = G.myLoc.directionTo(G.nearestEnemy.location);
        } else if (want == null && heardEnemyLoc != null && G.roundNum - heardEnemyRound <= 2) {
            want = G.myLoc.directionTo(heardEnemyLoc);
        } else if (want == null && G.destination != null) {
            want = G.myLoc.directionTo(G.destination);
        } else if (want == null) {
            want = G.myLoc.directionTo(new MapLocation(G.mapW / 2, G.mapH / 2));
        }
        if (want != null && want != Direction.CENTER && want != G.myDir && G.rc.canTurn(want)) {
            G.rc.turn(want);
            G.myDir = G.rc.getDirection();
        }
    }

    /** Attack order (food finals): ratnap by position -> ratnap by HP ->
     *  attack enemy king -> finish -> plain attack -> cat -> rat trap. */
    static void doAttack() throws GameActionException {
        if (!G.rc.isActionReady()) return;
        RobotInfo best = null;
        int bestRatnap = Integer.MIN_VALUE;
        for (RobotInfo e : G.sensedEnemies) {
            if (e.type != UnitType.BABY_RAT) continue;
            if (!G.myLoc.isAdjacentTo(e.location)) continue;
            if (!G.rc.canCarryRat(e.location)) continue;
            if (facingAway(e, G.myLoc) && ratnapScore(e) > bestRatnap) { bestRatnap = ratnapScore(e); best = e; }
        }
        if (best != null) { G.rc.carryRat(best.location); return; }
        best = null;
        bestRatnap = Integer.MIN_VALUE;
        for (RobotInfo e : G.sensedEnemies) {
            if (e.type != UnitType.BABY_RAT) continue;
            if (!G.myLoc.isAdjacentTo(e.location)) continue;
            if (!G.rc.canCarryRat(e.location)) continue;
            if (ratnapScore(e) > bestRatnap) { bestRatnap = ratnapScore(e); best = e; }
        }
        if (best != null) { G.rc.carryRat(best.location); return; }
        for (RobotInfo e : G.sensedEnemies) {
            if (e.type == UnitType.RAT_KING && G.rc.canAttack(e.location)) {
                G.rc.attack(e.location);
                return;
            }
        }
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
        best = null;
        for (RobotInfo e : G.sensedEnemies) {
            if (e.type != UnitType.BABY_RAT) continue;
            if (!G.rc.canAttack(e.location)) continue;
            if (best == null || e.health < best.health) best = e;
        }
        if (best != null) { G.rc.attack(best.location); return; }
        for (RobotInfo c : G.sensedCats) {
            if (G.rc.canAttack(c.location)) { G.rc.attack(c.location); return; }
        }
        placeTrapIfWorthwhile();
    }

    /** Ratnap target score (food finals split): position +50, HP +35, near own king +100. */
    static int ratnapScore(RobotInfo e) {
        int sc = 0;
        if (facingAway(e, G.myLoc)) sc += 50;
        if (e.health < G.rc.getHealth()) sc += 35;
        MapLocation ownKing = G.nearestAllyKing != null ? G.nearestAllyKing.location : G.nearestKingLoc();
        if (ownKing != null && e.location.distanceSquaredTo(ownKing) <= 20) sc += 100;
        return sc;
    }

    /** Cheese needed to finish a target (food's getCheeseForAttack shape). */
    static int cheeseForAttack(RobotInfo e) {
        int extra = e.health - 10;
        if (extra <= 0) return 0;
        return cheeseForExtraDamage(extra);
    }

    static int extraDamageFromCheese(int cheese) {
        if (cheese <= 0) return 0;
        // Inverse of cheeseForExtraDamage: damage = floor(sqrt(cheese-1)) + 1.
        int d = 1;
        while ((d * d) + 1 <= cheese) d++;
        return d;
    }

    static int cheeseForExtraDamage(int extraDamage) {
        if (extraDamage <= 0) return 0;
        return (extraDamage - 1) * (extraDamage - 1) + 1;
    }

    /** GST hold rule: throw only if turnsCarrying >= 8 or HP <= 20 or best score >= 15. */
    static boolean tryThrow() throws GameActionException {
        if (!G.rc.canThrowRat()) return false;
        RobotInfo carried = G.rc.getCarrying();
        int bestScore = 0;
        Direction bestDir = null;
        for (int k = 0; k < 8; k++) {
            Direction dir = G.DIRS[k];
            int sc = scoreThrow(dir);
            if (sc > bestScore) { bestScore = sc; bestDir = dir; }
        }
        if (bestScore >= 15 || G.rc.getHealth() <= 20 || G.carryingTurns >= 8) {
            if (bestDir == null) {
                MapLocation king = G.nearestAllyKing != null ? G.nearestAllyKing.location : G.nearestKingLoc();
                if (king == null) return false;
                Direction away = king.directionTo(G.myLoc);
                bestDir = (away == Direction.CENTER) ? G.myDir : away;
            }
            if (bestDir != G.myDir && G.rc.canTurn(bestDir)) G.rc.turn(bestDir);
            if (G.rc.canThrowRat()) {
                if (carried != null) { justThrew = carried; justThrewRound = G.roundNum; }
                G.rc.throwRat();
                G.carryingTurns = 0;
                return true;
            }
        }
        return false;
    }

    static int scoreThrow(Direction dir) throws GameActionException {
        MapLocation p = G.myLoc;
        for (int step = 1; step <= 8; step++) {
            MapLocation next = p.add(dir);
            if (!G.onMap(next.x, next.y)) return 10;
            if (G.rc.canSenseLocation(next)) {
                MapInfo info = G.rc.senseMapInfo(next);
                if (info.isWall()) return 10;
                RobotInfo rb = G.rc.senseRobotAtLocation(next);
                if (rb != null) {
                    if (rb.type == UnitType.CAT) return 200;
                    if (rb.team == G.enemyTeam) return 40;
                    return -50;
                }
            } else if (!G.modelPassable(next.x, next.y)) {
                return 10;
            }
            p = next;
        }
        MapLocation king = G.nearestAllyKing != null ? G.nearestAllyKing.location : G.nearestKingLoc();
        if (king != null && p.distanceSquaredTo(king) <= 25) return -50;
        for (RobotInfo e : G.sensedEnemies)
            if (p.isWithinDistanceSquared(e.location, 9)) return 20;
        return -10;
    }
}
