import battlecode.schema.*;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.GZIPInputStream;

/** ScratchCheck: list all CatScratch actions (round, loc) and all actions
 *  targeting a given king id, plus that king's location per round. */
public class ScratchCheck {
    public static void main(String[] args) throws Exception {
        String path = args[0];
        int kingId = Integer.parseInt(args[1]);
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
        for (int i = 0; i < gw.eventsLength(); i++) {
            EventWrapper ew = gw.events(i);
            if (ew.eType() != Event.Round) continue;
            Round r = (Round) ew.e(new Round());
            int rid = r.roundId();
            for (int ti = 0; ti < r.turnsLength(); ti++) {
                Turn turn = r.turns(ti);
                if (turn.robotId() == kingId) {
                    System.out.println("r" + rid + " king " + kingId + " loc=(" + turn.x() + "," + turn.y() + ") hp=" + turn.health());
                }
                for (int ai = 0; ai < turn.actionsTypeLength(); ai++) {
                    byte at = turn.actionsType(ai);
                    if (at == Action.CatScratch) {
                        CatScratch cs = PointsDump.StructActions.catScratchAt(turn, ai);
                        System.out.println("r" + rid + " CatScratch actor=" + turn.robotId() + " loc=" + cs.loc());
                    } else if (at == Action.RatAttack) {
                        RatAttack ra = PointsDump.StructActions.ratAttackAt(turn, ai);
                        if (ra.id() == kingId) System.out.println("r" + rid + " RatAttack actor=" + turn.robotId() + " target=king" + kingId);
                    } else if (at == Action.TriggerTrap) {
                        TriggerTrap tt = PointsDump.StructActions.triggerTrapAt(turn, ai);
                        // trap loc vs king loc checked by reader
                        System.out.println("r" + rid + " TriggerTrap actor=" + turn.robotId() + " trapTeam=" + tt.team() + " loc=" + tt.loc());
                    }
                }
            }
        }
    }
}
