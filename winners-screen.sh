#!/bin/bash
# winners-screen.sh — run <botpkg> vs the 6 winner bots only (60 games).
# Usage: ./winners-screen.sh <botpkg>
#   4 groups: g1 sprint2/usquals, g2 finals/3Mice, g3 SPAARK, g4 GST.
#   Logs to fullset-logs-v<N>/<opp>.log. Parse with parse-batch.py BEFORE
#   any later cycle overwrites them. Max 4 concurrent games (memory ceiling).
set -u
cd "$(dirname "$0")"
BOT="${1:?usage: winners-screen.sh <botpkg>}"
N="${BOT#v}"; N="${N%bot}"
LOGDIR="fullset-logs-v$N"
mkdir -p "$LOGDIR"
START=$(date +%s)
echo "winners screen starting $(date '+%Y-%m-%d %H:%M EST') ($BOT, 4 groups, 60 games)"
./sim.sh compile src "$BOT" "build/classes-$BOT" || { echo "COMPILE FAIL for $BOT"; exit 1; }

run_group() {
  local tag="$1"; shift
  for spec in "$@"; do
    set -- $spec
    echo "=== $1 ($tag) ==="
    SIM_SKIP_COMPILE=1 ./sim.sh batch "$BOT" "build/classes-$BOT" "$1" "$2" DefaultSmall DefaultMedium DefaultLarge Meow ZeroDay 2>&1 | tee "$LOGDIR/$1.log"
  done
}

run_group g1 "sprint2bot build/opp-food-sprint2" "usqualsbot build/opp-food-usquals" &
P1=$!
run_group g2 "finalsbot build/opp-food" "v_1_18 build/opp-mice3" &
P2=$!
run_group g3 "SPAARK build/opp-spaark" &
P3=$!
run_group g4 "Version41 build/opp-gst" &
P4=$!
wait $P1; R1=$?
wait $P2; R2=$?
wait $P3; R3=$?
wait $P4; R4=$?
END=$(date +%s)
echo "winners screen done $(date '+%Y-%m-%d %H:%M EST') (wall $(( (END-START)/60 ))m$(( (END-START)%60 ))s, groups exit $R1/$R2/$R3/$R4)"
for f in "$LOGDIR"/sprint2bot.log "$LOGDIR"/usqualsbot.log "$LOGDIR"/finalsbot.log "$LOGDIR"/v_1_18.log "$LOGDIR"/SPAARK.log "$LOGDIR"/Version41.log; do
  n=$(grep -c "wins" "$f" 2>/dev/null || true)
  echo "  $(basename "$f"): $n game lines"
done
