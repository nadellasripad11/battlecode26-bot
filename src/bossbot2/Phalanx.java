package bossbot2;

import battlecode.common.*;

/**
 * The phalanx: rally-point selection (king side) + blob stations +
 * mine rotation. The rally point is a MINE the blob sits on — the blob
 * harvests accumulated cheese there, then rotates as a unit to the next
 * rested mine when the current one is dry. Own code; the rotation idea
 * is the fix for M73c's per-rat churn (whole-blob moves, conservative
 * dry trigger) and M76's starvation (the rally point IS the cheese
 * source, not the king).
 */
public class Phalanx {
    /** Rally max distance from the king (dist²): Small 144, else 225. */
    public static int rallyMaxDistSq() {
        return G.mapW < 60 ? 144 : 225;
    }

    /** Blob radius (tiles): 2 on Small, 3 elsewhere. */
    public static int blobRadius() {
        return G.mapW <= 30 ? 2 : 3;
    }

    /** Dry trigger: consecutive rounds with no cheese sensed within 6
     *  of the rally point before the king rotates the rally.
     *  Screen-16 S2 (10) REVERTED — net Small -106 vs s14 (sprint
     *  -117, SPAARK -23; GST ba +48 was the only gain): faster
     *  rotation did not fill the bank, it fragmented the blob onto
     *  false dries. Benchbot Medium ab still won (W r1700 by kill
     *  vs W r2000pts) but kings=1/form=null at r200-300 — the kill
     *  is a long-game shape flip, not S2-driven. Back to 20. */
    public static final int DRY_TRIGGER = 20;

    /**
     * King-side: pick the rally mine. Richest = nearest mine to the king
     * within rallyMaxDistSq, preferring the map-centre / enemy direction.
     * Score: -dist² to king + centre bias (mines closer to the centre
     * score higher) + freshness (a mine never used as rally scores
     * higher — rested mines have accumulated cheese).
     * Called by the king every 25 rounds or when the rally is dry.
     */
    public static MapLocation pickRallyMine(MapLocation kingLoc, MapLocation currentRally) {
        MapLocation centre = new MapLocation(G.mapW / 2, G.mapH / 2);
        MapLocation best = pickRallyMinePass(kingLoc, currentRally, centre, true);
        // Screen-4 fix (revert H2): the second pass (ignore threat) was
        // WRONG — it rotated the rally to the threatened [10,19] by r50,
        // marched the just-formed blob into GST's camped mine, split it
        // from the king (GST ab king HP 530 by r75, bitten alone), and
        // screen 4 went -435 vs old base (screen 3: +358). The threat
        // filter is the safe rule; the blob waits at the king until a
        // mine clears it, like screen 3.
        // Fallback: keep the current rally, or the nearest mine to the king.
        // Screen-7 fix (K1): if NO mine is known yet (opening), the rally
        // is the MAP CENTRE, not the king. MineDump proved the king does
        // NOT sit on a mine (Small: nearest mine [10,19] is d2=61, 7.8
        // tiles from the king; Medium: 16 tiles; Large: 9.1) — so G1's
        // rally-at-the-king had the blob harvesting the fringe of a mine
        // it couldn't reach (transA=0 through r100-125, the mine dry).
        // Marching the blob toward the centre discovers a mine on every
        // map (Small: [10,19] lies ON the king->centre line; Medium:
        // [22,26] is 2.2 tiles off it; Large: [24,34] is 2.8 off it) —
        // and the harvest-mine rule (Phalanx) diverts the blob onto the
        // first mine it discovers, as a unit. The king stays home.
        if (best == null) {
            if (currentRally != null) return currentRally;
            MapLocation nm = G.nearestMine();
            if (nm != null) return nm;
            return new MapLocation(G.mapW / 2, G.mapH / 2);
        }
        return best;
    }

    /** One scoring pass over known mines. skipThreatened=true skips
     *  mines with threatOf >= 3 (enemy camped on them). */
    static MapLocation pickRallyMinePass(MapLocation kingLoc, MapLocation currentRally,
                                         MapLocation centre, boolean skipThreatened) {
        MapLocation best = null;
        int bestScore = Integer.MIN_VALUE;
        for (int i = 0; i < G.mineCount; i++) {
            MapLocation m = G.mines[i];
            int dKing = kingLoc.distanceSquaredTo(m);
            if (dKing > rallyMaxDistSq()) continue;
            if (currentRally != null && m.equals(currentRally)) continue;
            if (skipThreatened && G.threatOf(m) >= 3) continue;
            int dCentre = m.distanceSquaredTo(centre);
            // Near the king is good (short shuttle); near the centre is
            // good (toward the enemy half); far from the current rally is
            // good (rested mine). Centre bias dominates: the blob must
            // face the enemy side.
            int score = -dKing - dCentre / 2 + (currentRally == null ? 0 : m.distanceSquaredTo(currentRally) / 4);
            if (score > bestScore) { bestScore = score; best = m; }
        }
        return best;
    }

    /**
     * King-side: is the current rally dry? True when no cheese has been
     * sensed within 6 tiles of the rally point for DRY_TRIGGER rounds.
     * The king tracks this with G.rallyDryTurns (updated in RatKing.run
     * from its own senses — the king sits near the rally cluster).
     */
    public static boolean rallyIsDry() {
        return G.rallyDryTurns >= DRY_TRIGGER;
    }

    /**
     * Baby-side: the harvest mine — the STICKY mine the blob is
     * currently harvesting (G.harvestMineLoc, maintained by
     * updateHarvestMine() once per rat-turn), else the nearest KNOWN
     * mine to the rally point (the opening fallback). The stickiness is
     * the screen-10 fix: the old rule (nearest known mine to the rally)
     * always returned the same mine ([10,19], nearest to the centre
     * probe), so the blob sat on one dry mine forever — GST ba screen
     * 10: transB=75 in 121 rounds, bank 2060->63, army intact at 16.
     * The rats were alive but collecting nothing.
     */
    public static MapLocation harvestMine() {
        if (G.harvestMineLoc != null) return G.harvestMineLoc;
        if (G.rallyLoc == null || G.mineCount == 0) return null;
        return nearestKnownMineTo(G.rallyLoc);
    }

    /** Nearest known mine to a location (null if none known). */
    static MapLocation nearestKnownMineTo(MapLocation loc) {
        MapLocation best = null;
        int bd = Integer.MAX_VALUE;
        for (int i = 0; i < G.mineCount; i++) {
            int d = loc.distanceSquaredTo(G.mines[i]);
            if (d < bd) { bd = d; best = G.mines[i]; }
        }
        return best;
    }

    /** Nearest known mine to a location, excluding one mine (the
     *  rotation target). Null if no other mine is known. */
    static MapLocation nextKnownMine(MapLocation from, MapLocation exclude) {
        MapLocation best = null;
        int bd = Integer.MAX_VALUE;
        for (int i = 0; i < G.mineCount; i++) {
            if (G.mines[i].equals(exclude)) continue;
            int d = from.distanceSquaredTo(G.mines[i]);
            if (d < bd) { bd = d; best = G.mines[i]; }
        }
        return best;
    }

    /**
     * Baby-side harvest-mine rotation (screen-10 fix, v11). Called ONCE
     * per rat-turn from BabyRat.run() — never from harvestMine() (which
     * is called several times a turn and must stay side-effect free).
     * The rat's harvest mine is sticky: it keeps it until it has been
     * dry — the rat is within 6 tiles of it, senses no enemy (so it is
     * harvesting, not fighting), and senses no cheese within 6 tiles of
     * it — for DRY_TRIGGER (20) consecutive rounds. Then it rotates to
     * the next-nearest known mine. All rats at the same mine see the
     * same dryness and rotate to the same next mine (the choice is a
     * deterministic function of the shared known-mine set), so the blob
     * moves as a unit. The 20-round threshold is the guard against a
     * false dry (cheese just outside this rat's 90-degree vision cone).
     * Screen-18 S4 (second rally mine) REVERTED — net Small -112 vs
     * s14 (GST +44 but SPAARK -72, sprint -80): the split ENGAGED
     * (GST ab babies10=9 at r50-100 — the blob was in two pieces) but
     * trans barely moved (75 total vs s14's ~55, vs GST's 700) and each
     * sub-blob lost alone to GST's 16 mass (king dead r119). Splitting
     * a losing mass loses twice. The §9/§11 queue is now EXHAUSTED.
     */
    public static void updateHarvestMine() {
        if (G.rallyLoc == null || G.mineCount == 0) return;
        if (G.harvestMineLoc == null) {
            G.harvestMineLoc = nearestKnownMineTo(G.rallyLoc);
            G.harvestDryRounds = 0;
            return;
        }
        boolean known = false;
        for (int i = 0; i < G.mineCount; i++)
            if (G.mines[i].equals(G.harvestMineLoc)) { known = true; break; }
        if (!known) {
            G.harvestMineLoc = nearestKnownMineTo(G.rallyLoc);
            G.harvestDryRounds = 0;
            return;
        }
        if (G.myLoc.distanceSquaredTo(G.harvestMineLoc) <= 36 &&
            G.nearestEnemy == null) {
            boolean anyCheese = false;
            for (MapInfo mi : G.sensedInfos) {
                if (mi.getCheeseAmount() > 0 &&
                    mi.getMapLocation().distanceSquaredTo(G.harvestMineLoc) <= 36) {
                    anyCheese = true;
                    break;
                }
            }
            if (!anyCheese) G.harvestDryRounds++;
            else G.harvestDryRounds = 0;
        }
        if (G.harvestDryRounds >= DRY_TRIGGER) {
            MapLocation next = nextKnownMine(G.harvestMineLoc, G.harvestMineLoc);
            if (next != null) {
                G.harvestMineLoc = next;
                G.harvestDryRounds = 0;
            } else {
                G.harvestDryRounds = 0;
            }
        }
    }

    /** The anchor for stations / cheese-seeking: harvest mine if known,
     *  else the rally point (probe). */
    public static MapLocation anchorLoc() {
        MapLocation h = harvestMine();
        return h != null ? h : G.rallyLoc;
    }

    /**
     * Baby-side: my station around the anchor point (harvest mine, else
     * rally probe). Stations are fixed offsets by id (G.stationDX/DY,
     * radius 2–3 disc). When the anchor is null (no rally heard yet),
     * fall back to the nearest known mine to the king — newborn rats
     * march there until the first rally squeak arrives.
     */
    public static MapLocation myStation() {
        MapLocation anchor = anchorLoc();
        if (anchor != null) {
            int x = Math.max(0, Math.min(G.mapW - 1, anchor.x + G.stationDX));
            int y = Math.max(0, Math.min(G.mapH - 1, anchor.y + G.stationDY));
            return new MapLocation(x, y);
        }
        MapLocation king = G.nearestKingLoc();
        if (king == null) return null;
        MapLocation m = null;
        int bd = 999999;
        for (int i = 0; i < G.mineCount; i++) {
            int d = king.distanceSquaredTo(G.mines[i]);
            if (d < bd) { bd = d; m = G.mines[i]; }
        }
        if (m == null) return king;
        int x = Math.max(0, Math.min(G.mapW - 1, m.x + G.stationDX));
        int y = Math.max(0, Math.min(G.mapH - 1, m.y + G.stationDY));
        return new MapLocation(x, y);
    }

    /**
     * Baby-side: is there cheese I can pick up from here? Adjacent
     * (dist² ≤ 2) cheese tiles, best amount first.
     */
    public static MapLocation adjacentCheese() {
        MapLocation best = null;
        int bestAmt = 0;
        for (MapInfo mi : G.sensedInfos) {
            int amt = mi.getCheeseAmount();
            if (amt <= 0) continue;
            MapLocation l = mi.getMapLocation();
            if (!G.myLoc.isWithinDistanceSquared(l, 2)) continue;
            if (amt > bestAmt) { bestAmt = amt; best = l; }
        }
        return best;
    }
}
