#!/bin/bash
# screen-j2.sh — J2 points-max screen (tag $1, default -j2base).
# 10 games, Medium/Large ONLY: GST/SPAARK Medium ab+ba, sprint2bot/
# usqualsbot Large ab+ba, finalsbot Large ab, benchbot Medium ab.
# 4 concurrent max (C17). Gate every replay with screen-gate.sh
# after; PointsDump --csv for the backstab-margin comparison.
cd "$(dirname "$0")"
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export PATH="$JAVA_HOME/bin:$PATH"
TAG="${1:-j2base}"
./sim.sh compile src bossbot2 build/classes-bossbot2 || { echo "COMPILE FAIL"; exit 1; }
export SIM_SKIP_COMPILE=1
run1() { SYSOUT=true ./sim.sh match bossbot2 build/classes-bossbot2 Version41 build/opp-gst DefaultMedium ab-$TAG > screen-$TAG-gst-med-ab.log 2>&1; }
run2() { SYSOUT=true ./sim.sh match Version41 build/opp-gst bossbot2 build/classes-bossbot2 DefaultMedium ba-$TAG > screen-$TAG-gst-med-ba.log 2>&1; }
run3() { SYSOUT=true ./sim.sh match bossbot2 build/classes-bossbot2 SPAARK build/opp-spaark DefaultMedium ab-$TAG > screen-$TAG-spaark-med-ab.log 2>&1; }
run4() { SYSOUT=true ./sim.sh match SPAARK build/opp-spaark bossbot2 build/classes-bossbot2 DefaultMedium ba-$TAG > screen-$TAG-spaark-med-ba.log 2>&1; }
run5() { SYSOUT=true ./sim.sh match bossbot2 build/classes-bossbot2 sprint2bot build/opp-food-sprint2 DefaultLarge ab-$TAG > screen-$TAG-sprint-lg-ab.log 2>&1; }
run6() { SYSOUT=true ./sim.sh match sprint2bot build/opp-food-sprint2 bossbot2 build/classes-bossbot2 DefaultLarge ba-$TAG > screen-$TAG-sprint-lg-ba.log 2>&1; }
run7() { SYSOUT=true ./sim.sh match bossbot2 build/classes-bossbot2 usqualsbot build/opp-food-usquals DefaultLarge ab-$TAG > screen-$TAG-usquals-lg-ab.log 2>&1; }
run8() { SYSOUT=true ./sim.sh match usqualsbot build/opp-food-usquals bossbot2 build/classes-bossbot2 DefaultLarge ba-$TAG > screen-$TAG-usquals-lg-ba.log 2>&1; }
run9() { SYSOUT=true ./sim.sh match bossbot2 build/classes-bossbot2 finalsbot build/opp-food DefaultLarge ab-$TAG > screen-$TAG-finals-lg.log 2>&1; }
run10() { SYSOUT=true ./sim.sh match bossbot2 build/classes-bossbot2 benchbot build/opp-food-bench DefaultMedium ab-$TAG > screen-$TAG-bench-med.log 2>&1; }
run1 & run2 & run3 & run4 & wait
run5 & run6 & run7 & run8 & wait
run9 & run10 & wait
echo "bossbot2 screen $TAG done"
grep -h "wins (round" screen-$TAG-*.log
