#!/bin/bash
# M73b pack foraging screen (tag -m73b). See design/m73b-design.md.
# Screens: GST Medium ab+ba (the trade shape), finalsbot Large ab
# (kill MUST hold — hard fail if lost), benchbot Medium ab.
# Baselines (M32): GST Medium r278/r285 (probe ba r305); finalsbot W r245;
# benchbot Medium ab W r1314.
# Pass bar: benchbot win HELD (M73 won it +540) AND finalsbot kill HELD
# AND (GST +50 death rounds on either side, or army >=12 at r150 in a
# GST game). Else revert.
# Max 4 concurrent (C17). Gate every replay with screen-gate.sh after.
cd "$(dirname "$0")"
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export PATH="$JAVA_HOME/bin:$PATH"
./sim.sh compile src bossbot build/classes-bossbot || { echo "COMPILE FAIL"; exit 1; }
export SIM_SKIP_COMPILE=1
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot Version41 build/opp-gst DefaultMedium ab-m73b > screen-m73b-gst-ab.log 2>&1 &
SYSOUT=true ./sim.sh match Version41 build/opp-gst bossbot build/classes-bossbot DefaultMedium ba-m73b > screen-m73b-gst-ba.log 2>&1 &
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot finalsbot build/opp-food DefaultLarge ab-m73b > screen-m73b-finals.log 2>&1 &
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot benchbot build/opp-food-bench DefaultMedium ab-m73b > screen-m73b-bench.log 2>&1 &
wait
echo "M73b screen done"
grep -h "wins (round" screen-m73b-*.log
