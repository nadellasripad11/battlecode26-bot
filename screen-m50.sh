#!/bin/bash
# M32+M48+M50 screen (tag -m50). M50 = guard radius 2: M48 trigger
# dist² ≤ 2 → ≤ 4 (2 tiles from the king). Guard radius stays 9.
# Screens: Meow ab (hold the r728 win, ideally faster), finalsbot
# Large ab (kill MUST hold — hard fail if lost), lecture Small ba
# (hold the r558 speedup).
# Baselines: Meow ab W r728 (M48 set) / L r960 (M32); finalsbot W r245;
# lecture W r558.
# Pass bar: hold all three wins with Meow or lecture faster, or a win
# where M48 lost. Else revert.
# Max 4 concurrent (C17). Gate every replay with screen-gate.sh after.
cd "$(dirname "$0")"
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
./sim.sh compile src bossbot build/classes-bossbot || { echo "COMPILE FAIL"; exit 1; }
export SIM_SKIP_COMPILE=1
./sim.sh match bossbot build/classes-bossbot v_1_18 build/opp-mice3 Meow ab > screen-m50-meow.log 2>&1 &
./sim.sh match bossbot build/classes-bossbot finalsbot build/opp-food DefaultLarge ab > screen-m50-finals.log 2>&1 &
./sim.sh match lectureplayer build/opp-lecture bossbot build/classes-bossbot DefaultSmall ba > screen-m50-lecture.log 2>&1 &
wait
echo "M50 screen done"
grep -h "wins (round" screen-m50-*.log
