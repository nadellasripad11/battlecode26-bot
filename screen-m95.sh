#!/bin/bash
# M95 post-trade station transfer screen (tag -m95). See design/m95-design.md.
# Screens (4 games, 4 concurrent max — C17): GST Medium ab+ba, benchbot
# Medium ab (win must hold), finalsbot Large ab (kill must hold W r245
# EXACTLY — the r300 gate cannot touch it by construction). Gate every
# replay with screen-gate.sh after.
cd "$(dirname "$0")"
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export PATH="$JAVA_HOME/bin:$PATH"
./sim.sh compile src bossbot build/classes-bossbot || { echo "COMPILE FAIL"; exit 1; }
export SIM_SKIP_COMPILE=1
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot Version41 build/opp-gst DefaultMedium ab-m95 > screen-m95-gst-ab.log 2>&1 &
SYSOUT=true ./sim.sh match Version41 build/opp-gst bossbot build/classes-bossbot DefaultMedium ba-m95 > screen-m95-gst-ba.log 2>&1 &
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot benchbot build/opp-food-bench DefaultMedium ab-m95 > screen-m95-bench.log 2>&1 &
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot finalsbot build/opp-food DefaultLarge ab-m95 > screen-m95-finals.log 2>&1 &
wait
echo "M95 screen done"
grep -h "wins (round" screen-m95-*.log
