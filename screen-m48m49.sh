#!/bin/bash
# M32+M48+M49 screen: lecture Small ba + finalsbot Large ab.
# Baselines: pure M32 lecture W r742 / finals W r245; M48 lecture W r558 / finals W r245.
cd "$(dirname "$0")"
export SIM_SKIP_COMPILE=1
./sim.sh match lectureplayer build/opp-lecture bossbot build/classes-bossbot DefaultSmall ba > screen-m48m49-lecture.log 2>&1 &
./sim.sh match bossbot build/classes-bossbot finalsbot build/opp-food DefaultLarge ab > screen-m48m49-finals.log 2>&1 &
wait
echo "M48+M49 screen done"
grep -h "wins (round" screen-m48m49-lecture.log screen-m48m49-finals.log
