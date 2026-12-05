package bossbot2;

import battlecode.common.*;

/**
 * Rat-king behaviour: stay-home anchor, GST cost-gated spawn, distress
 * SOS + heartbeat, rally publishing (phalanx), economic formation,
 * collect, traps, kite. Own code; spawn numbers cited from GST's
 * RKHeadquarter (80 / 36-40 / 2000 / 667 / even rounds).
 */
public class RatKing {
    static int[] aliveStale = new int[5];
    static int prevAliveBits = -1;
    static int formSetRound = -1;
    static int kingsAtFormSet = 1;
    static int formCooldownUntil = -1;
    static boolean initialized = false;
    static int massNearKing = 0;
    static int alliesNear10 = 0;
    static int babiesNear25 = 0;
    static MapLocation armyCentroid = null;
    /** Current rally mine (king-side truth; babies hear it by squeak). */
    static MapLocation myRally = null;
    static int lastRallyPickRound = -1;

    public static void run() throws GameActionException {
        if (G.roundNum % 100 == 0) {
            System.out.println("[KING2 r" + G.roundNum + "] cheese=" + G.rc.getGlobalCheese()
                + " hp=" + G.rc.getHealth()
                + " ratCost=" + G.rc.getCurrentRatCost() + " kings=" + countKings()
                + " form=" + G.formLoc + " rally=" + myRally + " loc=" + G.myLoc
                + " catD=" + G.nearestCatDist + " enemyD=" + G.nearestEnemyDist);
        }
        if (!initialized) {
            initialized = true;
            Comms.claimKingIndex();
            Comms.writeStartKingPos();
        }
        Comms.writeKingPos();
        Comms.toggleAliveBit();
        Comms.kingListen();
        cleanupDeadKings();

        // ---- hair-trigger SOS (food): ANY sensed enemy or cat within 16.
        boolean threatened = (G.nearestEnemy != null && G.nearestEnemyDist <= 256) ||
            (G.nearestCat != null && G.nearestCatDist <= 256);
        Comms.setSOS(threatened);
        if (threatened) {
            MapLocation ae = G.nearestEnemy != null ? G.nearestEnemy.location
                : (G.nearestCat != null ? G.nearestCat.location : null);
            if (ae != null) Comms.writeAvgEnemy(ae);
        }

        // ---- enemy mass near the king (for the anchor + spawn gate) ----
        int massNear = 0;
        for (RobotInfo e : G.sensedEnemies) {
            if ((e.type == UnitType.BABY_RAT || e.type == UnitType.RAT_KING)
                    && G.myLoc.distanceSquaredTo(e.location) <= 625) massNear++;
        }
        massNearKing = massNear;

        int a10 = 0, b25 = 0, cx = 0, cy = 0, n = 0;
        for (RobotInfo a : G.sensedAllies) {
            if (a.type == UnitType.BABY_RAT) {
                int d = G.myLoc.distanceSquaredTo(a.location);
                if (d <= 100) a10++;
                if (d <= 625) b25++;
                cx += a.location.x; cy += a.location.y; n++;
            }
        }
        alliesNear10 = a10;
        babiesNear25 = b25;
        armyCentroid = n > 0 ? new MapLocation(cx / n, cy / n) : null;

        if (G.roundNum % 25 == 0) {
            System.out.println("[FORT2 r" + G.roundNum + "] king=" + G.myLoc
                + " hp=" + G.rc.getHealth() + " cheese=" + G.rc.getGlobalCheese()
                + " enemyD=" + (G.nearestEnemyDist == 999999 ? -1 : (int) Math.sqrt(G.nearestEnemyDist))
                + " mass25=" + massNear
                + " babies10=" + alliesNear10 + " babies25=" + babiesNear25
                + " rally=" + myRally + " dry=" + G.rallyDryTurns);
        }

        // ---- rally: pick / rotate the phalanx rally mine ----
        updateRally();
        // Screen-1 fix: publish the rally in the shared array every
        // turn (the 4-tile squeak alone never reached the blob).
        Comms.writeRally(myRally);

        // ---- defence: bite adjacent enemies first ----
        boolean acted = false;
        if (!acted && G.nearestEnemy != null && G.nearestEnemyDist <= 8) {
            if (G.rc.isActionReady() && G.rc.canAttack(G.nearestEnemy.location)) {
                G.rc.attack(G.nearestEnemy.location);
                acted = true;
            }
        }

        collectCheese();

        // ---- cat trap: cooperation only, cat closing on the king ----
        if (!acted && G.rc.isCooperation() && G.nearestCat != null && G.nearestCatDist <= 25 &&
            G.rc.getNumberCatTraps() < 10 && G.rc.getGlobalCheese() > 150) {
            Direction toward = G.myLoc.directionTo(G.nearestCat.location);
            if (placeTrap2Out(toward, false)) acted = true;
        }

        // ---- defensive rat trap when enemies press the king (M12: only
        // when an enemy is within 8 tiles before r150) ----
        if (!acted && G.nearestEnemy != null && G.nearestEnemyDist <= 25 &&
            (G.nearestEnemyDist <= 8 || G.roundNum >= 150) &&
            G.rc.getNumberRatTraps() < 25 && G.rc.getGlobalCheese() > 100) {
            Direction toward = G.myLoc.directionTo(G.nearestEnemy.location);
            if (placeTrap2Out(toward, true)) acted = true;
        }

        manageFormation();

        if (!acted && G.rc.isActionReady()) trySpawn();

        moveKing();
        collectCheese();
    }

    /** Screen-5 fix (I1): no rally rotation before round 100. Screen 3
     *  (rally stayed at the king until ~r125) went +358 vs the old base;
     *  screens 4/5 (rally rotated to the forward [10,19] by r50 — the
     *  early army dried the king's mine fast, and the threat filter is
     *  blind at range: the king's 5-tile vision cannot see enemies 8
     *  tiles out, so threatOf([10,19]) is 0 and the first pass picks it)
     *  went -435/-245, the blob marching out understrength and dying in
     *  the field while the king was sieged alone. The blob stays at the
     *  king's mine (harvesting its regenerating cheese) until r100,
     *  then rotates as a full 16-rat unit. */
    static boolean mayRotate() {
        return G.roundNum >= 100;
    }

    /** Rally upkeep: pick the first rally, re-pick every 25 rounds or
     *  when dry; squeak it every 10 rounds so the blob hears it. */
    static void updateRally() throws GameActionException {
        // Dry tracking: no cheese sensed within 6 of the rally point.
        if (myRally != null) {
            boolean cheeseNearRally = false;
            for (MapInfo mi : G.sensedInfos) {
                if (mi.getCheeseAmount() > 0 &&
                    mi.getMapLocation().distanceSquaredTo(myRally) <= 36) {
                    cheeseNearRally = true;
                    break;
                }
            }
            // The king may not sense the rally mine itself (it is up to
            // 15 tiles away); only count dry rounds when the rally is
            // within the king's own vision.
            if (G.myLoc.distanceSquaredTo(myRally) <= 25) {
                if (cheeseNearRally) G.rallyDryTurns = 0;
                else G.rallyDryTurns++;
            } else {
                // Out of vision: rotate on the 25-round clock only.
                G.rallyDryTurns = 0;
            }
        }
        // Screen-6 fix (J1): rotation requires a SAFE king — no enemy
        // or cat within 16 tiles (the king's own SOS threshold). In GST
        // ab screen 6 the rally rotated to [10,19] at r100 while GST's
        // rats were already pressing the king (enemyD=4): the blob
        // marched away, the king was sieged alone (HP 600→558→206 by
        // r175) and the army died at the forward mine (babiesA 14→4→0
        // r125-175, transA 20 total). The blob stays home and defends
        // while the king is threatened; it rotates only once the siege
        // breaks. (The transA=0 fort-phase economy — the blob collects
        // nothing at a dry rally — is the next issue, not this one: the
        // bank survives on the opening 2500 until r100, and the rotation
        // is what kills the game, not the idle.)
        boolean kingSafe = (G.nearestEnemy == null || G.nearestEnemyDist > 256) &&
            (G.nearestCat == null || G.nearestCatDist > 256);
        // Screen-12 fix (P1): adopt the first sensed mine as the rally
        // IMMEDIATELY. Before this the rally stayed the centre probe
        // until the 25-round clock even after the king sensed a mine
        // (set #6: rally=[15,15] through r100, the king never learned
        // [10,19]) — so L1 (king flees toward the rally) never fired
        // when it mattered and the king never learned the mine the blob
        // was harvesting. The blob is already marching to that mine via
        // the harvest rule, so adopting it moves nothing — it just
        // aligns the king's rally with the blob's anchor.
        boolean rallyIsMine = false;
        if (myRally != null)
            for (int i = 0; i < G.mineCount; i++)
                if (G.mines[i].equals(myRally)) { rallyIsMine = true; break; }
        boolean needPick = myRally == null ||
            (!rallyIsMine && G.mineCount > 0) ||
            (mayRotate() && kingSafe && ((G.roundNum - lastRallyPickRound >= 25) ||
            Phalanx.rallyIsDry()));
        if (needPick) {
            MapLocation next = Phalanx.pickRallyMine(G.myLoc, myRally);
            if (next != null) {
                myRally = next;
                G.rallyLoc = next;
                G.rallyRound = G.roundNum;
                G.rallyDryTurns = 0;
                lastRallyPickRound = G.roundNum;
            }
        }
        // Squeak the rally every 10 rounds (heard within 4 tiles — the
        // blob's stations are near the king, and newborn rats spawn at
        // the king, so the rally propagates outward rat-to-rat... no:
        // babies do NOT resqueak the rally (one squeak per turn is
        // precious). The king's own squeak reaches rats within 4 tiles;
        // rats farther out hold the last rally they heard. The rally
        // moves slowly, so staleness is bounded.
        if (myRally != null && G.roundNum % 10 == 0) {
            Comms.squeakRally(myRally);
        }
    }

    static void collectCheese() throws GameActionException {
        for (MapInfo mi : G.sensedInfos) {
            if (mi.getCheeseAmount() > 0 && G.rc.canPickUpCheese(mi.getMapLocation())) {
                G.rc.pickUpCheese(mi.getMapLocation());
            }
        }
    }

    static void cleanupDeadKings() throws GameActionException {
        int alive = G.rc.readSharedArray(Comms.S_ALIVE);
        if (prevAliveBits < 0) { prevAliveBits = alive; return; }
        for (int i = 0; i < 5; i++) {
            int bit = (alive >> i) & 1;
            int prev = (prevAliveBits >> i) & 1;
            if (bit == prev) aliveStale[i]++;
            else aliveStale[i] = 0;
            if (aliveStale[i] >= 3 && G.kingLocs[i] != null && i != G.myKingIndex) {
                Comms.clearDeadKing(i);
                aliveStale[i] = 0;
            }
        }
        prevAliveBits = alive;
    }

    static int countKings() {
        int n = 0;
        for (int i = 0; i < 5; i++) if (G.kingLocs[i] != null) n++;
        return n;
    }

    static MapLocation nearestOtherKing() {
        MapLocation best = null;
        int bd = 999999;
        for (int i = 0; i < 5; i++) {
            if (G.kingLocs[i] == null || i == G.myKingIndex) continue;
            if (G.kingLocs[i].equals(G.myLoc)) continue;
            int d = G.myLoc.distanceSquaredTo(G.kingLocs[i]);
            if (d < bd) { bd = d; best = G.kingLocs[i]; }
        }
        return best;
    }

    /**
     * Formation (GST economic trigger + food's gates): chief king only,
     * when ratCost > threshold x 1.8 (rats expensive = economy can afford
     * a king); mine far from kings, threat <= 60, >= 6 from any king.
     * Cap 2 kings (area <= 2500) / 3 (larger); no formation after r1200
     * with 2 kings. Assembly: food's logic (30-round timeout in
     * StateUpdater via buildKingSince).
     */
    static void manageFormation() throws GameActionException {
        int area = G.mapW * G.mapH;
        int maxKings = G.roundNum >= 1200
            ? (area > 2500 && G.rc.getGlobalCheese() > 3000 ? 3 : 2)
            : 5;
        int kings = countKings();
        if (G.formLoc != null) {
            if (kings > kingsAtFormSet || G.roundNum - formSetRound > 120) {
                Comms.writeFormLoc(null);
                formSetRound = -1;
                if (kings <= kingsAtFormSet) formCooldownUntil = G.roundNum + 100;
            }
            return;
        }
        if (G.roundNum < formCooldownUntil) return;
        if (kings >= maxKings) return;
        if (G.roundNum < 100) return;
        if (G.rc.getGlobalCheese() - 50 < (int) ((kings + 1.5) * 600)) return;
        int knownMines = Math.max(G.mineCount, G.sharedMineCount);
        if (knownMines <= kings * 2) return;
        // GST economic trigger: only form when rats are expensive.
        int costThreshold = (area <= 529) ? 36 : 40;
        if (G.rc.getCurrentRatCost() < (int) (costThreshold * 1.8)) return;
        if (G.mineCount == 0) return;
        MapLocation best = null;
        int bestScore = -1;
        for (int i = 0; i < G.mineCount; i++) {
            MapLocation m = G.mines[i];
            if (!clear3x3(m)) continue;
            int nearKing = 999999;
            for (int k = 0; k < 5; k++)
                if (G.kingLocs[k] != null)
                    nearKing = Math.min(nearKing, m.distanceSquaredTo(G.kingLocs[k]));
            if (nearKing < 36) continue;
            if (G.threatOf(m) > 60) continue;
            int score = 1000 - Math.min(1000, nearKing);
            if (G.enemyKingLoc != null)
                score += Math.min(400, m.distanceSquaredTo(G.enemyKingLoc));
            if (score > bestScore) { bestScore = score; best = m; }
        }
        if (best != null) {
            Comms.writeFormLoc(best);
            formSetRound = G.roundNum;
            kingsAtFormSet = kings;
        }
    }

    static boolean clear3x3(MapLocation c) {
        if (c.x <= 0 || c.y <= 0 || c.x >= G.mapW - 1 || c.y >= G.mapH - 1) return false;
        for (int dx = -1; dx <= 1; dx++)
            for (int dy = -1; dy <= 1; dy++) {
                int x = c.x + dx, y = c.y + dy;
                if (!G.onMap(x, y)) return false;
                if (G.tile[x][y] == 2) return false;
            }
        return true;
    }

    static boolean fleeScreen(Direction toward, boolean ratTrap) throws GameActionException {
        if (toward == Direction.CENTER) return false;
        boolean placed = false;
        if (G.rc.isActionReady()) {
            if (ratTrap) {
                if (G.rc.getNumberRatTraps() < 25 && G.rc.getGlobalCheese() > 100)
                    placed = placeTrap2Out(toward, true);
            } else {
                if (G.rc.getNumberCatTraps() < 10 && G.rc.getGlobalCheese() > 150)
                    placed = placeTrap2Out(toward, false);
            }
        }
        if (G.rc.isActionReady() && G.rc.getDirt() > 0) {
            MapLocation at = G.myLoc.add(toward).add(toward);
            if (G.rc.canPlaceDirt(at)) { G.rc.placeDirt(at); placed = true; }
        }
        return placed;
    }

    static boolean placeTrap2Out(Direction toward, boolean rat) throws GameActionException {
        Direction[] tries = {toward, toward.rotateLeft(), toward.rotateRight(),
            toward.rotateLeft().rotateLeft(), toward.rotateRight().rotateRight()};
        for (Direction d : tries) {
            MapLocation at = G.myLoc.add(d).add(d);
            if (rat ? G.rc.canPlaceRatTrap(at) : G.rc.canPlaceCatTrap(at)) {
                if (rat) G.rc.placeRatTrap(at); else G.rc.placeCatTrap(at);
                return true;
            }
        }
        return false;
    }

    /**
     * GST cost-gated spawn (NOT M2 count tiers): spawn when cheese >= 80
     * AND (ratCost <= 36/40 OR king in distress OR cheese >= 2000 after
     * r100 OR cheese >= 667 after r1900), even rounds only. Reserve:
     * never spend below 60 (150 once 8+ rats alive). Spawn direction:
     * best of the 8 ring tiles, weighted toward the rally point / map
     * centre, +mine bias after r150.
     */
    static void trySpawn() throws GameActionException {
        int cost = G.rc.getCurrentRatCost();
        int aliveRats = ((cost - 10) / 10) * 4;
        int cheese = G.rc.getGlobalCheese();
        int area = G.mapW * G.mapH;
        int costThreshold = (area <= 529) ? 36 : 40;
        boolean inDistress = G.sosActive;
        // Screen-1 fix: the bare distress clause let trySpawn fire
        // every even round of a siege at ANY bank, on top of the (now
        // removed) kite spawn — the bank bled to zero while newborns
        // died alone. Distress spawning now needs a deep bank
        // (cheese - cost >= 600); the cost clause below is the rebuild
        // path when the army is small.
        boolean gate = cheese >= 80 &&
            (cost <= costThreshold || (inDistress && cheese - cost >= 600) ||
             (cheese >= 2000 && G.roundNum > 100) ||
             (cheese >= 667 && G.roundNum > 1900));
        if (!gate) return;
        if (G.roundNum % 2 != 0 && G.turnCount > 5) return;
        int reserve = (aliveRats >= 8) ? 150 : 60;
        if (cheese - cost < reserve) return;

        Direction pref = null;
        // Screen-3 fix (H1): when the rally IS the king's own location
        // (G1 — blob forms at the king from round 1), directionTo(rally)
        // is CENTER, so all 8 spawn tries were the king's own tile and
        // canBuildRat failed every round — the army was ZERO at r25 in
        // both screen-3 GST games (GST: 16). Skip the rally preference
        // when it equals the king's tile and fall through to the
        // enemy/mine/centre chain (a real direction).
        if (myRally != null && !myRally.equals(G.myLoc)) pref = G.myLoc.directionTo(myRally);
        else if (G.nearestEnemy != null) pref = G.myLoc.directionTo(G.nearestEnemy.location);
        else {
            MapLocation mine = G.nearestMine();
            if (mine != null) pref = G.myLoc.directionTo(mine);
            else pref = G.myLoc.directionTo(new MapLocation(G.mapW / 2, G.mapH / 2));
        }
        Direction[] order = new Direction[8];
        order[0] = pref;
        order[1] = pref.rotateLeft();
        order[2] = pref.rotateRight();
        order[3] = pref.rotateLeft().rotateLeft();
        order[4] = pref.rotateRight().rotateRight();
        order[5] = pref.rotateLeft().rotateLeft().rotateLeft();
        order[6] = pref.rotateRight().rotateRight().rotateRight();
        order[7] = pref.opposite();
        for (Direction d : order) {
            MapLocation loc = G.myLoc.add(d).add(d);
            if (G.rc.canBuildRat(loc)) {
                G.rc.buildRat(loc);
                return;
            }
        }
    }

    /** Move: flee a cat perpendicular to its path; kite away from enemy
     *  rats; else stay home (M32 anchor — the king does NOT drift with
     *  the blob; it closes toward the blob centroid only if the blob is
     *  > 25 tiles away, which the rally cap prevents). */
    static void moveKing() throws GameActionException {
        if (!G.rc.isMovementReady()) return;
        if (G.nearestCat != null && G.nearestCatDist <= 36) {
            fleeScreen(G.myLoc.directionTo(G.nearestCat.location), false);
            Direction catDir = G.nearestCat.direction;
            Direction perpL = catDir.rotateLeft().rotateLeft();
            Direction perpR = catDir.rotateRight().rotateRight();
            MapLocation lLoc = G.myLoc.add(perpL);
            MapLocation rLoc = G.myLoc.add(perpR);
            int dL = lLoc.distanceSquaredTo(G.nearestCat.location);
            int dR = rLoc.distanceSquaredTo(G.nearestCat.location);
            Direction flee = dL > dR ? perpL : perpR;
            if (G.rc.canMove(flee)) {
                Nav.executeMove(flee);
                fleeScreen(G.myLoc.directionTo(G.nearestCat.location), false);
                return;
            }
            Direction away = G.myLoc.directionTo(G.nearestCat.location).opposite();
            if (G.rc.canMove(away)) {
                Nav.executeMove(away);
                fleeScreen(G.myLoc.directionTo(G.nearestCat.location), false);
                return;
            }
        }
        if (G.nearestEnemy != null && G.nearestEnemyDist <= 18) {
            Direction toEnemy = G.myLoc.directionTo(G.nearestEnemy.location);
            fleeScreen(toEnemy, true);
            // Screen-1 fix: NO emergency spawn here. The old kite branch
            // built a rat toward the enemy EVERY round of a siege (on
            // top of trySpawn's distress clause) — bank 2090 -> 1 by
            // r175 in the GST Small ab screen game, newborns dying
            // alone 2 tiles from the king. trySpawn is the only spawn
            // path now.
            // Screen-8 fix (L1): when threatened, the king flees TOWARD
            // the rally (the blob), not away from the enemy. In GST ab
            // screen 8 the king kited [4,24]->[2,27], AWAY from the blob
            // at [10,19] — the blob fell outside the 9-tile king-guard
            // radius, the king was sieged alone (HP 520 by r75) and the
            // army died at the mine (babiesA 17->0 by r125, transA 20).
            // The rally is a nearby mine (dist2<=144); the centre probe
            // is always farther (Small 15, Medium 20.6, Large 15.3 tiles)
            // so this never walks the king into the open. The king and
            // the blob converge on the threat and fight together.
            if (G.rallyLoc != null && G.myLoc.distanceSquaredTo(G.rallyLoc) <= 144) {
                Nav.goTo(G.rallyLoc);
                G.myLoc = G.rc.getLocation();
                fleeScreen(G.myLoc.directionTo(G.nearestEnemy.location), true);
                return;
            }
            Direction away = G.nearestEnemy.location.directionTo(G.myLoc);
            boolean kited = false;
            if (G.rc.canMove(away)) { Nav.executeMove(away); kited = true; }
            else if (G.rc.canMove(away.rotateLeft())) { Nav.executeMove(away.rotateLeft()); kited = true; }
            else if (G.rc.canMove(away.rotateRight())) { Nav.executeMove(away.rotateRight()); kited = true; }
            if (kited) {
                G.myLoc = G.rc.getLocation();
                fleeScreen(G.myLoc.directionTo(G.nearestEnemy.location), true);
                return;
            }
        }
        // Screen-12 fix (P1 — moving fortress): advance to the rally
        // mine WITH the blob when safe, and anchor on it (within 3
        // tiles). Set #6 proved the stay-home king dies alone: GST
        // reaches it at r43-50 while the blob is 8.6 tiles away at
        // [10,19]; the SOS pulls the blob off the mine, trans stays 0,
        // the king bites alone and dies r143. The king->centre line
        // passes through the first mine on every map, so marching the
        // rally line discovers it within a few rounds; once the king
        // senses it, updateRally adopts it (see above) and the king
        // anchors ON it with the blob around it: station transfer
        // (dist²<=9) fires constantly, SOS defence is the blob already
        // there, and the king learns mines firsthand. Only when safe
        // (no enemy/cat within 16) — if a threat is near but not
        // adjacent the king holds; the enemy branch above handles
        // adjacent threats (kite toward the rally, which is now the
        // mine). Do not advance onto the bare centre probe itself
        // (dRally<=2, not a mine) — hold there and wait for the
        // 25-round re-pick.
        if (myRally != null) {
            boolean safe = (G.nearestEnemy == null || G.nearestEnemyDist > 256) &&
                (G.nearestCat == null || G.nearestCatDist > 256);
            if (safe) {
                int dRally = G.myLoc.distanceSquaredTo(myRally);
                boolean rallyIsMine = false;
                for (int i = 0; i < G.mineCount; i++)
                    if (G.mines[i].equals(myRally)) { rallyIsMine = true; break; }
                if (dRally > 2 && (!rallyIsMine || dRally > 9)) {
                    Nav.goTo(myRally);
                    G.myLoc = G.rc.getLocation();
                    return;
                }
            }
        }
        // Anchor: close toward the blob centroid only if it is far.
        if (armyCentroid != null && G.myLoc.distanceSquaredTo(armyCentroid) > 625) {
            Nav.goTo(armyCentroid);
            return;
        }
        // Otherwise stay home. The king is an economy node on its mine,
        // not a wanderer.
    }
}
