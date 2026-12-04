    /**
     * M27: cat-micro movement (BRCatMicro betterCatMicro cascade, own
     * code). Used by BabyRat.runCat when the cat is near (dist^2 <= 16).
     * Seeks the cat from safe tiles: avoid cat vision/path, get adjacent
     * to attack (only when the action is ready — sitting adjacent with
     * no action is a free cat bite on us), ratnap to feed the cat, trap
     * the cat, avoid ratnaps, lower enemy DPS, stand on cat traps, then
     * closer to the cat. Tie -> stay (deterministic; GST breaks ties
     * randomly, we keep repeat runs identical).
     */
    static class CatTile {
        MapLocation loc;
        Direction dir;
        boolean passable;
        boolean inCatVision;
        boolean inCatPath;
        boolean canAttackCat;
        boolean canRatnap;
        boolean canTrapCat;
        boolean canBeRatnapped;
        int enemyDPS;
        boolean isCatTrap;
        int minCatDist2 = Integer.MAX_VALUE;
    }

    static CatTile buildCatTile(MapLocation cand, Direction dir) {
        CatTile t = new CatTile();
        t.loc = cand;
        t.dir = dir;
        t.passable = dir == Direction.CENTER || G.modelPassable(cand.x, cand.y);
        int myHP = G.rc.getHealth();
        for (RobotInfo c : G.sensedCats) {
            int d = cand.distanceSquaredTo(c.location);
            if (d < t.minCatDist2) t.minCatDist2 = d;
            if (inCatPath(c, cand)) t.inCatPath = true;
            // Cat vision: within 17 in a 180-degree cone of the cat's facing.
            if (c.location.isWithinDistanceSquared(cand, 17, c.direction, 180.0, true)) t.inCatVision = true;
            if (d <= 2) t.canAttackCat = true;
            if (d <= 8) t.canTrapCat = true;
        }
        for (RobotInfo e : G.sensedEnemies) {
            int d = cand.distanceSquaredTo(e.location);
            boolean facingCand = facesLoc(e.location, e.direction, cand);
            if (facingCand) t.enemyDPS++;
            if (d <= 2 && (e.health < myHP || !facingCand)) t.canRatnap = true;
            if (facingCand && e.health > myHP) t.canBeRatnapped = true;
        }
        try {
            if (G.rc.canSenseLocation(cand)) {
                t.isCatTrap = G.rc.senseMapInfo(cand).getTrap() == TrapType.CAT_TRAP;
            }
        } catch (GameActionException ex) { /* no trap */ }
        return t;
    }

    static boolean betterCatTile(CatTile t, CatTile o, boolean actionReady) {
        // (1) avoid cat vision.
        if (t.inCatVision != o.inCatVision) return !t.inCatVision;
        // (2) avoid cat path.
        if (t.inCatPath != o.inCatPath) return !t.inCatPath;
        // (3) action ready: attack > ratnap > trap. Action NOT ready:
        // prefer tiles that CANNOT attack the cat (adjacent with no
        // action is a free cat bite on us).
        if (actionReady) {
            if (t.canAttackCat != o.canAttackCat) return t.canAttackCat;
            if (t.canRatnap != o.canRatnap) return t.canRatnap;
            if (t.canTrapCat != o.canTrapCat) return t.canTrapCat;
        } else {
            if (t.canAttackCat != o.canAttackCat) return !t.canAttackCat;
        }
        // (4) avoid being ratnapped.
        if (t.canBeRatnapped != o.canBeRatnapped) return !t.canBeRatnapped;
        // (5) lower enemy DPS.
        if (t.enemyDPS != o.enemyDPS) return t.enemyDPS < o.enemyDPS;
        // (6) stand on a cat trap.
        if (t.isCatTrap != o.isCatTrap) return t.isCatTrap;
        // (7) closer to the cat.
        if (t.minCatDist2 != o.minCatDist2) return t.minCatDist2 < o.minCatDist2;
        // (8) tie -> stay (challenger does not replace incumbent).
        return false;
    }

    static void doCatMicroMove() throws GameActionException {
        boolean actionReady = G.rc.isActionReady();
        CatTile best = null;
        for (int k = -1; k < 8; k++) {
            Direction dir = k < 0 ? Direction.CENTER : G.DIRS[k];
            MapLocation cand = k < 0 ? G.myLoc : G.myLoc.add(dir);
            if (k >= 0 && !G.rc.canMove(dir)) continue;
            CatTile t = buildCatTile(cand, dir);
            if (!t.passable) continue;
            if (best == null || betterCatTile(t, best, actionReady)) best = t;
        }
        if (best == null || best.dir == Direction.CENTER) return;
        if (best.dir != G.myDir && G.rc.canTurn(best.dir)) G.rc.turn(best.dir);
        if (G.rc.canMove(best.dir)) {
            G.rc.move(best.dir);
            G.myLoc = G.rc.getLocation();
            G.myDir = G.rc.getDirection();
        }
    }

