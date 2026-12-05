#!/bin/bash
# M75 squeak-mesh screen (tag -m75). See design/m75-design.md.
# 12 games, 3 batches of 4 (max 4 concurrent, C17).
# Batch 1: GST Medium ab/ba (falsifier games) + canaries (finalsbot Large
# ab — kill must hold W r245 EXACTLY; benchbot Medium ab — win must hold).
# Batch 2: SPAARK + GST Small ab/ba. Batch 3: sprint + usquals Small ab/ba.
# Baselines: GST Medium r286/r327, babies@r125 16 (ba), min king-dist 5.0
# @r150 (ba); Small SPAARK 192/215, GST 131/225, sprint 218/499, usquals
# 280/287; finalsbot kill W r245; benchbot W r835.
# Pass bar: a Small win vs SPAARK or GST, or Small death rounds +100, or
# a Medium/Large win vs a winner bot. Then set #6 (100 games).
# Gate every replay with screen-gate.sh after.
cd "$(dirname "$0")"
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export PATH="$JAVA_HOME/bin:$PATH"
./sim.sh compile src bossbot build/classes-bossbot || { echo "COMPILE FAIL"; exit 1; }
export SIM_SKIP_COMPILE=1
# Batch 1: GST Medium + canaries
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot Version41 build/opp-gst DefaultMedium ab-m75 > screen-m75-gstmed-ab.log 2>&1 &
SYSOUT=true ./sim.sh match Version41 build/opp-gst bossbot build/classes-bossbot DefaultMedium ba-m75 > screen-m75-gstmed-ba.log 2>&1 &
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot finalsbot build/opp-food DefaultLarge ab-m75 > screen-m75-finals.log 2>&1 &
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot benchbot build/opp-food-bench DefaultMedium ab-m75 > screen-m75-bench.log 2>&1 &
wait
# Batch 2: SPAARK + GST Small
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot SPAARK build/opp-spaark DefaultSmall ab-m75 > screen-m75-spaark-ab.log 2>&1 &
SYSOUT=true ./sim.sh match SPAARK build/opp-spaark bossbot build/classes-bossbot DefaultSmall ba-m75 > screen-m75-spaark-ba.log 2>&1 &
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot Version41 build/opp-gst DefaultSmall ab-m75 > screen-m75-gst-ab.log 2>&1 &
SYSOUT=true ./sim.sh match Version41 build/opp-gst bossbot build/classes-bossbot DefaultSmall ba-m75 > screen-m75-gst-ba.log 2>&1 &
wait
# Batch 3: sprint + usquals Small
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot sprint2bot build/opp-food-sprint2 DefaultSmall ab-m75 > screen-m75-sprint-ab.log 2>&1 &
SYSOUT=true ./sim.sh match sprint2bot build/opp-food-sprint2 bossbot build/classes-bossbot DefaultSmall ba-m75 > screen-m75-sprint-ba.log 2>&1 &
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot usqualsbot build/opp-food-usquals DefaultSmall ab-m75 > screen-m75-usquals-ab.log 2>&1 &
SYSOUT=true ./sim.sh match usqualsbot build/opp-food-usquals bossbot build/classes-bossbot DefaultSmall ba-m75 > screen-m75-usquals-ba.log 2>&1 &
wait
echo "M75 screen done"
grep -h "wins (round" screen-m75-*.log
