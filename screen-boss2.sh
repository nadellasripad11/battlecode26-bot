#!/bin/bash
# screen-boss2.sh — bossbot2 screen (tag $1, default -b2s2). See design/rewrite-design.md §10.
# Screens (10 games, 4 concurrent max — C17): SPAARK/GST/sprint2bot/
# usqualsbot Small ab+ba (8) + finalsbot Large ab (canary: the new bot
# has no r245 kill to hold — it must not do WORSE than the old base on
# Large) + benchbot Medium ab (win must hold). Gate every replay with
# screen-gate.sh after. SYSOUT=true so [RAT2]/[KING2]/[FORT2] diagnostics
# land in simlogs for the post-screen autopsy.
cd "$(dirname "$0")"
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export PATH="$JAVA_HOME/bin:$PATH"
TAG="${1:-b2s2}"
./sim.sh compile src bossbot2 build/classes-bossbot2 || { echo "COMPILE FAIL"; exit 1; }
export SIM_SKIP_COMPILE=1
run1() { SYSOUT=true ./sim.sh match bossbot2 build/classes-bossbot2 SPAARK build/opp-spaark DefaultSmall ab-$TAG > screen-$TAG-spaark-ab.log 2>&1; }
run2() { SYSOUT=true ./sim.sh match SPAARK build/opp-spaark bossbot2 build/classes-bossbot2 DefaultSmall ba-$TAG > screen-$TAG-spaark-ba.log 2>&1; }
run3() { SYSOUT=true ./sim.sh match bossbot2 build/classes-bossbot2 Version41 build/opp-gst DefaultSmall ab-$TAG > screen-$TAG-gst-ab.log 2>&1; }
run4() { SYSOUT=true ./sim.sh match Version41 build/opp-gst bossbot2 build/classes-bossbot2 DefaultSmall ba-$TAG > screen-$TAG-gst-ba.log 2>&1; }
run5() { SYSOUT=true ./sim.sh match bossbot2 build/classes-bossbot2 sprint2bot build/opp-food-sprint2 DefaultSmall ab-$TAG > screen-$TAG-sprint-ab.log 2>&1; }
run6() { SYSOUT=true ./sim.sh match sprint2bot build/opp-food-sprint2 bossbot2 build/classes-bossbot2 DefaultSmall ba-$TAG > screen-$TAG-sprint-ba.log 2>&1; }
run7() { SYSOUT=true ./sim.sh match bossbot2 build/classes-bossbot2 usqualsbot build/opp-food-usquals DefaultSmall ab-$TAG > screen-$TAG-usquals-ab.log 2>&1; }
run8() { SYSOUT=true ./sim.sh match usqualsbot build/opp-food-usquals bossbot2 build/classes-bossbot2 DefaultSmall ba-$TAG > screen-$TAG-usquals-ba.log 2>&1; }
run9() { SYSOUT=true ./sim.sh match bossbot2 build/classes-bossbot2 finalsbot build/opp-food DefaultLarge ab-$TAG > screen-$TAG-finals.log 2>&1; }
run10() { SYSOUT=true ./sim.sh match bossbot2 build/classes-bossbot2 benchbot build/opp-food-bench DefaultMedium ab-$TAG > screen-$TAG-bench.log 2>&1; }
run1 & run2 & run3 & run4 & wait
run5 & run6 & run7 & run8 & wait
run9 & run10 & wait
echo "bossbot2 screen $TAG done"
grep -h "wins (round" screen-$TAG-*.log
