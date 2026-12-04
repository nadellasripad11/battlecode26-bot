#!/bin/bash
# M76 nomadic mobile mass screen (tag -m76). See design/m76-design.md.
# Screens: GST Medium ab+ba (the falsifier), finalsbot Large ab (record
# whether the kill holds — informational, not a hard fail here).
# Falsifier (miner): on GST, king alive past r400 AND babies@r200 >= 10
# (ratCost at r200 from [KING] lines; death round from the log line).
# Baselines (M32): GST Medium r278/r285, babies@r200 ~8, king dead
# ~r278-305; finalsbot W r245.
# Max 4 concurrent (C17). Gate every replay with screen-gate.sh after.
cd "$(dirname "$0")"
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export PATH="$JAVA_HOME/bin:$PATH"
./sim.sh compile src bossbot build/classes-bossbot || { echo "COMPILE FAIL"; exit 1; }
export SIM_SKIP_COMPILE=1
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot Version41 build/opp-gst DefaultMedium ab-m76 > screen-m76-gst-ab.log 2>&1 &
SYSOUT=true ./sim.sh match Version41 build/opp-gst bossbot build/classes-bossbot DefaultMedium ba-m76 > screen-m76-gst-ba.log 2>&1 &
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot finalsbot build/opp-food DefaultLarge ab-m76 > screen-m76-finals.log 2>&1 &
wait
echo "M76 screen done"
grep -h "wins (round" screen-m76-*.log
