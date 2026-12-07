#!/bin/bash
# screen-boss3.sh — bossbot3 screen (tag $1, default -b3s1). See design/b3a-economy-design.md.
# Screens (10 games, 4 concurrent max — C17): SPAARK/GST/sprint2bot/
# usqualsbot Small ab+ba (8) + finalsbot Large ab + benchbot Medium ab.
# Gate every replay with screen-gate.sh after. SYSOUT=true so [RAT3]/[KING3]
# diagnostics land in simlogs for the post-screen autopsy.
cd "$(dirname "$0")"
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export PATH="$JAVA_HOME/bin:$PATH"
TAG="${1:-b3s1}"
./sim.sh compile src bossbot3 build/classes-bossbot3 || { echo "COMPILE FAIL"; exit 1; }
export SIM_SKIP_COMPILE=1
run1() { SYSOUT=true ./sim.sh match bossbot3 build/classes-bossbot3 SPAARK build/opp-spaark DefaultSmall ab-$TAG > screen-$TAG-spaark-ab.log 2>&1; }
run2() { SYSOUT=true ./sim.sh match SPAARK build/opp-spaark bossbot3 build/classes-bossbot3 DefaultSmall ba-$TAG > screen-$TAG-spaark-ba.log 2>&1; }
run3() { SYSOUT=true ./sim.sh match bossbot3 build/classes-bossbot3 Version41 build/opp-gst DefaultSmall ab-$TAG > screen-$TAG-gst-ab.log 2>&1; }
run4() { SYSOUT=true ./sim.sh match Version41 build/opp-gst bossbot3 build/classes-bossbot3 DefaultSmall ba-$TAG > screen-$TAG-gst-ba.log 2>&1; }
run5() { SYSOUT=true ./sim.sh match bossbot3 build/classes-bossbot3 sprint2bot build/opp-food-sprint2 DefaultSmall ab-$TAG > screen-$TAG-sprint-ab.log 2>&1; }
run6() { SYSOUT=true ./sim.sh match sprint2bot build/opp-food-sprint2 bossbot3 build/classes-bossbot3 DefaultSmall ba-$TAG > screen-$TAG-sprint-ba.log 2>&1; }
run7() { SYSOUT=true ./sim.sh match bossbot3 build/classes-bossbot3 usqualsbot build/opp-food-usquals DefaultSmall ab-$TAG > screen-$TAG-usquals-ab.log 2>&1; }
run8() { SYSOUT=true ./sim.sh match usqualsbot build/opp-food-usquals bossbot3 build/classes-bossbot3 DefaultSmall ba-$TAG > screen-$TAG-usquals-ba.log 2>&1; }
run9() { SYSOUT=true ./sim.sh match bossbot3 build/classes-bossbot3 finalsbot build/opp-food DefaultLarge ab-$TAG > screen-$TAG-finals.log 2>&1; }
run10() { SYSOUT=true ./sim.sh match bossbot3 build/classes-bossbot3 benchbot build/opp-food-bench DefaultMedium ab-$TAG > screen-$TAG-bench.log 2>&1; }
run1 & run2 & run3 & run4 & wait
run5 & run6 & run7 & run8 & wait
run9 & run10 & wait
echo "bossbot3 screen $TAG done"
grep -h "wins (round" screen-$TAG-*.log
