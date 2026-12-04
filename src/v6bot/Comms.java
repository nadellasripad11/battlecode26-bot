package v6bot;

import battlecode.common.*;

/**
 * Shared-array layout (64 slots x 10 bits, kings write only) and squeak
 * protocol. Layout follows the proven food finalsbot scheme:
 *  0 symmetry (0 unknown, 1 rotate, 2 flipX, 3 flipY)
 *  1 starting king position (lossy encoded, +1 so 0 = none)
 *  2-6 current king positions (king i)
 *  7 alive bits (bit i toggled by king i each turn)
 *  8 SOS bits (bit i = king i under attack)
 *  9 form-rat-king location (0 = none)
 * 10 mine count
 * 11-63 mine locations (lossy encoded)
 *
 * Squeak: 32-bit int, top 4 bits = type, rest = payload.
 * Types: 0 BECOME_KING, 1 ENEMY_KING (full loc), 2 CHEESE_MINE (lossy loc),
 *        3 SYMMETRY, 4 ENEMY (two full locs, 13 bits each, 0 = none).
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

    public static final int SQ_BECOME_KING = 0;
    public static final int SQ_ENEMY_KING = 1;
    public static final int SQ_MINE = 2;
    public static final int SQ_SYMMETRY = 3;
    public static final int SQ_ENEMY = 4;

    // lossy encoding: divisor 1 if map fits in 1024 tiles, else 2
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
        // symmetry
        if (G.symmetry == 0) {
            int sym = G.rc.readSharedArray(S_SYMMETRY);
            if (sym >= 1 && sym <= 3) {
                G.symmetry = sym;
                if (G.startKingLoc != null) {
                    G.enemyKingLoc = G.symLoc(G.startKingLoc);
                    G.enemyKingLastSeen = G.roundNum;
                }
            }
        }
        // king positions
        for (int i = 0; i < 5; i++) {
            int v = G.rc.readSharedArray(S_KINGS + i);
            G.kingLocs[i] = (v == 0) ? null : decodeLoc(v);
        }
        // start king
        int sk = G.rc.readSharedArray(S_START_KING);
        if (sk != 0) G.startKingLoc = decodeLoc(sk);
        // form location
        int f = G.rc.readSharedArray(S_FORM);
        G.formLoc = (f == 0) ? null : decodeLoc(f);
        // SOS
        int sos = G.rc.readSharedArray(S_SOS);
        G.sosActive = sos != 0;
        G.sosLoc = null;
        if (G.sosActive) {
            for (int i = 0; i < 5; i++) {
                if ((sos & (1 << i)) != 0 && G.kingLocs[i] != null) { G.sosLoc = G.kingLocs[i]; break; }
            }
        }
        // mines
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
        // alive-bit staleness (dead king detection)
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
        G.myKingIndex = 5; // no free slot
    }

    public static void writeKingPos() throws GameActionException {
        if (G.myKingIndex < 0 || G.myKingIndex >= 5) return;
        G.rc.writeSharedArray(S_KINGS + G.myKingIndex, encodeLoc(G.myLoc));
    }

    public static void writeStartKingPos() throws GameActionException {
        if (G.rc.readSharedArray(S_START_KING) == 0) {
            G.rc.writeSharedArray(S_START_KING, encodeLoc(G.myLoc));
            G.startKingLoc = G.myLoc;
        }
    }

    public static void toggleAliveBit() throws GameActionException {
        if (G.myKingIndex < 0 || G.myKingIndex >= 5) return;
        int bits = G.rc.readSharedArray(S_ALIVE);
        G.rc.writeSharedArray(S_ALIVE, bits ^ (1 << G.myKingIndex));
    }

    /** Clear a dead king's slot (called by a live king). */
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
        if (S_MINES + mc >= 64) return;
        G.rc.writeSharedArray(S_MINES + mc, enc);
        G.rc.writeSharedArray(S_MINE_COUNT, mc + 1);
        G.sharedMineCount = mc + 1;
    }

    public static void writeFormLoc(MapLocation loc) throws GameActionException {
        G.rc.writeSharedArray(S_FORM, loc == null ? 0 : encodeLoc(loc));
        G.formLoc = loc;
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
                    // another rat is gathering a king here; remember it as a form point
                    MapLocation c = decodeLoc(payload);
                    if (G.formLoc == null) G.formLoc = c;
                } else if (type == SQ_ENEMY) {
                    MapLocation e1 = decodeFullNone((payload >> 13) & 0x1FFF);
                    MapLocation e2 = decodeFullNone(payload & 0x1FFF);
                    if (e1 != null && (G.enemyKingLoc == null || true)) {
                        // micro info: remember nearest enemy position via target
                        if (G.nearestEnemy == null) {
                            // only used by micro through G fields; store as a soft target
                            Micro.heardEnemyLoc = e1;
                            Micro.heardEnemyRound = G.roundNum;
                        }
                    }
                    if (e2 != null && Micro.heardEnemyLoc == null) {
                        Micro.heardEnemyLoc = e2;
                        Micro.heardEnemyRound = G.roundNum;
                    }
                }
            }
        }
        return resqueakKing;
    }

    /** King reads squeaks: mines + symmetry go into the shared array. */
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
            }
        }
    }
}
