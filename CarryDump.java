import battlecode.schema.*;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.GZIPInputStream;

/**
 * CarryDump — raw cheese carried by each team's babies, per sampled round.
 * Miner round 7: tests whether rats hold cheese they never deliver while
 * the king's bank drains (Small siege + GST frozen army).
 *
 * Kings are hp>=500 in Turn data (same heuristic as KingProbe).
 * Output per file:
 *   # file=... teamA=... teamB=... map=... rounds=... winner=...
 *   round,babiesA,carriedA,holdersA,babiesB,carriedB,holdersB,kingCarriedA,kingCarriedB
 * carried = total raw cheese held by babies; holders = babies with cheese>0.
 *
 * Usage: java CarryDump [--step N] <file.bc26> [more...]   (default step 25)
 */
public class CarryDump {
    static int step = 25;

    public static void main(String[] args) throws Exception {
        ArrayList<String> files = new ArrayList<>();
        for (int i = 0; i < args.length; i++) {
            if (args[i].equals("--step") && i + 1 < args.length) step = Integer.parseInt(args[++i]);
            else files.add(args[i]);
        }
        if (files.isEmpty()) { System.err.println("usage: CarryDump [--step N] <file.bc26> [more...]"); System.exit(2); }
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
        System.out.println("round,babiesA,carriedA,holdersA,babiesB,carriedB,holdersB,kingCarriedA,kingCarriedB");
        for (Round r : rounds) {
            int id = r.roundId();
            int[] babies = new int[3], carried = new int[3], holders = new int[3], kingCarried = new int[3];
            for (int ti = 0; ti < r.turnsLength(); ti++) {
                Turn turn = r.turns(ti);
                Byte tm = teamById.get(turn.robotId());
                // SpawnAction bookkeeping for newborn ids.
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
                if (turn.health() >= 500) {
                    kingIds.add(turn.robotId());
                    kingCarried[tm] += turn.cheese();
                } else {
                    babies[tm]++;
                    carried[tm] += turn.cheese();
                    if (turn.cheese() > 0) holders[tm]++;
                }
            }
            // Emit only sampled rounds — but EVERY round's turns must be
            // processed above, or SpawnAction ids from skipped rounds are lost.
            if (id != 1 && id != lastId && id % step != 0) continue;
            System.out.println(id + "," + babies[1] + "," + carried[1] + "," + holders[1]
                + "," + babies[2] + "," + carried[2] + "," + holders[2]
                + "," + kingCarried[1] + "," + kingCarried[2]);
        }
    }
}
