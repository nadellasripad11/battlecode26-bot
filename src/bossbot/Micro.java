package bossbot;

import battlecode.common.*;

/**
 * 9-square micro, M30 (2026-12-03 ~22:05 EST): FULL GST pure
 * lexicographic cascade, ZERO additive weights. The Phase 4 hybrid
 * (tier*10000 + clamped food additive table) was NOT the lever (M25:
 * GST Medium r278/r239, same shape as P4) — the within-tier additive
 * bonuses are the prime suspect for the continued bad trades in the
 * sustained r125-200 fight (army 8->0 while GST grows 16->26). GST's
 * real micro has no additive scores: safe() tiers 0-6 -> inRange() ->
 * rat-trap tile -> king-kite special -> dist-2-over-dist-1 -> bold
 * closer / retreat farther -> fewer enemies8 -> closer -> forward ->
 * stay. Ported from the round-3 build sheet (IDEAS.md task 4); own
 * code, no winner code pasted. The old scoreSquare (food finals table
 * + destination pull + cat weights + dirt) is deleted outright.
 */
public class Micro {
    public static MapLocation heardEnemyLoc = null;
    public static int heardEnemyRound = -1;

    /**
     * Wrapper: 3Mice exhaust timer (Phase 4) + defensive facing. A rat that
     * spends 12 straight micro turns neither moving nor acting is stalled
     * (wall-attack stall) — it leaves micro for a 5-round cooldown and does
     * its state behaviour instead. BabyRat.run already gates micro entry on
     * microCooldownUntil.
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
        faceDefensively();
        return r;
    }

    static boolean doMicroInner() throws GameActionException {
        if (G.rc.isBeingCarried() || G.rc.isBeingThrown()) return true;

        if (G.rc.getCarrying() != null) {
            G.carryingTurns++;
            if (tryThrow()) return true;
            if (G.carryingTurns >= 8) {
                // Last resort: throw AWAY from the nearest ally king (food),
                // never next to it.
                MapLocation king = G.nearestAllyKing != null ? G.nearestAllyKing.location : G.nearestKingLoc();
                Direction d = king != null ? king.directionTo(G.myLoc) : G.myDir;
                if (d == Direction.CENTER) d = G.myDir;
                if (G.rc.canTurn(d)) G.rc.turn(d);
                if (G.rc.canThrowRat()) { G.rc.throwRat(); G.carryingTurns = 0; return true; }
            }
        } else {
            G.carryingTurns = 0;
        }

        // M30: bold / retreat for the cascade (GST microMovement).
        // diff = allies - enemies (sensed); healthRatio = allyHP / enemyHP
        // (allyHP includes own HP, as in GST). Retreat if carrying 40+
        // raw cheese or outnumbered by 2+. Bold if up 2+, or health
        // ratio > 2, or the only enemy is the rat king. A distressed
        // king within 25 FORCES bold and clears retreat.
        int allyCount = 0, enemyCount = G.sensedEnemies.length;
        int allyHP = G.rc.getHealth(), enemyHP = 0;
        boolean seeEnemyKing = false;
        for (RobotInfo a : G.sensedAllies) { allyCount++; allyHP += a.health; }
        for (RobotInfo e : G.sensedEnemies) {
            enemyHP += e.health;
            if (e.type == UnitType.RAT_KING) seeEnemyKing = true;
        }
        int diff = allyCount - enemyCount;
        double healthRatio = enemyHP > 0 ? (double) allyHP / enemyHP : 99.0;
        boolean inRetreat = G.rc.getRawCheese() >= 40 || diff <= -2;
        boolean bold = diff >= 2 || healthRatio > 2 || (seeEnemyKing && enemyCount == 1);
        if (G.sosActive && G.sosLoc != null && G.myLoc.distanceSquaredTo(G.sosLoc) <= 625) {
            bold = true;
            inRetreat = false;
        }
        boolean actionReady = G.rc.isActionReady();

        // M30: pure cascade — CENTER first, so a tie keeps the rat put
        // (level 11, stay put). A challenger replaces the incumbent only
        // on a STRICT isBetter win. No scores, no additive weights.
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

        // Squeak enemy locations when safe from cats (SPAARK rally wire:
        // a heard enemy location becomes a shared attack target).
        if (!G.squeakedThisTurn && G.nearestCat == null && G.sensedEnemies.length > 0) {
            Comms.squeakEnemies(G.sensedEnemies[0].location,
                G.sensedEnemies.length > 1 ? G.sensedEnemies[1].location : null);
        }
        return true;
    }

    /** State destination for food's -3x sqrt(dist) pull (§4 Phase 1.5). */
    static MapLocation stateDestination() {
        switch (G.state) {
            case G.DEFEND: return G.sosLoc;
            case G.BUILD_KING: return G.formLoc;
            case G.RETURN: return G.nearestKingLoc();
            case G.ATTACK: return G.teamEnemyLoc != null ? G.teamEnemyLoc : StateUpdater.attackTarget();
            case G.CAT: return G.nearestCat != null ? G.nearestCat.location : null;
            default: return G.target;
        }
    }

    /**
     * Phase 4 rescale (food finals ratios + GST safe() tiers as a
     * lexicographic layer). The old scorer was sprint2-faithful with huge
     * weights (+700 ratnap, +1000 king-protect) that made rats chase kills
     * into 1v2s and die in the r75-125 clash. The finals table is small
     * numbers where GST's tiers dominate: tier*10000 + additive, so a
     * square's safety tier always outranks any bonus. Own code; ratios
     * cited from food finalsbot, tiers from GST BRMicro.safe().
     */
    /**
     * M30: per-tile micro state (GST microInfo, own code). One Tile per
     * candidate square; the cascade compares Tiles, never scores them.
     */
    static class Tile {
        MapLocation loc;
        Direction dir; // direction from the current loc (CENTER = stay)
        boolean passable;
        int e2, a2, e8, a8;
        boolean canRatnap, canKill, canBeRatnapped, canBeRatnappedNoMove;
        int enemyVision;
        boolean inCatPath;
        int minCatDist2 = Integer.MAX_VALUE;
        boolean canAttackRatKing;
        boolean isRatTrap;
        int minEnemyDist2 = Integer.MAX_VALUE;
        boolean forward; // straight ahead of current facing, or stay
        boolean kingAttackable; // an enemy rat king can attack this tile

        /** GST safe() tiers 0-6 (higher = safer). Lower = deadlier. */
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
            // enemyVision: isFacing OR (rat king AND dist <= 25) — one
            // increment for the OR (GST), not one per clause.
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
        // Rat-trap tile (cascade level 4). Adjacent tiles are always
        // sensable; guard anyway and default to no trap.
        try {
            if (G.rc.canSenseLocation(cand)) {
                t.isRatTrap = G.rc.senseMapInfo(cand).getTrap() == TrapType.RAT_TRAP;
            }
        } catch (GameActionException ex) { /* no trap */ }
        t.forward = dir == Direction.CENTER || dir == G.myDir;
        return t;
    }

    /**
     * M30: GST isBetter() cascade, in order. Returns true only if t
     * STRICTLY beats o — a tie keeps the incumbent (level 11, stay put).
     * (1) passable (impassable tiles never reach here); (2) HIGHER safe();
     * (3) if actionReady, HIGHER inRange(); (4) rat-trap tile; (5) king-kite
     * special: bold AND !actionReady AND exactly 1 enemy total — prefer the
     * tile the rat king CANNOT attack; (6) if actionReady and no trap:
     * dist-2 over dist-1; (7) bold: CLOSER wins, retreat: FARTHER wins
     * (bold checked first); (8) FEWER enemies8; (9) CLOSER; (10) forward.
     */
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

    static boolean catSees(RobotInfo cat, MapLocation cand) {
        Direction to = cat.location.directionTo(cand);
        Direction cd = cat.direction;
        return to == cd || to == cd.rotateLeft() || to == cd.rotateRight();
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
     * Defensive facing (food, Phase 4): end-of-turn facing covers the most
     * enemies; ratnap-direction override first. Replaces the old
     * face-nearest-enemy rule — facing the nearest enemy is not the same as
     * facing the most enemies, and a ratnap-able adjacent enemy matters
     * more than either.
     */
    static void faceDefensively() throws GameActionException {
        if (!G.rc.isTurningReady()) return;
        // Ratnap override: an adjacent enemy facing away from us is a
        // ratnap next turn — face it first.
        for (RobotInfo e : G.sensedEnemies) {
            if (e.type == UnitType.BABY_RAT && G.myLoc.isAdjacentTo(e.location) && facingAway(e, G.myLoc)) {
                Direction d = G.myLoc.directionTo(e.location);
                if (d != Direction.CENTER && d != G.myDir && G.rc.canTurn(d)) {
                    G.rc.turn(d);
                    G.myDir = G.rc.getDirection();
                }
                return;
            }
        }
        // Otherwise face the direction covering the most enemies (3-cone).
        Direction best = null;
        int bestCount = -1;
        for (int k = 0; k < 8; k++) {
            Direction d = G.DIRS[k];
            int c = 0;
            for (RobotInfo e : G.sensedEnemies) {
                Direction to = G.myLoc.directionTo(e.location);
                if (to == d || to == d.rotateLeft() || to == d.rotateRight()) c++;
            }
            if (c > bestCount) { bestCount = c; best = d; }
        }
        if (best != null && bestCount > 0 && best != G.myDir && G.rc.canTurn(best)) {
            G.rc.turn(best);
            G.myDir = G.rc.getDirection();
        }
    }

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
                // Finals removed the king-fight cheese spend (up to +5):
                // it bought nothing. Plain attack only.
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
        // M11: attack an adjacent cat when no enemy rat is in range.
        // Reaching here means no rat attack was made above, so this is
        // free cat damage with no scatter — and no code path attacked a
        // cat before r1900 until now (cat damage was 0 in 11/12 screen
        // games). Cheaper than dedicated cat-killer spawns (M1); test
        // this first, M1 second.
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

    /** Ratnap target score (finals split): position +50, HP +35, near own
     *  king +100. Attack priority stays: ratnap by position -> ratnap by
     *  HP -> attack enemy king -> finish -> plain attack. */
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

    /**
     * GST hold rule: hold the carried rat until a good throw appears, you're
     * dying, or you've carried it 8 turns. Last resort throws AWAY from the
     * nearest ally king, never next to it (food).
     */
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
        // Never throw toward the allied king within 25 (food).
        MapLocation king = G.nearestAllyKing != null ? G.nearestAllyKing.location : G.nearestKingLoc();
        if (king != null && p.distanceSquaredTo(king) <= 25) return -50;
        for (RobotInfo e : G.sensedEnemies)
            if (p.isWithinDistanceSquared(e.location, 9)) return 20;
        return -10;
    }
}
