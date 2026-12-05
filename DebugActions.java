import battlecode.schema.*;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.GZIPInputStream;

/** Debug: dump RatAttack/RatNap/TriggerTrap/PlaceTrap actions in a round range. */
public class DebugActions {
    public static void main(String[] args) throws Exception {
        String path = args[0];
        int lo = Integer.parseInt(args[1]), hi = Integer.parseInt(args[2]);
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
        HashSet<Integer> kingIds = new HashSet<>();
        for (int i = 0; i < gw.eventsLength(); i++) {
            EventWrapper ew = gw.events(i);
            byte t = ew.eType();
            if (t == Event.MatchHeader) {
                MatchHeader mh = (MatchHeader) ew.e(new MatchHeader());
                InitialBodyTable bodies = mh.map().initialBodies();
                System.out.println("initialBodies=" + bodies.spawnActionsLength());
                for (int j = 0; j < bodies.spawnActionsLength(); j++) {
                    SpawnAction s = bodies.spawnActions(j);
                    teamById.put(s.id(), s.team());
                    System.out.println("  init id=" + s.id() + " team=" + s.team());
                }
            } else if (t == Event.Round) {
                Round r = (Round) ew.e(new Round());
                int rid = r.roundId();
                // build per-round id->(team,hp,king) snapshot first
                HashMap<Integer, int[]> snap = new HashMap<>();
                for (int ti = 0; ti < r.turnsLength(); ti++) {
                    Turn turn = r.turns(ti);
                    snap.put(turn.robotId(), new int[]{teamById.getOrDefault(turn.robotId(), (byte) 0), turn.health()});
                    if (turn.health() >= 500) kingIds.add(turn.robotId());
                }
                if (rid < lo || rid > hi) {
                    // still need to process spawns for teamById continuity
                    for (int ti = 0; ti < r.turnsLength(); ti++) {
                        Turn turn = r.turns(ti);
                        for (int ai = 0; ai < turn.actionsTypeLength(); ai++) {
                            if (turn.actionsType(ai) == Action.SpawnAction) {
                                SpawnAction s = PointsDump.StructActions.spawnAt(turn, ai);
                                teamById.put(s.id(), s.team());
                            } else if (turn.actionsType(ai) == Action.UpgradeToRatKing) kingIds.add(turn.robotId());
                        }
                    }
                    continue;
                }
                for (int ti = 0; ti < r.turnsLength(); ti++) {
                    Turn turn = r.turns(ti);
                    int actorId = turn.robotId();
                    Byte actorTeam = teamById.get(actorId);
                    for (int ai = 0; ai < turn.actionsTypeLength(); ai++) {
                        byte at = turn.actionsType(ai);
                        if (at == Action.RatAttack) {
                            RatAttack ra = PointsDump.StructActions.ratAttackAt(turn, ai);
                            int[] ts = snap.get(ra.id());
                            System.out.println("r" + rid + " RatAttack actor=" + actorId + "(T" + actorTeam + ") target=" + ra.id()
                                + "(T" + (ts == null ? "?" : ts[0]) + " hp=" + (ts == null ? "?" : ts[1]) + " king=" + kingIds.contains(ra.id()) + ")");
                        } else if (at == Action.RatNap) {
                            RatNap rn = PointsDump.StructActions.ratNapAt(turn, ai);
                            int[] ts = snap.get(rn.id());
                            System.out.println("r" + rid + " RatNap actor=" + actorId + "(T" + actorTeam + ") target=" + rn.id()
                                + "(T" + (ts == null ? "?" : ts[0]) + " hp=" + (ts == null ? "?" : ts[1]) + " king=" + kingIds.contains(rn.id()) + ")");
                        } else if (at == Action.TriggerTrap) {
                            TriggerTrap tt = PointsDump.StructActions.triggerTrapAt(turn, ai);
                            System.out.println("r" + rid + " TriggerTrap actor=" + actorId + "(T" + actorTeam + ") trapTeam=" + tt.team() + " loc=" + tt.loc());
                        } else if (at == Action.SpawnAction) {
                            SpawnAction s = PointsDump.StructActions.spawnAt(turn, ai);
                            teamById.put(s.id(), s.team());
                        } else if (at == Action.UpgradeToRatKing) kingIds.add(actorId);
                    }
                }
            }
        }
    }
}
