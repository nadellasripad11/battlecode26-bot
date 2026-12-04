#!/bin/bash
# fullset.sh — run <botpkg> against the FULL opponent set, backtest-style:
# all 9 opponents x 5 maps x both sides = 90 games, sequentially.
# Usage: ./fullset.sh <botpkg>   e.g. ./fullset.sh v3bot
# Logs go to fullset-logs-v<N>/<opp>.log; parse them into results-v<N>.csv
# with: python3 parse-batch.py "<timestamp>" <botpkg> fullset-logs-v<N>/*.log
# Never touches results.csv or the v1 loop.
set -u
cd "$(dirname "$0")"
BOT="${1:?usage: fullset.sh <botpkg>}"
N="${BOT#v}"; N="${N%bot}"
LOGDIR="fullset-logs-v$N"
mkdir -p "$LOGDIR"
TS="$(date '+%Y-%m-%d %H:%M EST')"
echo "full set starting $TS ($BOT)"
for spec in \
  "lectureplayer build/opp-lecture" \
  "examplefuncsplayer build/opp-example" \
  "benchbot build/opp-food-bench" \
  "sprint2bot build/opp-food-sprint2" \
  "usqualsbot build/opp-food-usquals" \
  "finalsbot build/opp-food" \
  "SPAARK build/opp-spaark" \
  "v_1_18 build/opp-mice3" \
  "Version41 build/opp-gst" ; do
  set -- $spec
  echo "=== $1 ==="
  ./sim.sh batch "$BOT" "build/classes-$BOT" "$1" "$2" DefaultSmall DefaultMedium DefaultLarge Meow ZeroDay 2>&1 | tee "$LOGDIR/$1.log"
done
echo "full set done $(date '+%Y-%m-%d %H:%M EST')"
