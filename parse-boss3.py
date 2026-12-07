#!/usr/bin/env python3
"""parse-boss3.py — convert sim.sh batch logs into results-boss3.csv rows.

Usage: parse-boss3.py <timestamp> <logfile> [<logfile> ...]
  Same columns as results-boss2.csv (headerless): timestamp,opponent,map,
  side,winner,rounds,reason. Winner value is 'bossbot3'. Appends rows to
  results-boss3.csv and prints a per-opponent summary. The SUMMARY line
  is ignored (it is derived, not a game). Never touches results-boss.csv,
  results-boss2.csv or results.csv.
"""
import re, sys, csv
from collections import defaultdict

GAME = re.compile(
    r"^(\S+)-vs-(\S+)-on-(\S+)-(ab|ba|x10) :: .*?(\S+) \([AB]\) wins \(round (\d+)\) :: .* Reason: (.*)$"
)

BOTPKG = "bossbot3"

def main():
    ts = sys.argv[1]
    logs = sys.argv[2:]
    outfile = "results-boss3.csv"
    rows = []
    for path in logs:
        with open(path) as f:
            for line in f:
                line = line.rstrip("\n")
                m = GAME.match(line)
                if not m:
                    continue
                a, b, mapname, suffix, winner, rounds, reason = m.groups()
                opp = b if a == BOTPKG else a
                # ab/ba encode the side directly; -x10 games list bossbot3
                # first when it is A, so derive the side from team order.
                if suffix == "ab":
                    side = "A"
                elif suffix == "ba":
                    side = "B"
                else:
                    side = "A" if a == BOTPKG else "B"
                rows.append([ts, opp, mapname, side, winner, rounds, reason])
    with open(outfile, "a", newline="") as f:
        w = csv.writer(f)
        w.writerows(rows)
    wins = defaultdict(lambda: [0, 0])
    for r in rows:
        wins[r[1]][1] += 1
        if r[4] == BOTPKG:
            wins[r[1]][0] += 1
    total_w = sum(v[0] for v in wins.values())
    total_n = sum(v[1] for v in wins.values())
    for opp in sorted(wins):
        w_, n = wins[opp]
        print(f"{opp}: {BOTPKG} {w_}/{n}")
    print(f"OVERALL: {BOTPKG} {total_w}/{total_n} = {100.0 * total_w / total_n:.1f}%")

if __name__ == "__main__":
    main()
