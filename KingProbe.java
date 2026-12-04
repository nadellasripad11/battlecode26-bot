import battlecode.schema.*;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.GZIPInputStream;

/**
 * KingProbe — king trajectories + local force around each king, per sampled round.
 * Rebuilt 2026-12-04 (miner round 7); the /tmp copy was lost to VM wipes.
 *
 * Kings are identified by health >= 500 in Turn data (kings have 600 HP,
 * babies far less) plus UpgradeToRatKing actors (2nd kings keep their id).
 * Team of each robot id comes from initial bodies + SpawnAction events.
 * bank = (teamAliveRatKings - numKingsAlive) / 10  (kings metric decodes to
 * numKings + 10*globalCheese).
 *
 * Output (one block per file, header line then CSV rows):
 *   # file=<name> teamA=<pkg> teamB=<pkg> map=<map> rounds=<n> winner=<A|B>
 *   round,team,kingId,x,y,hp,carried,bank,nearestEnemy,allies25,enemies25
 *
 * nearestEnemy = Euclidean distance to the closest enemy robot that round.
 * allies25/enemies25 = robots of each side within 25 tiles of the king.
 *
 * Usage: java KingProbe [--step N] <file.bc26> [more...]   (default step 10)
 */
public class KingProbe {
    static int step = 10;

    public static void main(String[] args) throws Exception {
        ArrayList<String> files = new ArrayList<>();
        for (int i = 0; i < args.length; i++) {
            if (args[i].equals("--step") && i + 1 < args.length) step = Integer.parseInt(args[++i]);
            else files.add(args[i]);
        }
        if (files.isEmpty()) { System.err.println("usage: KingProbe [--step N] <file.bc26> [more...]"); System.exit(2); }
        boolean ok = true;
        for (String path : files) {
            try { dump(path); } catch (Exception e) { System.err.println("FAIL " + path + ": " + e); ok = false; }
        }
        System.exit(ok ? 0 : 1);
    }

    static class Robot {
        int id, team, x, y, hp, cheese;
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
        System.out.println("round,team,kingId,x,y,hp,carried,bank,nearestEnemy,allies25,enemies25");

        // First pass over early rounds to find king ids (hp >= 500) + upgrades.
        // We do it inline while emitting: king set only grows, so a king
        // discovered late still gets rows from its discovery round on.
        for (Round r : rounds) {
            int id = r.roundId();
            // Collect this round's robots.
            ArrayList<Robot> robots = new ArrayList<>();
            for (int ti = 0; ti < r.turnsLength(); ti++) {
                Turn turn = r.turns(ti);
                Robot rb = new Robot();
                rb.id = turn.robotId();
                rb.x = turn.x(); rb.y = turn.y();
                rb.hp = turn.health(); rb.cheese = turn.cheese();
                Byte tm = teamById.get(rb.id);
                rb.team = (tm == null) ? 0 : tm;
                robots.add(rb);
                // SpawnAction / UpgradeToRatKing bookkeeping (struct union via
                // the same reflection trick as PointsDump).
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
            // Per-team kings-alive count (for the bank decode).
            int[] kingsAlive = new int[3];
            int[] kingsMetric = new int[3];
            for (int s = 0; s < r.teamIdsLength(); s++) {
                kingsMetric[r.teamIds(s)] = r.teamAliveRatKings(s);
            }
            for (Robot rb : robots) if (kingIds.contains(rb.id) && rb.team >= 1) kingsAlive[rb.team]++;
            for (Robot rb : robots) {
                if (!kingIds.contains(rb.id) || rb.team < 1) continue;
                double nearest = 999;
                int allies25 = 0, enemies25 = 0;
                for (Robot o : robots) {
                    if (o.id == rb.id || o.team == 0) continue;
                    double d = Math.hypot(o.x - rb.x, o.y - rb.y);
                    if (o.team == rb.team) {
                        if (d <= 25) allies25++;
                    } else {
                        if (d < nearest) nearest = d;
                        if (d <= 25) enemies25++;
                    }
                }
                int bank = (kingsMetric[rb.team] - kingsAlive[rb.team]) / 10;
                System.out.println(id + "," + (rb.team == 1 ? "A" : "B") + "," + rb.id
                    + "," + rb.x + "," + rb.y + "," + rb.hp + "," + rb.cheese
                    + "," + bank + "," + (nearest >= 999 ? 999 : String.format("%.1f", nearest))
                    + "," + allies25 + "," + enemies25);
            }
        }
    }
}
