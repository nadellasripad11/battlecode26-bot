#!/bin/bash
# resume-m50m51.sh — finish set #1 (tag m50m51) after the 11:25 EST VM
# replacement killed phase 1 at ~70/90 games. The 5 finished opponents
# (lecture, example, bench, sprint, finals) are already parsed into
# results-vboss.csv (ts 20261204-1125). This runs ONLY the 4 partial
# opponents as 4 parallel groups (C17). Each batch re-runs its 10 games
# (deterministic — identical results, replays overwritten identically)
# and tee rewrites the per-opponent log complete; parse each log ONCE
# after it shows a SUMMARY line. Phase 2 (GST x10) runs separately.
cd "$(dirname "$0")"
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
./sim.sh compile src bossbot build/classes-bossbot || { echo "COMPILE FAIL"; exit 1; }
export SIM_SKIP_COMPILE=1
LOGDIR="fullset-logs-vboss"
run_group() {
  local tag="$1"; shift
  for spec in "$@"; do
    set -- $spec
    echo "=== $1 ($tag) ==="
    SIM_SKIP_COMPILE=1 ./sim.sh batch bossbot build/classes-bossbot "$1" "$2" DefaultSmall DefaultMedium DefaultLarge Meow ZeroDay 2>&1 | tee "$LOGDIR/$1.log"
  done
}
run_group r1 "usqualsbot build/opp-food-usquals" &
P1=$!
run_group r2 "SPAARK build/opp-spaark" &
P2=$!
run_group r3 "Version41 build/opp-gst" &
P3=$!
run_group r4 "v_1_18 build/opp-mice3" &
P4=$!
wait $P1; R1=$?
wait $P2; R2=$?
wait $P3; R3=$?
wait $P4; R4=$?
echo "resume done rc=$R1/$R2/$R3/$R4"
for f in "$LOGDIR"/usqualsbot.log "$LOGDIR"/SPAARK.log "$LOGDIR"/Version41.log "$LOGDIR"/v_1_18.log; do
  n=$(grep -c "wins" "$f" 2>/dev/null || true)
  echo "  $(basename "$f"): $n game lines"
done
