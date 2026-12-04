import battlecode.schema.*;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.GZIPInputStream;

/**
 * CurveDump — per-round team series from a Battlecode 2026 .bc26 replay.
 * Rebuilt 2026-12-04 (miner round 7); the /tmp copy was lost to VM wipes.
 *
 * Output (one block per file, header line then CSV rows):
 *   # file=<name> teamA=<pkg> teamB=<pkg> map=<map> rounds=<n> winner=<A|B>
 *   round,transA,transB,kingsA,kingsB,babiesA,babiesB,catA,catB,ratTrapsA,ratTrapsB,catTrapsA,catTrapsB
 *
 * Column order matches the lost original ($2/$3=transferred, $6=babiesA,
 * $7=babiesB). kings = teamAliveRatKings = numKings + 10*globalCheese.
 * Sampled every --step rounds (default 25), plus round 1 and the last round.
 *
 * Usage: java CurveDump [--step N] <file.bc26> [more...]
 */
public class CurveDump {
    static int step = 25;

    public static void main(String[] args) throws Exception {
        ArrayList<String> files = new ArrayList<>();
        for (int i = 0; i < args.length; i++) {
            if (args[i].equals("--step") && i + 1 < args.length) step = Integer.parseInt(args[++i]);
            else files.add(args[i]);
        }
        if (files.isEmpty()) { System.err.println("usage: CurveDump [--step N] <file.bc26> [more...]"); System.exit(2); }
        boolean ok = true;
        for (String path : files) {
            try { dump(path); } catch (Exception e) { System.err.println("FAIL " + path + ": " + e); ok = false; }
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
        byte winner = -1;
        int totalRounds = -1;
        ArrayList<Round> rounds = new ArrayList<>();
        for (int i = 0; i < gw.eventsLength(); i++) {
            EventWrapper ew = gw.events(i);
            byte t = ew.eType();
            if (t == Event.GameHeader) {
                GameHeader gh = (GameHeader) ew.e(new GameHeader());
                if (gh.teamsLength() >= 2) { teamA = gh.teams(0).packageName(); teamB = gh.teams(1).packageName(); }
            } else if (t == Event.MatchHeader) {
                MatchHeader mh = (MatchHeader) ew.e(new MatchHeader());
                map = mh.map().name();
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
        String winnerStr = (winner == 1) ? "A" : (winner == 2) ? "B" : "?";
        System.out.println("# file=" + Paths.get(path).getFileName()
            + " teamA=" + teamA + " teamB=" + teamB + " map=" + map
            + " rounds=" + totalRounds + " winner=" + winnerStr);
        System.out.println("round,transA,transB,kingsA,kingsB,babiesA,babiesB,catA,catB,ratTrapsA,ratTrapsB,catTrapsA,catTrapsB");
        for (Round r : rounds) {
            int id = r.roundId();
            if (id != 1 && id != lastId && id % step != 0) continue;
            int[] v = new int[12]; // transA,transB,kingsA,kingsB,babiesA,babiesB,catA,catB,rTrapsA,rTrapsB,cTrapsA,cTrapsB
            for (int s = 0; s < r.teamIdsLength(); s++) {
                int team = r.teamIds(s);
                int base = (team == 1) ? 0 : 1;
                v[base] = r.teamCheeseTransferred(s);
                v[2 + base] = r.teamAliveRatKings(s);
                v[4 + base] = r.teamAliveBabyRats(s);
                v[6 + base] = r.teamCatDamage(s);
                v[8 + base] = r.teamRatTrapCount(s);
                v[10 + base] = r.teamCatTrapCount(s);
            }
            StringBuilder sb = new StringBuilder().append(id);
            for (int x : v) sb.append(',').append(x);
            System.out.println(sb);
        }
    }
}
