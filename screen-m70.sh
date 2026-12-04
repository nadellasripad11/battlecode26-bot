#!/bin/bash
# M70 screen (tag -m70b). M70 = forward second king: form scoring inverted
# (far from our kings, close to the enemy king) on both the chief and the
# baby-initiated form paths; [FORM] diag every 25 rounds from the king.
# Screens: GST Medium ab (SYSOUT=true — read the [FORM] lines: did a 2nd
# king form, where, when?), finalsbot Large ab (kill MUST hold — hard fail).
# Baselines: GST Medium ab L r278; finalsbot W r245.
# Pass bar: 2nd king forms FORWARD before r400 AND (GST death round +50 or
# a win) AND the kill held. Kill lost, or forward king dies and the game
# ends on the spot, or no 2nd king by r400 — REVERT.
# Max 4 concurrent (C17). Gate every replay with screen-gate.sh after.
cd "$(dirname "$0")"
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export PATH="$JAVA_HOME/bin:$PATH"
./sim.sh compile src bossbot build/classes-bossbot || { echo "COMPILE FAIL"; exit 1; }
export SIM_SKIP_COMPILE=1
SYSOUT=true ./sim.sh match bossbot build/classes-bossbot Version41 build/opp-gst DefaultMedium ab > screen-m70b-gst.log 2>&1 &
./sim.sh match bossbot build/classes-bossbot finalsbot build/opp-food DefaultLarge ab > screen-m70b-finals.log 2>&1 &
wait
echo "M70 screen done"
grep -h "wins (round" screen-m70b-*.log
