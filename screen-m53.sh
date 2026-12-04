#!/bin/bash
# M32+M48+M53 screen (tag -m53). M53 = form-anchored focus fire: shared
# lowest-HP target (M43's wire) with M48's leash — focus step fires only
# if the rat is within 9 of our nearest king AND the heard target is
# within 12 of that king. No movement change.
# Screens: GST Medium ab+ba (the trade shape), finalsbot Large ab
# (kill MUST hold — hard fail if lost), benchbot Medium ab.
# Baselines (M32): GST Medium r278/r285; finalsbot W r245;
# benchbot Medium ab W r1314.
# Pass bar: army holds >=12 at r150 in 2+ of the GST games, or +50 death
# rounds on 2+, or a win — AND the finalsbot kill held. Else revert.
# Max 4 concurrent (C17). Gate every replay with screen-gate.sh after.
cd "$(dirname "$0")"
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
./sim.sh compile src bossbot build/classes-bossbot || { echo "COMPILE FAIL"; exit 1; }
export SIM_SKIP_COMPILE=1
./sim.sh match bossbot build/classes-bossbot Version41 build/opp-gst DefaultMedium ab > screen-m53-gst-ab.log 2>&1 &
./sim.sh match Version41 build/opp-gst bossbot build/classes-bossbot DefaultMedium ba > screen-m53-gst-ba.log 2>&1 &
./sim.sh match bossbot build/classes-bossbot finalsbot build/opp-food DefaultLarge ab > screen-m53-finals.log 2>&1 &
./sim.sh match bossbot build/classes-bossbot benchbot build/opp-food-bench DefaultMedium ab > screen-m53-bench.log 2>&1 &
wait
echo "M53 screen done"
grep -h "wins (round" screen-m53-*.log
