#!/bin/bash
# M92 points-max screen (tag -m92). See design/m92-design.md.
# Screens (5 games, 4 concurrent max — C17): GST Medium ab+ba (king alive
# past r400 AND babies@r200 >= 10 AND trans@r200 >= 600), benchbot Medium
# ab (win must hold), 3Mice ZeroDay ab (points win must hold/improve),
# finalsbot Large ab (kill EXPECTED LOST — informational only, record the
# round, do NOT fail on it). Gate every replay with screen-gate.sh after.
cd "$(dirname "$0")"
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export PATH="$JAVA_HOME/bin:$PATH"
./sim.sh compile src bossbot build/classes-bossbot || { echo "COMPILE FAIL"; exit 1; }
export SIM_SKIP_COMPILE=1
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot Version41 build/opp-gst DefaultMedium ab-m92 > screen-m92-gst-ab.log 2>&1 &
SYSOUT=true ./sim.sh match Version41 build/opp-gst bossbot build/classes-bossbot DefaultMedium ba-m92 > screen-m92-gst-ba.log 2>&1 &
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot benchbot build/opp-food-bench DefaultMedium ab-m92 > screen-m92-bench.log 2>&1 &
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot v_1_18 build/opp-mice3 ZeroDay ab-m92 > screen-m92-mice.log 2>&1 &
wait
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot finalsbot build/opp-food DefaultLarge ab-m92 > screen-m92-finals.log 2>&1
echo "M92 screen done"
grep -h "wins (round" screen-m92-*.log
