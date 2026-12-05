#!/bin/bash
# M86 ratapult screen (tag -m86). See design/m86-design.md.
# Screens: GST Medium ab+ba (falsifier: >=1 rat within 5 tiles of GST's
# king by r200 AND king HP < 500 by r200, KingProbe; diagnostic: count
# [M86] throw/bite lines in the SYSOUT logs), finalsbot Large ab
# (r245 kill MUST hold — hard fail), benchbot Medium ab (win must hold,
# M85 screen W r842).
# Max 4 concurrent (C17). Gate every replay with screen-gate.sh after.
cd "$(dirname "$0")"
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export PATH="$JAVA_HOME/bin:$PATH"
./sim.sh compile src bossbot build/classes-bossbot || { echo "COMPILE FAIL"; exit 1; }
export SIM_SKIP_COMPILE=1
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot Version41 build/opp-gst DefaultMedium ab-m86 > screen-m86-gst-ab.log 2>&1 &
SYSOUT=true ./sim.sh match Version41 build/opp-gst bossbot build/classes-bossbot DefaultMedium ba-m86 > screen-m86-gst-ba.log 2>&1 &
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot finalsbot build/opp-food DefaultLarge ab-m86 > screen-m86-finals.log 2>&1 &
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot benchbot build/opp-food-bench DefaultMedium ab-m86 > screen-m86-bench.log 2>&1 &
wait
echo "M86 screen done"
grep -h "wins (round" screen-m86-*.log
echo "--- M86 events ---"
grep -h "\[M86\]" screen-m86-*.log | sort | uniq -c | sort -rn | head -20
