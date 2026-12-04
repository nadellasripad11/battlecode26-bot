#!/usr/bin/env python3
"""parse-batch.py — convert sim.sh batch logs into results-v<N>.csv rows.

Usage: parse-batch.py <timestamp> <botpkg> <logfile> [<logfile> ...]
  botpkg: e.g. v2bot, v3bot — the bot package that was tested.
  The results file is results-v<N>.csv where N is the version number
  extracted from botpkg (v3bot -> results-v3.csv). Winner values are
  the package name (e.g. 'v3bot'). Same columns as results.csv.
  Legacy form without botpkg (timestamp + logs) defaults to v2bot.

Each game line looks like:
  v3bot-vs-benchbot-on-DefaultSmall-ab :: [server]  v3bot (A) wins (round 361) :: [server] Reason: ...
or the reverse order (opponent first, -ba suffix). Appends rows to the
version's results file and prints a per-opponent summary. The SUMMARY
line is ignored (it is derived, not a game). Never touches results.csv.
"""
import re, sys, csv
from collections import defaultdict

GAME = re.compile(
    r"^(\S+)-vs-(\S+)-on-(\S+)-(ab|ba) :: .*?(\S+) \([AB]\) wins \(round (\d+)\) :: .* Reason: (.*)$"
)

def version_num(botpkg):
    # v3bot -> 3 ; v2bot -> 2
    s = botpkg
    if s.startswith("v"):
        s = s[1:]
    if s.endswith("bot"):
        s = s[:-3]
    return s

def main():
    ts = sys.argv[1]
    if len(sys.argv) >= 3 and sys.argv[2].endswith("bot"):
        botpkg = sys.argv[2]
        logs = sys.argv[3:]
    else:
        botpkg = "v2bot"
        logs = sys.argv[2:]
    outfile = f"results-v{version_num(botpkg)}.csv"
    rows = []
    for path in logs:
        with open(path) as f:
            for line in f:
                line = line.rstrip("\n")
                m = GAME.match(line)
                if not m:
                    continue
                a, b, mapname, suffix, winner, rounds, reason = m.groups()
                opp = b if a == botpkg else a
                side = "A" if suffix == "ab" else "B"
                rows.append([ts, opp, mapname, side, winner, rounds, reason])
    with open(outfile, "a", newline="") as f:
        w = csv.writer(f)
        w.writerows(rows)
    wins = defaultdict(lambda: [0, 0])
    for r in rows:
        wins[r[1]][1] += 1
        if r[4] == botpkg:
            wins[r[1]][0] += 1
    total_w = sum(v[0] for v in wins.values())
    total_n = sum(v[1] for v in wins.values())
    for opp in sorted(wins):
        w_, n = wins[opp]
        print(f"{opp}: {botpkg} {w_}/{n}")
    print(f"OVERALL: {botpkg} {total_w}/{total_n} = {100.0 * total_w / total_n:.1f}%")

if __name__ == "__main__":
    main()
