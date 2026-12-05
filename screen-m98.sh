#!/bin/bash
# M98 Small king-hunt screen (tag -m98). See design/m98-design.md.
# Screens (Small only): SPAARK ab/ba, GST ab/ba, sprint2bot ab/ba,
# usqualsbot ab/ba. Canaries: finalsbot Large ab (kill MUST hold W r245
# EXACTLY — hard fail), benchbot Medium ab (win must hold, M85 W r842).
# Set #5 Small baselines (death rounds): SPAARK 192/215, GST 131/225,
# sprint 218/499, usquals 280/287.
# Pass bar: a Small win vs SPAARK or GST, OR Small death rounds +100 vs
# baseline with the kill held. Max 4 concurrent (C17). Gate every replay
# with screen-gate.sh after.
cd "$(dirname "$0")"
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export PATH="$JAVA_HOME/bin:$PATH"
./sim.sh compile src bossbot build/classes-bossbot || { echo "COMPILE FAIL"; exit 1; }
export SIM_SKIP_COMPILE=1
# Batch 1: SPAARK + GST Small
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot SPAARK build/opp-spaark DefaultSmall ab-m98 > screen-m98-spaark-ab.log 2>&1 &
SYSOUT=true ./sim.sh match SPAARK build/opp-spaark bossbot build/classes-bossbot DefaultSmall ba-m98 > screen-m98-spaark-ba.log 2>&1 &
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot Version41 build/opp-gst DefaultSmall ab-m98 > screen-m98-gst-ab.log 2>&1 &
SYSOUT=true ./sim.sh match Version41 build/opp-gst bossbot build/classes-bossbot DefaultSmall ba-m98 > screen-m98-gst-ba.log 2>&1 &
wait
# Batch 2: sprint + usquals Small
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot sprint2bot build/opp-food-sprint2 DefaultSmall ab-m98 > screen-m98-sprint-ab.log 2>&1 &
SYSOUT=true ./sim.sh match sprint2bot build/opp-food-sprint2 bossbot build/classes-bossbot DefaultSmall ba-m98 > screen-m98-sprint-ba.log 2>&1 &
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot usqualsbot build/opp-food-usquals DefaultSmall ab-m98 > screen-m98-usquals-ab.log 2>&1 &
SYSOUT=true ./sim.sh match usqualsbot build/opp-food-usquals bossbot build/classes-bossbot DefaultSmall ba-m98 > screen-m98-usquals-ba.log 2>&1 &
wait
# Batch 3: canaries
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot finalsbot build/opp-food DefaultLarge ab-m98 > screen-m98-finals.log 2>&1 &
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot benchbot build/opp-food-bench DefaultMedium ab-m98 > screen-m98-bench.log 2>&1 &
wait
echo "M98 screen done"
grep -h "wins (round" screen-m98-*.log
