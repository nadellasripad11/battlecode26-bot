#!/bin/bash
# M102b hold-the-station screen (tag -m102b). See design/m102b-design.md.
# SMALL ONLY (scope 22:42 EST / 23:05 EST): no Medium/Large games, no
# canaries — the r245 kill and benchbot win are protected by the Small
# gate itself. Screens: SPAARK ab/ba, GST ab/ba, sprint2bot ab/ba,
# usqualsbot ab/ba (8 games, 2 batches of 4).
# Set #5 Small baselines (death rounds): SPAARK 192/215, GST 131/225,
# sprint 218/499, usquals 280/287.
# Pass bar: a Small win vs SPAARK or GST, OR Small death rounds +100 vs
# baseline. Then a SMALL-ONLY validation set (all 9 opponents, both
# sides, 18 games). Max 4 concurrent (C17). Gate every replay with
# screen-gate.sh after.
cd "$(dirname "$0")"
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export PATH="$JAVA_HOME/bin:$PATH"
./sim.sh compile src bossbot build/classes-bossbot || { echo "COMPILE FAIL"; exit 1; }
export SIM_SKIP_COMPILE=1
# Batch 1: SPAARK + GST Small
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot SPAARK build/opp-spaark DefaultSmall ab-m102b > screen-m102b-spaark-ab.log 2>&1 &
SYSOUT=true ./sim.sh match SPAARK build/opp-spaark bossbot build/classes-bossbot DefaultSmall ba-m102b > screen-m102b-spaark-ba.log 2>&1 &
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot Version41 build/opp-gst DefaultSmall ab-m102b > screen-m102b-gst-ab.log 2>&1 &
SYSOUT=true ./sim.sh match Version41 build/opp-gst bossbot build/classes-bossbot DefaultSmall ba-m102b > screen-m102b-gst-ba.log 2>&1 &
wait
# Batch 2: sprint + usquals Small
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot sprint2bot build/opp-food-sprint2 DefaultSmall ab-m102b > screen-m102b-sprint-ab.log 2>&1 &
SYSOUT=true ./sim.sh match sprint2bot build/opp-food-sprint2 bossbot build/classes-bossbot DefaultSmall ba-m102b > screen-m102b-sprint-ba.log 2>&1 &
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot usqualsbot build/opp-food-usquals DefaultSmall ab-m102b > screen-m102b-usquals-ab.log 2>&1 &
SYSOUT=true ./sim.sh match usqualsbot build/opp-food-usquals bossbot build/classes-bossbot DefaultSmall ba-m102b > screen-m102b-usquals-ba.log 2>&1 &
wait
echo "M102b screen done"
grep -h "wins (round" screen-m102b-*.log
