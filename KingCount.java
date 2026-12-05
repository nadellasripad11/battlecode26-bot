import battlecode.schema.*;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.GZIPInputStream;

/** KingCount: in the LAST round, count distinct robots per team with health>100
 *  (baby rats cap at 100 HP; kings have up to 600) — cross-checks the
 *  teamAliveRatKings = numKings + 10*globalCheese formula (count = value mod 10). */
public class KingCount {
    public static void main(String[] args) throws Exception {
        for (String path : args) {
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
            Round last = null;
            int[] aliveKings = null;
            for (int i = 0; i < gw.eventsLength(); i++) {
                EventWrapper ew = gw.events(i);
                byte t = ew.eType();
                if (t == Event.MatchHeader) {
                    MatchHeader mh = (MatchHeader) ew.e(new MatchHeader());
                    InitialBodyTable bodies = mh.map().initialBodies();
                    for (int j = 0; j < bodies.spawnActionsLength(); j++) {
                        SpawnAction s = bodies.spawnActions(j);
                        teamById.put(s.id(), s.team());
                    }
                } else if (t == Event.Round) {
                    Round r = (Round) ew.e(new Round());
                    last = r;
                    aliveKings = new int[r.teamAliveRatKingsLength()];
                    for (int s = 0; s < aliveKings.length; s++) aliveKings[s] = r.teamAliveRatKings(s);
                    for (int ti = 0; ti < r.turnsLength(); ti++) {
                        Turn turn = r.turns(ti);
                        for (int ai = 0; ai < turn.actionsTypeLength(); ai++) {
                            if (turn.actionsType(ai) == Action.SpawnAction) {
                                SpawnAction s = PointsDump.StructActions.spawnAt(turn, ai);
                                teamById.put(s.id(), s.team());
                            }
                        }
                    }
                }
            }
            HashMap<Integer, Integer> hpById = new HashMap<>();
            for (int ti = 0; ti < last.turnsLength(); ti++) {
                Turn turn = last.turns(ti);
                hpById.put(turn.robotId(), turn.health());
            }
            int[] over100 = {0, 0, 0}, over500 = {0, 0, 0}, maxHp = {0, 0, 0};
            for (Map.Entry<Integer, Integer> e : hpById.entrySet()) {
                Byte tm = teamById.get(e.getKey());
                if (tm == null || tm == 0) continue;
                int hp = e.getValue();
                maxHp[tm] = Math.max(maxHp[tm], hp);
                if (hp > 100) over100[tm]++;
                if (hp >= 500) over500[tm]++;
            }
            System.out.println(Paths.get(path).getFileName()
                + " lastRound=" + last.roundId()
                + " aliveRatKings=[" + aliveKings[0] + "," + aliveKings[1] + "]"
                + " mod10=[" + (aliveKings[0] % 10) + "," + (aliveKings[1] % 10) + "]"
                + " kingsByHp>100=[" + over100[1] + "," + over100[2] + "]"
                + " kingsByHp>=500=[" + over500[1] + "," + over500[2] + "]"
                + " maxHp=[" + maxHp[1] + "," + maxHp[2] + "]");
        }
    }
}
