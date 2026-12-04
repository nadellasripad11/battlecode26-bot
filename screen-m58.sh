#!/bin/bash
# M32+M48+M50+M58 screen (tag -m58). M58 = guard-triggered king traps:
# king drops a rat trap toward an adjacent enemy instead of biting.
# M50 (guard trigger dist² ≤ 4) stays in — its own screen reproduced
# M48 exactly, so any delta here is M58's.
# Screens: finalsbot Large ab (kill MUST hold; look for faster than
# r245), lecture Small ba (hold the r558 speedup), 3Mice Meow ab
# (hold the r728 win).
# Baselines: finalsbot W r245; lecture W r558; Meow ab W r728.
# Pass bar: kill held + any win faster, or a win where M48 lost.
# Else revert M58 (keep M50).
# Max 4 concurrent (C17). Gate every replay with screen-gate.sh after.
cd "$(dirname "$0")"
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
./sim.sh compile src bossbot build/classes-bossbot || { echo "COMPILE FAIL"; exit 1; }
export SIM_SKIP_COMPILE=1
./sim.sh match bossbot build/classes-bossbot finalsbot build/opp-food DefaultLarge ab > screen-m58-finals.log 2>&1 &
./sim.sh match lectureplayer build/opp-lecture bossbot build/classes-bossbot DefaultSmall ba > screen-m58-lecture.log 2>&1 &
./sim.sh match bossbot build/classes-bossbot v_1_18 build/opp-mice3 Meow ab > screen-m58-meow.log 2>&1 &
wait
echo "M58 screen done"
grep -h "wins (round" screen-m58-*.log
