package bossbot3;

import battlecode.common.*;

/**
 * Shared-array layout (food's public protocol — a wire format, kept so
 * replays/tools keep working) + squeak protocol.
 * Layout: 0 symmetry | 1 start king pos | 2-6 king positions | 7 alive bits |
 * 8 SOS bits | 9 form loc | 10 mine count | 11-59 mine locs (49 max) |
 * 60/61 shared cat loc (step e) | 62/63 last avg enemy loc (SOS detail).
 * The shared array is 64 slots (0..63) — nothing may sit at 64+.
 * Squeak: 32-bit int, top 4 bits = type. Types: 0 BECOME_KING,
 * 1 ENEMY_KING, 2 CHEESE_MINE, 3 SYMMETRY, 4 ENEMY (two full locs),
 * 5 PRESENCE, 7 CAT (last-seen cat location, full precision).
 * Own code; protocol numbers cited from the winners' postmortems/repos.
 * NOTE: there is NO rally point in bossbot3 — no S_RALLY, no SQ_RALLY.
 */
public class Comms {
    public static final int S_SYMMETRY = 0;
    public static final int S_START_KING = 1;
    public static final int S_KINGS = 2;
    public static final int S_ALIVE = 7;
    public static final int S_SOS = 8;
    public static final int S_FORM = 9;
    public static final int S_MINE_COUNT = 10;
    public static final int S_MINES = 11;
    /** Step-(e) shared cat location, full precision (+1 so 0 means none). */
    public static final int S_CAT_X = 60;
    public static final int S_CAT_Y = 61;
    /** Last average enemy location (SOS detail), full precision (+1). */
    public static final int S_AVG_ENEMY_X = 62;
    public static final int S_AVG_ENEMY_Y = 63;

    public static final int SQ_BECOME_KING = 0;
    public static final int SQ_ENEMY_KING = 1;
    public static final int SQ_MINE = 2;
    public static final int SQ_SYMMETRY = 3;
    public static final int SQ_ENEMY = 4;
    public static final int SQ_PRESENCE = 5;
    public static final int SQ_CAT = 7;

    public static int lossyDivisor = 1;
    public static int lossyHeightMod = 1;
    public static boolean lossyInit = false;

    public static void initLossy() {
        if (lossyInit) return;
        if (G.mapW * G.mapH <= 1024) {
            lossyDivisor = 1;
            lossyHeightMod = G.mapH;
        } else {
            lossyDivisor = 2;
            lossyHeightMod = (G.mapH + 1) / 2;
        }
        lossyInit = true;
    }

    /** Lossy encode, +1 so 0 means none. */
    public static int encodeLoc(MapLocation loc) {
        initLossy();
        return (loc.x / lossyDivisor) * lossyHeightMod + (loc.y / lossyDivisor) + 1;
    }

    public static MapLocation decodeLoc(int encoded) {
        initLossy();
        int raw = encoded - 1;
        int rx = raw / lossyHeightMod;
        int ry = raw % lossyHeightMod;
        return new MapLocation(rx * lossyDivisor, ry * lossyDivisor);
    }

    /** Full precision: x 6 bits | y 6 bits. */
    public static int encodeFull(MapLocation loc) {
        return (loc.x << 6) | loc.y;
    }

    public static MapLocation decodeFull(int encoded) {
        return new MapLocation((encoded >> 6) & 0x3F, encoded & 0x3F);
    }

    public static int encodeFullNone(MapLocation loc) {
        return loc == null ? 0 : encodeFull(loc) + 1;
    }

    public static MapLocation decodeFullNone(int encoded) {
        return encoded == 0 ? null : decodeFull(encoded - 1);
    }

    public static int encodeSqueakRaw(int type, int data) {
        return (type << 28) | (data & 0x0FFFFFFF);
    }

    public static int squeakType(int s) { return (s >> 28) & 0xF; }
    public static int squeakData(int s) { return s & 0x0FFFFFFF; }

    // ---------- shared array reads (any robot) ----------

    public static void sync() throws GameActionException {
        if (G.symmetry == 0) {
            int sym = G.rc.readSharedArray(S_SYMMETRY);
            if (sym >= 1 && sym <= 3) {
                G.symmetry = sym;
                if (G.startKingLoc != null) {
                    G.enemyKingLoc = G.symLoc(G.startKingLoc);
                    G.enemyKingLastSeen = G.roundNum;
                    G.computePossibleEnemySpawns();
                }
            }
        }
        for (int i = 0; i < 5; i++) {
            int v = G.rc.readSharedArray(S_KINGS + i);
            G.kingLocs[i] = (v == 0) ? null : decodeLoc(v);
        }
        int sk = G.rc.readSharedArray(S_START_KING);
        if (sk != 0) {
            G.startKingLoc = decodeLoc(sk);
            G.computePossibleEnemySpawns();
        }
        int f = G.rc.readSharedArray(S_FORM);
        G.formLoc = (f == 0) ? null : decodeLoc(f);
        int sos = G.rc.readSharedArray(S_SOS);
        G.sosActive = sos != 0;
        G.kingSOS = G.sosActive;
        G.sosLoc = null;
        if (G.sosActive) {
            for (int i = 0; i < 5; i++) {
                if ((sos & (1 << i)) != 0 && G.kingLocs[i] != null) { G.sosLoc = G.kingLocs[i]; break; }
            }
        }
        int mc = G.rc.readSharedArray(S_MINE_COUNT);
        if (mc != G.sharedMineCount) {
            G.sharedMineCount = mc;
            for (int i = 0; i < mc && i < 53; i++) {
                int v = G.rc.readSharedArray(S_MINES + i);
                if (v != 0) {
                    MapLocation m = decodeLoc(v);
                    G.addMine(m);
                    if (G.symmetry != 0) {
                        MapLocation s = G.symLoc(m);
                        if (s != null) G.addMine(s);
                    }
                }
            }
        }
        int alive = G.rc.readSharedArray(S_ALIVE);
        if (alive == G.aliveBitsPrev) G.aliveBitsStaleTurns++;
        else G.aliveBitsStaleTurns = 0;
        G.aliveBitsPrev = alive;
    }

    // ---------- king writes ----------

    public static void claimKingIndex() throws GameActionException {
        if (G.myKingIndex >= 0) return;
        for (int i = 0; i < 5; i++) {
            if (G.rc.readSharedArray(S_KINGS + i) == 0) {
                G.myKingIndex = i;
                return;
            }
        }
        G.myKingIndex = 5;
    }

    public static void writeKingPos() throws GameActionException {
        if (G.myKingIndex < 0 || G.myKingIndex >= 5) return;
        G.rc.writeSharedArray(S_KINGS + G.myKingIndex, encodeLoc(G.myLoc));
    }

    public static void writeStartKingPos() throws GameActionException {
        if (G.rc.readSharedArray(S_START_KING) == 0) {
            G.rc.writeSharedArray(S_START_KING, encodeLoc(G.myLoc));
            G.startKingLoc = G.myLoc;
            G.computePossibleEnemySpawns();
        }
    }

    public static void toggleAliveBit() throws GameActionException {
        if (G.myKingIndex < 0 || G.myKingIndex >= 5) return;
        int bits = G.rc.readSharedArray(S_ALIVE);
        G.rc.writeSharedArray(S_ALIVE, bits ^ (1 << G.myKingIndex));
    }

    public static void clearDeadKing(int idx) throws GameActionException {
        G.rc.writeSharedArray(S_KINGS + idx, 0);
        int sos = G.rc.readSharedArray(S_SOS);
        G.rc.writeSharedArray(S_SOS, sos & ~(1 << idx));
    }

    public static void setSOS(boolean on) throws GameActionException {
        if (G.myKingIndex < 0 || G.myKingIndex >= 5) return;
        int bits = G.rc.readSharedArray(S_SOS);
        if (on) bits |= (1 << G.myKingIndex);
        else bits &= ~(1 << G.myKingIndex);
        G.rc.writeSharedArray(S_SOS, bits);
    }

    public static void writeSymmetry(int sym) throws GameActionException {
        G.rc.writeSharedArray(S_SYMMETRY, sym);
    }

    public static void writeMine(MapLocation m) throws GameActionException {
        int enc = encodeLoc(m);
        int mc = G.rc.readSharedArray(S_MINE_COUNT);
        for (int i = 0; i < mc; i++)
            if (G.rc.readSharedArray(S_MINES + i) == enc) return;
        if (S_MINES + mc >= 60) return; // slots 60..63 are cat + avg-enemy
        G.rc.writeSharedArray(S_MINES + mc, enc);
        G.rc.writeSharedArray(S_MINE_COUNT, mc + 1);
        G.sharedMineCount = mc + 1;
    }

    public static void writeFormLoc(MapLocation loc) throws GameActionException {
        G.rc.writeSharedArray(S_FORM, loc == null ? 0 : encodeLoc(loc));
        G.formLoc = loc;
    }

    /** Step (e): king publishes the last-seen cat location. */
    public static void writeCatLoc(MapLocation loc) throws GameActionException {
        G.rc.writeSharedArray(S_CAT_X, loc == null ? 0 : loc.x + 1);
        G.rc.writeSharedArray(S_CAT_Y, loc == null ? 0 : loc.y + 1);
    }

    /** SOS detail: last average enemy location (own slots 62/63). */
    public static void writeAvgEnemy(MapLocation loc) throws GameActionException {
        G.rc.writeSharedArray(S_AVG_ENEMY_X, loc == null ? 0 : loc.x + 1);
        G.rc.writeSharedArray(S_AVG_ENEMY_Y, loc == null ? 0 : loc.y + 1);
    }

    // ---------- squeaks ----------

    public static boolean squeak(int data) throws GameActionException {
        if (G.squeakedThisTurn) return false;
        boolean ok = G.rc.squeak(data);
        if (ok) G.squeakedThisTurn = true;
        return ok;
    }

    public static void squeakSymmetry() throws GameActionException {
        squeak(encodeSqueakRaw(SQ_SYMMETRY, G.symmetry));
    }

    public static void squeakMine(MapLocation m) throws GameActionException {
        squeak(encodeSqueakRaw(SQ_MINE, encodeLoc(m)));
    }

    public static void squeakEnemyKing() throws GameActionException {
        if (G.enemyKingLoc != null)
            squeak(encodeSqueakRaw(SQ_ENEMY_KING, encodeFull(G.enemyKingLoc)));
    }

    public static void squeakBecomeKing(MapLocation centre) throws GameActionException {
        squeak(encodeSqueakRaw(SQ_BECOME_KING, encodeLoc(centre)));
    }

    public static void squeakEnemies(MapLocation l1, MapLocation l2) throws GameActionException {
        int d = (encodeFullNone(l1) << 13) | encodeFullNone(l2);
        squeak(encodeSqueakRaw(SQ_ENEMY, d));
    }

    /** GST Presence squeak: nearest enemy loc (12b) + my HP (7b) + enemy HP (7b). */
    public static void squeakPresence(MapLocation enemyLoc, int enemyHP) throws GameActionException {
        if (enemyLoc == null) return;
        int myHP = G.rc.getHealth();
        if (myHP > 127) myHP = 127;
        if (enemyHP > 127) enemyHP = 127;
        int d = (encodeFull(enemyLoc) << 14) | (myHP << 7) | enemyHP;
        squeak(encodeSqueakRaw(SQ_PRESENCE, d));
    }

    /** Step (e): share a cat location by squeak. */
    public static void squeakCat(MapLocation catLoc) throws GameActionException {
        if (catLoc == null) return;
        squeak(encodeSqueakRaw(SQ_CAT, encodeFull(catLoc)));
    }

    /** Fold one Presence report into G's presence table (dedup by location). */
    static void foldPresence(MapLocation enemyLoc, int myHP, int enemyHP, MapLocation senderLoc) {
        if (senderLoc != null && G.presCount < 16) {
            boolean dup = false;
            for (int i = 0; i < G.presCount; i++)
                if (G.presLoc[i].equals(senderLoc)) { dup = true; break; }
            if (!dup) {
                G.presLoc[G.presCount] = senderLoc;
                G.presHP[G.presCount] = myHP;
                G.presIsEnemy[G.presCount] = false;
                G.presCount++;
            }
        }
        if (enemyLoc != null && G.presCount < 16) {
            boolean dup = false;
            for (int i = 0; i < G.presCount; i++)
                if (G.presLoc[i].equals(enemyLoc)) { dup = true; break; }
            if (!dup) {
                G.presLoc[G.presCount] = enemyLoc;
                G.presHP[G.presCount] = enemyHP;
                G.presIsEnemy[G.presCount] = true;
                G.presCount++;
            }
        }
    }

    /** Process squeaks from this and last round. Returns true if we should resqueak enemy king. */
    public static boolean listen() throws GameActionException {
        boolean resqueakKing = false;
        for (int r = Math.max(0, G.roundNum - 1); r <= G.roundNum; r++) {
            Message[] msgs = G.rc.readSqueaks(r);
            for (Message msg : msgs) {
                if (msg.getSenderID() == G.myID) continue;
                int data = msg.getBytes();
                int type = squeakType(data);
                int payload = squeakData(data);
                MapLocation sender = msg.getSource();
                if (type == SQ_SYMMETRY) {
                    if (G.symmetry == 0 && payload >= 1 && payload <= 3) {
                        G.symmetry = payload;
                        if (G.startKingLoc != null) {
                            G.enemyKingLoc = G.symLoc(G.startKingLoc);
                            G.enemyKingLastSeen = G.roundNum;
                            G.computePossibleEnemySpawns();
                        }
                    }
                } else if (type == SQ_ENEMY_KING) {
                    MapLocation loc = decodeFull(payload);
                    if (G.enemyKingLoc == null || msg.getRound() > G.enemyKingLastSeen) {
                        G.enemyKingLoc = loc;
                        G.enemyKingLastSeen = msg.getRound();
                        if (sender != null && G.myLoc.distanceSquaredTo(loc) > sender.distanceSquaredTo(loc))
                            resqueakKing = true;
                    }
                } else if (type == SQ_MINE) {
                    MapLocation m = decodeLoc(payload);
                    G.addMine(m);
                    if (G.symmetry != 0) {
                        MapLocation s = G.symLoc(m);
                        if (s != null) G.addMine(s);
                    }
                } else if (type == SQ_BECOME_KING) {
                    MapLocation c = decodeLoc(payload);
                    if (G.formLoc == null) G.formLoc = c;
                } else if (type == SQ_ENEMY) {
                    MapLocation e1 = decodeFullNone((payload >> 13) & 0x1FFF);
                    MapLocation e2 = decodeFullNone(payload & 0x1FFF);
                    if (G.nearestEnemy == null) {
                        if (e1 != null) {
                            Micro.heardEnemyLoc = e1;
                            Micro.heardEnemyRound = msg.getRound();
                        } else if (e2 != null) {
                            Micro.heardEnemyLoc = e2;
                            Micro.heardEnemyRound = msg.getRound();
                        }
                    }
                    relayTowardKing(data, sender, e1 != null ? e1 : e2);
                } else if (type == SQ_PRESENCE) {
                    MapLocation eLoc = decodeFull((payload >> 14) & 0xFFF);
                    int myHP = (payload >> 7) & 0x7F;
                    int eHP = payload & 0x7F;
                    foldPresence(eLoc, myHP, eHP, sender);
                    // Step (b): Presence already carries an enemy loc — the
                    // king's flee trigger needs a LOCATION, so record it
                    // when the enemy is a threat to my king.
                    MapLocation kLoc = G.nearestKingLoc();
                    if (eLoc != null && kLoc != null &&
                        eLoc.distanceSquaredTo(kLoc) <= 625) {
                        Micro.heardEnemyLoc = eLoc;
                        Micro.heardEnemyRound = msg.getRound();
                    }
                    relayTowardKing(data, sender, eLoc);
                } else if (type == SQ_CAT) {
                    MapLocation c = decodeFull(payload);
                    if (G.catLastSeenLoc == null || msg.getRound() > G.catLastSeenRound) {
                        G.catLastSeenLoc = c;
                        G.catLastSeenRound = msg.getRound();
                    }
                }
            }
        }
        return resqueakKing;
    }

    /**
     * Step (b) warning relay: a squeak is heard within 4 tiles, so a
     * guard 10 tiles from the king cannot warn it directly. If the
     * heard enemy is a threat to my nearest king (within 25 tiles)
     * AND I am closer to that king than the sender was AND I have
     * not squeaked this turn, resqueak the identical message so the
     * warning hops toward the king. Each hop is strictly closer, so
     * at most ~3 hops; only king-threat warnings relay, not chatter.
     */
    static void relayTowardKing(int data, MapLocation sender, MapLocation enemyLoc)
            throws GameActionException {
        if (G.squeakedThisTurn) return;
        if (sender == null || enemyLoc == null) return;
        MapLocation king = G.nearestKingLoc();
        if (king == null) return;
        if (enemyLoc.distanceSquaredTo(king) > 625) return;
        int senderD = sender.distanceSquaredTo(king);
        int myD = G.myLoc.distanceSquaredTo(king);
        if (myD >= senderD) return;
        squeak(data);
    }

    /** King reads squeaks: mines + symmetry + baby-initiated formations go into the shared array. */
    public static void kingListen() throws GameActionException {
        Message[] msgs = G.rc.readSqueaks(G.roundNum - 1);
        for (Message msg : msgs) {
            int data = msg.getBytes();
            int type = squeakType(data);
            int payload = squeakData(data);
            if (type == SQ_MINE) {
                writeMine(decodeLoc(payload));
            } else if (type == SQ_SYMMETRY) {
                int sym = G.rc.readSharedArray(S_SYMMETRY);
                if (sym == 0 && payload >= 1 && payload <= 3) {
                    G.symmetry = payload;
                    writeSymmetry(payload);
                }
            } else if (type == SQ_BECOME_KING) {
                if (G.rc.readSharedArray(S_FORM) == 0) {
                    writeFormLoc(decodeLoc(payload));
                }
            }
        }
    }
}
