import battlecode.schema.*;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.GZIPInputStream;

/**
 * ModeCheck — what flipped the game to backstab, if anything? (miner round 17, C26)
 *
 * Engine 1.2.6 (decompiled): GameWorld.backstab() is called from exactly three places:
 *   - InternalRobot.bite() on a non-CAT target of another team (cross-team bite)
 *   - InternalRobot.grabRobot() on a robot of another team (cross-team ratnap)
 *   - GameWorld.triggerTrap() when the triggered trap is NOT a cat trap
 *     (backstabber = the trap owner's team)
 * Biting a cat does NOT flip. Cat-trap triggers do NOT flip. Ally bites/grabs are no-ops.
 * setWinnerIfMorePoints() branches on isCooperation(): coop 0.5/0.3/0.2,
 * backstab 0.3/0.5/0.2 — so the mode at game end decides the weights.
 *
 * This tool scans a replay in order and reports the FIRST flip event of each kind,
 * plus the implied mode at game end. Compare against PointsDump's coop/backstab
 * columns and the footer winner to verify which weighting the engine used.
 * Usage: java ModeCheck <file.bc26> [more...]
 */
public class ModeCheck {
    public static void main(String[] args) throws Exception {
        if (args.length == 0) { System.err.println("usage: ModeCheck <file.bc26> [more...]"); System.exit(2); }
        for (String path : args) check(path);
    }

    static void check(String path) throws Exception {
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
        byte winner = -1, winType = -1;
        int totalRounds = -1;
        HashMap<Integer, Byte> teamById = new HashMap<>();
        HashSet<Integer> kingIds = new HashSet<>();
        // loc -> [isRatTrap, ownerTeam]
        HashMap<Integer, int[]> traps = new HashMap<>();
        int firstBite = -1, firstGrab = -1, firstRatTrapTrig = -1, firstCatTrapTrig = -1;
        String firstBiteDetail = "", firstGrabDetail = "", firstTrigDetail = "";
        int nBites = 0, nGrabs = 0, nRatTrig = 0, nCatTrig = 0;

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
                Round r = (Round) ew.e(new Round());
                int rid = r.roundId();
                for (int ti = 0; ti < r.turnsLength(); ti++) {
                    Turn turn = r.turns(ti);
                    int actorId = turn.robotId();
                    Byte actorTeam = teamById.get(actorId);
                    for (int ai = 0; ai < turn.actionsTypeLength(); ai++) {
                        byte at = turn.actionsType(ai);
                        if (at == Action.RatAttack) {
                            RatAttack ra = PointsDump.StructActions.ratAttackAt(turn, ai);
                            Byte targetTeam = teamById.get(ra.id());
                            if (actorTeam != null && targetTeam != null && targetTeam != 0 && !actorTeam.equals(targetTeam)) {
                                nBites++;
                                if (firstBite < 0) {
                                    firstBite = rid;
                                    firstBiteDetail = "actorT" + actorTeam + "->targetT" + targetTeam;
                                }
                            }
                        } else if (at == Action.RatNap) {
                            RatNap rn = PointsDump.StructActions.ratNapAt(turn, ai);
                            Byte targetTeam = teamById.get(rn.id());
                            if (actorTeam != null && targetTeam != null && targetTeam != 0 && !actorTeam.equals(targetTeam)) {
                                nGrabs++;
                                if (firstGrab < 0) {
                                    firstGrab = rid;
                                    firstGrabDetail = "actorT" + actorTeam + "->targetT" + targetTeam;
                                }
                            }
                        } else if (at == Action.SpawnAction) {
                            SpawnAction s = PointsDump.StructActions.spawnAt(turn, ai);
                            teamById.put(s.id(), s.team());
                        } else if (at == Action.UpgradeToRatKing) {
                            kingIds.add(actorId);
                        } else if (at == Action.PlaceTrap) {
                            PlaceTrap p = PointsDump.StructActions.placeTrapAt(turn, ai);
                            traps.put(p.loc(), new int[]{p.isRatTrapType() ? 1 : 0, p.team()});
                        } else if (at == Action.TriggerTrap) {
                            TriggerTrap tt = PointsDump.StructActions.triggerTrapAt(turn, ai);
                            int[] placed = traps.get(tt.loc());
                            if (placed != null) {
                                if (placed[0] == 1) {
                                    // rat trap: flips iff triggering robot's team != trap owner team
                                    if (actorTeam != null && actorTeam != placed[1]) {
                                        nRatTrig++;
                                        if (firstRatTrapTrig < 0) {
                                            firstRatTrapTrig = rid;
                                            firstTrigDetail = "trapT" + placed[1] + " triggeredByT" + actorTeam;
                                        }
                                    }
                                } else {
                                    nCatTrig++;
                                    if (firstCatTrapTrig < 0) firstCatTrapTrig = rid;
                                }
                            }
                        }
                    }
                    if (turn.health() >= 500) kingIds.add(actorId);
                }
            } else if (t == Event.MatchFooter) {
                MatchFooter mf = (MatchFooter) ew.e(new MatchFooter());
                winner = mf.winner(); winType = mf.winType(); totalRounds = mf.totalRounds();
            }
        }
        String winnerStr = (winner == 1) ? "A" : (winner == 2) ? "B" : "?";
        String winTypeStr;
        try { winTypeStr = WinType.name(winType); } catch (Exception e) { winTypeStr = "?" + winType; }
        int firstFlip = -1; String flipKind = "none";
        for (int[] c : new int[][]{{firstBite, 0}, {firstGrab, 1}, {firstRatTrapTrig, 2}}) {
            if (c[0] >= 0 && (firstFlip < 0 || c[0] < firstFlip)) {
                firstFlip = c[0];
                flipKind = c[1] == 0 ? "bite" : c[1] == 1 ? "grab" : "ratTrap";
            }
        }
        System.out.println(Paths.get(path).getFileName()
            + " map=" + map + " rounds=" + totalRounds + " winner=" + winnerStr + " winType=" + winTypeStr
            + " | firstBite=" + (firstBite < 0 ? "-" : firstBite + "(" + firstBiteDetail + ")")
            + " firstGrab=" + (firstGrab < 0 ? "-" : firstGrab + "(" + firstGrabDetail + ")")
            + " firstRatTrapTrig=" + (firstRatTrapTrig < 0 ? "-" : firstRatTrapTrig + "(" + firstTrigDetail + ")")
            + " firstCatTrapTrig=" + (firstCatTrapTrig < 0 ? "-" : firstCatTrapTrig)
            + " | nBites=" + nBites + " nGrabs=" + nGrabs + " nRatTrig=" + nRatTrig + " nCatTrig=" + nCatTrig
            + " | firstFlip=" + (firstFlip < 0 ? "-" : firstFlip + ":" + flipKind)
            + " impliedMode=" + (firstFlip < 0 ? "coop" : "backstab"));
    }
}
