#!/bin/bash
# fullset100-boss3.sh — the 100-game set for bossbot3 (second rewrite measurement).
# Usage: ./fullset100-boss3.sh [tag]
#   tag: label for this run's logs (default: date +%H%M). Logs to
#   fullset-logs-100-boss3/<tag>-<opp>.log and <tag>-gst-x10.log.
#
# Composition (100 games): the 90-game full set (9 opponents x 5 maps x 2
# sides, via fullset-parallel.sh bossbot3 4) + 10 extra games vs GST
# (Version41, 5 maps x 2 sides, tag -x10). NOTE: loaded games are
# DETERMINISTIC per matchup, so the +10 GST games repeat the GST batch
# matchups — they are a stability check, not new information. The honest
# read is the 90 unique games; the +10 confirm GST's numbers are stable.
# Do NOT edit src/bossbot3 while this runs — the set measures the exact
# build. Max 4 concurrent games (C17). After it finishes: run
# screen-gate.sh (M24, C11-fixed) on ALL 100 replays BEFORE parsing any
# result, then parse with parse-boss3.py and append to results-boss3.csv
# (headerless — cat, never tail -n +2). Never touches results-boss.csv
# or results-boss2.csv.
set -u
cd "$(dirname "$0")"
TAG="${1:-$(date +%H%M)}"
LOGDIR="fullset-logs-100-boss3"
mkdir -p "$LOGDIR"
START=$(date +%s)
echo "bossbot3 100-game set starting $(date '+%Y-%m-%d %H:%M EST') (tag $TAG)"
./sim.sh compile src bossbot3 build/classes-bossbot3 || { echo "COMPILE FAIL for bossbot3"; exit 1; }

# Phase 1: the 90-game full set (4 groups, C17).
./fullset-parallel.sh bossbot3 4 2>&1 | tee "$LOGDIR/$TAG-phase1-90.log"
P1=$?
echo "phase 1 (90 games) done rc=$P1 after $(( $(date +%s) - START ))s"

# Phase 2: +10 vs GST, distinct -x10 tags (batch would overwrite the
# phase-1 GST replays). C17: 4 concurrent max.
run_gst_map() {
  local map="$1"
  SIM_SKIP_COMPILE=1 ./sim.sh match bossbot3 build/classes-bossbot3 Version41 build/opp-gst "$map" -x10 2>&1
  SIM_SKIP_COMPILE=1 ./sim.sh match Version41 build/opp-gst bossbot3 build/classes-bossbot3 "$map" -x10 2>&1
}
for m in DefaultSmall DefaultMedium DefaultLarge Meow; do
  run_gst_map "$m" > "$LOGDIR/$TAG-gst-x10-$m.log" 2>&1 &
done
wait
run_gst_map "ZeroDay" > "$LOGDIR/$TAG-gst-x10-ZeroDay.log" 2>&1
END=$(date +%s)
echo "100-game set done in $(( (END - START) / 60 ))m$(( (END - START) % 60 ))s (tag $TAG)"
echo "NEXT: gate all 100 replays, then parse with parse-boss3.py into results-boss3.csv"
