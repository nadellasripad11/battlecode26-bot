#!/bin/bash
# M32+M48+M50+M51+M44 screen (tag -m44). M44 = Presence-swap: in a
# sustained fight (r>=100, enemies AND allies sensed) fighters send
# Presence instead of the rally squeak; countsFromSqueaks=true so the
# bold/retreat call folds teammates' counts.
# Screens: GST Medium ab+ba (the bold/retreat window), finalsbot
# Large ab (kill MUST hold — hard fail if lost).
# Baselines (M32): GST Medium r278/r285; finalsbot W r245.
# Pass bar: +50 death rounds on 1+ of 2 GST games, or a win, AND the
# kill held. If nothing changes, the idea is dead by construction —
# revert without a 100-set.
# Max 4 concurrent (C17). Gate every replay with screen-gate.sh after.
cd "$(dirname "$0")"
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
./sim.sh compile src bossbot build/classes-bossbot || { echo "COMPILE FAIL"; exit 1; }
export SIM_SKIP_COMPILE=1
./sim.sh match bossbot build/classes-bossbot Version41 build/opp-gst DefaultMedium ab > screen-m44-gst-ab.log 2>&1 &
./sim.sh match Version41 build/opp-gst bossbot build/classes-bossbot DefaultMedium ba > screen-m44-gst-ba.log 2>&1 &
./sim.sh match bossbot build/classes-bossbot finalsbot build/opp-food DefaultLarge ab > screen-m44-finals.log 2>&1 &
wait
echo "M44 screen done"
grep -h "wins (round" screen-m44-*.log
