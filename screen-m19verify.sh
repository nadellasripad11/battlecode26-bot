#!/bin/bash
# Builder round 19 base verification (tag -m19verify). No code changed this
# round (cats dead per miner r17; M68 already in code) — verify the clean
# M32+M48+M85 base still reproduces: GST Medium r286/r327, finalsbot Large
# ab W r245. Max 4 concurrent (C17). Gate every replay after.
cd "$(dirname "$0")"
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export PATH="$JAVA_HOME/bin:$PATH"
./sim.sh compile src bossbot build/classes-bossbot || { echo "COMPILE FAIL"; exit 1; }
export SIM_SKIP_COMPILE=1
./sim.sh match bossbot build/classes-bossbot Version41 build/opp-gst DefaultMedium ab-m19verify > screen-m19verify-gst-ab.log 2>&1 &
./sim.sh match Version41 build/opp-gst bossbot build/classes-bossbot DefaultMedium ba-m19verify > screen-m19verify-gst-ba.log 2>&1 &
./sim.sh match bossbot build/classes-bossbot finalsbot build/opp-food DefaultLarge ab-m19verify > screen-m19verify-finals.log 2>&1 &
wait
echo "M19 verify done"
grep -h "wins (round" screen-m19verify-*.log
