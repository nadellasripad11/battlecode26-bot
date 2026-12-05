package bossbot;

import battlecode.common.*;

/**
 * Baby-rat behaviour: thin layer over StateUpdater.decide() + Micro.
 * Turn order is spec §3.3, enforced here: 1. state decision (SOS/DEFEND
 * first) -> 2. rally/retreat check on GST team counts -> 3. micro (if in
 * combat) -> 4. cat flee (unless r>=1900) -> 5. behaviour for the state.
 * No combat before the state decision — ever (this ordering bug in v9
 * made rats fight alone instead of rallying to DEFEND).
 */
public class BabyRat {
    static int lastExplorePick = -1;

    public static void run() throws GameActionException {
        if (G.rc.isBeingCarried() || G.rc.isBeingThrown()) return;
        if (G.roundNum % 100 == 0 && G.myID % 5 == 0) {
            System.out.println("[RAT r" + G.roundNum + "] id=" + G.myID + " state=" + G.state
                + " raw=" + G.rc.getRawCheese() + " loc=" + G.myLoc
                + " king=" + G.nearestKingLoc() + " form=" + G.formLoc
                + " diff=" + G.teamDiff + " ratio=" + (int) (G.teamHealthRatio * 10)
                + " enemyD=" + G.nearestEnemyDist
                + " catD=" + G.nearestCatDist + " mines=" + G.mineCount + " sym=" + G.symmetry
                + " turns[micro=" + G.diagMicroTurns + " flee=" + G.diagFleeTurns
                + " nav=" + G.diagNavTurns + " goTo=" + G.diagGoToCalls
                + " moved=" + G.diagMoved + " blocked=" + G.diagBlockedTurns + "]");
        }

        // Carrying an enemy: the throw is the job. Micro handles it.
        if (G.rc.getCarrying() != null) {
            Micro.doMicro();
            return;
        }

        // 1. State decision (SOS/DEFEND first).
        G.updateTeamCounts();
        G.state = StateUpdater.decide();


        // Assembling a king: only fight when an enemy is adjacent or a cat
        // is right on top of us, or the ring never fills.
        boolean assembling = G.state == G.BUILD_KING && G.formLoc != null &&
            G.myLoc.distanceSquaredTo(G.formLoc) <= 18;
        boolean foraging = G.state == G.EXPLORE || G.state == G.COLLECT;
        int microRange = assembling ? 2 : (foraging ? 20 : 9);
        int catMicroRange = assembling ? 8 : 17;

        // 2. Rally/retreat on GST team totals (replaces v9's per-rat rule).
        // Retreat = rally to the nearest king iff diff <= -2 or carrying
        // >= 40. Bold = close iff diff >= 2 or healthRatio > 2 or lone king.
        // Distressed king within 25 forces the whole squad bold. Even
        // fights (-1..+1) hold position and micro — no charging, no fleeing.
        if (G.nearestEnemy != null && !G.distressedKingNear() && G.shouldRetreat()) {
            MapLocation homeKing = G.nearestKingLoc();
            if (homeKing != null) { Nav.goTo(homeKing); return; }
        }

        // 3. Micro, gated by the reachability filter (Phase 2): unreachable
        // enemies are ignored entirely — no fighting through walls.
        boolean enemyInMicro = G.nearestEnemy != null && G.nearestEnemyDist <= microRange &&
            Nav.canReachEnemyInMoves(G.nearestEnemy.location, 3);
        boolean heardInMicro = G.nearestEnemy == null && Micro.heardEnemyLoc != null &&
            G.roundNum - Micro.heardEnemyRound <= 2 &&
            G.myLoc.distanceSquaredTo(Micro.heardEnemyLoc) <= 64 &&
            Nav.canReachEnemyInMoves(Micro.heardEnemyLoc, 3);
        boolean catInMicro = G.nearestCat != null && G.nearestCatDist <= catMicroRange;
        // M48 king-guard (cluster-safe): if an enemy is ADJACENT to our
        // nearest king, any rat within 9 of that king enters micro. The
        // fight is already at the king, so rats converge on the king
        // instead of dispersing — no chase, no collect, no form exit.
        // Targets the lecture disease (king bitten while 30 allies stand
        // by). Only fires for rats that SENSE the king-biter (sensedEnemies
        // is the rat's own vision), so it cannot drag distant rats in.
        // M50/M51 REVERTED (round 10): wider trigger (dist²≤4) + radius 12
        // cost benchbot wins (4→3→2 across M32/M48/M50+M51); pure M48 is
        // the base. Trigger dist² ≤ 2; guard radius 9 (dist² ≤ 81).
        MapLocation kingLoc = G.nearestKingLoc();
        boolean enemyOnKing = false;
        if (kingLoc != null) {
            for (RobotInfo e : G.sensedEnemies) {
                if (e.location.distanceSquaredTo(kingLoc) <= 2) { enemyOnKing = true; break; }
            }
        }
        boolean kingGuard = enemyOnKing && kingLoc != null &&
            G.myLoc.distanceSquaredTo(kingLoc) <= 81;
        // M5b: reserve foragers never enter micro — they are the income
        // floor, not fighters.
        if (!G.isReserveForager() && G.roundNum > G.microCooldownUntil && (enemyInMicro || heardInMicro || catInMicro || kingGuard)) {
            G.diagMicroTurns++;
            Micro.doMicro();
            return;
        }

        // M5b: reserve foragers flee from nearby enemies instead of fighting,
        // so the income floor survives the early clash.
        if (G.isReserveForager() && G.nearestEnemy != null && G.nearestEnemyDist <= 9) {
            Direction away = G.myLoc.directionTo(G.nearestEnemy.location).opposite();
            MapLocation flee = G.myLoc.add(away).add(away).add(away);
            flee = new MapLocation(Math.max(0, Math.min(G.mapW - 1, flee.x)),
                                   Math.max(0, Math.min(G.mapH - 1, flee.y)));
            Nav.goTo(flee);
            return;
        }

        // 4. Flee cats that are getting close (not while assembling).
        // M11: NEVER flee a cat while enemy rats are near — the fight
        // comes first, and fleeing cats mid-fight scatters the army
        // (the same dispersion that feeds the 1v2 bleed). After round
        // 1900 stop fleeing: cat damage is half the points score in
        // coop, and a rat eaten in the last 100 rounds costs nothing.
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
                return;
            }
        }

        // M7 fortress recall: after r1500, idle rats far from every king
        // go home so the army is WITH the kings when the mass arrives
        // (r1810: 18 babies alive, kings died anyway). Rats carrying
        // cheese, rats with cheese visible, assembling rats, and rats with
        // enemies sensed keep working.
        if (!assembling && G.roundNum >= 1500 && G.nearestEnemy == null &&
            G.rc.getRawCheese() == 0 && nearestCheese() == null) {
            MapLocation king = G.nearestKingLoc();
            if (king != null && G.myLoc.distanceSquaredTo(king) > 625) {
                Nav.goTo(king);
                return;
            }
        }

        // Defensive facing (food, Phase 4): end-of-turn facing covers the
        // most enemies, ratnap-direction override first. Replaces the old
        // face-nearest-enemy rule.
        if (G.nearestEnemy != null) Micro.faceDefensively();

        // M95 post-trade station transfer (round >= 300 only). A rat
        // already within transfer range (dist^2 <= 9) of a king, carrying
        // raw cheese, hands it over — then runs its normal state
        // behaviour. No trip, no state change, no movement or bite
        // displaced (micro above already returned when an enemy was in
        // bite range). The kill game ends at r245, so the r300 gate
        // cannot touch it by construction.
        if (G.roundNum >= 300) {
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
        }

        // 5. Behaviour for the decided state.
        G.diagNavTurns++;
        switch (G.state) {
            case G.BUILD_KING: runBuildKing(); break;
            case G.DEFEND: runDefend(); break;
            case G.RETURN: runReturn(); break;
            case G.COLLECT: runCollect(); break;
            case G.ATTACK: runAttack(); break;
            case G.CAT: runCat(); break;
            default: runExplore(); break;
        }

        // Baby-initiated formation (food): a rat meeting the formation
        // conditions with >3 allies squeaks BECOME_KING at its own location.
        maybeCallForKing();

        // IDEA #6 trap carpet (KEPT: +95 survival vs SPAARK Medium,
        // r260 -> r355). Pre-lay rat traps across the midfield before
        // first contact. Only early (r<150), only when rich (cheese>400),
        // cap 8 traps, only foraging rats out in the field.
        if (G.roundNum < 150 && G.rc.getGlobalCheese() > 400 &&
            G.rc.getNumberRatTraps() < 8 && G.sensedEnemies.length == 0 &&
            G.sensedCats.length == 0 && G.rc.isActionReady() &&
            (G.state == G.EXPLORE || G.state == G.COLLECT) && !assembling) {
            MapLocation king = G.nearestKingLoc();
            if (king == null || G.myLoc.distanceSquaredTo(king) > 25) {
                for (int k = 0; k < 8; k++) {
                    MapLocation at = G.myLoc.add(G.DIRS[k]);
                    if (G.rc.canPlaceRatTrap(at)) { G.rc.placeRatTrap(at); break; }
                }
            }
        }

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

    /** Track repeated fleeing from the same unmoving cat (Phase 6 brick rule). */
    static void trackFleeCat() {
        MapLocation c = G.nearestCat.location;
        if (G.fleeCatLoc != null && G.fleeCatLoc.distanceSquaredTo(c) <= 4) {
            G.fleeCatTurns++;
        } else {
            G.fleeCatLoc = c;
            G.fleeCatTurns = 1;
        }
        if (G.fleeCatTurns >= 30 && G.brickedCatLoc == null) {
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
        if (G.roundNum < 100) return;
        if (G.sensedCats.length > 0) return;
        if (G.formLoc != null) return;
        if (G.sensedAllies.length <= 3) return;
        int kings = 0;
        for (int i = 0; i < 5; i++) if (G.kingLocs[i] != null) kings++;
        if (kings == 0) kings = 1;
        int knownMines = Math.max(G.mineCount, G.sharedMineCount);
        if (knownMines <= kings * 2) return;
        if (G.rc.getGlobalCheese() - 50 < (int) ((kings + 1.5) * 600)) return;
        Comms.squeakBecomeKing(G.myLoc);
        G.formLoc = G.myLoc;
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

    static void runExplore() throws GameActionException {
        tryPickUp();
        MapLocation cheese = nearestCheese();
        if (cheese != null) { Nav.goTo(cheese); return; }
        // M85: map-gated subset ring (r25–r125, even IDs, not Large).
        // M77/M84 proved the ring's GST gain is real but incompatible
        // with the kill ON THE SAME MAP: any pre-trade ring keeps the
        // fort dense (allies25 16–19) through the approach window, so
        // their king holds at range and its mass grinds us down (kill
        // lost r350/r349). The kill is a Large-map phenomenon, and
        // Large is uniquely 60 wide (MapSize, measured from replays:
        // Small 30, Medium 45, Large 60, Meow 50, ZeroDay 40) — so on
        // Large this block never runs and the bot is pure M32+M48.
        if (G.roundNum >= 25 && G.roundNum <= 125 && Math.abs(G.myID) % 2 == 0
                && G.mapW < 60) {
            MapLocation king = G.nearestKingLoc();
            if (king != null) {
                Direction d = G.DIRS[Math.abs(G.myID) % 8];
                int sx = Math.max(0, Math.min(G.mapW - 1, king.x + 2 * d.dx));
                int sy = Math.max(0, Math.min(G.mapH - 1, king.y + 2 * d.dy));
                Nav.goTo(new MapLocation(sx, sy));
                return;
            }
        }
        // spread across mines by id so rats don't all pile on one. Only
        // wander to a random frontier point when no mine is known yet.
        if (G.target == null || G.myLoc.distanceSquaredTo(G.target) <= 4 ||
            G.roundNum - lastExplorePick > 50) {
            G.target = (G.mineCount > 0)
                ? G.mines[Math.abs(G.myID) % G.mineCount]
                : pickExploreTarget();
            lastExplorePick = G.roundNum;
        }
        Nav.goTo(G.target);
    }

    static MapLocation pickExploreTarget() {
        int seed = G.myID * 7919 + G.roundNum * 31 + G.turnCount;
        seed = (seed ^ (seed >> 13)) * 1274126177;
        seed ^= seed >> 16;
        int rx = Math.abs(seed) % G.mapW;
        int ry = Math.abs(seed / 7 + 13) % G.mapH;
        if (G.symmetry != 0 && G.enemyKingLoc != null && G.roundNum >= 300 &&
            (Math.abs(seed) % 2 == 0)) {
            rx = (G.enemyKingLoc.x + rx) / 2;
            ry = (G.enemyKingLoc.y + ry) / 2;
        }
        return new MapLocation(rx, ry);
    }

    static void runCollect() throws GameActionException {
        MapLocation cheese = nearestCheese();
        if (cheese == null) { G.state = G.EXPLORE; runExplore(); return; }
        if (G.myLoc.isWithinDistanceSquared(cheese, 2)) {
            tryPickUp();
            if (G.rc.getRawCheese() < 100) {
                MapLocation more = nearestCheese();
                if (more != null && G.myLoc.isWithinDistanceSquared(more, 2)) return;
            }
        }
        Nav.goTo(cheese);
    }

    static void runReturn() throws GameActionException {
        if (G.rc.getRawCheese() < 100) tryPickUp();
        MapLocation king = G.nearestKingLoc();
        if (king == null) { G.state = G.EXPLORE; return; }
        if (G.myLoc.isWithinDistanceSquared(king, 9)) {
            MapLocation dest = king;
            if (G.nearestAllyKing != null) dest = G.nearestAllyKing.location;
            int raw = G.rc.getRawCheese();
            if (raw > 0 && G.rc.canTransferCheese(dest, raw)) {
                G.rc.transferCheese(dest, raw);
                G.state = G.EXPLORE;
                return;
            }
            Nav.goTo(king);
            return;
        }
        Nav.goTo(king);
    }

    /**
     * DEFEND: run to the INTERCEPT point, 2 steps from the king toward the
     * enemy, so the rush fights through the defender before it can bite
     * the king. No enemy sensed: fall back to the king. In range: micro.
     */
    static void runDefend() throws GameActionException {
        if (G.sosLoc == null) { G.state = G.EXPLORE; return; }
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
        } else {
            // Idle DEFEND rats stand still again (collect rotation reverted
            // round 7 — it broke the form/cluster that won M32's games).
        }
    }

    /**
     * ATTACK: converge on the SHARED target (sensed / heard / enemy king).
     * One rat's contact becomes a gang fight via the SQ_ENEMY rally squeak.
     * Never 1v1 by choice — the rally check above already sent lone
     * outnumbered rats home; this only runs when bold or even.
     */
    static void runAttack() throws GameActionException {
        MapLocation dest = StateUpdater.attackTarget();
        if (dest == null) { G.state = G.EXPLORE; return; }
        if (!G.squeakedThisTurn && G.turnCount % 3 == 0) {
            Comms.squeakEnemies(dest, null);
        }
        if (G.nearestEnemy != null && G.nearestEnemyDist <= 8) {
            Micro.doMicro();
            return;
        }
        Nav.goTo(dest);
    }

    /** CAT (r1700+): close with the cat to bite/trap it, or feed it a carried enemy. */
    static void runCat() throws GameActionException {
        if (G.nearestCat == null) { G.state = G.EXPLORE; return; }
        if (G.nearestCatDist <= 8) {
            Micro.doMicro();
            return;
        }
        Nav.goTo(G.nearestCat.location);
    }

    static void runBuildKing() throws GameActionException {
        if (G.formLoc == null) { G.state = G.EXPLORE; return; }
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
