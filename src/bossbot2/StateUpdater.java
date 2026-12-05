package bossbot2;

import battlecode.common.*;

/**
 * GST-style macro: ONE function decide() -> Mode. Priority order IS the
 * strategy (design §2). Own code; priority order adapted from GST's
 * DefectBRStateUpdater + the delivery-freeze lesson (RETURN outranks
 * FORM — a loaded rat not yet assembling returns first).
 */
public class StateUpdater {

    public static int decide() throws GameActionException {
        int raw = G.rc.getRawCheese();

        // Screen-2 fix (G2 — C37-refined at the state level): a lone rat
        // sensing the mass must NOT go FIGHT. Contact-first with no count
        // gate fed single rats into 1v16 fights all game (screen 2: the
        // army held 15 alive at r100 but 0 within 25 of the king — every
        // rat that sensed an enemy left MARCH for FIGHT and died alone,
        // so the blob never formed). FIGHT only on local parity
        // (teamDiff >= -2, sensed + Presence counts) or when the enemy
        // is at our king (king-guard: the blob is at the fort, fight
        // there). Outnumbered rats fall through to RETURN/MARCH — they
        // form up at their station instead of dying alone.
        boolean parityOk = G.teamDiff >= -2;
        boolean enemyAtKing = false;
        MapLocation kLoc = G.nearestKingLoc();
        if (kLoc != null) {
            for (RobotInfo e : G.sensedEnemies) {
                if (e.location.distanceSquaredTo(kLoc) <= 25) { enemyAtKing = true; break; }
            }
        }
        boolean mayFight = parityOk || enemyAtKing;

        // (2) Distressed king within 25 + any corroboration -> FIGHT.
        // (GST: inDistressRatKing + avg enemy / cat squeak / nearest enemy
        // / allEnemyLocations.) The squad-bold override lives in Micro.
        if (G.sosActive && G.sosLoc != null &&
            G.myLoc.distanceSquaredTo(G.sosLoc) <= 625 &&
            (G.nearestEnemy != null || G.nearestCat != null ||
             (Micro.heardEnemyLoc != null && G.roundNum - Micro.heardEnemyRound <= 2) ||
             G.avgEnemyLoc != null)) {
            if (mayFight) return G.FIGHT;
        }
        if (G.roundNum <= G.defendForcedUntil && G.sosActive) return G.DEFEND;

        // (3) Sensed enemy + reachable -> FIGHT (contact-first, GST).
        // No team-count gate at the state level; bold/retreat is decided
        // inside micro on true counts.
        if (hasReachableEnemy() && mayFight) return G.FIGHT;

        // (4) Loaded -> RETURN. GST: raw >= 20 (no cheese here) / 100
        // absolute. Outranks FORM — the delivery freeze was RETURN losing
        // to BUILD_KING/DEFEND. A rat already assembling (within 18 of
        // formLoc) stays FORM; a loaded rat not yet assembling returns.
        boolean assembling = G.formLoc != null &&
            G.myLoc.distanceSquaredTo(G.formLoc) <= 18;
        if (!assembling) {
            if (raw >= 100) return G.RETURN;
            if (raw >= 20 && BabyRat.nearestCheese() == null) return G.RETURN;
            if (raw >= 40) {
                MapLocation king = G.nearestKingLoc();
                boolean cheeseHere = BabyRat.cheeseWithin(4);
                if (!cheeseHere || king == null || G.myLoc.distanceSquaredTo(king) <= 100)
                    return G.RETURN;
            }
        }
        if (G.state == G.RETURN) {
            if (raw == 0) return G.MARCH;
            return G.RETURN;
        }

        // (5) Formation available + gates -> FORM.
        if (G.formLoc != null && G.roundNum > G.formIgnoreUntil &&
            G.myLoc.distanceSquaredTo(G.formLoc) <= 900) {
            if (G.state != G.FORM) G.buildKingSince = G.roundNum;
            return G.FORM;
        }
        if (G.state == G.FORM) {
            if (G.formLoc == null || G.roundNum - G.buildKingSince > 60) {
                G.formIgnoreUntil = G.roundNum + 100;
            } else {
                return G.FORM;
            }
        }

        // (6) Cat: GST's r1700 entry — any cat sighting enters cat micro.
        if (G.nearestCat != null && G.roundNum >= 1700) return G.CAT;

        // (7) Default -> MARCH (the blob).
        return G.MARCH;
    }

    /** Is there a sensed or freshly-heard enemy we can actually reach? */
    public static boolean hasReachableEnemy() throws GameActionException {
        if (G.nearestEnemy != null) {
            if (Nav.canReachEnemyInMoves(G.nearestEnemy.location, 3)) return true;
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

    /** Shared fight target: sensed enemy, else heard enemy, else known enemy king. */
    public static MapLocation fightTarget() {
        if (G.teamEnemyLoc != null) return G.teamEnemyLoc;
        if (Micro.heardEnemyLoc != null && G.roundNum - Micro.heardEnemyRound <= 2)
            return Micro.heardEnemyLoc;
        if (G.enemyKingLoc != null) return G.enemyKingLoc;
        return null;
    }
}
