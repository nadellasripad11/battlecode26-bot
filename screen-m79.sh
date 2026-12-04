#!/bin/bash
# M79 time-boxed ring screen (tag -m79). See design/m79-design.md.
# Screens: GST Medium ab+ba (pass bar: death rounds >= M32+M48 baseline
# ab r275 / ba r305 AND bank@r200 not collapsed), finalsbot Large ab
# (r245 kill MUST hold — hard fail), benchbot Medium ab (win must hold,
# M32 W r1314).
# Max 4 concurrent (C17). Gate every replay with screen-gate.sh after.
cd "$(dirname "$0")"
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export PATH="$JAVA_HOME/bin:$PATH"
./sim.sh compile src bossbot build/classes-bossbot || { echo "COMPILE FAIL"; exit 1; }
export SIM_SKIP_COMPILE=1
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot Version41 build/opp-gst DefaultMedium ab-m79 > screen-m79-gst-ab.log 2>&1 &
SYSOUT=true ./sim.sh match Version41 build/opp-gst bossbot build/classes-bossbot DefaultMedium ba-m79 > screen-m79-gst-ba.log 2>&1 &
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot finalsbot build/opp-food DefaultLarge ab-m79 > screen-m79-finals.log 2>&1 &
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot benchbot build/opp-food-bench DefaultMedium ab-m79 > screen-m79-bench.log 2>&1 &
wait
echo "M79 screen done"
grep -h "wins (round" screen-m79-*.log
