import battlecode.schema.*;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.GZIPInputStream;

/**
 * CatHunt — do cats hunt? Full cat-behavior probe for miner round 17.
 *
 * Answers, from replay Turn data (step 1 = every round):
 *  Q1 Do cats chase rats? Per-cat path length vs net displacement,
 *     nearest-rat distance trend, fraction of moves that close on a rat.
 *  Q2 Do cats scratch kings? King HP drops correlated with cat adjacency;
 *     counts of CatScratch / CatPounce / CatFeed actions in the replay.
 *  Q3 Do cats kill our rats / threaten our king? Rat deaths (last-seen
 *     round) with min cat distance at last sighting; rounds with a cat
 *     within pounce range of a king or rat.
 *
 * Cats are team 0 robots. A cat is 2x2; Turn x,y is one corner.
 * Usage: java CatHunt <file.bc26> [more...]
 */
public class CatHunt {
    public static void main(String[] args) throws Exception {
        if (args.length == 0) { System.err.println("usage: CatHunt <file.bc26> [more...]"); System.exit(2); }
        boolean ok = true;
        for (String path : args) {
            try { hunt(path); } catch (Exception e) { System.err.println("FAIL " + path + ": " + e); e.printStackTrace(); ok = false; }
        }
        System.exit(ok ? 0 : 1);
    }

    static class Robot {
        int id, team, x, y, hp;
        boolean isKing, isCat;
    }

    static void hunt(String path) throws Exception {
        byte[] raw = Files.readAllBytes(Paths.get(path));
        byte[] data = raw;
        if (raw.length > 2 && raw[0] == (byte) 0x1f && raw[1] == (byte) 0x8b) {
            try (GZIPInputStream gz = new GZIPInputStream(new ByteArrayInputStream(raw));
                 ByteArrayOutputStream out = new ByteArrayOutputStream()) {
                byte[] buf = new byte[1 << 16]; int n;
                while ((n = gz.read(buf)) > 0) out.write(buf, 0, n);
                data = out.toByteArray();
            }
        }
        ByteBuffer bb = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
        GameWrapper gw = GameWrapper.getRootAsGameWrapper(bb);

        String teamA = "?", teamB = "?", map = "?";
        byte winner = -1;
        int totalRounds = -1;
        HashMap<Integer, Byte> teamById = new HashMap<>();
        HashSet<Integer> kingIds = new HashSet<>();
        ArrayList<Round> rounds = new ArrayList<>();
        // cat action counts
        int nPounce = 0, nScratch = 0, nFeed = 0;
        HashSet<Integer> feedTargetIds = new HashSet<>();
        for (int i = 0; i < gw.eventsLength(); i++) {
            EventWrapper ew = gw.events(i);
            byte t = ew.eType();
            if (t == Event.GameHeader) {
                GameHeader gh = (GameHeader) ew.e(new GameHeader());
                if (gh.teamsLength() >= 2) { teamA = gh.teams(0).packageName(); teamB = gh.teams(1).packageName(); }
            } else if (t == Event.MatchHeader) {
                MatchHeader mh = (MatchHeader) ew.e(new MatchHeader());
                map = mh.map().name();
                InitialBodyTable bodies = mh.map().initialBodies();
                for (int j = 0; j < bodies.spawnActionsLength(); j++) {
                    SpawnAction s = bodies.spawnActions(j);
                    teamById.put(s.id(), s.team());
                }
            } else if (t == Event.Round) {
                rounds.add((Round) ew.e(new Round()));
            } else if (t == Event.MatchFooter) {
                MatchFooter mf = (MatchFooter) ew.e(new MatchFooter());
                winner = mf.winner(); totalRounds = mf.totalRounds();
            }
        }
        if (rounds.isEmpty()) throw new IllegalStateException("no Round events");
        int lastId = rounds.get(rounds.size() - 1).roundId();
        if (totalRounds < 0) totalRounds = lastId;

        // Per-round snapshots
        // cat id -> list of (round,x,y,hp)
        HashMap<Integer, ArrayList<int[]>> catTrack = new HashMap<>();
        // king id -> list of (round,hp)
        HashMap<Integer, ArrayList<int[]>> kingTrack = new HashMap<>();
        // rat id -> lastSeen round, x, y, team
        HashMap<Integer, int[]> ratLast = new HashMap<>();
        HashSet<Integer> ratIdsEver = new HashSet<>();
        // per-round: min cat dist to any king, min cat dist to any rat, cat positions
        ArrayList<double[]> roundStats = new ArrayList<>(); // round, minCatKing, minCatRat, nCats, nRatsA, nRatsB
        // cat action details: round -> count
        int catDeaths = 0;
        HashSet<Integer> catIdsEver = new HashSet<>();
        HashMap<Integer, Integer> catLastHp = new HashMap<>();

        for (Round r : rounds) {
            int id = r.roundId();
            ArrayList<Robot> robots = new ArrayList<>();
            for (int ti = 0; ti < r.turnsLength(); ti++) {
                Turn turn = r.turns(ti);
                Robot rb = new Robot();
                rb.id = turn.robotId();
                rb.x = turn.x(); rb.y = turn.y();
                rb.hp = turn.health();
                Byte tm = teamById.get(rb.id);
                rb.team = (tm == null) ? 0 : tm;
                robots.add(rb);
                for (int ai = 0; ai < turn.actionsTypeLength(); ai++) {
                    byte at = turn.actionsType(ai);
                    if (at == Action.SpawnAction) {
                        SpawnAction s = PointsDump.StructActions.spawnAt(turn, ai);
                        teamById.put(s.id(), s.team());
                        if (rb.team == 0) rb.team = s.team();
                    } else if (at == Action.UpgradeToRatKing) {
                        kingIds.add(rb.id);
                    } else if (at == Action.CatPounce) {
                        nPounce++;
                    } else if (at == Action.CatScratch) {
                        nScratch++;
                    } else if (at == Action.CatFeed) {
                        nFeed++;
                        try {
                            CatFeed cf = new CatFeed().__assign(PointsDump.StructActions.actionTarget(turn, ai), PointsDump.StructActions.bb(turn));
                            feedTargetIds.add(cf.id());
                        } catch (Exception ignored) {}
                    }
                }
                if (rb.hp >= 500) kingIds.add(rb.id);
            }
            for (Robot rb : robots) if (kingIds.contains(rb.id)) rb.isKing = true;
            for (Robot rb : robots) if (rb.team == 0) rb.isCat = true;

            double minCatKing = 999, minCatRat = 999;
            int nCats = 0, nRatsA = 0, nRatsB = 0;
            ArrayList<Robot> cats = new ArrayList<>();
            ArrayList<Robot> rats = new ArrayList<>();
            ArrayList<Robot> kings = new ArrayList<>();
            for (Robot rb : robots) {
                if (rb.isCat) { cats.add(rb); nCats++; catIdsEver.add(rb.id); }
                else if (rb.isKing) kings.add(rb);
                else if (rb.team == 1 || rb.team == 2) {
                    rats.add(rb);
                    if (rb.team == 1) nRatsA++; else nRatsB++;
                    ratIdsEver.add(rb.id);
                    ratLast.put(rb.id, new int[]{id, rb.x, rb.y, rb.team});
                }
            }
            for (Robot c : cats) {
                catTrack.computeIfAbsent(c.id, k -> new ArrayList<>()).add(new int[]{id, c.x, c.y, c.hp});
                if (catLastHp.containsKey(c.id) && catLastHp.get(c.id) > 0 && c.hp <= 0) catDeaths++;
                catLastHp.put(c.id, c.hp);
                for (Robot k : kings) minCatKing = Math.min(minCatKing, Math.hypot(k.x - c.x, k.y - c.y));
                for (Robot rt : rats) minCatRat = Math.min(minCatRat, Math.hypot(rt.x - c.x, rt.y - c.y));
            }
            for (Robot k : kings) {
                kingTrack.computeIfAbsent(k.id, kk -> new ArrayList<>()).add(new int[]{id, k.hp});
            }
            roundStats.add(new double[]{id, minCatKing, minCatRat, nCats, nRatsA, nRatsB});
        }

        String winnerStr = (winner == 1) ? "A" : (winner == 2) ? "B" : "?";
        System.out.println("# file=" + Paths.get(path).getFileName()
            + " teamA=" + teamA + " teamB=" + teamB + " map=" + map
            + " rounds=" + totalRounds + " winner=" + winnerStr);
        System.out.println("# cats=" + catIdsEver.size() + " ratsEver=" + ratIdsEver.size()
            + " kings=" + kingTrack.size() + " catDeaths=" + catDeaths);
        System.out.println("# catActions: pounce=" + nPounce + " scratch=" + nScratch + " feed=" + nFeed
            + " feedTargets=" + feedTargetIds.size());

        // --- Q1: cat movement / chase ---
        System.out.println("## Q1 cat movement (per cat: rounds, pathLen, netDisp, roundsMoved, meanNearRat, firstHalfMean, secondHalfMean, fracMovesClosing)");
        int totRoundsCatNearRat25 = 0, totRoundsCatNearKing3 = 0, totRounds = roundStats.size();
        for (double[] s : roundStats) {
            if (s[2] <= 2.5) totRoundsCatNearRat25++;
            if (s[1] <= 3.0) totRoundsCatNearKing3++;
        }
        for (Map.Entry<Integer, ArrayList<int[]>> e : catTrack.entrySet()) {
            ArrayList<int[]> tr = e.getValue();
            double pathLen = 0; int moved = 0;
            for (int i = 1; i < tr.size(); i++) {
                double d = Math.hypot(tr.get(i)[1] - tr.get(i-1)[1], tr.get(i)[2] - tr.get(i-1)[2]);
                pathLen += d;
                if (d > 0) moved++;
            }
            double net = tr.size() > 1 ? Math.hypot(tr.get(tr.size()-1)[1] - tr.get(0)[1], tr.get(tr.size()-1)[2] - tr.get(0)[2]) : 0;
            System.out.println("cat " + e.getKey() + " rounds=" + tr.size()
                + " pathLen=" + String.format("%.1f", pathLen)
                + " netDisp=" + String.format("%.1f", net)
                + " movedRounds=" + moved
                + " start=(" + tr.get(0)[1] + "," + tr.get(0)[2] + ")"
                + " end=(" + tr.get(tr.size()-1)[1] + "," + tr.get(tr.size()-1)[2] + ")");
        }
        // aggregate nearest-rat distance trend (all cats, per round)
        double firstHalf = 0, secondHalf = 0; int fh = 0, sh = 0;
        int half = totRounds / 2;
        for (int i = 0; i < roundStats.size(); i++) {
            double d = roundStats.get(i)[2];
            if (d >= 999) continue;
            if (i < half) { firstHalf += d; fh++; } else { secondHalf += d; sh++; }
        }
        System.out.println("# aggregate minCatRatDist: firstHalfMean=" + (fh > 0 ? String.format("%.2f", firstHalf / fh) : "n/a")
            + " secondHalfMean=" + (sh > 0 ? String.format("%.2f", secondHalf / sh) : "n/a"));
        System.out.println("# roundsWithCat<=2.5ofRat: " + totRoundsCatNearRat25 + "/" + totRounds
            + " roundsWithCat<=3.0ofKing: " + totRoundsCatNearKing3 + "/" + totRounds);

        // --- Q2: king HP drops vs cat adjacency ---
        System.out.println("## Q2 king HP drops (kingId, round, hpBefore->hpAfter, drop, minCatDistThatRound)");
        int dropsTotal = 0, dropsCatNear = 0;
        for (Map.Entry<Integer, ArrayList<int[]>> e : kingTrack.entrySet()) {
            ArrayList<int[]> tr = e.getValue();
            for (int i = 1; i < tr.size(); i++) {
                int drop = tr.get(i-1)[1] - tr.get(i)[1];
                if (drop > 0) {
                    dropsTotal++;
                    // min cat dist to this king that round: approximate from roundStats minCatKing
                    double mk = 999;
                    for (double[] s : roundStats) if ((int) s[0] == tr.get(i)[0]) { mk = s[1]; break; }
                    if (mk <= 3.0) dropsCatNear++;
                    System.out.println("king " + e.getKey() + " r" + tr.get(i)[0] + " " + tr.get(i-1)[1] + "->" + tr.get(i)[1] + " drop=" + drop + " minCatDist=" + (mk >= 999 ? 999 : String.format("%.1f", mk)));
                }
            }
        }
        System.out.println("# kingHpDrops total=" + dropsTotal + " withCat<=3.0: " + dropsCatNear);

        // --- Q3: rat deaths vs cat adjacency ---
        System.out.println("## Q3 rat deaths (ratId, team, lastSeenRound, lastX, lastY, minCatDistAtLastSeen)");
        int deaths = 0, deathsCatNear = 0;
        // need min cat dist at lastSeen: recompute from cat tracks
        for (Map.Entry<Integer, int[]> e : ratLast.entrySet()) {
            int rid = e.getKey();
            int[] ls = e.getValue();
            if (kingIds.contains(rid)) continue;
            if (ls[0] >= lastId) continue; // alive at end
            deaths++;
            double minD = 999;
            for (ArrayList<int[]> tr : catTrack.values()) {
                for (int[] p : tr) {
                    if (p[0] == ls[0]) minD = Math.min(minD, Math.hypot(p[1] - ls[1], p[2] - ls[2]));
                }
            }
            if (minD <= 2.5) deathsCatNear++;
            System.out.println("rat " + rid + " team=" + ls[3] + " lastSeen=r" + ls[0] + " (" + ls[1] + "," + ls[2] + ") minCatDist=" + (minD >= 999 ? 999 : String.format("%.1f", minD)));
        }
        System.out.println("# ratDeaths total=" + deaths + " withCat<=2.5AtLastSeen: " + deathsCatNear);
    }
}
