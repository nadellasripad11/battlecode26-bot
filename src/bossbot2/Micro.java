package bossbot2;

import battlecode.common.*;

/**
 * 9-square micro: GST's pure lexicographic cascade (safe > inRange >
 * rat-trap tile > king-kite > dist-2-over-dist-1 > bold closer / retreat
 * farther > fewer enemies8 > closer > forward > stay), ZERO additive
 * weights, plus GST's end-turn facing and hold-rule throwing. Team
 * counts come from sensed + Presence-squeaked robots (true counts).
 * Own code; cascade shape and numbers cited from GST's BRMicro and
 * food's finalsbot.
 */
public class Micro {
    public static MapLocation heardEnemyLoc = null;
    public static int heardEnemyRound = -1;

    /**
     * Wrapper: 3Mice exhaust timer + end-turn facing. A rat that spends
     * 12 straight micro turns neither moving nor acting is stalled — it
     * leaves micro for a 5-round cooldown and does its state behaviour
     * instead.
     */
    public static boolean doMicro() throws GameActionException {
        MapLocation startLoc = G.myLoc;
        boolean actionWasReady = G.rc.isActionReady();
        boolean r = doMicroInner();
        boolean moved = !G.myLoc.equals(startLoc);
        boolean usedAction = actionWasReady && !G.rc.isActionReady();
        if (moved || usedAction) G.microStallTurns = 0;
        else {
            G.microStallTurns++;
            if (G.microStallTurns >= 12) {
                G.microCooldownUntil = G.roundNum + 5;
                G.microStallTurns = 0;
            }
        }
        faceFightDirection();
        return r;
    }

    static boolean doMicroInner() throws GameActionException {
        if (G.rc.isBeingCarried() || G.rc.isBeingThrown()) return true;

        if (G.rc.getCarrying() != null) {
            G.carryingTurns++;
            if (tryThrow()) return true;
            if (G.carryingTurns >= 8) {
                MapLocation king = G.nearestAllyKing != null ? G.nearestAllyKing.location : G.nearestKingLoc();
                Direction d = king != null ? king.directionTo(G.myLoc) : G.myDir;
                if (d == Direction.CENTER) d = G.myDir;
                if (G.rc.canTurn(d)) G.rc.turn(d);
                if (G.rc.canThrowRat()) { G.rc.throwRat(); G.carryingTurns = 0; return true; }
            }
        } else {
            G.carryingTurns = 0;
        }

        // GST team-counted bold/retreat on TRUE counts (sensed + Presence).
        boolean bold = G.shouldBold();
        boolean inRetreat = G.shouldRetreat();
        if (G.distressedKingNear()) {
            bold = true;
            inRetreat = false;
        }
        boolean actionReady = G.rc.isActionReady();

        // Cascade: CENTER first, so a tie keeps the rat put. A challenger
        // replaces the incumbent only on a STRICT isBetter win.
        Tile best = null;
        for (int k = -1; k < 8; k++) {
            Direction dir = k < 0 ? Direction.CENTER : G.DIRS[k];
            MapLocation cand = k < 0 ? G.myLoc : G.myLoc.add(dir);
            if (k >= 0 && !G.rc.canMove(dir)) continue;
            Tile t = buildTile(cand, dir);
            if (!t.passable) continue;
            if (best == null || isBetter(t, best, actionReady, bold, inRetreat)) best = t;
        }
        boolean bestStay = best == null || best.dir == Direction.CENTER;
        Direction bestDir = best == null ? null : best.dir;
        if (!bestStay && bestDir != null && G.rc.isMovementReady()) {
            if (bestDir != G.myDir && G.rc.canTurn(bestDir)) G.rc.turn(bestDir);
            if (G.rc.canMove(bestDir)) {
                G.rc.move(bestDir);
                G.myLoc = G.rc.getLocation();
                G.myDir = G.rc.getDirection();
            }
        }

        doAttack();

        // Screen-14 fix (R1 — collect while fighting): if the action is
        // still ready (doAttack found no adjacent enemy), pick up
        // adjacent cheese instead of idling it. Screen 13 proved trans
        // flatlines the moment the fight starts (SPAARK ab: 80 at r75,
        // still 80 at r120) while cheese spawns under the blob's feet —
        // the bank then burns to ~0 on upkeep+spawn just as the fight
        // peaks and the army evaporates (babiesA 14→0 r75-120). GST's
        // trans keeps growing THROUGH fights (445→825, s12 GST ab).
        // This never displaces an attack: doAttack runs first, and
        // tryPickUp itself checks isActionReady.
        BabyRat.tryPickUp();

        // GST Presence squeak in micro: my HP + nearest enemy loc/dir/HP.
        // Skipped when a cat is sensed (cats hear squeaks and hunt the source).
        if (!G.squeakedThisTurn && G.nearestCat == null && G.sensedEnemies.length > 0) {
            Comms.squeakPresence(G.sensedEnemies[0].location, G.sensedEnemies[0].health);
        }
        return true;
    }

    /** Per-tile micro state (GST microInfo, own code). */
    static class Tile {
        MapLocation loc;
        Direction dir;
        boolean passable;
        int e2, a2, e8, a8;
        boolean canRatnap, canKill, canBeRatnapped, canBeRatnappedNoMove;
        int enemyVision;
        boolean inCatPath;
        int minCatDist2 = Integer.MAX_VALUE;
        boolean canAttackRatKing;
        boolean isRatTrap;
        int minEnemyDist2 = Integer.MAX_VALUE;
        boolean forward;
        boolean kingAttackable;

        /** GST safe() tiers 0-6 (higher = safer). */
        int safe() {
            if (canBeRatnappedNoMove && !((canRatnap || canKill) && e2 == 1) && enemyVision > 0) return 0;
            if (inCatPath) return 1;
            if (canBeRatnapped && enemyVision > 0 && !((canRatnap || canKill) && e8 == 1)) return 2;
            if (e2 > 1 && a2 <= 1) return 3;
            if (minCatDist2 < 9) return 4;
            if (e8 > 1 && a8 == 0) return 5;
            return 6;
        }

        /** GST inRange(): 4 = ratnap/king-attack, 3 = one enemy in 2 or a
         *  finish, 2 = enemy in 2, 1 = enemy in 8, 0 = none. */
        int inRange() {
            if (canRatnap || canAttackRatKing) return 4;
            if (e2 == 1 || canKill) return 3;
            if (e2 > 0) return 2;
            if (e8 > 0) return 1;
            return 0;
        }
    }

    /** Build one candidate tile's GST microInfo from sensed robots/cats. */
    static Tile buildTile(MapLocation cand, Direction dir) {
        Tile t = new Tile();
        t.loc = cand;
        t.dir = dir;
        t.passable = dir == Direction.CENTER || G.modelPassable(cand.x, cand.y);
        int myHP = G.rc.getHealth();
        for (RobotInfo e : G.sensedEnemies) {
            int d = cand.distanceSquaredTo(e.location);
            boolean isKing = e.type == UnitType.RAT_KING;
            if (d < t.minEnemyDist2) t.minEnemyDist2 = d;
            if (d <= 2) { t.e2++; t.e8++; }
            else if (d <= 8) { t.e8++; }
            boolean facingCand = facesLoc(e.location, e.direction, cand);
            if (facingCand || (isKing && d <= 25)) t.enemyVision++;
            if (d <= 2) {
                if (e.health <= 10) t.canKill = true;
                if (e.health < myHP || !facingCand) t.canRatnap = true;
                if (!isKing && facingCand) {
                    if (e.health > myHP) {
                        t.canBeRatnapped = true;
                        t.canBeRatnappedNoMove = true;
                    }
                    if (d == 1) t.canBeRatnapped = true;
                }
            } else if (d <= 8) {
                if (!isKing && facingCand && e.health > myHP) t.canBeRatnapped = true;
            }
            if (isKing && d <= 8) t.canAttackRatKing = true;
            if (isKing && kingBodyDist(cand, e.location) <= 8) t.kingAttackable = true;
        }
        for (RobotInfo a : G.sensedAllies) {
            int d = cand.distanceSquaredTo(a.location);
            if (d <= 2) { t.a2++; t.a8++; }
            else if (d <= 8) { t.a8++; }
        }
        for (RobotInfo c : G.sensedCats) {
            if (inCatPath(c, cand)) t.inCatPath = true;
            int cd = cand.distanceSquaredTo(c.location);
            if (cd < t.minCatDist2) t.minCatDist2 = cd;
        }
        try {
            if (G.rc.canSenseLocation(cand)) {
                t.isRatTrap = G.rc.senseMapInfo(cand).getTrap() == TrapType.RAT_TRAP;
            }
        } catch (GameActionException ex) { /* no trap */ }
        t.forward = dir == Direction.CENTER || dir == G.myDir;
        return t;
    }

    /** GST isBetter() cascade, in order. True only if t STRICTLY beats o. */
    static boolean isBetter(Tile t, Tile o, boolean actionReady, boolean bold, boolean inRetreat) {
        int st = t.safe(), so = o.safe();
        if (st != so) return st > so;
        if (actionReady) {
            int rt = t.inRange(), ro = o.inRange();
            if (rt != ro) return rt > ro;
        }
        if (t.isRatTrap != o.isRatTrap) return t.isRatTrap;
        if (bold && !actionReady && G.sensedEnemies.length == 1) {
            if (t.kingAttackable != o.kingAttackable) return !t.kingAttackable;
        }
        if (actionReady && !t.isRatTrap && !o.isRatTrap) {
            boolean t2 = t.minEnemyDist2 == 2, o2 = o.minEnemyDist2 == 2;
            boolean t1 = t.minEnemyDist2 == 1, o1 = o.minEnemyDist2 == 1;
            if (t2 && o1) return true;
            if (t1 && o2) return false;
        }
        if (bold) {
            if (t.minEnemyDist2 != o.minEnemyDist2) return t.minEnemyDist2 < o.minEnemyDist2;
        } else if (inRetreat) {
            if (t.minEnemyDist2 != o.minEnemyDist2) return t.minEnemyDist2 > o.minEnemyDist2;
        }
        if (t.e8 != o.e8) return t.e8 < o.e8;
        if (t.minEnemyDist2 != o.minEnemyDist2) return t.minEnemyDist2 < o.minEnemyDist2;
        if (t.forward != o.forward) return t.forward;
        return false;
    }

    /** Does the robot at `from`, facing `dir`, face `to` (3-wide cone)? */
    static boolean facesLoc(MapLocation from, Direction dir, MapLocation to) {
        Direction d = from.directionTo(to);
        return d == dir || d == dir.rotateLeft() || d == dir.rotateRight();
    }

    static int kingBodyDist(MapLocation cand, MapLocation kingCenter) {
        int best = Integer.MAX_VALUE;
        for (int dx = -1; dx <= 1; dx++)
            for (int dy = -1; dy <= 1; dy++) {
                int d = cand.distanceSquaredTo(kingCenter.translate(dx, dy));
                if (d < best) best = d;
            }
        return best;
    }

    static boolean inCatPath(RobotInfo cat, MapLocation cand) {
        Direction cd = cat.direction;
        MapLocation p = cat.location;
        for (int i = 1; i <= 3; i++) {
            p = p.add(cd);
            if (p.equals(cand)) return true;
        }
        return false;
    }

    static boolean facingAway(RobotInfo e, MapLocation from) {
        Direction away = from.directionTo(e.location);
        Direction ed = e.direction;
        return ed == away || ed == away.rotateLeft() || ed == away.rotateRight();
    }

    /**
     * Facing discipline (C37 fix, GST's end-of-micro turn, extended to
     * every behaviour): end the turn facing, in priority order, (1) the
     * nearest sensed enemy, (2) the average/heard enemy location, (3) the
     * rally point / march direction, (4) the map centre. The vision cone
     * is already covering the approach when the next turn's sense() runs.
     */
    static void faceFightDirection() throws GameActionException {
        if (!G.rc.isTurningReady()) return;
        Direction want = null;
        if (G.nearestEnemy != null) {
            want = G.myLoc.directionTo(G.nearestEnemy.location);
        } else if (heardEnemyLoc != null && G.roundNum - heardEnemyRound <= 2) {
            want = G.myLoc.directionTo(heardEnemyLoc);
        } else if (G.avgEnemyLoc != null) {
            want = G.myLoc.directionTo(G.avgEnemyLoc);
        } else if (G.rallyLoc != null) {
            want = G.myLoc.directionTo(G.rallyLoc);
        } else {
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

    /** Ratnap target score (food finals split): position +50, HP +35,
     *  near own king +100. */
    static int ratnapScore(RobotInfo e) {
        int sc = 0;
        if (facingAway(e, G.myLoc)) sc += 50;
        if (e.health < G.rc.getHealth()) sc += 35;
        MapLocation ownKing = G.nearestAllyKing != null ? G.nearestAllyKing.location : G.nearestKingLoc();
        if (ownKing != null && e.location.distanceSquaredTo(ownKing) <= 20) sc += 100;
        return sc;
    }

    static int cheeseForExtraDamage(int extraDamage) {
        if (extraDamage <= 0) return 0;
        return (extraDamage - 1) * (extraDamage - 1) + 1;
    }

    /** GST hold rule: throw only if turnsCarrying >= 8 or HP <= 20 or
     *  best score >= 15. Cat = 200, enemy 40, wall 10, ally -50. */
    static boolean tryThrow() throws GameActionException {
        if (!G.rc.canThrowRat()) return false;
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
