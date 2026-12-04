import battlecode.schema.*;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.GZIPInputStream;

/**
 * TrapScan — count PlaceTrap / TriggerTrap actions per replay, by team.
 * Usage: java TrapScan <file.bc26> [more...]
 * Output per file: rat-trap placements by team (total + rounds),
 * trigger counts by team (with rounds). team 1 = A, team 2 = B.
 */
public class TrapScan {
    public static void main(String[] args) throws Exception {
        for (String path : args) scan(path);
    }

    static void scan(String path) throws Exception {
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
            }
        }
        System.out.println("# file=" + Paths.get(path).getFileName() + " teamA=" + teamA + " teamB=" + teamB + " map=" + map);
        int[] placeRat = new int[3], placeCat = new int[3], trig = new int[3];
        ArrayList<String> placeRounds = new ArrayList<>(), trigRounds = new ArrayList<>();
        for (Round r : rounds) {
            int id = r.roundId();
            for (int ti = 0; ti < r.turnsLength(); ti++) {
                Turn turn = r.turns(ti);
                for (int ai = 0; ai < turn.actionsTypeLength(); ai++) {
                    byte at = turn.actionsType(ai);
                    if (at == Action.PlaceTrap) {
                        PlaceTrap p = PointsDump.StructActions.placeTrapAt(turn, ai);
                        if (p.isRatTrapType()) { placeRat[p.team()]++; placeRounds.add(id + ":T" + p.team()); }
                        else placeCat[p.team()]++;
                    } else if (at == Action.TriggerTrap) {
                        TriggerTrap t = PointsDump.StructActions.triggerTrapAt(turn, ai);
                        trig[t.team()]++; trigRounds.add(id + ":T" + t.team());
                    }
                }
            }
        }
        System.out.println("  ratTrapPlaced A=" + placeRat[1] + " B=" + placeRat[2] + " | catTrapPlaced A=" + placeCat[1] + " B=" + placeCat[2]);
        System.out.println("  ratTrapPlaced rounds: " + placeRounds);
        System.out.println("  triggered (trap-owner team) A=" + trig[1] + " B=" + trig[2] + " rounds: " + trigRounds);
    }
}
