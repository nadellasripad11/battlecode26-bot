import battlecode.schema.*;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.GZIPInputStream;

/**
 * ThrowDump — count ThrowRat actions per team and how many are FEEDS
 * (thrown rat eaten by a cat within 2 rounds of the throw).
 * M68 verification: the cat-jackpot branch exists in Micro.scoreThrow
 * (200 on a CAT tile); this measures whether it ever fires in real games.
 * A throw is a feed iff a CatFeed action names the same thrown rat id
 * in the throw round or the next 2 rounds.
 *
 * Usage: java ThrowDump <file.bc26> [more...]
 * Output per file: throws by team A/B, feeds by team A/B, and each feed line.
 */
public class ThrowDump {
    public static void main(String[] args) throws Exception {
        if (args.length == 0) { System.err.println("usage: ThrowDump <file.bc26> [more...]"); System.exit(2); }
        for (String path : args) dump(path);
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
        HashMap<Integer, Byte> teamById = new HashMap<>();
        String teamA = "?", teamB = "?";
        int totalRounds = -1;
        // throws: round -> list of (actorTeam, thrownId)
        ArrayList<int[]> throwsList = new ArrayList<>();
        // feeds: eatenId -> list of rounds
        HashMap<Integer, ArrayList<Integer>> feedsById = new HashMap<>();
        for (int i = 0; i < gw.eventsLength(); i++) {
            EventWrapper ew = gw.events(i);
            byte t = ew.eType();
            if (t == Event.GameHeader) {
                GameHeader gh = (GameHeader) ew.e(new GameHeader());
                if (gh.teamsLength() >= 2) {
                    teamA = gh.teams(0).packageName();
                    teamB = gh.teams(1).packageName();
                }
            } else if (t == Event.MatchHeader) {
                MatchHeader mh = (MatchHeader) ew.e(new MatchHeader());
                InitialBodyTable bodies = mh.map().initialBodies();
                for (int j = 0; j < bodies.spawnActionsLength(); j++) {
                    SpawnAction s = bodies.spawnActions(j);
                    teamById.put(s.id(), s.team());
                }
            } else if (t == Event.Round) {
                Round r = (Round) ew.e(new Round());
                int rid = r.roundId();
                totalRounds = Math.max(totalRounds, rid);
                for (int ti = 0; ti < r.turnsLength(); ti++) {
                    Turn turn = r.turns(ti);
                    int actorId = turn.robotId();
                    for (int ai = 0; ai < turn.actionsTypeLength(); ai++) {
                        byte at = turn.actionsType(ai);
                        if (at == Action.SpawnAction) {
                            SpawnAction s = PointsDump.StructActions.spawnAt(turn, ai);
                            teamById.put(s.id(), s.team());
                        } else if (at == Action.ThrowRat) {
                            ThrowRat tr = PointsDump.StructActions.throwRatAt(turn, ai);
                            Byte actorTeam = teamById.get(actorId);
                            throwsList.add(new int[]{rid, actorTeam == null ? 0 : actorTeam, tr.id()});
                        } else if (at == Action.CatFeed) {
                            CatFeed cf = PointsDump.StructActions.catFeedAt(turn, ai);
                            feedsById.computeIfAbsent(cf.id(), k -> new ArrayList<>()).add(rid);
                        }
                    }
                }
            }
        }
        int throwsA = 0, throwsB = 0, feedsA = 0, feedsB = 0;
        ArrayList<String> feedLines = new ArrayList<>();
        for (int[] th : throwsList) {
            int rid = th[0], team = th[1], id = th[2];
            boolean isFeed = false;
            ArrayList<Integer> fr = feedsById.get(id);
            if (fr != null) for (int f : fr) if (f >= rid && f <= rid + 2) { isFeed = true; break; }
            if (team == 1) { throwsA++; if (isFeed) { feedsA++; feedLines.add("  FEED r" + rid + " teamA thrownId=" + id); } }
            else if (team == 2) { throwsB++; if (isFeed) { feedsB++; feedLines.add("  FEED r" + rid + " teamB thrownId=" + id); } }
        }
        System.out.println("# file=" + path + " teamA=" + teamA + " teamB=" + teamB + " rounds=" + totalRounds);
        System.out.println("throwsA=" + throwsA + " feedsA=" + feedsA + " throwsB=" + throwsB + " feedsB=" + feedsB);
        for (String s : feedLines) System.out.println(s);
    }
}
