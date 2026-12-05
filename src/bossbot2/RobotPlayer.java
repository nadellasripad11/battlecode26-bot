package bossbot2;

import battlecode.common.*;

/** Entry point: per-turn sense -> comms sync -> dispatch by unit type. */
public class RobotPlayer {
    public static void run(RobotController rc) throws GameActionException {
        G.init(rc);
        while (true) {
            try {
                G.sense();
                Comms.sync();
                boolean resqueakKing = Comms.listen();
                if (resqueakKing && !G.squeakedThisTurn) Comms.squeakEnemyKing();

                if (G.myType == UnitType.RAT_KING) {
                    RatKing.run();
                } else if (G.myType == UnitType.BABY_RAT) {
                    BabyRat.run();
                }
            } catch (GameActionException e) {
                System.out.println("[EXC r" + G.roundNum + "] id=" + G.rc.getID()
                    + " " + e.getType() + " " + e.getMessage());
            } catch (Exception e) {
                System.out.println("[EXC r" + G.roundNum + "] id=" + G.rc.getID()
                    + " " + e);
            } finally {
                Clock.yield();
            }
        }
    }
}
