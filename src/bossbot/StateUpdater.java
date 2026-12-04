package bossbot;

import battlecode.common.*;

/**
 * GST-style macro: ONE function decide() -> Mode, from (sensed + squeaked
 * counts, SOS, heard enemy, round, cheese, kings). Priority order IS the
 * strategy (spec §4 Phase 1.1). Own code; priority order adapted from
 * food's decideState() + GST's StateUpdater pattern.
 */
public class StateUpdater {

    public static int decide() throws GameActionException {
        int raw = G.rc.getRawCheese();

        // M5b forager reserve (miner) — REVERTED after fix-1 screen: the
        // reserve cost us fighters in the early clash and GST killed us
        // FASTER (r183/r264 vs r210/r277). The income-floor idea is
        // parked; the clash, not the bank, is the binding constraint.
        // (G.isReserveForager() now returns false; guards below are inert.)
        boolean reserve = G.isReserveForager();

        // (b) SOS king within 25 -> DEFEND. Within 16 the force lasts 2
        // rounds (food's KING_SOS_DURATION): the rat commits, it doesn't
        // flip-flop between DEFEND and foraging while the rush is on.
        if (!reserve && G.sosActive && G.sosLoc != null) {
            int d = G.myLoc.distanceSquaredTo(G.sosLoc);
            // M28: fortress (enemy mass at a king) rallies the WHOLE army
            // regardless of distance; plain SOS still only pulls rats
            // within 25 tiles (v3 lesson: no unconditional whole-army leash).
            if (G.fortressActive || d <= 625) {
                if (d <= 256) G.defendForcedUntil = G.roundNum + 2;
                return G.DEFEND;
            }
        }
        if (G.roundNum <= G.defendForcedUntil && G.sosActive) return G.DEFEND;

        // (d) Formation available + close enough to help -> BUILD_KING.
        // Outranks economy: a king that dies while rats form a new one
        // loses the game, but a form with no defenders is also dead — the
        // 900 (30-tile) radius keeps distant rats foraging.
        if (G.formLoc != null && G.roundNum > G.formIgnoreUntil &&
            G.myLoc.distanceSquaredTo(G.formLoc) <= 900) {
            if (G.state != G.BUILD_KING) G.buildKingSince = G.roundNum;
            return G.BUILD_KING;
        }
        if (G.state == G.BUILD_KING) {
            if (G.formLoc == null || G.roundNum - G.buildKingSince > 60) {
                G.formIgnoreUntil = G.roundNum + 100;
            } else {
                return G.BUILD_KING;
            }
        }

        // (c) Heard/sensed enemy + reachable -> ATTACK (only if GST bold;
        // the rally check in BabyRat.run handles the not-bold case).
        // Reserve foragers never attack.
        if (!reserve && hasReachableEnemy()) return G.ATTACK;

        // (e) Return: M3 single-cheese shuttle (miner) — return on ANY raw
        // cheese early (r<500). 3Mice banks 1185 by r200; we bank 0 until
        // ~r300 waiting for 40, and the king starves meanwhile (GST diag:
        // cheese 0, king 110 HP, 0 rats at r200, dead r210). After r500 the
        // 40-rule resumes. Combat/formation outrank RETURN above, so
        // fighters still fight — only foragers shuttle.
        if (raw > 0 && G.roundNum < 500) return G.RETURN;
        if (raw >= 100) return G.RETURN;
        if (raw >= 40) {
            MapLocation king = G.nearestKingLoc();
            boolean cheeseHere = BabyRat.cheeseWithin(4);
            if (!cheeseHere || king == null || G.myLoc.distanceSquaredTo(king) <= 100)
                return G.RETURN;
        }
        if (G.state == G.RETURN) {
            if (raw == 0) return G.EXPLORE;
            return G.RETURN;
        }

        // (g) Cat: GST's r1700 entry — any cat sighting enters cat micro.
        // Before r1700 cats are fled from, not fought (BabyRat.run step 4).
        if (G.nearestCat != null && G.roundNum >= 1700) return G.CAT;

        // (f) Cheese visible / mine known -> COLLECT, else EXPLORE.
        if (BabyRat.nearestCheese() != null) return G.COLLECT;
        return G.EXPLORE;
    }

    /** Is there a sensed or freshly-heard enemy we can actually reach? */
    public static boolean hasReachableEnemy() throws GameActionException {
        if (G.nearestEnemy != null) {
            if (Nav.canReachEnemyInMoves(G.nearestEnemy.location, 3)) return true;
            // Nearest is behind a wall — but a farther enemy may be reachable.
            for (RobotInfo e : G.sensedEnemies) {
                if (e == G.nearestEnemy) continue;
                if (Nav.canReachEnemyInMoves(e.location, 3)) return true;
            }
            return false;
        }
        if (Micro.heardEnemyLoc != null && G.roundNum - Micro.heardEnemyRound <= 2) {
            return Nav.canReachEnemyInMoves(Micro.heardEnemyLoc, 3);
        }
        return false;
    }

    /** Shared attack target: sensed enemy, else heard enemy, else known enemy king. */
    public static MapLocation attackTarget() {
        if (G.teamEnemyLoc != null) return G.teamEnemyLoc;
        if (Micro.heardEnemyLoc != null && G.roundNum - Micro.heardEnemyRound <= 2)
            return Micro.heardEnemyLoc;
        if (G.enemyKingLoc != null) return G.enemyKingLoc;
        return null;
    }
}
