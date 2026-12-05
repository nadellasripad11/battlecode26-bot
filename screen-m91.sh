#!/bin/bash
# M91 delivery-freeze screen (tag -m91). See design/m91-design.md.
# Screens: GST Medium ab+ba (death rounds >= M85 baseline r286/r327;
# CurveDump trans@r200 up is the mechanism check), finalsbot Large ab
# (r245 kill MUST hold EXACTLY — hard fail), benchbot Medium ab (win must
# hold, M85 screen W r842). Max 4 concurrent (C17). Gate every replay
# with screen-gate.sh after.
cd "$(dirname "$0")"
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export PATH="$JAVA_HOME/bin:$PATH"
./sim.sh compile src bossbot build/classes-bossbot || { echo "COMPILE FAIL"; exit 1; }
export SIM_SKIP_COMPILE=1
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot Version41 build/opp-gst DefaultMedium ab-m91 > screen-m91-gst-ab.log 2>&1 &
SYSOUT=true ./sim.sh match Version41 build/opp-gst bossbot build/classes-bossbot DefaultMedium ba-m91 > screen-m91-gst-ba.log 2>&1 &
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot finalsbot build/opp-food DefaultLarge ab-m91 > screen-m91-finals.log 2>&1 &
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot benchbot build/opp-food-bench DefaultMedium ab-m91 > screen-m91-bench.log 2>&1 &
wait
echo "M91 screen done"
grep -h "wins (round" screen-m91-*.log
echo "--- M91 events ---"
grep -h "\[M91-TRANSFER\]" screen-m91-*.log | sort | uniq -c | sort -rn | head -5
grep -hc "\[M91-TRANSFER\]" screen-m91-*.log
grep -hc "\[M91-SWEEP\]" screen-m91-*.log
