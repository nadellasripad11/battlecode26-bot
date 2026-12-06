package bossbot2;

import battlecode.common.*;

/**
 * Baby-rat behaviour: thin layer over StateUpdater.decide() + Micro.
 * Turn order: 1. state decision -> 2. rally/retreat check on GST team
 * counts -> 3. micro (if in combat) -> 4. cat flee (unless r>=1900) ->
 * 5. behaviour for the state -> 6. end-turn facing (C37 discipline).
 * No combat before the state decision — ever.
 */
public class BabyRat {
    static int lastExplorePick = -1;

    public static void run() throws GameActionException {
        if (G.rc.isBeingCarried() || G.rc.isBeingThrown()) return;
        // Screen-10 fix (v11): maintain the sticky harvest mine once
        // per turn, before the state decision (the state/anchor use it).
        Phalanx.updateHarvestMine();
        if (G.roundNum % 100 == 0 && G.myID % 5 == 0) {
            System.out.println("[RAT2 r" + G.roundNum + "] id=" + G.myID + " state=" + G.state
                + " raw=" + G.rc.getRawCheese() + " loc=" + G.myLoc
                + " king=" + G.nearestKingLoc() + " rally=" + G.rallyLoc
                + " diff=" + G.teamDiff + " ratio=" + (int) (G.teamHealthRatio * 10)
                + " enemyD=" + G.nearestEnemyDist
                + " catD=" + G.nearestCatDist + " mines=" + G.mineCount + " sym=" + G.symmetry
                + " turns[micro=" + G.diagMicroTurns + " flee=" + G.diagFleeTurns
                + " nav=" + G.diagNavTurns + " goTo=" + G.diagGoToCalls
                + " moved=" + G.diagMoved + " blocked=" + G.diagBlockedTurns + "]");
        }

        // Carrying a rat: an ENEMY goes to micro (throw logic); an ALLY
        // is a taxi fare — walk it home and drop it near the king.
        RobotInfo carried = G.rc.getCarrying();
        if (carried != null) {
            if (carried.getTeam() == G.myTeam) {
                MapLocation king = G.nearestKingLoc();
                if (king != null) {
                    if (G.myLoc.distanceSquaredTo(king) <= 25) {
                        Direction d = G.myLoc.directionTo(king);
                        if (d != Direction.CENTER && G.rc.canDropRat(d)) {
                            G.rc.dropRat(d);
                            G.ferrying = false;
                        }
                    }
                    Nav.goTo(king);
                }
                Micro.faceFightDirection();
                return;
            }
            Micro.doMicro();
            return;
        }

        // 1. State decision.
        G.updateTeamCounts();
        G.state = StateUpdater.decide();

        boolean assembling = G.state == G.FORM && G.formLoc != null &&
            G.myLoc.distanceSquaredTo(G.formLoc) <= 18;
        int microRange = assembling ? 2 : 20;
        int catMicroRange = assembling ? 8 : 17;

        // 2. Rally/retreat on GST team totals. Retreat = rally to the
        // nearest king iff diff <= -2 or carrying >= 40. Distressed king
        // within 25 forces the whole squad bold. Even fights hold and micro.
        if (G.nearestEnemy != null && !G.distressedKingNear() && G.shouldRetreat()) {
            MapLocation homeKing = G.nearestKingLoc();
            if (homeKing != null) { Nav.goTo(homeKing); Micro.faceFightDirection(); return; }
        }

        // 2b. King defence (screen-9 fix): the king is threatened (SOS
        // in the shared array) and this rat is within 12 tiles of it —
        // walk to the king and defend, even if this rat senses no enemy.
        // The old king-guard (step 3) only fired for rats that SENSED an
        // enemy adjacent to the king, but a rat at the mine [10,19] is 8
        // tiles from the king — outside its 5-tile vision — so the blob
        // never knew the king was under attack and the king died alone
        // (GST ab screens 8-9, HP 520 by r75). The SOS + sosLoc come
        // from the shared array, so no sensing is needed. When the rat
        // arrives it will sense the attackers and micro will engage.
        // Rats already adjacent to an enemy fight in place (step 3).
        // Screen-15 S1 (all-hands: drop the adjacent-enemy exception)
        // REVERTED — net Small -161 vs s14, SPAARK ab 166→140: the
        // walk-away rats died in transit / the mine was gifted, and the
        // king still died alone (babies25=0 at r125).
        if (G.sosActive && G.sosLoc != null &&
            G.myLoc.distanceSquaredTo(G.sosLoc) <= 144 &&
            !(G.nearestEnemy != null && G.nearestEnemyDist <= 2)) {
            // Screen-13 fix (Q1): only WALK rats that are still far
            // from the king (dist²>9). Before this, the 2b return
            // intercepted EVERY turn for an arrived rat: it stood next
            // to the king with an enemy 2-4 tiles away biting the king
            // and never fought — it just "walked to the king" on a tile
            // it was already on (screen-12 SPAARK ab: our babies
            // attacked twice in 93 rounds; the king did all 8 bites
            // r79-86 while 14 babies stood within 10 tiles). Arrived
            // rats now fall through to the step-3 micro check, where
            // kingGuard (enemy adjacent to the king, rat within 9) and
            // enemyInMicro fire. The walk itself is unchanged for rats
            // still on their way in.
            if (G.myLoc.distanceSquaredTo(G.sosLoc) > 9) {
                Nav.goTo(G.sosLoc);
                Micro.faceFightDirection();
                return;
            }
        }

        // 3. Micro, gated by the reachability filter: unreachable enemies
        // are ignored entirely — no fighting through walls.
        boolean enemyInMicro = G.nearestEnemy != null && G.nearestEnemyDist <= microRange &&
            Nav.canReachEnemyInMoves(G.nearestEnemy.location, 3);
        boolean heardInMicro = G.nearestEnemy == null && Micro.heardEnemyLoc != null &&
            G.roundNum - Micro.heardEnemyRound <= 2 &&
            G.myLoc.distanceSquaredTo(Micro.heardEnemyLoc) <= 64 &&
            Nav.canReachEnemyInMoves(Micro.heardEnemyLoc, 3);
        boolean catInMicro = G.nearestCat != null && G.nearestCatDist <= catMicroRange;
        // King-guard (M48 intent): if an enemy is ADJACENT to our nearest
        // king, any rat within 9 of that king enters micro — the fight is
        // already at the king, so rats converge on it.
        MapLocation kingLoc = G.nearestKingLoc();
        boolean enemyOnKing = false;
        if (kingLoc != null) {
            for (RobotInfo e : G.sensedEnemies) {
                if (e.location.distanceSquaredTo(kingLoc) <= 2) { enemyOnKing = true; break; }
            }
        }
        boolean kingGuard = enemyOnKing && kingLoc != null &&
            G.myLoc.distanceSquaredTo(kingLoc) <= 81;
        if (G.roundNum > G.microCooldownUntil && (enemyInMicro || heardInMicro || catInMicro || kingGuard)) {
            G.diagMicroTurns++;
            Micro.doMicro();
            return;
        }

        // 4. Flee cats that are getting close (not while assembling).
        // Never flee a cat while enemy rats are near — the fight comes
        // first. After round 1900 stop fleeing (cat damage is points).
        if (!assembling && G.nearestCat != null && G.nearestCatDist <= 25 && G.roundNum < 1900 &&
            !(G.nearestEnemy != null && G.nearestEnemyDist <= 25)) {
            if (G.brickedCatLoc == null ||
                G.myLoc.distanceSquaredTo(G.brickedCatLoc) > 16) {
                G.diagFleeTurns++;
                trackFleeCat();
                Direction away = G.myLoc.directionTo(G.nearestCat.location).opposite();
                MapLocation flee = G.myLoc.add(away).add(away).add(away);
                flee = new MapLocation(Math.max(0, Math.min(G.mapW - 1, flee.x)),
                                       Math.max(0, Math.min(G.mapH - 1, flee.y)));
                Nav.goTo(flee);
                Micro.faceFightDirection();
                return;
            }
        }

        // 5. Station transfer (M95 as a core rule, no r300 gate): a rat
        // already within transfer range (dist² <= 9) of a king, carrying
        // raw cheese, hands it over — then runs its normal behaviour.
        // No trip, no state change, no movement or bite displaced.
        int m95raw = G.rc.getRawCheese();
        if (m95raw > 0) {
            MapLocation m95king = G.nearestKingLoc();
            if (m95king != null && G.myLoc.distanceSquaredTo(m95king) <= 9) {
                MapLocation m95dest = (G.nearestAllyKing != null)
                    ? G.nearestAllyKing.location : m95king;
                if (G.rc.canTransferCheese(m95dest, m95raw)) {
                    G.rc.transferCheese(m95dest, m95raw);
                }
            }
        }

        // 6. Behaviour for the decided state.
        G.diagNavTurns++;
        switch (G.state) {
            case G.FORM: runForm(); break;
            case G.DEFEND: runDefend(); break;
            case G.RETURN: runReturn(); break;
            case G.FIGHT: runFight(); break;
            case G.CAT: runCat(); break;
            default: runMarch(); break;
        }

        // 7. End-turn facing (C37 discipline) — every behaviour ends
        // facing the fight. This runs after the behaviour's movement.
        Micro.faceFightDirection();

        // Baby-initiated formation (food): a rat meeting the formation
        // conditions with >3 allies squeaks BECOME_KING at its location.
        maybeCallForKing();

        // Report info to the king when allies are nearby to hear us.
        if (!G.squeakedThisTurn && G.sensedAllies.length > 0 &&
            G.sensedEnemies.length == 0 && G.sensedCats.length == 0) {
            if (G.symmetry != 0) {
                int shared = G.rc.readSharedArray(Comms.S_SYMMETRY);
                if (shared == 0) { Comms.squeakSymmetry(); return; }
            }
            for (int i = 0; i < G.mineCount; i++) {
                if (!sharedHasMine(G.mines[i])) { Comms.squeakMine(G.mines[i]); return; }
            }
        }
    }

    /** Track repeated fleeing from the same unmoving cat (brick rule):
     *  after 30 flees from the same ~spot, mark the cat bricked so the
     *  economy stops fleeing from a cat that never moves. */
    static MapLocation fleeCatLoc = null;
    static int fleeCatTurns = 0;

    static void trackFleeCat() {
        MapLocation c = G.nearestCat.location;
        if (fleeCatLoc != null && fleeCatLoc.distanceSquaredTo(c) <= 4) {
            fleeCatTurns++;
        } else {
            fleeCatLoc = c;
            fleeCatTurns = 1;
        }
        if (fleeCatTurns >= 30 && G.brickedCatLoc == null) {
            G.brickedCatLoc = c;
            for (int dx = -2; dx <= 1; dx++)
                for (int dy = -2; dy <= 1; dy++) {
                    int x = c.x + dx, y = c.y + dy;
                    if (G.onMap(x, y)) G.tile[x][y] = 2;
                }
            System.out.println("[BRICKED-CAT r" + G.roundNum + "] " + c);
        }
    }

    static void maybeCallForKing() throws GameActionException {
        // Screen-4 fix: baby-initiated formation DISABLED. In sprint ab
        // screen 4 it fired at ~r100 (bank ~1880, gate cheese>=1550
        // open because the spawn gate had closed at 16 rats) and formed
        // a 2nd king at the forward rally mine [10,21] — which died by
        // r200, after doubling the spawn drain (two kings spawning:
        // bank 835 -> 83 in 25 rounds) and wasting the assembly. The
        // 2nd king is a late-game consequence of a winning economy, not
        // an opening lever (M60). Formation now only via the king's
        // economic gate in RatKing.manageFormation (ratCost > 64.8).
        return;
    }

    static boolean sharedHasMine(MapLocation m) throws GameActionException {
        int mc = G.rc.readSharedArray(Comms.S_MINE_COUNT);
        int enc = Comms.encodeLoc(m);
        for (int i = 0; i < mc; i++)
            if (G.rc.readSharedArray(Comms.S_MINES + i) == enc) return true;
        return false;
    }

    /** Best visible cheese tile (amount beats distance). */
    static MapLocation nearestCheese() {
        MapLocation best = null;
        int bestScore = -1;
        for (MapInfo mi : G.sensedInfos) {
            int amt = mi.getCheeseAmount();
            if (amt <= 0) continue;
            MapLocation l = mi.getMapLocation();
            int d = G.myLoc.distanceSquaredTo(l);
            int score = amt * 100 - d;
            if (score > bestScore) { bestScore = score; best = l; }
        }
        return best;
    }

    static boolean cheeseWithin(int distSq) {
        for (MapInfo mi : G.sensedInfos) {
            if (mi.getCheeseAmount() > 0 &&
                G.myLoc.distanceSquaredTo(mi.getMapLocation()) <= distSq) return true;
        }
        return false;
    }

    /** Pick up cheese from the best adjacent tile (or our own tile). */
    static void tryPickUp() throws GameActionException {
        if (!G.rc.isActionReady()) return;
        int raw = G.rc.getRawCheese();
        if (raw >= 100) return;
        MapLocation best = null;
        int bestAmt = 0;
        for (MapInfo mi : G.sensedInfos) {
            int amt = mi.getCheeseAmount();
            if (amt <= 0) continue;
            MapLocation l = mi.getMapLocation();
            if (!G.myLoc.isWithinDistanceSquared(l, 2)) continue;
            if (amt > bestAmt) { bestAmt = amt; best = l; }
        }
        if (best != null && G.rc.canPickUpCheese(best)) {
            int take = Math.min(bestAmt, 100 - raw);
            if (take > 0) G.rc.pickUpCheese(best, take);
        }
    }

    /**
     * MARCH (the phalanx default): go to my station around the anchor
     * (harvest mine, else rally probe); pick up adjacent cheese on the
     * way / at the station. If cheese is visible within the blob's
     * footprint (6 tiles of the anchor), step to it (it is still inside
     * the blob — the anchor IS a mine, or the probe the blob is marching
     * on). If no anchor is known yet, fall back to the nearest mine to
     * the king.
     */
    static void runMarch() throws GameActionException {
        tryPickUp();
        MapLocation anchor = Phalanx.anchorLoc();
        MapLocation cheese = nearestCheese();
        if (cheese != null && anchor != null &&
            cheese.distanceSquaredTo(anchor) <= 36) {
            Nav.goTo(cheese);
            return;
        }
        MapLocation station = Phalanx.myStation();
        if (station != null) {
            // At the station with no cheese in reach: hold position and
            // pick up anything adjacent next turn. Do NOT wander to a
            // far mine alone — the blob stays together.
            if (G.myLoc.distanceSquaredTo(station) <= 2) {
                tryPickUp();
                return;
            }
            Nav.goTo(station);
            return;
        }
        // No rally, no mine: explore toward the centre (the enemy half).
        MapLocation centre = new MapLocation(G.mapW / 2, G.mapH / 2);
        Nav.goTo(centre);
    }

    /**
     * RETURN (GST shuttle): go to the nearest king; transfer on arrival.
     * Taxi (GST): a rat with raw <= 40, far from the king, that senses
     * an ally carrying >= 100 cheese may ferry that ally home.
     */
    static void runReturn() throws GameActionException {
        if (G.rc.getRawCheese() < 100) tryPickUp();
        MapLocation king = G.nearestKingLoc();
        if (king == null) { G.state = G.MARCH; return; }
        int dist = G.myLoc.distanceSquaredTo(king);
        if (dist <= 9) {
            MapLocation dest = king;
            if (G.nearestAllyKing != null) dest = G.nearestAllyKing.location;
            int raw = G.rc.getRawCheese();
            if (raw > 0 && G.rc.canTransferCheese(dest, raw)) {
                G.rc.transferCheese(dest, raw);
                G.state = G.MARCH;
                return;
            }
            Nav.goTo(king);
            return;
        }
        // Taxi: ferry a rich ally home when far from the king. The
        // walking-home + drop is handled by the carrying branch at the
        // top of run() (an ally fare never goes through micro's throw).
        if (!G.ferrying && G.rc.getRawCheese() <= 40 && dist > 35 && G.rc.isActionReady()) {
            for (RobotInfo a : G.sensedAllies) {
                if (a.type == UnitType.BABY_RAT && a.cheeseAmount >= 100 &&
                    G.myLoc.isAdjacentTo(a.location) && G.rc.canCarryRat(a.location)) {
                    G.rc.carryRat(a.location);
                    G.ferrying = true;
                    break;
                }
            }
        }
        Nav.goTo(king);
    }

    /** DEFEND: run to the intercept point, 2 steps from the king toward
     *  the threat, so the rush fights through the defender first. */
    static void runDefend() throws GameActionException {
        if (G.sosLoc == null) { G.state = G.MARCH; return; }
        // Screen-14 fix (R1): collect while defending — grab adjacent
        // cheese when no enemy is adjacent (never displaces a bite).
        if (G.nearestEnemy == null || G.nearestEnemyDist > 2) tryPickUp();
        MapLocation dest = G.sosLoc;
        MapLocation threat = G.nearestEnemy != null ? G.nearestEnemy.location
            : (G.avgEnemyLoc != null ? G.avgEnemyLoc : null);
        if (threat != null) {
            Direction d = G.sosLoc.directionTo(threat);
            int ix = Math.max(0, Math.min(G.mapW - 1, G.sosLoc.x + 2 * d.dx));
            int iy = Math.max(0, Math.min(G.mapH - 1, G.sosLoc.y + 2 * d.dy));
            dest = new MapLocation(ix, iy);
        }
        if (G.myLoc.distanceSquaredTo(dest) > 9) {
            Nav.goTo(dest);
        } else if (G.nearestEnemy != null) {
            Micro.doMicro();
        }
        // Else: hold the intercept point. Do NOT idle-collect (the M47
        // lesson: rotation breaks the cluster that wins games).
    }

    /** FIGHT: converge on the SHARED target (sensed / heard / enemy king)
     *  and micro when in range. One rat's contact becomes a gang fight
     *  via the SQ_ENEMY rally squeak. */
    static void runFight() throws GameActionException {
        MapLocation dest = StateUpdater.fightTarget();
        if (dest == null) { G.state = G.MARCH; return; }
        // Screen-14 fix (R1): collect while fighting — grab adjacent
        // cheese when no enemy is adjacent (never displaces a bite).
        if (G.nearestEnemy == null || G.nearestEnemyDist > 2) tryPickUp();
        if (!G.squeakedThisTurn && G.turnCount % 3 == 0) {
            Comms.squeakEnemies(dest, null);
        }
        if (G.nearestEnemy != null && G.nearestEnemyDist <= 8) {
            Micro.doMicro();
            return;
        }
        Nav.goTo(dest);
    }

    /** CAT (r1700+): close with the cat to bite/trap it. */
    static void runCat() throws GameActionException {
        if (G.nearestCat == null) { G.state = G.MARCH; return; }
        if (G.nearestCatDist <= 8) {
            Micro.doMicro();
            return;
        }
        Nav.goTo(G.nearestCat.location);
    }

    /** FORM: assemble at formLoc; centre rat upgrades when 7+ allies
     *  are in the 3x3. */
    static void runForm() throws GameActionException {
        if (G.formLoc == null) { G.state = G.MARCH; return; }
        if (!G.squeakedThisTurn && G.turnCount % 5 == 0) Comms.squeakBecomeKing(G.formLoc);
        if (G.myLoc.equals(G.formLoc)) {
            if (G.rc.canBecomeRatKing()) {
                try {
                    G.rc.becomeRatKing();
                } catch (GameActionException e) {
                    System.out.println("[BECOME-FAIL r" + G.roundNum + "] id=" + G.myID
                        + " " + e.getType() + " " + e.getMessage());
                }
                return;
            }
            return;
        }
        if (G.myLoc.distanceSquaredTo(G.formLoc) <= 2) return;
        boolean centreOccupied = false;
        for (RobotInfo r : G.sensedAllies)
            if (r.location.equals(G.formLoc)) { centreOccupied = true; break; }
        int d = G.myLoc.distanceSquaredTo(G.formLoc);
        if (!centreOccupied) { Nav.goTo(G.formLoc); return; }
        if (d <= 18) {
            MapLocation slot = pickFormSlot();
            if (slot != null) { Nav.goTo(slot); return; }
            return;
        }
        Nav.goTo(G.formLoc);
    }

    /** Nearest ring tile around the form point not occupied by a sensed ally. */
    static MapLocation pickFormSlot() {
        MapLocation best = null;
        int bestD = Integer.MAX_VALUE;
        for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) {
            if (dx == 0 && dy == 0) continue;
            int x = G.formLoc.x + dx, y = G.formLoc.y + dy;
            if (!G.onMap(x, y)) continue;
            if (G.tile[x][y] == 2) continue;
            MapLocation t = new MapLocation(x, y);
            boolean occupied = false;
            for (RobotInfo r : G.sensedAllies)
                if (r.location.equals(t)) { occupied = true; break; }
            if (occupied) continue;
            int dist = G.myLoc.distanceSquaredTo(t);
            if (dist < bestD) { bestD = dist; best = t; }
        }
        return best;
    }
}
