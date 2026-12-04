package v7bot;

import battlecode.common.*;

/**
 * Shared per-robot state. Battlecode gives each robot its own copy of
 * statics, so these are effectively per-robot globals.
 */
public class G {
    public static RobotController rc;
    public static MapLocation myLoc;
    public static Direction myDir;
    public static int myID;
    public static UnitType myType;
    public static Team myTeam;
    public static Team enemyTeam;
    public static int mapW, mapH;
    public static int roundNum;
    public static int turnCount = 0;

    // ---- states (baby rat) ----
    public static final int EXPLORE = 0;
    public static final int COLLECT = 1;
    public static final int RETURN = 2;
    public static final int BUILD_KING = 3;
    public static final int DEFEND = 4;
    public static int state = EXPLORE;

    // ---- sensed this turn ----
    public static RobotInfo[] sensedRobots = new RobotInfo[0];
    public static RobotInfo[] sensedEnemies = new RobotInfo[0];
    public static RobotInfo[] sensedAllies = new RobotInfo[0];
    public static RobotInfo[] sensedCats = new RobotInfo[0];
    public static MapInfo[] sensedInfos = new MapInfo[0];
    public static RobotInfo nearestEnemy = null;
    public static RobotInfo nearestCat = null;
    public static RobotInfo nearestAllyKing = null;
    public static int nearestEnemyDist = 999999;
    public static int nearestCatDist = 999999;
    public static int allyRatCount = 0;
    public static int enemyRatCount = 0;

    // ---- map model: 0 unknown, 1 passable, 2 wall, 3 dirt ----
    public static byte[][] tile;
    public static boolean mapInit = false;

    // ---- symmetry: 0 unknown, 1 rotate, 2 flipX (mirror over vertical axis), 3 flipY ----
    public static int symmetry = 0;
    public static boolean candRot = true, candFlipX = true, candFlipY = true;

    public static MapLocation enemyKingLoc = null;
    public static int enemyKingLastSeen = -1;
    public static MapLocation startKingLoc = null;

    // ---- mines (local knowledge) ----
    public static MapLocation[] mines = new MapLocation[53];
    public static int mineCount = 0;
    public static int sharedMineCount = 0;

    // ---- kings (from shared array) ----
    public static MapLocation[] kingLocs = new MapLocation[5];
    public static int myKingIndex = -1;
    public static int aliveBitsPrev = -1;
    public static int aliveBitsStaleTurns = 0;
    public static boolean sosActive = false;
    public static MapLocation sosLoc = null;
    public static MapLocation formLoc = null;

    // ---- baby rat memory ----
    public static MapLocation target = null;
    public static MapLocation cheeseTarget = null;
    public static int carryingTurns = 0;
    public static int exploreX = -1, exploreY = -1;
    public static int exploreRound = -1;
    public static boolean justDug = false;
    public static boolean squeakedThisTurn = false;
    public static int lastExploreFlip = 0;
    // diagnostics: turns spent per activity
    public static int diagMicroTurns = 0;
    public static int diagFleeTurns = 0;
    public static int diagNavTurns = 0;
    public static int diagBlockedTurns = 0;
    public static int diagGoToCalls = 0;
    public static int diagMoved = 0;

    public static final Direction[] DIRS = Direction.allDirections();

    public static void init(RobotController r) {
        rc = r;
        myID = rc.getID();
        myType = rc.getType();
        myTeam = rc.getTeam();
        enemyTeam = myTeam.opponent();
        mapW = rc.getMapWidth();
        mapH = rc.getMapHeight();
        if (!mapInit) {
            tile = new byte[mapW][mapH];
            mapInit = true;
        }
    }

    /** Refresh per-turn state: location, sensing, map model, symmetry. */
    public static void sense() throws GameActionException {
        myLoc = rc.getLocation();
        myDir = rc.getDirection();
        // Refresh the type every turn: a baby rat can become a king mid-game,
        // and dispatch in RobotPlayer depends on this being current.
        myType = rc.getType();
        roundNum = rc.getRoundNum();
        turnCount++;
        squeakedThisTurn = false;

        sensedRobots = rc.senseNearbyRobots();
        sensedInfos = rc.senseNearbyMapInfos();

        int nE = 0, nA = 0, nC = 0;
        nearestEnemy = null; nearestCat = null; nearestAllyKing = null;
        nearestEnemyDist = 999999; nearestCatDist = 999999;
        allyRatCount = 0; enemyRatCount = 0;
        for (RobotInfo rb : sensedRobots) {
            if (rb.type == UnitType.CAT) {
                nC++;
                int d = myLoc.distanceSquaredTo(rb.location);
                if (d < nearestCatDist) { nearestCatDist = d; nearestCat = rb; }
            } else if (rb.team == enemyTeam) {
                nE++;
                enemyRatCount++;
                int d = myLoc.distanceSquaredTo(rb.location);
                if (d < nearestEnemyDist) { nearestEnemyDist = d; nearestEnemy = rb; }
            } else {
                nA++;
                if (rb.type == UnitType.BABY_RAT) allyRatCount++;
                if (rb.type == UnitType.RAT_KING) {
                    if (nearestAllyKing == null ||
                        myLoc.distanceSquaredTo(rb.location) < myLoc.distanceSquaredTo(nearestAllyKing.location))
                        nearestAllyKing = rb;
                }
            }
        }
        sensedEnemies = new RobotInfo[nE];
        sensedAllies = new RobotInfo[nA];
        sensedCats = new RobotInfo[nC];
        int ie = 0, ia = 0, ic = 0;
        for (RobotInfo rb : sensedRobots) {
            if (rb.type == UnitType.CAT) sensedCats[ic++] = rb;
            else if (rb.team == enemyTeam) sensedEnemies[ie++] = rb;
            else sensedAllies[ia++] = rb;
        }

        // Update map model + mines from sensed tiles.
        for (MapInfo mi : sensedInfos) {
            MapLocation l = mi.getMapLocation();
            int x = l.x, y = l.y;
            if (x < 0 || y < 0 || x >= mapW || y >= mapH) continue;
            if (mi.isWall()) tile[x][y] = 2;
            else if (mi.isDirt()) tile[x][y] = 3;
            else tile[x][y] = 1;
            if (mi.hasCheeseMine()) addMine(l);
        }
        updateSymmetry();
    }

    public static void addMine(MapLocation l) {
        for (int i = 0; i < mineCount; i++)
            if (mines[i].equals(l)) return;
        if (mineCount < mines.length) mines[mineCount++] = l;
    }

    public static boolean knownMine(MapLocation l) {
        for (int i = 0; i < mineCount; i++)
            if (mines[i].equals(l)) return true;
        return false;
    }

    /** Symmetric counterpart of a location under the known symmetry. */
    public static MapLocation symLoc(MapLocation l) {
        if (symmetry == 1) return new MapLocation(mapW - 1 - l.x, mapH - 1 - l.y);
        if (symmetry == 2) return new MapLocation(mapW - 1 - l.x, l.y);
        if (symmetry == 3) return new MapLocation(l.x, mapH - 1 - l.y);
        return null;
    }

    /** Eliminate symmetry candidates that contradict sensed tiles. */
    public static void updateSymmetry() {
        if (symmetry != 0) return;
        for (MapInfo mi : sensedInfos) {
            MapLocation l = mi.getMapLocation();
            byte t = tile[l.x][l.y];
            if (t == 0) continue;
            if (candRot) {
                MapLocation s = new MapLocation(mapW - 1 - l.x, mapH - 1 - l.y);
                if (s.x >= 0 && s.y >= 0 && s.x < mapW && s.y < mapH && tile[s.x][s.y] != 0 && tile[s.x][s.y] != t)
                    candRot = false;
            }
            if (candFlipX) {
                MapLocation s = new MapLocation(mapW - 1 - l.x, l.y);
                if (s.x >= 0 && s.y >= 0 && s.x < mapW && s.y < mapH && tile[s.x][s.y] != 0 && tile[s.x][s.y] != t)
                    candFlipX = false;
            }
            if (candFlipY) {
                MapLocation s = new MapLocation(l.x, mapH - 1 - l.y);
                if (s.x >= 0 && s.y >= 0 && s.x < mapW && s.y < mapH && tile[s.x][s.y] != 0 && tile[s.x][s.y] != t)
                    candFlipY = false;
            }
        }
        int remaining = (candRot ? 1 : 0) + (candFlipX ? 1 : 0) + (candFlipY ? 1 : 0);
        if (remaining == 1) {
            symmetry = candRot ? 1 : (candFlipX ? 2 : 3);
            if (startKingLoc != null) {
                enemyKingLoc = symLoc(startKingLoc);
                enemyKingLastSeen = roundNum;
            }
            // mirror known mines
            int mc = mineCount;
            for (int i = 0; i < mc; i++) {
                MapLocation s = symLoc(mines[i]);
                if (s != null) addMine(s);
            }
        }
    }

    /** Nearest known king location (shared array), or nearest sensed king. */
    public static MapLocation nearestKingLoc() {
        MapLocation best = null;
        int bd = 999999;
        for (int i = 0; i < 5; i++) {
            if (kingLocs[i] == null) continue;
            int d = myLoc.distanceSquaredTo(kingLocs[i]);
            if (d < bd) { bd = d; best = kingLocs[i]; }
        }
        if (nearestAllyKing != null) {
            int d = myLoc.distanceSquaredTo(nearestAllyKing.location);
            if (d < bd) best = nearestAllyKing.location;
        }
        return best;
    }

    /** Nearest known mine, or null. */
    public static MapLocation nearestMine() {
        MapLocation best = null;
        int bd = 999999;
        for (int i = 0; i < mineCount; i++) {
            int d = myLoc.distanceSquaredTo(mines[i]);
            if (d < bd) { bd = d; best = mines[i]; }
        }
        return best;
    }

    public static boolean onMap(int x, int y) {
        return x >= 0 && y >= 0 && x < mapW && y < mapH;
    }

    /** Tile passability from the local model (unknown counts as passable). */
    public static boolean modelPassable(int x, int y) {
        if (!onMap(x, y)) return false;
        byte t = tile[x][y];
        return t != 2; // walls block; dirt is passable (dig through)
    }

    public static boolean modelDirt(int x, int y) {
        return onMap(x, y) && tile[x][y] == 3;
    }
}
