#!/bin/bash
# M32+M48+M46 screen (tag -m46m48). M46 = carrier-first BUILD_KING: rat
# holding raw cheese RETURNs before joining a form (StateUpdater.decide,
# before branch (d)). Base is M32+M48 (27/100, kill intact).
# Screens (design m46 + kill check):
#   GST ZeroDay ba — the frozen game: transferred@r200 must rise off 440
#   GST ZeroDay ab, GST Meow ab
#   lecture Small ba — must NOT regress (M32 W r742, M48 W r558)
#   finalsbot Large ab — the r245 king-bait kill MUST hold
# Baselines (M32): ZeroDay ba transferred@r200 440, death r879;
# ZeroDay ab r407; Meow ab r460; lecture Small ab W r742; finals W r245.
# Max 4 concurrent (C17). Gate every replay with screen-gate.sh after.
cd "$(dirname "$0")"
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
./sim.sh compile src bossbot build/classes-bossbot || { echo "COMPILE FAIL"; exit 1; }
export SIM_SKIP_COMPILE=1
./sim.sh match Version41 build/opp-gst bossbot build/classes-bossbot ZeroDay ba > screen-m46-zd-ba.log 2>&1 &
./sim.sh match bossbot build/classes-bossbot Version41 build/opp-gst ZeroDay ab > screen-m46-zd-ab.log 2>&1 &
./sim.sh match bossbot build/classes-bossbot Version41 build/opp-gst Meow ab > screen-m46-meow-ab.log 2>&1 &
./sim.sh match lectureplayer build/opp-lecture bossbot build/classes-bossbot DefaultSmall ba > screen-m46-lecture.log 2>&1 &
wait
./sim.sh match bossbot build/classes-bossbot finalsbot build/opp-food DefaultLarge ab > screen-m46-finals.log 2>&1
echo "M46 screen done"
grep -h "wins (round" screen-m46-*.log
