#!/bin/bash
# M94 dedicated carrier caste screen (tag -m94). See design/m94-design.md.
# Screens (4 games, 4 concurrent max — C17): GST Medium ab+ba, benchbot
# Medium ab (win must hold), finalsbot Large ab (kill must still WIN by
# king destruction — exact r245 is unachievable in principle for an
# always-on caste; record the round). Gate every replay with
# screen-gate.sh after.
cd "$(dirname "$0")"
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export PATH="$JAVA_HOME/bin:$PATH"
./sim.sh compile src bossbot build/classes-bossbot || { echo "COMPILE FAIL"; exit 1; }
export SIM_SKIP_COMPILE=1
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot Version41 build/opp-gst DefaultMedium ab-m94 > screen-m94-gst-ab.log 2>&1 &
SYSOUT=true ./sim.sh match Version41 build/opp-gst bossbot build/classes-bossbot DefaultMedium ba-m94 > screen-m94-gst-ba.log 2>&1 &
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot benchbot build/opp-food-bench DefaultMedium ab-m94 > screen-m94-bench.log 2>&1 &
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot finalsbot build/opp-food DefaultLarge ab-m94 > screen-m94-finals.log 2>&1 &
wait
echo "M94 screen done"
grep -h "wins (round" screen-m94-*.log
