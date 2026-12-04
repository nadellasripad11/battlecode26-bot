import battlecode.schema.*;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.GZIPInputStream;

/**
 * BabyProbe — dump EVERY robot's position per sampled round from a .bc26 replay.
 * Ground-truth positions (not the bot's vision-limited view).
 * Team of each robot id comes from initial bodies + SpawnAction events
 * (same bookkeeping as KingProbe). Kings identified by hp >= 500 or
 * UpgradeToRatKing. Output CSV: round,id,team,x,y,hp,isKing
 * Usage: java BabyProbe [--step N] [--round R] <file.bc26> [more...]
 *   --round R dumps only round R (plus round 1 for context).
 */
public class BabyProbe {
    static int step = 25;
    static int onlyRound = -1;

    public static void main(String[] args) throws Exception {
        ArrayList<String> files = new ArrayList<>();
        for (int i = 0; i < args.length; i++) {
            if (args[i].equals("--step") && i + 1 < args.length) step = Integer.parseInt(args[++i]);
            else if (args[i].equals("--round") && i + 1 < args.length) onlyRound = Integer.parseInt(args[++i]);
            else files.add(args[i]);
        }
        if (files.isEmpty()) { System.err.println("usage: BabyProbe [--step N] [--round R] <file.bc26>"); System.exit(2); }
        for (String path : files) {
            try { dump(path); } catch (Exception e) { System.err.println("FAIL " + path + ": " + e); }
        }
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
        byte winner = -1; int totalRounds = -1;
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
        System.out.println("round,id,team,x,y,hp,isKing");
        for (Round r : rounds) {
            int id = r.roundId();
            // Process EVERY round's turns (SpawnAction bookkeeping must see
            // all rounds) but only print sampled rounds.
            ArrayList<String> out = new ArrayList<>();
            for (int ti = 0; ti < r.turnsLength(); ti++) {
                Turn turn = r.turns(ti);
                int rid = turn.robotId();
                Byte tm = teamById.get(rid);
                int team = (tm == null) ? 0 : tm;
                boolean isKing = turn.health() >= 500 || kingIds.contains(rid);
                for (int ai = 0; ai < turn.actionsTypeLength(); ai++) {
                    byte at = turn.actionsType(ai);
                    if (at == Action.SpawnAction) {
                        SpawnAction s = PointsDump.StructActions.spawnAt(turn, ai);
                        teamById.put(s.id(), s.team());
                        if (team == 0) team = s.team();
                    } else if (at == Action.UpgradeToRatKing) {
                        kingIds.add(rid); isKing = true;
                    }
                }
                if (turn.health() >= 500) kingIds.add(rid);
                out.add(id + "," + rid + "," + team + "," + turn.x() + "," + turn.y() + "," + turn.health() + "," + (isKing ? 1 : 0));
            }
            if (onlyRound >= 0) { if (id != onlyRound && id != 1) continue; }
            else if (id != 1 && id != lastId && id % step != 0) continue;
            for (String s : out) System.out.println(s);
        }
    }
}
