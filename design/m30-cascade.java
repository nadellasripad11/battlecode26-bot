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

