import battlecode.schema.*;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.util.zip.GZIPInputStream;
import java.util.*;

/**
 * ScreenGate (M24) — validity gate for bossbot screens.
 * Usage: java ScreenGate <ourPkg> <replay.bc26>...
 *
 * For each replay, asserts the opponent actually loaded and played:
 *  1. opponent babies > 0 at round 25 (Round.teamAliveBabyRats)
 *  2. BOTH starting kings present in Turn data in rounds 1-5 (king ids
 *     detected DYNAMICALLY — C11: the first-king id varies by map, Small 3,
 *     Medium 3, Large 5, Meow 1, ZeroDay 1, so no hardcoded id works.
 *     A king is a Turn with health >= 400 and bytecodesUsed > 0 — cats have
 *     bc == 0, babies have hp <= ~120. Each team starts with exactly one
 *     king, so 2 distinct king ids in r1-5 means both teams loaded. Scoped
 *     to r1-5 on purpose: a 2nd king built later would fake a 2nd id.)
 *  3. opponent cheese transferred > 0 by round 200 (Round.teamCheeseTransferred)
 *
 * Prints PASS/FAIL per game with the three values. Exits 0 if every replay
 * passes, 1 if any fails. A FAIL means the game is BOGUS (opponent never
 * loaded) — its result must not count. Built after the bogus "first winner
 * win" (bossbot 2-0 vs GST, Dec 3 21:31 EST): GST's king id=3 appeared in
 * ZERO Turns across 2000 rounds; GST fielded no robots at all.
 */
public class ScreenGate {
    static class Game {
        String path, teamA, teamB, map;
        int ourIdx = -1, oppIdx = -1;
        int babies25 = -1, cheese200 = -1;
        /** First round in 1..5 where 2 distinct king ids were seen, else -1. */
        int kingsEarlyFullRound = -1;
        Set<Integer> kingsEarly = new TreeSet<>();
        Set<Integer> kingIds = new TreeSet<>();
        int lastRound = -1;
        String failReason = "";
    }

    public static void main(String[] args) throws Exception {
        if (args.length < 2) {
            System.err.println("usage: java ScreenGate <ourPkg> <replay.bc26>...");
            System.exit(2);
        }
        String ourPkg = args[0];
        boolean allPass = true;
        for (int fi = 1; fi < args.length; fi++) {
            Game g = check(args[fi], ourPkg);
            boolean pass = g.babies25 > 0 && g.kingsEarlyFullRound >= 0 && g.cheese200 > 0;
            if (!pass) allPass = false;
            System.out.printf("%s %s opp=%s map=%s babies@r25=%d kings@r1-5=%s kings2ndRound=%s cheese@r200=%d kingsSeen=%s %s%n",
                pass ? "PASS" : "FAIL",
                g.path, g.oppIdx == 0 ? g.teamA : g.teamB, g.map,
                g.babies25,
                g.kingsEarly,
                g.kingsEarlyFullRound >= 0 ? Integer.toString(g.kingsEarlyFullRound) : "NEVER",
                g.cheese200,
                g.kingIds,
                pass ? "" : " <-- BOGUS: " + g.failReason);
        }
        System.exit(allPass ? 0 : 1);
    }

    static Game check(String path, String ourPkg) throws Exception {
        Game g = new Game();
        g.path = path;
        byte[] raw = Files.readAllBytes(Paths.get(path));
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
        int lastBabiesOpp = -1, lastCheeseOpp = -1;
        for (int i = 0; i < gw.eventsLength(); i++) {
            EventWrapper ew = gw.events(i);
            byte t = ew.eType();
            if (t == Event.GameHeader) {
                GameHeader gh = (GameHeader) ew.e(new GameHeader());
                if (gh.teamsLength() >= 2) {
                    g.teamA = gh.teams(0).packageName();
                    g.teamB = gh.teams(1).packageName();
                    g.ourIdx = ourPkg.equals(g.teamA) ? 0 : 1;
                    g.oppIdx = 1 - g.ourIdx;
                }
            } else if (t == Event.MatchHeader) {
                MatchHeader mh = (MatchHeader) ew.e(new MatchHeader());
                g.map = mh.map().name();
            } else if (t == Event.Round) {
                Round r = (Round) ew.e(new Round());
                int rid = r.roundId();
                g.lastRound = rid;
                int babiesOpp = -1, cheeseOpp = -1;
                for (int s = 0; s < r.teamIdsLength() && s < 2; s++) {
                    int team = r.teamIds(s);
                    int idx = (team == 1) ? 0 : 1; // team 1 = side A, team 2 = side B
                    if (idx == g.oppIdx) {
                        babiesOpp = r.teamAliveBabyRats(s);
                        cheeseOpp = r.teamCheeseTransferred(s);
                    }
                }
                if (babiesOpp >= 0) lastBabiesOpp = babiesOpp;
                if (cheeseOpp >= 0) lastCheeseOpp = cheeseOpp;
                if (rid == 25) g.babies25 = babiesOpp;
                if (rid == 200) g.cheese200 = cheeseOpp;
                for (int tn = 0; tn < r.turnsLength(); tn++) {
                    Turn turn = r.turns(tn);
                    if (turn.health() >= 400 && turn.bytecodesUsed() > 0) {
                        g.kingIds.add(turn.robotId());
                        // C11: dynamic king detection — both starting kings
                        // must act in rounds 1-5. No hardcoded ids.
                        if (rid >= 1 && rid <= 5) {
                            g.kingsEarly.add(turn.robotId());
                            if (g.kingsEarly.size() >= 2 && g.kingsEarlyFullRound < 0) {
                                g.kingsEarlyFullRound = rid;
                            }
                        }
                    }
                }
            }
        }
        // Games shorter than r25 / r200: use the final round's values.
        if (g.babies25 < 0) g.babies25 = lastBabiesOpp;
        if (g.cheese200 < 0) g.cheese200 = lastCheeseOpp;
        if (g.babies25 <= 0) g.failReason += "opponent babies<=0 at r25; ";
        if (g.kingsEarlyFullRound < 0) g.failReason += "only " + g.kingsEarly.size() + " distinct king id(s) in Turns r1-5 (need 2); ";
        if (g.cheese200 <= 0) g.failReason += "opponent cheese<=0 by r200; ";
        return g;
    }
}
