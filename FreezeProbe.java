import battlecode.schema.*;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.GZIPInputStream;

/**
 * FreezeProbe — are cheese-holding babies standing within transfer range
 * of their own king (and therefore frozen: carrying cheese they never
 * deliver)? Builder round 19/20, delivery-freeze design.
 *
 * Kings are hp>=500 in Turn data (same heuristic as KingProbe/CarryDump).
 * Transfer range in runReturn() is dist^2 <= 9 to the king; adjacency is
 * dist^2 <= 2. A holder in range is a rat that COULD hand its cheese to
 * the king this turn but doesn't (BUILD_KING form rats and idle DEFEND
 * rats never call transferCheese).
 *
 * Output per file:
 *   # file=... teamA=... teamB=... map=... rounds=... winner=...
 *   round,babiesA,holdersA,carriedA,in9A,in9carriedA,adj2A,adj2carriedA,babiesB,holdersB,carriedB,in9B,in9carriedB,adj2B,adj2carriedB,kingsA,kingsB
 *
 * Usage: java FreezeProbe [--step N] <file.bc26> [more...]  (default step 25)
 */
public class FreezeProbe {
    static int step = 25;

    public static void main(String[] args) throws Exception {
        ArrayList<String> files = new ArrayList<>();
        for (int i = 0; i < args.length; i++) {
            if (args[i].equals("--step") && i + 1 < args.length) step = Integer.parseInt(args[++i]);
            else files.add(args[i]);
        }
        if (files.isEmpty()) { System.err.println("usage: FreezeProbe [--step N] <file.bc26> [more...]"); System.exit(2); }
        boolean ok = true;
        for (String path : files) {
            try { dump(path); } catch (Exception e) { System.err.println("FAIL " + path + ": " + e); ok = false; }
        }
        System.exit(ok ? 0 : 1);
    }

    static class Body { int x, y, cheese; Body(int x, int y, int c) { this.x = x; this.y = y; this.cheese = c; } }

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
        HashMap<Integer, Byte> teamById = new HashMap<>();
        HashSet<Integer> kingIds = new HashSet<>();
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
        String winnerStr = (winner == 1) ? "A" : (winner == 2) ? "B" : "?";
        System.out.println("# file=" + Paths.get(path).getFileName()
            + " teamA=" + teamA + " teamB=" + teamB + " map=" + map
            + " rounds=" + totalRounds + " winner=" + winnerStr);
        System.out.println("round,babiesA,holdersA,carriedA,in9A,in9carriedA,adj2A,adj2carriedA,babiesB,holdersB,carriedB,in9B,in9carriedB,adj2B,adj2carriedB,kingsA,kingsB");
        for (Round r : rounds) {
            int id = r.roundId();
            ArrayList<Body> kingsA = new ArrayList<>(), kingsB = new ArrayList<>();
            ArrayList<Body> babiesA = new ArrayList<>(), babiesB = new ArrayList<>();
            for (int ti = 0; ti < r.turnsLength(); ti++) {
                Turn turn = r.turns(ti);
                Byte tm = teamById.get(turn.robotId());
                for (int ai = 0; ai < turn.actionsTypeLength(); ai++) {
                    if (turn.actionsType(ai) == Action.SpawnAction) {
                        SpawnAction s = PointsDump.StructActions.spawnAt(turn, ai);
                        teamById.put(s.id(), s.team());
                        if (tm == null) tm = s.team();
                    } else if (turn.actionsType(ai) == Action.UpgradeToRatKing) {
                        kingIds.add(turn.robotId());
                    }
                }
                if (tm == null || tm == 0) continue;
                Body b = new Body(turn.x(), turn.y(), turn.cheese());
                if (turn.health() >= 500 || kingIds.contains(turn.robotId())) {
                    kingIds.add(turn.robotId());
                    if (tm == 1) kingsA.add(b); else kingsB.add(b);
                } else {
                    if (tm == 1) babiesA.add(b); else babiesB.add(b);
                }
            }
            if (id != 1 && id != lastId && id % step != 0) continue;
            int[] a = bucket(babiesA, kingsA);
            int[] b = bucket(babiesB, kingsB);
            System.out.println(id + "," + a[0] + "," + a[1] + "," + a[2] + "," + a[3] + "," + a[4] + "," + a[5] + "," + a[6]
                + "," + b[0] + "," + b[1] + "," + b[2] + "," + b[3] + "," + b[4] + "," + b[5] + "," + b[6]
                + "," + kingsA.size() + "," + kingsB.size());
        }
    }

    // returns [babies, holders, carried, in9holders, in9carried, adj2holders, adj2carried]
    static int[] bucket(ArrayList<Body> babies, ArrayList<Body> kings) {
        int[] o = new int[7];
        o[0] = babies.size();
        for (Body b : babies) {
            if (b.cheese <= 0) continue;
            o[1]++; o[2] += b.cheese;
            int d2 = Integer.MAX_VALUE;
            for (Body k : kings) {
                int dx = b.x - k.x, dy = b.y - k.y;
                int d = dx * dx + dy * dy;
                if (d < d2) d2 = d;
            }
            if (d2 <= 9) { o[3]++; o[4] += b.cheese; }
            if (d2 <= 2) { o[5]++; o[6] += b.cheese; }
        }
        return o;
    }
}
