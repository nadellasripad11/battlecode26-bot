#!/bin/bash
# M80 fort-edge trap ring screen (tag -m80). See design/m80-design.md.
# Screens: GST Medium ab+ba (pass bar: >=3 trap triggers in the two GST
# screens OR death rounds +50 vs M85 baseline r286/r327, KingProbe),
# finalsbot Large ab (r245 kill MUST hold — hard fail), benchbot Medium ab
# (win must hold, M85 screen W r842).
# Max 4 concurrent (C17). Gate every replay with screen-gate.sh after.
cd "$(dirname "$0")"
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export PATH="$JAVA_HOME/bin:$PATH"
./sim.sh compile src bossbot build/classes-bossbot || { echo "COMPILE FAIL"; exit 1; }
export SIM_SKIP_COMPILE=1
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot Version41 build/opp-gst DefaultMedium ab-m80 > screen-m80-gst-ab.log 2>&1 &
SYSOUT=true ./sim.sh match Version41 build/opp-gst bossbot build/classes-bossbot DefaultMedium ba-m80 > screen-m80-gst-ba.log 2>&1 &
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot finalsbot build/opp-food DefaultLarge ab-m80 > screen-m80-finals.log 2>&1 &
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot benchbot build/opp-food-bench DefaultMedium ab-m80 > screen-m80-bench.log 2>&1 &
wait
echo "M80 screen done"
grep -h "wins (round" screen-m80-*.log
