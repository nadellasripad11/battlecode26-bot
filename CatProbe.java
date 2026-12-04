import battlecode.schema.*;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.GZIPInputStream;

/**
 * CatProbe — cat trajectories + nearby rats/kings per sampled round.
 * Miner round 13: does the cat kill our rats in the r100-125 trade, and
 * does any cat ever get near the enemy king (M65 feasibility)?
 *
 * Cats are team 0 robots in Turn data. A cat is 2x2; its Turn x,y is one
 * corner. Output per sampled round, one row per cat:
 *   round,catId,x,y,nearA,nearB,kingADist,kingBDist
 * nearA/nearB = baby rats (hp<500, non-king) within 5 tiles of the cat.
 * kingDist = distance from the cat to the nearest king of that team (999 if none).
 * Usage: java CatProbe [--step N] <file.bc26> [more...] (default step 10)
 */
public class CatProbe {
    static int step = 10;

    public static void main(String[] args) throws Exception {
        ArrayList<String> files = new ArrayList<>();
        for (int i = 0; i < args.length; i++) {
            if (args[i].equals("--step") && i + 1 < args.length) step = Integer.parseInt(args[++i]);
            else files.add(args[i]);
        }
        if (files.isEmpty()) { System.err.println("usage: CatProbe [--step N] <file.bc26> [more...]"); System.exit(2); }
        boolean ok = true;
        for (String path : files) {
            try { dump(path); } catch (Exception e) { System.err.println("FAIL " + path + ": " + e); ok = false; }
        }
        System.exit(ok ? 0 : 1);
    }

    static class Robot {
        int id, team, x, y, hp;
        boolean isKing;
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
        System.out.println("round,catId,x,y,nearA,nearB,kingADist,kingBDist");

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
                    }
                }
                if (rb.hp >= 500) kingIds.add(rb.id);
            }
            if (id != 1 && id != lastId && id % step != 0) continue;
            for (Robot rb : robots) if (kingIds.contains(rb.id)) rb.isKing = true;
            for (Robot cat : robots) {
                if (cat.team != 0) continue;
                int nearA = 0, nearB = 0;
                double kingA = 999, kingB = 999;
                for (Robot o : robots) {
                    if (o.id == cat.id || o.team == 0) continue;
                    double d = Math.hypot(o.x - cat.x, o.y - cat.y);
                    if (o.isKing) {
                        if (o.team == 1 && d < kingA) kingA = d;
                        if (o.team == 2 && d < kingB) kingB = d;
                    } else {
                        if (d <= 5) {
                            if (o.team == 1) nearA++;
                            else if (o.team == 2) nearB++;
                        }
                    }
                }
                System.out.println(id + "," + cat.id + "," + cat.x + "," + cat.y
                    + "," + nearA + "," + nearB
                    + "," + (kingA >= 999 ? 999 : String.format("%.1f", kingA))
                    + "," + (kingB >= 999 ? 999 : String.format("%.1f", kingB)));
            }
        }
    }
}
