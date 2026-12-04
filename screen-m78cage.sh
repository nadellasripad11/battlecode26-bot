#!/bin/bash
# M78 king-cage screen (tag -m78cage). See design/m78-design.md.
# Screens: GST Medium ab+ba (pass bar: enemy king HP < 400 by r200 OR
# death rounds +100 vs M32+M48 baseline ab r275 / ba r305), finalsbot
# Large ab (r245 kill MUST hold — hard fail), benchbot Medium ab
# (win must hold, M32 W r1314).
# Max 4 concurrent (C17). Gate every replay with screen-gate.sh after.
# NOTE: screen-m78.sh is round 15's OLD M78 (subset ring, renumbered
# M84) — do not reuse that name or tag.
cd "$(dirname "$0")"
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export PATH="$JAVA_HOME/bin:$PATH"
./sim.sh compile src bossbot build/classes-bossbot || { echo "COMPILE FAIL"; exit 1; }
export SIM_SKIP_COMPILE=1
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot Version41 build/opp-gst DefaultMedium ab-m78cage > screen-m78cage-gst-ab.log 2>&1 &
SYSOUT=true ./sim.sh match Version41 build/opp-gst bossbot build/classes-bossbot DefaultMedium ba-m78cage > screen-m78cage-gst-ba.log 2>&1 &
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot finalsbot build/opp-food DefaultLarge ab-m78cage > screen-m78cage-finals.log 2>&1 &
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot benchbot build/opp-food-bench DefaultMedium ab-m78cage > screen-m78cage-bench.log 2>&1 &
wait
echo "M78 screen done"
grep -h "wins (round" screen-m78cage-*.log
