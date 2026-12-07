package bossbot3;

import battlecode.common.*;

/**
 * Navigation: greedy -> BFS-lite (60 expansions) -> BugNav w/ loop state.
 * Dirt is passable (dig through when affordable and safe) — with food's
 * dirt-wait: after digging, if the next tile forward is ALSO dirt, wait
 * instead of walking into a second dig (food's kingTryDigToward shape).
 * Reachability gate is food's canReachEnemyInMoves (depth 3). Own code;
 * the skeleton follows the lineage's proven shape (food's BugNav +
 * state-loop detection, BFS-lite).
 */
public class Nav {
    static MapLocation prevTarget = null;
    static Boolean rotateRight = null;
    static MapLocation lastObstacle = null;
    static int minDistToTarget = Integer.MAX_VALUE;
    static int[][] bugState = null;
    static int bugPathIndex = 0;

    static int[] bfsQueue = null;
    static byte[] bfsFrom = null;
    static boolean[] bfsSeen = null;
    static int[] bfsDepth = null;

    static void init() {
        int n = G.mapW * G.mapH;
        if (bfsQueue == null) {
            bfsQueue = new int[n];
            bfsFrom = new byte[n];
            bfsSeen = new boolean[n];
            bfsDepth = new int[n];
            bugState = new int[G.mapW][G.mapH];
        }
    }

    public static void goTo(MapLocation target) throws GameActionException {
        G.diagGoToCalls++;
        if (target == null || !G.rc.isMovementReady()) return;
        init();
        if (G.myLoc.equals(target)) return;

        if (prevTarget == null || prevTarget.distanceSquaredTo(target) >= 3) {
            resetBug();
            minDistToTarget = Integer.MAX_VALUE;
            rotateRight = null;
        }
        prevTarget = target;

        int d = G.myLoc.distanceSquaredTo(target);
        if (d < minDistToTarget) {
            minDistToTarget = d;
            lastObstacle = null;
        }
        checkLoopState();

        Direction dir = G.myLoc.directionTo(target);
        if (lastObstacle == null && tryGreedy(dir, target)) return;

        if (Clock.getBytecodeNum() < 8000) {
            Direction bfsDir = bfsStep(target);
            if (bfsDir != null && canPass(bfsDir)) { executeMove(bfsDir); return; }
        }

        if (lastObstacle == null) lastObstacle = G.myLoc.add(dir);
        if (rotateRight == null) chooseRotation(dir, target);
        int guard = 0;
        while (guard++ < 16) {
            if (canPass(dir)) { executeMove(dir); return; }
            MapLocation next = G.myLoc.add(dir);
            if (!G.onMap(next.x, next.y)) rotateRight = !rotateRight;
            else lastObstacle = next;
            dir = rotateRight ? dir.rotateRight() : dir.rotateLeft();
        }
        if (canPass(dir)) executeMove(dir);
        G.diagBlockedTurns++;
    }

    static boolean tryGreedy(Direction dir, MapLocation target) throws GameActionException {
        if (canPass(dir)) { executeMove(dir); return true; }
        int dist = G.myLoc.distanceSquaredTo(target);
        Direction d1 = dir.rotateRight();
        Direction d2 = dir.rotateLeft();
        int dist1 = canPass(d1) ? G.myLoc.add(d1).distanceSquaredTo(target) : Integer.MAX_VALUE;
        int dist2 = canPass(d2) ? G.myLoc.add(d2).distanceSquaredTo(target) : Integer.MAX_VALUE;
        if (dist1 < dist && dist1 <= dist2) { executeMove(d1); return true; }
        if (dist2 < dist && dist2 < dist1) { executeMove(d2); return true; }
        return false;
    }

    /** BFS on the local model map. Returns the first step, or null. */
    static Direction bfsStep(MapLocation target) throws GameActionException {
        int W = G.mapW, H = G.mapH;
        int n = W * H;
        for (int i = 0; i < n; i++) bfsSeen[i] = false;
        int start = G.myLoc.y * W + G.myLoc.x;
        int goal = target.y * W + target.x;
        bfsQueue[0] = start;
        bfsSeen[start] = true;
        bfsFrom[start] = 8;
        int head = 0, tail = 1, expansions = 0;
        boolean found = false;
        while (head < tail && expansions < 60) {
            int cur = bfsQueue[head++];
            expansions++;
            if (cur == goal) { found = true; break; }
            int cx = cur % W, cy = cur / W;
            for (int k = 0; k < 8; k++) {
                Direction dir = G.DIRS[k];
                int nx = cx + dir.getDeltaX(), ny = cy + dir.getDeltaY();
                if (!G.onMap(nx, ny)) continue;
                int ni = ny * W + nx;
                if (bfsSeen[ni]) continue;
                if (G.tile[nx][ny] == 2) continue;
                bfsSeen[ni] = true;
                bfsFrom[ni] = (byte) k;
                bfsQueue[tail++] = ni;
            }
        }
        if (!found) return null;
        int cur = goal;
        int firstStepIdx = cur;
        while (bfsFrom[cur] != 8) {
            firstStepIdx = cur;
            int px = (cur % W) - G.DIRS[bfsFrom[cur]].getDeltaX();
            int py = (cur / W) - G.DIRS[bfsFrom[cur]].getDeltaY();
            cur = py * W + px;
        }
        int dx = (firstStepIdx % W) - G.myLoc.x;
        int dy = (firstStepIdx / W) - G.myLoc.y;
        return Direction.fromDelta(dx, dy);
    }

    /**
     * food's combat-entry gate: is the target reachable within `depth`
     * moves through known-passable tiles? Walls, dirt, and off-map are
     * impassable here (a rat must not dig toward an enemy it cannot
     * reach). Chebyshev prefilter keeps the BFS tiny. Unknown tiles
     * count as passable.
     */
    public static boolean canReachEnemyInMoves(MapLocation target, int depth) {
        if (target == null) return false;
        int dx = target.x - G.myLoc.x, dy = target.y - G.myLoc.y;
        int cheb = Math.max(Math.abs(dx), Math.abs(dy));
        if (cheb > depth) return false;
        if (cheb == 0) return true;
        init();
        int W = G.mapW, H = G.mapH;
        int n = W * H;
        for (int i = 0; i < n; i++) bfsSeen[i] = false;
        int start = G.myLoc.y * W + G.myLoc.x;
        int goal = target.y * W + target.x;
        bfsQueue[0] = start;
        bfsSeen[start] = true;
        int head = 0, tail = 1;
        bfsDepth[start] = 0;
        while (head < tail) {
            int cur = bfsQueue[head++];
            int cd = bfsDepth[cur];
            if (cur == goal) return true;
            if (cd >= depth) continue;
            int cx = cur % W, cy = cur / W;
            for (int k = 0; k < 8; k++) {
                Direction dir = G.DIRS[k];
                int nx = cx + dir.getDeltaX(), ny = cy + dir.getDeltaY();
                if (!G.onMap(nx, ny)) continue;
                int ni = ny * W + nx;
                if (bfsSeen[ni]) continue;
                byte t = G.tile[nx][ny];
                if (t == 2 || t == 3) continue;
                bfsSeen[ni] = true;
                bfsDepth[ni] = cd + 1;
                bfsQueue[tail++] = ni;
            }
        }
        return false;
    }

    static void chooseRotation(Direction dir, MapLocation target) {
        Direction dl = dir, dr = dir;
        for (int i = 0; i < 8; i++) {
            if (!canPassQuiet(dl)) dl = dl.rotateLeft(); else break;
        }
        for (int i = 0; i < 8; i++) {
            if (!canPassQuiet(dr)) dr = dr.rotateRight(); else break;
        }
        int distL = G.myLoc.add(dl).distanceSquaredTo(target);
        int distR = G.myLoc.add(dr).distanceSquaredTo(target);
        rotateRight = distR < distL;
    }

    static void resetBug() {
        lastObstacle = null;
        bugPathIndex++;
    }

    static void checkLoopState() {
        int ox = lastObstacle == null ? 61 : lastObstacle.x;
        int oy = lastObstacle == null ? 61 : lastObstacle.y;
        int st = (bugPathIndex << 14) | (ox << 8) | (oy << 2) | (rotateRight == null ? 0 : (rotateRight ? 1 : 2));
        if (bugState[G.myLoc.x][G.myLoc.y] == st) resetBug();
        bugState[G.myLoc.x][G.myLoc.y] = st;
    }

    /** Passable, or dirt we can dig (only when safe and affordable). */
    static boolean canPass(Direction dir) throws GameActionException {
        if (dir == null || dir == Direction.CENTER) return false;
        if (G.rc.canMove(dir)) return true;
        // Never dig toward an enemy (food's rule).
        if (G.sensedEnemies.length > 0) return false;
        MapLocation next = G.myLoc.add(dir);
        if (!G.onMap(next.x, next.y)) return false;
        if (G.rc.canSenseLocation(next)) {
            MapInfo info = G.rc.senseMapInfo(next);
            if (info.isDirt()) return G.rc.canRemoveDirt(next) && G.rc.getGlobalCheese() > 60;
        } else if (G.modelDirt(next.x, next.y)) {
            return G.rc.getGlobalCheese() > 60;
        }
        return false;
    }

    static boolean canPassQuiet(Direction dir) {
        if (dir == null || dir == Direction.CENTER) return false;
        try {
            if (G.rc.canMove(dir)) return true;
        } catch (Exception e) { return false; }
        MapLocation next = G.myLoc.add(dir);
        return G.modelPassable(next.x, next.y);
    }

    static void executeMove(Direction dir) throws GameActionException {
        if (dir == null || dir == Direction.CENTER) return;
        if (dir != G.myDir && G.rc.canTurn(dir)) G.rc.turn(dir);
        if (G.rc.canMove(dir)) {
            G.rc.move(dir);
            G.diagMoved++;
            G.myLoc = G.rc.getLocation();
            G.myDir = G.rc.getDirection();
        } else if (G.sensedEnemies.length == 0) {
            MapLocation next = G.myLoc.add(dir);
            if (G.rc.canSenseLocation(next)) {
                MapInfo info = G.rc.senseMapInfo(next);
                if (info.isDirt() && G.rc.canRemoveDirt(next) && G.rc.getGlobalCheese() > 60) {
                    G.rc.removeDirt(next);
                    G.tile[next.x][next.y] = 1;
                    G.justDug = true;
                    // Food's dirt-wait: if the tile BEYOND is also dirt,
                    // wait here instead of walking into a second dig.
                    MapLocation beyond = next.add(dir);
                    boolean beyondDirt = false;
                    if (G.onMap(beyond.x, beyond.y)) {
                        if (G.rc.canSenseLocation(beyond)) {
                            beyondDirt = G.rc.senseMapInfo(beyond).isDirt();
                        } else {
                            beyondDirt = G.modelDirt(beyond.x, beyond.y);
                        }
                    }
                    if (!beyondDirt && G.rc.canMove(dir)) {
                        G.rc.move(dir);
                        G.myLoc = G.rc.getLocation();
                        G.myDir = G.rc.getDirection();
                    }
                }
            }
        }
    }

    /** Move one step toward the target (used by micro, which manages facing itself). */
    static void stepToward(MapLocation target) throws GameActionException {
        if (target == null || !G.rc.isMovementReady()) return;
        Direction dir = G.myLoc.directionTo(target);
        if (dir == Direction.CENTER) return;
        if (dir != G.myDir && G.rc.canTurn(dir)) G.rc.turn(dir);
        if (G.rc.canMove(dir)) {
            G.rc.move(dir);
            G.myLoc = G.rc.getLocation();
            G.myDir = G.rc.getDirection();
        }
    }
}
