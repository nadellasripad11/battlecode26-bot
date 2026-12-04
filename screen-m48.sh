#!/bin/bash
# M48 screen: lecture Small ba + finalsbot Large ab (the two flippable shapes).
# Baselines (pure M32): lecture Small ba W r742; finalsbot Large ab W r245.
cd "$(dirname "$0")"
export SIM_SKIP_COMPILE=1
./sim.sh match lectureplayer build/opp-lecture bossbot build/classes-bossbot DefaultSmall ba > screen-m48-lecture.log 2>&1 &
./sim.sh match bossbot build/classes-bossbot finalsbot build/opp-food DefaultLarge ab > screen-m48-finals.log 2>&1 &
wait
echo "M48 screen done"
grep -h "wins (round" screen-m48-lecture.log screen-m48-finals.log
