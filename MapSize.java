// MapSize: print map name + size (w x h) for replay files.
// Usage: java -cp build/mining:... MapSize <file.bc26> [more...]
import battlecode.schema.*;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.util.zip.*;

public class MapSize {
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
                    Vec s = mh.map().size();
                    System.out.println(f + " map=" + mh.map().name() + " size=" + s.x() + "x" + s.y());
                    break;
                }
            }
        }
    }
}
