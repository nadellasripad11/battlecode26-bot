#!/bin/bash
# M73c rotating pack screen (tag -m73c). See design/m73c-design.md.
# Screens: GST Medium ab+ba (the trade shape), finalsbot Large ab
# (kill MUST hold — hard fail if lost), benchbot Medium ab (M73 won it
# +540, M73b held it on points — must still WIN).
# Baselines (M32): GST Medium r278/r285; finalsbot W r245;
# benchbot Medium ab W r1314. M73: GST r285/r285; benchbot W r774;
# finalsbot L r446 (kill lost). M73b: GST r285/r285; benchbot W r2000pts;
# finalsbot L r369 (kill lost).
# Pass bar: kill HELD + GST death rounds not worse than M32 baseline +
# benchbot win held. Else revert.
# Max 4 concurrent (C17). Gate every replay with screen-gate.sh after.
cd "$(dirname "$0")"
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export PATH="$JAVA_HOME/bin:$PATH"
./sim.sh compile src bossbot build/classes-bossbot || { echo "COMPILE FAIL"; exit 1; }
export SIM_SKIP_COMPILE=1
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot Version41 build/opp-gst DefaultMedium ab-m73c > screen-m73c-gst-ab.log 2>&1 &
SYSOUT=true ./sim.sh match Version41 build/opp-gst bossbot build/classes-bossbot DefaultMedium ba-m73c > screen-m73c-gst-ba.log 2>&1 &
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot finalsbot build/opp-food DefaultLarge ab-m73c > screen-m73c-finals.log 2>&1 &
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot benchbot build/opp-food-bench DefaultMedium ab-m73c > screen-m73c-bench.log 2>&1 &
wait
echo "M73c screen done"
grep -h "wins (round" screen-m73c-*.log
