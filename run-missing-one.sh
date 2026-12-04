#!/bin/bash
# One missing m48-set game: args <opp> <oppdir> <map> <side(ab|ba)>.
cd "$(dirname "$0")"
export SIM_SKIP_COMPILE=1
opp="$1"; dir="$2"; map="$3"; side="$4"
log="fullset-logs-100/m48-resume-$opp-$map-$side.log"
if [ "$side" = ab ]; then
  ./sim.sh match bossbot build/classes-bossbot "$opp" "$dir" "$map" ab > "$log" 2>&1
else
  ./sim.sh match "$opp" "$dir" bossbot build/classes-bossbot "$map" ba > "$log" 2>&1
fi
echo "$opp $map $side rc=$? $(date -u +%H:%M)" >> fullset-logs-100/m48-resume-progress.log
