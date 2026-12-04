#!/bin/bash
# M79 ratnap-and-throw screen (tag -m79throw). See design/m79-design.md.
# Screens: GST Medium ab+ba (pass bar: >=1 rat within 5 tiles of GST's
# king by r200 AND king HP < 500 by r200, KingProbe), finalsbot Large ab
# (r245 kill MUST hold — hard fail), benchbot Medium ab (win must hold,
# M85 screen W r842).
# Max 4 concurrent (C17). Gate every replay with screen-gate.sh after.
# NOTE: screen-m79.sh is round 15's OLD M79 (subset ring, renumbered
# M85) — do not reuse that name or tag.
cd "$(dirname "$0")"
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export PATH="$JAVA_HOME/bin:$PATH"
./sim.sh compile src bossbot build/classes-bossbot || { echo "COMPILE FAIL"; exit 1; }
export SIM_SKIP_COMPILE=1
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot Version41 build/opp-gst DefaultMedium ab-m79throw > screen-m79throw-gst-ab.log 2>&1 &
SYSOUT=true ./sim.sh match Version41 build/opp-gst bossbot build/classes-bossbot DefaultMedium ba-m79throw > screen-m79throw-gst-ba.log 2>&1 &
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot finalsbot build/opp-food DefaultLarge ab-m79throw > screen-m79throw-finals.log 2>&1 &
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot benchbot build/opp-food-bench DefaultMedium ab-m79throw > screen-m79throw-bench.log 2>&1 &
wait
echo "M79 screen done"
grep -h "wins (round" screen-m79throw-*.log
