#!/bin/bash
# Resume the OOM-killed m48 final 100-set: 40 missing phase-1 games at
# max 4 concurrent (5 OOM-killed the box), then phase 2 (+10 GST x10)
# in 2 waves (3 maps, then 2 maps) to stay under the memory cap.
cd "$(dirname "$0")"
export SIM_SKIP_COMPILE=1
echo "resume start $(date -u +%H:%M)"
xargs -a fullset-logs-100/m48-missing.txt -P 4 -n 4 ./run-missing-one.sh
echo "resume phase1 done $(date -u +%H:%M)"
run_gst_map() {
  local map="$1"
  SIM_SKIP_COMPILE=1 ./sim.sh match bossbot build/classes-bossbot Version41 build/opp-gst "$map" -x10 > "fullset-logs-100/m48-gst-x10-$map.log" 2>&1
  SIM_SKIP_COMPILE=1 ./sim.sh match Version41 build/opp-gst bossbot build/classes-bossbot "$map" -x10 >> "fullset-logs-100/m48-gst-x10-$map.log" 2>&1
}
for m in DefaultSmall DefaultMedium DefaultLarge; do run_gst_map "$m" & done
wait
for m in Meow ZeroDay; do run_gst_map "$m" & done
wait
echo "phase2 done $(date -u +%H:%M)"
echo "resume games: $(grep -h -c 'wins (round' fullset-logs-100/m48-resume-*.log | awk '{s+=$1} END {print s}')"
echo "x10 games: $(grep -h -c 'wins (round' fullset-logs-100/m48-gst-x10-*.log | awk '{s+=$1} END {print s}')"
