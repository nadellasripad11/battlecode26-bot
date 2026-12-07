package bossbot3;

import battlecode.common.*;

/**
 * Food's macro: ONE function decide() -> state, + decideDestination().
 * Priority order IS the strategy. Own code; priority order adapted from
 * food's finalsbot decideState/decideDestination (read firsthand).
 *
 * Step-(a) note: BUILD_KING never fires yet — the king-side formation
 * backup and baby-initiated formation are both disabled until step (d),
 * so formLoc stays null. The branch is here so step (d) only has to
 * enable the writers.
 *
 * Step-(c) will add the local-parity gate here: a rat sensing an enemy
 * with negative local parity must NOT go FIND_KING into the mass — it
 * retreats toward the nearest ally cluster instead. That gate is NOT
 * in this step; (a) measures the economy with food's shape as-is.
 */
public class StateUpdater {

    /** GST's cheese thresholds (finalsbot used 40; GST returns at 20). */
    public static final int MAX_CHEESE_TO_RETURN = 20;
    public static final int ABSOLUTE_RETURN = 100;
    public static final int CHEESE_EMERGENCY_THRESHOLD = 600;
    public static final int CHEESE_CRITICAL_THRESHOLD = 150;

    public static int decide() throws GameActionException {
        if (G.formLoc != null) {
            return G.BUILD_KING;
        }
        if (G.state == G.NONE) {
            if (G.rc.getGlobalCheese() < CHEESE_EMERGENCY_THRESHOLD) {
                return G.COLLECT;
            }
            if (G.myID % 2 == 0) {
                return G.COLLECT;
            }
            return G.FIND_KING;
        }

        if (G.rc.getCarrying() != null && G.rc.getCarrying().getTeam() == G.myTeam) {
            return G.RETURN;
        }

        if (G.nearestAllyKing != null && G.myLoc.distanceSquaredTo(G.nearestAllyKing.location) <= 16
                && G.kingSOS) {
            return G.RETURN;
        }

        int cheese = G.rc.getRawCheese();

        if (haveNewSymmetryInfo()) {
            return G.RETURN;
        }

        if (cheese > 0 && G.state == G.RETURN) {
            return G.RETURN;
        }

        if (G.rc.getRawCheese() >= MAX_CHEESE_TO_RETURN) {
            if (G.lastCheeseSeenRound < G.roundNum - 1) {
                return G.RETURN;
            } else if (G.rc.getRawCheese() >= ABSOLUTE_RETURN) {
                return G.RETURN;
            }
        }

        if (cheese > 0 && G.rc.getGlobalCheese() <= CHEESE_CRITICAL_THRESHOLD) {
            return G.RETURN;
        }

        if (G.enemyKingLoc != null) {
            return G.FIND_KING;
        }

        if (BabyRat.nearestCheese() != null && shouldCollectCheese()) {
            return G.COLLECT;
        }

        if (G.myID % 2 == 0 || G.rc.getGlobalCheese() < CHEESE_EMERGENCY_THRESHOLD) {
            if (findMine() != null && shouldCollectCheese()) {
                return G.COLLECT;
            }
        }

        if (G.state == G.FIND_KING) {
            if (G.symmetry != 0) {
                int idx = G.symmetry - 1;
                if (!G.spawnChecked[idx])
                    return G.FIND_KING;
            } else {
                if (!G.spawnChecked[0] || !G.spawnChecked[1] || !G.spawnChecked[2]) {
                    return G.FIND_KING;
                }
            }
        }

        return G.EXPLORE;
    }

    static boolean shouldCollectCheese() throws GameActionException {
        return G.rc.getRawCheese() < 100;
    }

    static boolean haveNewSymmetryInfo() throws GameActionException {
        return G.symmetry != 0 && G.rc.readSharedArray(Comms.S_SYMMETRY) == 0;
    }

    /** Nearest known mine to ME, excluding my cooldowns. */
    public static MapLocation findMine() {
        return G.nearestMineTo(G.myLoc);
    }

    public static void setDestination(MapLocation loc, boolean exact) {
        G.destination = loc;
        G.destExact = exact;
    }

    public static void clearDestination() {
        G.destination = null;
        G.destExact = false;
    }

    public static void pickSpawnTarget() throws GameActionException {
        if (G.startKingLoc == null) {
            setDestination(G.getUnexploredLocation(), false);
            return;
        }
        G.computePossibleEnemySpawns();
        if (G.symmetry != 0) {
            int idx = G.symmetry - 1;
            if (G.spawnChecked[idx]) {
                setDestination(G.getUnexploredLocation(), false);
            } else {
                setDestination(G.possibleEnemySpawns[idx], false);
            }
            return;
        }
        boolean allChecked = G.spawnChecked[0] && G.spawnChecked[1] && G.spawnChecked[2];
        if (allChecked) {
            setDestination(G.getUnexploredLocation(), false);
            return;
        }
        // Mark a spawn checked once I can see it (or am close to it).
        for (int i = 0; i < 3; i++) {
            if (!G.spawnChecked[i] && G.possibleEnemySpawns[i] != null &&
                G.myLoc.distanceSquaredTo(G.possibleEnemySpawns[i]) <= 100) {
                G.spawnChecked[i] = true;
            }
        }
        for (int i = 0; i < 3; i++) {
            if (!G.spawnChecked[i] && G.possibleEnemySpawns[i] != null) {
                setDestination(G.possibleEnemySpawns[i], false);
                return;
            }
        }
        setDestination(G.getUnexploredLocation(), false);
    }

    public static void decideDestination() throws GameActionException {
        if (G.destination != null) {
            if (G.myLoc.equals(G.destination)) {
                clearDestination();
            } else if (!G.destExact && G.rc.canSenseLocation(G.destination)) {
                clearDestination();
            } else {
                return;
            }
        }

        switch (G.state) {
            case G.FIND_KING:
                if (G.enemyKingLoc != null) {
                    setDestination(G.enemyKingLoc, false);
                } else {
                    pickSpawnTarget();
                }
                break;

            case G.COLLECT:
                MapLocation cheese = BabyRat.nearestCheese();
                if (cheese != null) {
                    setDestination(cheese, true);
                } else {
                    if (G.chosenMine == null) {
                        G.chosenMine = findMine();
                        G.arrivedAtChosenMine = false;
                    }
                    if (G.chosenMine != null) {
                        setDestination(G.chosenMine, false);
                    } else {
                        setDestination(G.getUnexploredLocation(), false);
                    }
                }
                break;

            case G.RETURN:
                G.chosenMine = null;
                G.arrivedAtChosenMine = false;
                MapLocation king = G.nearestKingLoc();
                if (king != null) {
                    setDestination(king, false);
                }
                break;

            case G.BUILD_KING:
                if (G.formLoc != null) {
                    if (G.myLoc.equals(G.formLoc)) {
                        setDestination(G.formLoc, true);
                        if (G.reachedRatKingCenter < 0) G.reachedRatKingCenter = G.roundNum;
                    } else if (G.myLoc.isAdjacentTo(G.formLoc)) {
                        setDestination(G.myLoc, true);
                        if (G.reachedRatKingCenter < 0) G.reachedRatKingCenter = G.roundNum;
                    } else {
                        setDestination(G.formLoc, false);
                    }
                }
                break;

            case G.EXPLORE:
            default:
                setDestination(G.getUnexploredLocation(), false);
                break;
        }
    }
}
