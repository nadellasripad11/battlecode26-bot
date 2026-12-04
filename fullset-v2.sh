#!/bin/bash
# fullset-v2.sh — run v2bot against the FULL opponent set, backtest-style:
# all 9 opponents x 5 maps x both sides = 90 games, sequentially.
# Logs go to fullset-logs/<opp>.log; parse them into results-v2.csv with
# parse-batch.py afterwards. Never touches results.csv or the v1 loop.
set -u
cd "$(dirname "$0")"
mkdir -p fullset-logs
TS="$(date '+%Y-%m-%d %H:%M EST')"
echo "full set starting $TS"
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
  ./sim.sh batch v2bot build/classes-v2bot "$1" "$2" DefaultSmall DefaultMedium DefaultLarge Meow ZeroDay 2>&1 | tee "fullset-logs/$1.log"
done
echo "full set done $(date '+%Y-%m-%d %H:%M EST')"
