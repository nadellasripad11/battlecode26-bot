#!/bin/bash
# fullset-parallel.sh — run <botpkg> against the FULL opponent set in
# parallel groups (90 games total).
# Usage: ./fullset-parallel.sh <botpkg> [groups]
#   groups: 3 (default) or 5 (or 4 as a memory fallback).
#   3 groups: g1 lecture/example/bench, g2 sprint2/usquals/finals,
#             g3 SPAARK/3Mice/GST.
#   5 groups: g1 lecture/GST, g2 example/finals, g3 bench/usquals,
#             g4 sprint2/3Mice, g5 SPAARK (balanced by game duration).
#   4 groups: g1 lecture/SPAARK, g2 example/GST, g3 bench/usquals,
#             g4 sprint2/finals/3Mice.
# Logs go to fullset-logs-v<N>/<opp>.log (same layout as fullset.sh).
# Parse them into results-v<N>.csv with parse-batch.py BEFORE any later
# cycle overwrites them. Never touches results.csv or the v1 loop.
# The bot is compiled ONCE up front; the groups run with
# SIM_SKIP_COMPILE=1 so they never compile concurrently into the same
# classes dir (javac race). Groups are disjoint by opponent, so simlogs/
# and matches/ filenames (which include both teams + map) never collide.
# MEMORY CEILING: each game JVM grows to ~0.85-1.3GB RSS. 10 concurrent
# games would need ~10GB and OOM this 7.9GB box. Never exceed 5 groups.
set -u
cd "$(dirname "$0")"
BOT="${1:?usage: fullset-parallel.sh <botpkg> [groups]}"
NGROUPS="${2:-3}"
N="${BOT#v}"; N="${N%bot}"
LOGDIR="fullset-logs-v$N"
mkdir -p "$LOGDIR"
START=$(date +%s)
echo "parallel full set starting $(date '+%Y-%m-%d %H:%M EST') ($BOT, $NGROUPS groups)"
./sim.sh compile src "$BOT" "build/classes-$BOT" || { echo "COMPILE FAIL for $BOT"; exit 1; }

run_group() {
  local tag="$1"; shift
  for spec in "$@"; do
    set -- $spec
    echo "=== $1 ($tag) ==="
    SIM_SKIP_COMPILE=1 ./sim.sh batch "$BOT" "build/classes-$BOT" "$1" "$2" DefaultSmall DefaultMedium DefaultLarge Meow ZeroDay 2>&1 | tee "$LOGDIR/$1.log"
  done
}

case "$NGROUPS" in
  5)
    run_group g1 "lectureplayer build/opp-lecture" "Version41 build/opp-gst" &
    P1=$!
    run_group g2 "examplefuncsplayer build/opp-example" "finalsbot build/opp-food" &
    P2=$!
    run_group g3 "benchbot build/opp-food-bench" "usqualsbot build/opp-food-usquals" &
    P3=$!
    run_group g4 "sprint2bot build/opp-food-sprint2" "v_1_18 build/opp-mice3" &
    P4=$!
    run_group g5 "SPAARK build/opp-spaark" &
    P5=$!
    wait $P1; R1=$?
    wait $P2; R2=$?
    wait $P3; R3=$?
    wait $P4; R4=$?
    wait $P5; R5=$?
    RC="$R1/$R2/$R3/$R4/$R5"
    ;;
  4)
    run_group g1 "lectureplayer build/opp-lecture" "SPAARK build/opp-spaark" &
    P1=$!
    run_group g2 "examplefuncsplayer build/opp-example" "Version41 build/opp-gst" &
    P2=$!
    run_group g3 "benchbot build/opp-food-bench" "usqualsbot build/opp-food-usquals" &
    P3=$!
    run_group g4 "sprint2bot build/opp-food-sprint2" "finalsbot build/opp-food" "v_1_18 build/opp-mice3" &
    P4=$!
    wait $P1; R1=$?
    wait $P2; R2=$?
    wait $P3; R3=$?
    wait $P4; R4=$?
    RC="$R1/$R2/$R3/$R4"
    ;;
  *)
    run_group g1 \
      "lectureplayer build/opp-lecture" \
      "examplefuncsplayer build/opp-example" \
      "benchbot build/opp-food-bench" &
    P1=$!
    run_group g2 \
      "sprint2bot build/opp-food-sprint2" \
      "usqualsbot build/opp-food-usquals" \
      "finalsbot build/opp-food" &
    P2=$!
    run_group g3 \
      "SPAARK build/opp-spaark" \
      "v_1_18 build/opp-mice3" \
      "Version41 build/opp-gst" &
    P3=$!
    wait $P1; R1=$?
    wait $P2; R2=$?
    wait $P3; R3=$?
    RC="$R1/$R2/$R3"
    ;;
esac
END=$(date +%s)
echo "parallel full set done $(date '+%Y-%m-%d %H:%M EST') (wall $(( (END-START)/60 ))m$(( (END-START)%60 ))s, groups exit $RC)"
# Verify every opponent log has its 10 games; a short log means that
# group's batch died mid-way (re-run only that opponent, after parsing
# what finished, so nothing is lost or double-counted).
for f in "$LOGDIR"/*.log; do
  n=$(grep -c "wins" "$f" 2>/dev/null || true)
  echo "  $(basename "$f"): $n game lines"
done
