import battlecode.schema.*;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.GZIPInputStream;

/**
 * ScratchProbe — who do cats actually scratch in real games?
 * Miner round 13 established cats chase rats; this answers whether kings
 * ever take cat damage (M65 cat-bomb premise) from ENGINE data + replays.
 *
 * For each CatScratch action: resolve the scratched tile (loc index ->
 * x = loc % W, y = loc / W, origin (0,0)) and check whether any king's
 * 3x3 body (center = its Turn x,y) covers that tile that round.
 * Also counts CatPounce (instant-kill landings) and CatFeed (cat fed a
 * rat, sleeps CAT_SLEEP_TIME=2 turns).
 * Validation: every scratch tile must be adjacent to the acting cat's
 * Turn position that round (else the index formula is wrong).
 *
 * Usage: java ScratchProbe <file.bc26> [more...]
 */
public class ScratchProbe {
    public static void main(String[] args) throws Exception {
        if (args.length == 0) { System.err.println("usage: ScratchProbe <file.bc26> [more...]"); System.exit(2); }
        boolean ok = true;
        for (String path : args) {
            try { dump(path); } catch (Exception e) { System.err.println("FAIL " + path + ": " + e); e.printStackTrace(); ok = false; }
        }
        System.exit(ok ? 0 : 1);
    }

    static void dump(String path) throws Exception {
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
        int W = -1, H = -1;
        HashMap<Integer, Byte> teamById = new HashMap<>();
        HashMap<Integer, Integer> maxHealth = new HashMap<>();
        int winner = -1, totalRounds = -1;
        int scratches = 0, kingScratchA = 0, kingScratchB = 0, babyScratch = 0;
        int pounces = 0, feeds = 0, badLoc = 0, noRobotAtTile = 0;
        TreeMap<Integer, Integer> distHist = new TreeMap<>();
        ArrayList<String> badExamples = new ArrayList<>();
        ArrayList<String> kingScratchRounds = new ArrayList<>();
        ArrayList<String> pounceRounds = new ArrayList<>();

        for (int i = 0; i < gw.eventsLength(); i++) {
            EventWrapper ew = gw.events(i);
            byte t = ew.eType();
            if (t == Event.GameHeader) {
                GameHeader gh = (GameHeader) ew.e(new GameHeader());
                if (gh.teamsLength() >= 2) { teamA = gh.teams(0).packageName(); teamB = gh.teams(1).packageName(); }
            } else if (t == Event.MatchHeader) {
                MatchHeader mh = (MatchHeader) ew.e(new MatchHeader());
                map = mh.map().name();
                Vec size = mh.map().size();
                W = size.x(); H = size.y();
                InitialBodyTable bodies = mh.map().initialBodies();
                for (int j = 0; j < bodies.spawnActionsLength(); j++) {
                    SpawnAction s = bodies.spawnActions(j);
                    teamById.put(s.id(), s.team());
                }
            } else if (t == Event.Round) {
                Round r = (Round) ew.e(new Round());
                // positions + health this round
                HashMap<Integer, int[]> pos = new HashMap<>(); // id -> [x,y]
                HashMap<Integer, Integer> hp = new HashMap<>();
                for (int ti = 0; ti < r.turnsLength(); ti++) {
                    Turn turn = r.turns(ti);
                    pos.put(turn.robotId(), new int[]{turn.x(), turn.y()});
                    hp.put(turn.robotId(), turn.health());
                    maxHealth.merge(turn.robotId(), turn.health(), Math::max);
                }
                // king ids known so far: non-cat team, max health > 100 (babies cap 100, kings 600)
                HashSet<Integer> kingIds = new HashSet<>();
                for (Map.Entry<Integer, Integer> e : maxHealth.entrySet()) {
                    Byte tm = teamById.get(e.getKey());
                    if (tm != null && tm != 0 && e.getValue() > 100) kingIds.add(e.getKey());
                }
                for (int ti = 0; ti < r.turnsLength(); ti++) {
                    Turn turn = r.turns(ti);
                    int actorId = turn.robotId();
                    Byte actorTeam = teamById.get(actorId);
                    for (int ai = 0; ai < turn.actionsTypeLength(); ai++) {
                        byte at = turn.actionsType(ai);
                        if (at == Action.SpawnAction) {
                            SpawnAction s = PointsDump.StructActions.spawnAt(turn, ai);
                            teamById.put(s.id(), s.team());
                        } else if (at == Action.UpgradeToRatKing) {
                            if (actorTeam != null) { /* actor becomes king; maxHealth check catches it next round */ }
                        } else if (at == Action.CatScratch) {
                            CatScratch cs = new CatScratch().__assign(PointsDump.StructActions.actionTarget(turn, ai), PointsDump.StructActions.bb(turn));
                            scratches++;
                            int loc = cs.loc();
                            int sx = loc % W, sy = loc / W;
                            if (sx < 0 || sx >= W || sy < 0 || sy >= H) { badLoc++; continue; }
                            // check a robot actually stands on the scratched tile this round
                            boolean robotThere = false;
                            for (int[] pp : pos.values()) {
                                // babies/kings: single anchor tile; kings also cover 3x3 around anchor
                                if (pp[0] == sx && pp[1] == sy) { robotThere = true; break; }
                            }
                            if (!robotThere) {
                                // king body tiles (anchor +-1)
                                for (int kid : kingIds) {
                                    int[] kp = pos.get(kid);
                                    if (kp != null && Math.abs(sx - kp[0]) <= 1 && Math.abs(sy - kp[1]) <= 1) { robotThere = true; break; }
                                }
                            }
                            if (!robotThere) noRobotAtTile++;
                            // validation: scratch tile adjacent to acting cat?
                            int[] catPos = pos.get(actorId);
                            if (catPos != null) {
                                int d = Math.max(Math.abs(sx - catPos[0]), Math.abs(sy - catPos[1]));
                                distHist.merge(d, 1, Integer::sum);
                                if (d > 3) {
                                    badLoc++;
                                    if (badExamples.size() < 8)
                                        badExamples.add("r" + r.roundId() + " catId=" + actorId + " catPos=(" + catPos[0] + "," + catPos[1] + ") tile=(" + sx + "," + sy + ") d=" + d);
                                }
                            }
                            boolean hitKing = false;
                            for (int kid : kingIds) {
                                int[] kp = pos.get(kid);
                                if (kp == null) continue;
                                if (Math.abs(sx - kp[0]) <= 1 && Math.abs(sy - kp[1]) <= 1) {
                                    hitKing = true;
                                    Byte kt = teamById.get(kid);
                                    if (kt != null && kt == 1) kingScratchA++;
                                    else if (kt != null && kt == 2) kingScratchB++;
                                    if (kingScratchRounds.size() < 20)
                                        kingScratchRounds.add("r" + r.roundId() + " team" + kt + " kingId=" + kid + " tile=(" + sx + "," + sy + ")");
                                    break;
                                }
                            }
                            if (!hitKing) babyScratch++;
                        } else if (at == Action.CatPounce) {
                            pounces++;
                            if (pounceRounds.size() < 10)
                                pounceRounds.add("r" + r.roundId() + " catId=" + actorId);
                        } else if (at == Action.CatFeed) {
                            feeds++;
                        }
                    }
                }
            } else if (t == Event.MatchFooter) {
                MatchFooter mf = (MatchFooter) ew.e(new MatchFooter());
                winner = mf.winner(); totalRounds = mf.totalRounds();
            }
        }
        String winnerStr = (winner == 1) ? "A" : (winner == 2) ? "B" : "?";
        System.out.println("file=" + Paths.get(path).getFileName() + " teamA=" + teamA + " teamB=" + teamB
            + " map=" + map + " W=" + W + " H=" + H + " rounds=" + totalRounds + " winner=" + winnerStr);
        System.out.println("  scratches=" + scratches + " kingScratchA=" + kingScratchA + " kingScratchB=" + kingScratchB
            + " babyScratch=" + babyScratch + " pounces=" + pounces + " feeds=" + feeds + " badLoc=" + badLoc + " noRobotAtTile=" + noRobotAtTile);
        if (!kingScratchRounds.isEmpty()) System.out.println("  king-scratch events: " + String.join("; ", kingScratchRounds));
        if (!pounceRounds.isEmpty()) System.out.println("  pounce events (first 10): " + String.join("; ", pounceRounds));
        System.out.println("  scratch-dist histogram (Chebyshev catPos->tile): " + distHist);
        if (!badExamples.isEmpty()) System.out.println("  bad examples: " + String.join("; ", badExamples));
    }
}
