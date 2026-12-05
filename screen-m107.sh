#!/bin/bash
# M107 heard-enemy face-in-place screen (tag -m107). See design/m107-design.md.
# 12 games, 3 batches of 4 (max 4 concurrent, C17).
# Batch 1: GST Medium ab/ba (falsifier games) + canaries (finalsbot Large
# ab — kill must hold W r245 EXACTLY; benchbot Medium ab — win must hold).
# Batch 2: SPAARK + GST Small ab/ba. Batch 3: sprint + usquals Small ab/ba.
# Baselines: GST Medium r286/r327, our RatAttack ~12-14/game (GST ~130-214);
# Small SPAARK 192/215, GST 131/225, sprint 218/499, usquals 280/287;
# finalsbot kill W r245; benchbot W r835.
# Pass bar: RatAttack count >=3x (from ~12-14) AND death rounds +100 or a win,
# or a Small/Medium/Large win vs a winner bot. Then set #6 (100 games).
# Gate every replay with screen-gate.sh after.
cd "$(dirname "$0")"
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export PATH="$JAVA_HOME/bin:$PATH"
./sim.sh compile src bossbot build/classes-bossbot || { echo "COMPILE FAIL"; exit 1; }
export SIM_SKIP_COMPILE=1
# Batch 1: GST Medium + canaries
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot Version41 build/opp-gst DefaultMedium ab-m107 > screen-m107-gstmed-ab.log 2>&1 &
SYSOUT=true ./sim.sh match Version41 build/opp-gst bossbot build/classes-bossbot DefaultMedium ba-m107 > screen-m107-gstmed-ba.log 2>&1 &
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot finalsbot build/opp-food DefaultLarge ab-m107 > screen-m107-finals.log 2>&1 &
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot benchbot build/opp-food-bench DefaultMedium ab-m107 > screen-m107-bench.log 2>&1 &
wait
# Batch 2: SPAARK + GST Small
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot SPAARK build/opp-spaark DefaultSmall ab-m107 > screen-m107-spaark-ab.log 2>&1 &
SYSOUT=true ./sim.sh match SPAARK build/opp-spaark bossbot build/classes-bossbot DefaultSmall ba-m107 > screen-m107-spaark-ba.log 2>&1 &
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot Version41 build/opp-gst DefaultSmall ab-m107 > screen-m107-gst-ab.log 2>&1 &
SYSOUT=true ./sim.sh match Version41 build/opp-gst bossbot build/classes-bossbot DefaultSmall ba-m107 > screen-m107-gst-ba.log 2>&1 &
wait
# Batch 3: sprint + usquals Small
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot sprint2bot build/opp-food-sprint2 DefaultSmall ab-m107 > screen-m107-sprint-ab.log 2>&1 &
SYSOUT=true ./sim.sh match sprint2bot build/opp-food-sprint2 bossbot build/classes-bossbot DefaultSmall ba-m107 > screen-m107-sprint-ba.log 2>&1 &
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot usqualsbot build/opp-food-usquals DefaultSmall ab-m107 > screen-m107-usquals-ab.log 2>&1 &
SYSOUT=true ./sim.sh match usqualsbot build/opp-food-usquals bossbot build/classes-bossbot DefaultSmall ba-m107 > screen-m107-usquals-ba.log 2>&1 &
wait
echo "M107 screen done"
grep -h "wins (round" screen-m107-*.log
