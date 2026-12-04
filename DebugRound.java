import battlecode.schema.*;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.util.zip.GZIPInputStream;

/** Debug: dump Round vector contents for a .bc26 file. */
public class DebugRound {
    public static void main(String[] args) throws Exception {
        byte[] raw = Files.readAllBytes(Paths.get(args[0]));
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
        System.out.println("events=" + gw.eventsLength());
        int roundCount = 0;
        Round first = null, last = null;
        byte footerWinner = -1, footerWinType = -1;
        int footerRounds = -1;
        for (int i = 0; i < gw.eventsLength(); i++) {
            EventWrapper ew = gw.events(i);
            byte t = ew.eType();
            if (t == Event.Round) {
                Round r = (Round) ew.e(new Round());
                if (first == null) first = r;
                last = r;
                roundCount++;
            } else if (t == Event.MatchFooter) {
                MatchFooter mf = (MatchFooter) ew.e(new MatchFooter());
                footerWinner = mf.winner(); footerWinType = mf.winType(); footerRounds = mf.totalRounds();
                System.out.println("MatchFooter event idx=" + i + " winnerByte=" + footerWinner
                    + " winTypeByte=" + footerWinType + " totalRounds=" + footerRounds);
            } else if (t == Event.GameHeader) {
                GameHeader gh = (GameHeader) ew.e(new GameHeader());
                System.out.println("GameHeader event idx=" + i + " teams=" + gh.teamsLength()
                    + " team0=" + gh.teams(0).packageName() + "/" + gh.teams(0).name()
                    + " team1=" + gh.teams(1).packageName() + "/" + gh.teams(1).name());
            } else if (t == Event.MatchHeader) {
                MatchHeader mh = (MatchHeader) ew.e(new MatchHeader());
                System.out.println("MatchHeader event idx=" + i + " map=" + mh.map().name() + " maxRounds=" + mh.maxRounds());
            } else {
                System.out.println("event idx=" + i + " eType=" + t + " (" + Event.name(t) + ")");
            }
        }
        System.out.println("roundCount=" + roundCount);
        dumpRound("first", first);
        dumpRound("last", last);
    }

    static void dumpRound(String label, Round r) {
        if (r == null) { System.out.println(label + ": null"); return; }
        System.out.println(label + " roundId=" + r.roundId()
            + " teamIds=" + vec(r, "teamIds")
            + " kings=" + vec(r, "teamAliveRatKings")
            + " cheese=" + vec(r, "teamCheeseTransferred")
            + " cat=" + vec(r, "teamCatDamage")
            + " babyRats=" + vec(r, "teamAliveBabyRats")
            + " turns=" + r.turnsLength() + " died=" + r.diedIdsLength());
    }

    static String vec(Round r, String which) {
        StringBuilder sb = new StringBuilder("[");
        try {
            int n = 0;
            if (which.equals("teamIds")) n = r.teamIdsLength();
            else if (which.equals("teamAliveRatKings")) n = r.teamAliveRatKingsLength();
            else if (which.equals("teamCheeseTransferred")) n = r.teamCheeseTransferredLength();
            else if (which.equals("teamCatDamage")) n = r.teamCatDamageLength();
            else if (which.equals("teamAliveBabyRats")) n = r.teamAliveBabyRatsLength();
            for (int i = 0; i < n; i++) {
                if (i > 0) sb.append(",");
                if (which.equals("teamIds")) sb.append(r.teamIds(i));
                else if (which.equals("teamAliveRatKings")) sb.append(r.teamAliveRatKings(i));
                else if (which.equals("teamCheeseTransferred")) sb.append(r.teamCheeseTransferred(i));
                else if (which.equals("teamCatDamage")) sb.append(r.teamCatDamage(i));
                else if (which.equals("teamAliveBabyRats")) sb.append(r.teamAliveBabyRats(i));
            }
        } catch (Exception e) { sb.append("ERR:" + e); }
        return sb.append("]").toString();
    }
}
