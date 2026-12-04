#!/bin/bash
# M72 screen (tag -m72). M72 = refuse-the-trade turtle: on first enemy
# contact, all rats hold at the fort (DEFEND, sosLoc forced to the king)
# until r150 or the enemy mass reaches the king; DEFEND rats pick up
# adjacent cheese. Per-rat trigger, no squeak; BUILD_KING still outranks.
# Screens (all 3 concurrently, 4-max C17): GST Medium ab + ba, finalsbot
# Large ab (kill MUST hold). Baselines: GST Medium ab L r278, ba L r285;
# finalsbot W r245.
# Pass bar (design): GST ab king alive past r400 with bank > 600 AND a
# second signal (enemy king HP < 550 by r200 in the fort, or a win) AND
# the kill held — else NO set. Fail: king dead before r300, or bank < 200
# at r200. Gate every replay with screen-gate.sh after.
cd "$(dirname "$0")"
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export PATH="$JAVA_HOME/bin:$PATH"
./sim.sh compile src bossbot build/classes-bossbot || { echo "COMPILE FAIL"; exit 1; }
export SIM_SKIP_COMPILE=1
./sim.sh match bossbot build/classes-bossbot Version41 build/opp-gst DefaultMedium ab > screen-m72-gst-ab.log 2>&1 &
./sim.sh match Version41 build/opp-gst bossbot build/classes-bossbot DefaultMedium ba > screen-m72-gst-ba.log 2>&1 &
./sim.sh match bossbot build/classes-bossbot finalsbot build/opp-food DefaultLarge ab > screen-m72-finals.log 2>&1 &
wait
echo "M72 screen done"
grep -h "wins (round" screen-m72-*.log
