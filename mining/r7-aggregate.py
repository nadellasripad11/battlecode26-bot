#!/usr/bin/env python3
"""Aggregate miner round-7 curves + king probes for the final deadline 100.
Reads mining/r7-final100/curves/*.txt and kings/*.txt + results-boss.csv.
'Our' side = bossbot (team A in ab games, team B in ba games).
"""
import os, glob, statistics
from collections import defaultdict

CURVES = "mining/r7-final100/curves"
KINGS = "mining/r7-final100/kings"

def parse_curve(path):
    meta, rows = {}, {}
    with open(path) as f:
        for line in f:
            line = line.strip()
            if not line:
                continue
            if line.startswith("#"):
                for kv in line[2:].split():
                    if "=" in kv:
                        k, v = kv.split("=", 1)
                        meta[k] = v
                continue
            if line.startswith("round,"):
                continue
            p = line.split(",")
            rows[int(p[0])] = [int(x) for x in p[1:]]
    return meta, rows

def parse_kings(path):
    meta, rows = {}, []
    with open(path) as f:
        for line in f:
            line = line.strip()
            if not line:
                continue
            if line.startswith("#"):
                for kv in line[2:].split():
                    if "=" in kv:
                        k, v = kv.split("=", 1)
                        meta[k] = v
                continue
            if line.startswith("round,"):
                continue
            p = line.split(",")
            rows.append({"round": int(p[0]), "team": p[1], "kingId": int(p[2]),
                         "x": int(p[3]), "y": int(p[4]), "hp": int(p[5]),
                         "carried": int(p[6]), "bank": int(p[7]),
                         "nearestEnemy": float(p[8]), "allies25": int(p[9]),
                         "enemies25": int(p[10])})
    return meta, rows

def our_idx(meta):
    # returns (our_side, opp_side) as 0 for A / 1 for B in the column layout
    return (0, 1) if meta.get("teamA") == "bossbot" else (1, 0)

games = []
for path in sorted(glob.glob(os.path.join(CURVES, "*.txt"))):
    if "--m37" in path:
        continue
    meta, rows = parse_curve(path)
    kmeta, krows = parse_kings(path.replace("curves", "kings"))
    oi, ei = our_idx(meta)
    # curve cols: transA,transB,kingsA,kingsB,babiesA,babiesB,catA,catB,...
    def col(r, base):
        return rows[r][base + oi] if r in rows else None
    def at(r):
        if r not in rows:
            return None
        v = rows[r]
        return {"trans": v[oi], "transOpp": v[ei], "kings": v[2 + oi],
                "babies": v[4 + oi], "babiesOpp": v[4 + ei], "cat": v[6 + oi],
                "catOpp": v[6 + ei], "bank": (v[2 + oi] - 1) // 10 if v[2 + oi] > 0 else 0}
    opp = meta["teamB"] if meta["teamA"] == "bossbot" else meta["teamA"]
    side = "ab" if meta["teamA"] == "bossbot" else "ba"
    g = {"file": os.path.basename(path), "opp": opp, "map": meta["map"],
         "side": side, "rounds": int(meta["rounds"]), "winner": meta["winner"],
         "weWon": (meta["winner"] == ("A" if side == "ab" else "B")),
         "r125": at(125), "r100": at(100), "r200": at(200), "r75": at(75),
         "r150": at(150), "r50": at(50)}
    # king trajectory (our king = first king id on our side)
    our_king_rows = [k for k in krows if k["team"] == ("A" if side == "ab" else "B")]
    king_ids = sorted(set(k["kingId"] for k in our_king_rows))
    g["kingIds"] = king_ids
    if our_king_rows:
        first = [k for k in our_king_rows if k["kingId"] == king_ids[0]]
        g["kingHp"] = {k["round"]: k["hp"] for k in first}
        g["kingBank"] = {k["round"]: k["bank"] for k in first}
        g["kingNear"] = {k["round"]: k["nearestEnemy"] for k in first}
        g["kingAllies25"] = {k["round"]: k["allies25"] for k in first}
        g["kingEnemies25"] = {k["round"]: k["enemies25"] for k in first}
        g["kingPos"] = {k["round"]: (k["x"], k["y"]) for k in first}
        # first round enemy within 10 of our king = mass arrival
        g["massArrival"] = next((k["round"] for k in first if k["nearestEnemy"] <= 10), None)
        g["firstEnemies25"] = next((k["round"] for k in first if k["enemies25"] >= 3), None)
    games.append(g)

print(f"games parsed: {len(games)}")

# --- 1. death rounds by opponent x map (from CSV, last 100 rows) ---
rows = [l.rstrip("\n") for l in open("results-boss.csv") if l.strip()]
last100 = rows[-100:]
print("\n== death round by opponent x map (final 100, CSV) ==")
bym = defaultdict(list)
for l in last100:
    p = l.split(",")
    bym[(p[1], p[2])].append(int(p[5]))
for k in sorted(bym):
    v = bym[k]
    print(f"{k[0]:20s} {k[1]:14s} n={len(v)} mean={statistics.mean(v):6.1f} min={min(v)} max={max(v)}")

# --- 2. r125 predictor check ---
print("\n== r125 predictor: babies@r125 vs outcome (all 90 curve games) ==")
buckets = defaultdict(lambda: [0, 0])  # babies -> [wins, losses]
for g in games:
    if g["r125"] is None:
        continue
    b = g["r125"]["babies"]
    buckets[b][0 if g["weWon"] else 1] += 1
for b in sorted(buckets):
    w, l = buckets[b]
    print(f"babies@r125={b:2d}: W{b} {w} L {l}")
print("\n== r200 check: transferred@r200 <600 vs winners = income death? ==")
for g in games:
    if g["r200"] and not g["weWon"] and g["opp"] in ("Version41", "SPAARK", "sprint2bot", "usqualsbot"):
        print(f"{g['opp']:12s} {g['map']:14s} {g['side']} r200: babies {g['r200']['babies']}v{g['r200']['babiesOpp']} "
              f"trans {g['r200']['trans']}v{g['r200']['transOpp']} bank~{g['r200']['bank']} rounds={g['rounds']}")

# --- 3. Small games deep dive ---
print("\n== SMALL games (final 100): kill shape ==")
for g in sorted([x for x in games if x["map"] == "DefaultSmall"], key=lambda x: (x["opp"], x["side"])):
    hp = g.get("kingHp", {})
    hp100 = hp.get(100, "?")
    hp125 = hp.get(120, hp.get(130, "?"))
    print(f"{g['opp']:20s} {g['side']} r{g['rounds']:4d} {'WIN' if g['weWon'] else 'LOSS'} "
          f"massArrival(r<=10)={g.get('massArrival')} first3enemies25={g.get('firstEnemies25')} "
          f"kingHp@100={hp100} kingAllies25@100={g.get('kingAllies25', {}).get(100, '?')} "
          f"babies@r100={g['r100']['babies'] if g['r100'] else '?'}v{g['r100']['babiesOpp'] if g['r100'] else '?'} "
          f"trans@r100={g['r100']['trans'] if g['r100'] else '?'}v{g['r100']['transOpp'] if g['r100'] else '?'}")

# --- 4. GST frozen army (ZeroDay + Meow, final 100) ---
print("\n== GST frozen army (ZeroDay/Meow) ==")
for g in sorted([x for x in games if x["opp"] == "Version41" and x["map"] in ("ZeroDay", "Meow")], key=lambda x: (x["map"], x["side"])):
    r = g["r200"]
    print(f"{g['map']:8s} {g['side']} r{g['rounds']:4d} r100: babies {g['r100']['babies']}v{g['r100']['babiesOpp']} "
          f"trans {g['r100']['trans']}v{g['r100']['transOpp']} | r200: babies {r['babies'] if r else '?'}v{r['babiesOpp'] if r else '?'} "
          f"trans {r['trans'] if r else '?'}v{r['transOpp'] if r else '?'} bank~{r['bank'] if r else '?'}")

# --- 5. wins detail (points margins from points.csv) ---
print("\n== our 7 winner wins: points breakdown (points.csv, by filename) ==")
pts = {}
for line in open("points.csv"):
    p = line.strip().split(",")
    if len(p) >= 15 and p[0].endswith(".bc26"):
        pts[p[0]] = p
for g in sorted([x for x in games if x["weWon"] and x["opp"] not in ("lectureplayer", "examplefuncsplayer")], key=lambda x: (x["opp"], x["map"])):
    fn = g["file"].replace(".txt", ".bc26")
    p = pts.get(fn)
    if p:
        # pts: replay,team_a,team_b,map,points_a,points_b,...,winner,rounds,decided_by_points,contact
        pa, pb = int(p[4]), int(p[5])
        ours = pa if g["side"] == "ab" else pb
        print(f"{g['opp']:12s} {g['map']:14s} {g['side']} r{g['rounds']} points {ours}-{100-ours} decided_by_points={p[13]} contact={p[14]}")
    else:
        print(f"{g['opp']:12s} {g['map']:14s} {g['side']} r{g['rounds']} (no points.csv row — stale/overwritten filename)")
