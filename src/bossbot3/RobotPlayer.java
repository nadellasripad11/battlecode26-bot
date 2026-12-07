package bossbot3;

import battlecode.common.*;

/**
 * Entry point. Same shape as bossbot2's RobotPlayer (own code):
 * sense -> sync shared array -> listen to squeaks -> resqueak the
 * king's squeak once (babies need the relay) -> dispatch by type.
 */
public class RobotPlayer {
    public static void run(RobotController rc) throws GameActionException {
        G.init(rc);
        try {
            while (true) {
                Clock.yield();
                try {
                    G.sense();
                    Comms.sync();
                    boolean resq = Comms.listen();
                    if (G.myType == UnitType.RAT_KING && resq && !G.squeakedThisTurn) {
                        Comms.squeakEnemyKing();
                    }
                    if (G.myType == UnitType.RAT_KING) {
                        RatKing.run();
                    } else {
                        BabyRat.run();
                    }
                } catch (GameActionException e) {
                    System.out.println("[EXC r" + G.roundNum + "] " + e.getType() + " " + e.getMessage());
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
