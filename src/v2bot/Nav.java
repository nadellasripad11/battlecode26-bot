package v2bot;

import battlecode.common.*;

/**
 * Navigation: BFS-lite around known obstacles, BugNav fallback.
 * Dirt is treated as passable (dig through it when affordable and safe).
 */
public class Nav {
    static MapLocation prevTarget = null;
    static Boolean rotateRight = null;
    static MapLocation lastObstacle = null;
    static int minDistToTarget = Integer.MAX_VALUE;
    static int[][] bugState = null;
    static int bugPathIndex = 0;
    static boolean lookLeft = false;

    // BFS scratch (allocated once)
    static int[] bfsQueue = null;
    static byte[] bfsFrom = null; // direction index from parent (0-7), 8 = start
    static boolean[] bfsSeen = null;

    static void init() {
        int n = G.mapW * G.mapH;
        if (bfsQueue == null) {
            bfsQueue = new int[n];
            bfsFrom = new byte[n];
            bfsSeen = new boolean[n];
            bugState = new int[G.mapW][G.mapH];
        }
    }

    public static void goTo(MapLocation target) throws GameActionException {
        G.diagGoToCalls++;
        if (target == null || !G.rc.isMovementReady()) return;
        init();
        if (G.myLoc.equals(target)) return;

        // Target changed materially -> reset bug state.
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

        // 1) Greedy step (cheap, most turns).
        Direction dir = G.myLoc.directionTo(target);
        if (lastObstacle == null && tryGreedy(dir, target)) return;

        // 2) BFS-lite when greedy is blocked and we have bytecode headroom.
        if (Clock.getBytecodeNum() < 8000) {
            Direction bfsDir = bfsStep(target);
            if (bfsDir != null) {
                if (canPass(bfsDir)) { executeMove(bfsDir); return; }
            }
        }

        // 3) BugNav wall-following.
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

    /** Try direct dir, then the two adjacent dirs if they get closer. */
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

    /** BFS on the local model map (unknown = passable, wall = blocked, dirt = cost).
     *  Returns the first step direction, or null if no path found within the cap. */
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
                byte t = G.tile[nx][ny];
                if (t == 2) continue; // wall
                bfsSeen[ni] = true;
                bfsFrom[ni] = (byte) k;
                bfsQueue[tail++] = ni;
            }
        }
        if (!found) return null;
        // Walk back from goal to find the first step.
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

    /** Cheap passability check without sensing (for rotation choice). */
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
        boolean straight = dir == G.myDir;
        if (dir != G.myDir && G.rc.canTurn(dir)) G.rc.turn(dir);
        if (G.rc.canMove(dir)) {
            G.rc.move(dir);
            G.diagMoved++;
            G.myLoc = G.rc.getLocation();
            G.myDir = G.rc.getDirection();
            // Vision sweep: on straight moves, look left/right on alternate turns.
            if (straight && G.rc.canTurn()) {
                lookLeft = !lookLeft;
                G.rc.turn(lookLeft ? G.myDir.rotateLeft() : G.myDir.rotateRight());
                G.myDir = G.rc.getDirection();
            }
        } else if (G.sensedEnemies.length == 0) {
            MapLocation next = G.myLoc.add(dir);
            if (G.rc.canSenseLocation(next)) {
                MapInfo info = G.rc.senseMapInfo(next);
                if (info.isDirt() && G.rc.canRemoveDirt(next) && G.rc.getGlobalCheese() > 60) {
                    G.rc.removeDirt(next);
                    G.tile[next.x][next.y] = 1;
                    G.justDug = true;
                    if (G.rc.canMove(dir)) {
                        G.rc.move(dir);
                        G.myLoc = G.rc.getLocation();
                        G.myDir = G.rc.getDirection();
                    }
                }
            }
        }
    }
}
