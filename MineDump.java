// MineDump: list cheese-mine locations + distances from each king spawn.
// Usage: java -cp build/debug-tools:lib/* MineDump <file.bc26> [more...]
import battlecode.schema.*;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.util.zip.*;

public class MineDump {
    public static void main(String[] args) throws Exception {
        for (String f : args) {
            byte[] raw = Files.readAllBytes(Paths.get(f));
            byte[] data = raw;
            if (raw.length > 2 && raw[0] == (byte) 0x1f && raw[1] == (byte) 0x8b) {
                try (GZIPInputStream gz = new GZIPInputStream(new ByteArrayInputStream(raw));
                     ByteArrayOutputStream out = new ByteArrayOutputStream()) {
                    byte[] buf = new byte[1 << 16];
                    int n;
                    while ((n = gz.read(buf)) > 0) out.write(buf, 0, n);
                    data = out.toByteArray();
                }
            }
            ByteBuffer bb = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
            GameWrapper gw = GameWrapper.getRootAsGameWrapper(bb);
            for (int i = 0; i < gw.eventsLength(); i++) {
                EventWrapper ew = gw.events(i);
                if (ew.eType() == Event.MatchHeader) {
                    MatchHeader mh = (MatchHeader) ew.e(new MatchHeader());
                    GameMap m = mh.map();
                    Vec s = m.size();
                    System.out.println(f + " map=" + m.name() + " size=" + s.x() + "x" + s.y()
                        + " symmetry=" + m.symmetry());
                    InitialBodyTable ib = m.initialBodies();
                    VecTable mines = m.cheeseMines();
                    System.out.println("  mines=" + mines.xsLength());
                    for (int k = 0; k < ib.spawnActionsLength(); k++) {
                        SpawnAction b = ib.spawnActions(k);
                        if (b.robotType() != 2) continue; // RAT_KING
                        System.out.println("  king id=" + b.id() + " team=" + b.team()
                            + " loc=[" + b.x() + "," + b.y() + "]");
                        StringBuilder sb = new StringBuilder("    from king " + b.id() + ": ");
                        for (int j = 0; j < mines.xsLength(); j++) {
                            int mx = mines.xs(j), my = mines.ys(j);
                            int dx = mx - b.x(), dy = my - b.y();
                            sb.append("[").append(mx).append(",").append(my)
                              .append(" d2=").append(dx * dx + dy * dy).append("] ");
                        }
                        System.out.println(sb);
                    }
                    break;
                }
            }
        }
    }
}
