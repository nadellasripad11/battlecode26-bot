#!/bin/bash
# M32+M48+M50+M51 screen (tag -m51). M51 = guard radius 12: rats up to
# 12 tiles from the king join the guard (dist² ≤ 144, was ≤ 81).
# M50 (trigger ≤ 4) stays in.
# Screens: 3Mice Meow ab (hold the r728 win), SPAARK Small ab (siege:
# look for +50 rounds or a bank that survives past r200), finalsbot
# Large ab (kill MUST hold — hard fail if lost).
# Baselines: Meow ab W r728; SPAARK Small ab L r129/r140; finalsbot W r245.
# Pass bar: hold Meow + finalsbot, or +50 rounds on SPAARK Small.
# Else revert M51 (keep M50).
# Max 4 concurrent (C17). Gate every replay with screen-gate.sh after.
cd "$(dirname "$0")"
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
./sim.sh compile src bossbot build/classes-bossbot || { echo "COMPILE FAIL"; exit 1; }
export SIM_SKIP_COMPILE=1
./sim.sh match bossbot build/classes-bossbot v_1_18 build/opp-mice3 Meow ab > screen-m51-meow.log 2>&1 &
./sim.sh match bossbot build/classes-bossbot SPAARK build/opp-spaark DefaultSmall ab > screen-m51-spaark.log 2>&1 &
./sim.sh match bossbot build/classes-bossbot finalsbot build/opp-food DefaultLarge ab > screen-m51-finals.log 2>&1 &
wait
echo "M51 screen done"
grep -h "wins (round" screen-m51-*.log
