#!/bin/bash
# M73 pack foraging screen (tag -m73). See design/m73-design.md.
# Screens: GST Medium ab+ba (the trade shape), finalsbot Large ab
# (kill MUST hold — hard fail if lost), benchbot Medium ab.
# Baselines (M32): GST Medium r278/r285 (probe ba r305); finalsbot W r245;
# benchbot Medium ab W r1314.
# Pass bar: army >=12 at r150 in 2+ GST games, or +50 death rounds on 2+,
# or a win — AND the finalsbot kill held. Else revert.
# Max 4 concurrent (C17). Gate every replay with screen-gate.sh after.
cd "$(dirname "$0")"
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export PATH="$JAVA_HOME/bin:$PATH"
./sim.sh compile src bossbot build/classes-bossbot || { echo "COMPILE FAIL"; exit 1; }
export SIM_SKIP_COMPILE=1
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot Version41 build/opp-gst DefaultMedium ab-m73 > screen-m73-gst-ab.log 2>&1 &
SYSOUT=true ./sim.sh match Version41 build/opp-gst bossbot build/classes-bossbot DefaultMedium ba-m73 > screen-m73-gst-ba.log 2>&1 &
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot finalsbot build/opp-food DefaultLarge ab-m73 > screen-m73-finals.log 2>&1 &
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot benchbot build/opp-food-bench DefaultMedium ab-m73 > screen-m73-bench.log 2>&1 &
wait
echo "M73 screen done"
grep -h "wins (round" screen-m73-*.log
