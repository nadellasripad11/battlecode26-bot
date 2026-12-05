import battlecode.schema.*;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.GZIPInputStream;

/**
 * PointsDump — extract final points (score) from a Battlecode 2026 .bc26 replay.
 *
 * Where points live: they are NOT stored in the replay. The engine computes
 * them at the end of a game in GameWorld.setWinnerIfMorePoints() from the
 * final round's totals, and the spec defines the same formula. This tool
 * reads the LAST Round event and applies the spec formula:
 *
 *   share(component, team) = team's total / both teams' total (0 if total is 0)
 *   points(team) = round( wCat*shareCat*100 + wKings*shareKings*100
 *                       + wCheese*shareCheese*100 )
 *   coop mode:     wCat=0.5, wKings=0.3, wCheese=0.2
 *   backstab mode: wCat=0.3, wKings=0.5, wCheese=0.2
 *   Shares are float division (engine-style); the sum is double; Math.round.
 *   (Note: the engine itself stores (int)double i.e. truncates, while the
 *   spec says round(); winners are unaffected in the validation games and
 *   this tool follows the spec/round, as briefed.)
 *
 * Mode (coop vs backstab) is NOT determinable from the replay — proven:
 * the spec + engine say a cross-team bite/grab (or triggering an enemy
 * trap) flips the game to backstab mode forever, and the footer carries no
 * mode field. But BOTH validation games have a cross-team bite/grab in the
 * first ~25 rounds (ZeroDay: bite r23; DefaultLarge: grab r17) and BOTH
 * were scored with COOP weights — their winners match the coop formula
 * only (backstab weights would flip the ZeroDay winner). So the observable
 * trigger does not predict which weights the engine used. Therefore this
 * tool reports mode="unknown", pointsA/B as the coop values (primary), and
 * the backstab values in separate columns. first_enemy_contact records the
 * round of the first cross-team bite/grab as a diagnostic for future work
 * on the mode question (empty if none occurred).
 *
 * Replay conventions (verified from the data): team ids in Round.teamIds
 * and MatchFooter.winner are 1 = side A, 2 = side B.
 *
 * Usage:
 *   java PointsDump [--csv] <file.bc26> [more files...]
 * Default output is one human-readable key=value line per file.
 * --csv prints one points.csv row per file:
 *   replay,team_a,team_b,map,points_a,points_b,points_a_coop,points_b_coop,
 *   points_a_backstab,points_b_backstab,mode,winner,rounds,decided_by_points,
 *   first_enemy_contact
 * Exit code 0 if every file parsed, 1 if any file failed.
 */
public class PointsDump {
    static boolean csvMode = false;

    public static void main(String[] args) throws Exception {
        ArrayList<String> files = new ArrayList<>();
        for (String a : args) {
            if (a.equals("--csv")) csvMode = true;
            else files.add(a);
        }
        if (files.isEmpty()) {
            System.err.println("usage: PointsDump [--csv] <file.bc26> [more...]");
            System.exit(2);
        }
        boolean ok = true;
        for (String path : files) {
            try {
                dump(path);
            } catch (Exception e) {
                System.err.println("FAIL " + path + ": " + e);
                ok = false;
            }
        }
        System.exit(ok ? 0 : 1);
    }

    static void dump(String path) throws Exception {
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

        String teamA = "?", teamB = "?", map = "?";
        Round lastRound = null;
        byte winner = -1, winType = -1;
        int totalRounds = -1;

        // First-enemy-contact diagnostic state: robot id -> team, from
        // initial bodies + SpawnActions (+ created kings, inferred from the
        // UpgradeToRatKing action's actor team). Cats are team 0, so a
        // cross-team bite/grab is target team in {1,2} and != actor team.
        HashMap<Integer, Byte> teamById = new HashMap<>();
        int firstEnemyContact = -1;
        int unclassifiedGrabs = 0;
        int unknownTurnActors = 0;
        byte pendingKingTeam = 0; // team of the next never-seen robot id (created king)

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
                map = mh.map().name();
                InitialBodyTable bodies = mh.map().initialBodies();
                for (int j = 0; j < bodies.spawnActionsLength(); j++) {
                    SpawnAction s = bodies.spawnActions(j);
                    teamById.put(s.id(), s.team());
                }
            } else if (t == Event.Round) {
                Round r = (Round) ew.e(new Round());
                lastRound = r;
                if (firstEnemyContact < 0) {
                    for (int ti = 0; ti < r.turnsLength(); ti++) {
                        Turn turn = r.turns(ti);
                        int actorId = turn.robotId();
                        Byte actorTeam = teamById.get(actorId);
                        if (actorTeam == null) {
                            unknownTurnActors++;
                            if (pendingKingTeam != 0) {
                                teamById.put(actorId, pendingKingTeam);
                                actorTeam = pendingKingTeam;
                                pendingKingTeam = 0;
                            }
                        }
                        for (int ai = 0; ai < turn.actionsTypeLength(); ai++) {
                            byte at = turn.actionsType(ai);
                            if (at == Action.RatAttack) {
                                RatAttack ra = StructActions.ratAttackAt(turn, ai);
                                Byte targetTeam = teamById.get(ra.id());
                                if (actorTeam != null && targetTeam != null
                                        && targetTeam != 0 && !actorTeam.equals(targetTeam)) {
                                    firstEnemyContact = r.roundId();
                                    break;
                                }
                            } else if (at == Action.RatNap) {
                                RatNap rn = StructActions.ratNapAt(turn, ai);
                                Byte targetTeam = teamById.get(rn.id());
                                if (actorTeam != null && targetTeam != null) {
                                    if (targetTeam != 0 && !actorTeam.equals(targetTeam)) {
                                        firstEnemyContact = r.roundId();
                                        break;
                                    }
                                } else {
                                    unclassifiedGrabs++;
                                }
                            } else if (at == Action.SpawnAction) {
                                SpawnAction s = StructActions.spawnAt(turn, ai);
                                teamById.put(s.id(), s.team());
                            } else if (at == Action.UpgradeToRatKing) {
                                if (actorTeam != null) pendingKingTeam = actorTeam;
                            }
                        }
                        if (firstEnemyContact >= 0) break;
                    }
                }
            } else if (t == Event.MatchFooter) {
                MatchFooter mf = (MatchFooter) ew.e(new MatchFooter());
                winner = mf.winner();
                winType = mf.winType();
                totalRounds = mf.totalRounds();
            }
        }
        if (lastRound == null) throw new IllegalStateException("no Round events");
        if (lastRound.teamIdsLength() < 2) throw new IllegalStateException("Round has <2 teams");

        int kingsA = 0, kingsB = 0, cheeseA = 0, cheeseB = 0, catA = 0, catB = 0;
        for (int s = 0; s < lastRound.teamIdsLength(); s++) {
            int team = lastRound.teamIds(s); // 1 = A, 2 = B
            int k = lastRound.teamAliveRatKings(s);
            int c = lastRound.teamCheeseTransferred(s);
            int d = lastRound.teamCatDamage(s);
            if (team == 1) { kingsA = k; cheeseA = c; catA = d; }
            else if (team == 2) { kingsB = k; cheeseB = c; catB = d; }
        }
        int rounds = (totalRounds >= 0) ? totalRounds : lastRound.roundId();

        int[] ptsCoop = points(kingsA, kingsB, cheeseA, cheeseB, catA, catB, false);
        int[] ptsBack = points(kingsA, kingsB, cheeseA, cheeseB, catA, catB, true);
        // Mode is unknown (see class javadoc); coop values are primary.
        String mode = "unknown";
        int[] pts = ptsCoop;

        String winnerStr = (winner == 1) ? "A" : (winner == 2) ? "B" : "?";
        String pointsWinner = pts[0] > pts[1] ? "A" : pts[0] < pts[1] ? "B" : "tie";
        String winTypeStr;
        try { winTypeStr = WinType.name(winType); } catch (Exception e) { winTypeStr = "?" + winType; }
        boolean decidedByPoints = (winType == WinType.MORE_POINTS);

        String replay = Paths.get(path).getFileName().toString();
        String contact = firstEnemyContact < 0 ? "" : Integer.toString(firstEnemyContact);
        if (csvMode) {
            System.out.println(replay + "," + teamA + "," + teamB + "," + map
                + "," + pts[0] + "," + pts[1]
                + "," + ptsCoop[0] + "," + ptsCoop[1]
                + "," + ptsBack[0] + "," + ptsBack[1]
                + "," + mode + "," + winnerStr + "," + rounds + "," + decidedByPoints
                + "," + contact);
        } else {
            System.out.println("file=" + path
                + " teamA=" + teamA + " teamB=" + teamB + " map=" + map + " rounds=" + rounds
                + " kingsA=" + kingsA + " kingsB=" + kingsB
                + " cheeseA=" + cheeseA + " cheeseB=" + cheeseB
                + " catA=" + catA + " catB=" + catB
                + " pointsA=" + pts[0] + " pointsB=" + pts[1]
                + " pointsA_coop=" + ptsCoop[0] + " pointsB_coop=" + ptsCoop[1]
                + " pointsA_backstab=" + ptsBack[0] + " pointsB_backstab=" + ptsBack[1]
                + " mode=" + mode + " winner=" + winnerStr + " winType=" + winTypeStr
                + " decided_by_points=" + decidedByPoints
                + " pointsWinner=" + pointsWinner
                + " first_enemy_contact=" + contact
                + " unclassifiedGrabs=" + unclassifiedGrabs
                + " unknownTurnActors=" + unknownTurnActors);
        }
    }

    /** Spec formula: round(wCat*cat% + wKings*kings% + wCheese*cheese%), shares in %. */
    static int[] points(int kingsA, int kingsB, int cheeseA, int cheeseB,
                        int catA, int catB, boolean backstabMode) {
        double wCat = backstabMode ? 0.3 : 0.5;
        double wKings = backstabMode ? 0.5 : 0.3;
        double wCheese = 0.2;
        int totKings = kingsA + kingsB;
        int totCheese = cheeseA + cheeseB;
        int totCat = catA + catB;
        float kingsPctA = totKings == 0 ? 0f : 100f * (float) kingsA / (float) totKings;
        float kingsPctB = totKings == 0 ? 0f : 100f * (float) kingsB / (float) totKings;
        float cheesePctA = totCheese == 0 ? 0f : 100f * (float) cheeseA / (float) totCheese;
        float cheesePctB = totCheese == 0 ? 0f : 100f * (float) cheeseB / (float) totCheese;
        float catPctA = totCat == 0 ? 0f : 100f * (float) catA / (float) totCat;
        float catPctB = totCat == 0 ? 0f : 100f * (float) catB / (float) totCat;
        int pA = (int) Math.round(wCat * (double) catPctA
                                + wKings * (double) kingsPctA
                                + wCheese * (double) cheesePctA);
        int pB = (int) Math.round(wCat * (double) catPctB
                                + wKings * (double) kingsPctB
                                + wCheese * (double) cheesePctB);
        return new int[]{pA, pB};
    }

    /**
     * Struct union members (RatAttack, RatNap, SpawnAction, UpgradeToRatKing)
     * cannot be read through the generated Table-only accessors, so this
     * helper resolves their buffer positions via reflection on Table's
     * protected helpers (Turn.actions is vtable slot 26). The engine jar
     * runs on the plain classpath (no modules), so setAccessible works.
     */
    static final class StructActions {
        static final java.lang.reflect.Method OFF, VEC, IND;
        static final java.lang.reflect.Field BB;

        static {
            try {
                OFF = findMethod(com.google.flatbuffers.Table.class, "__offset", int.class);
                VEC = findMethod(com.google.flatbuffers.Table.class, "__vector", int.class);
                IND = findMethod(com.google.flatbuffers.Table.class, "__indirect", int.class);
                BB = com.google.flatbuffers.Table.class.getDeclaredField("bb");
                OFF.setAccessible(true);
                VEC.setAccessible(true);
                IND.setAccessible(true);
                BB.setAccessible(true);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }

        static java.lang.reflect.Method findMethod(Class<?> c, String name, Class<?>... params) throws Exception {
            for (java.lang.reflect.Method m : c.getDeclaredMethods()) {
                if (m.getName().equals(name) && java.util.Arrays.equals(m.getParameterTypes(), params)) return m;
            }
            throw new NoSuchMethodException(c.getName() + "." + name);
        }

        static int actionTarget(Turn turn, int j) throws Exception {
            int off = (int) OFF.invoke(turn, 26);
            if (off == 0) return -1;
            int elemPos = (int) VEC.invoke(turn, off) + j * 4;
            return (int) IND.invoke(turn, elemPos);
        }

        static ByteBuffer bb(Turn turn) throws Exception {
            return (ByteBuffer) BB.get(turn);
        }

        public static RatAttack ratAttackAt(Turn turn, int j) throws Exception {
            return new RatAttack().__assign(actionTarget(turn, j), bb(turn));
        }

        public static RatNap ratNapAt(Turn turn, int j) throws Exception {
            return new RatNap().__assign(actionTarget(turn, j), bb(turn));
        }

        public static SpawnAction spawnAt(Turn turn, int j) throws Exception {
            return new SpawnAction().__assign(actionTarget(turn, j), bb(turn));
        }

        public static PlaceTrap placeTrapAt(Turn turn, int j) throws Exception {
            return new PlaceTrap().__assign(actionTarget(turn, j), bb(turn));
        }

        public static TriggerTrap triggerTrapAt(Turn turn, int j) throws Exception {
            return new TriggerTrap().__assign(actionTarget(turn, j), bb(turn));
        }

        public static CatScratch catScratchAt(Turn turn, int j) throws Exception {
            return new CatScratch().__assign(actionTarget(turn, j), bb(turn));
        }

        public static ThrowRat throwRatAt(Turn turn, int j) throws Exception {
            return new ThrowRat().__assign(actionTarget(turn, j), bb(turn));
        }

        public static CatFeed catFeedAt(Turn turn, int j) throws Exception {
            return new CatFeed().__assign(actionTarget(turn, j), bb(turn));
        }

        public static UpgradeToRatKing upgradeAt(Turn turn, int j) throws Exception {
            return new UpgradeToRatKing().__assign(actionTarget(turn, j), bb(turn));
        }
    }
}
