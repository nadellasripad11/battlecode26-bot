#!/bin/bash
set -u
cd "$(dirname "$0")/.."
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export PATH="$JAVA_HOME/bin:$PATH"
CP="lib/battlecode26-java-1.2.6.jar:lib/scala-library-2.13.11.jar"
mkdir -p mining/r9-set100/curves
n=0
while IFS=$'\t' read -r f opp mp side win rounds; do
  out="mining/r9-set100/curves/${f%.bc26}.txt"
  if [ ! -f "$out" ]; then
    java -cp "build/mining:$CP" CurveDump --step 25 "matches/$f" > "$out" 2>/dev/null
  fi
  n=$((n+1))
done < mining/r9-set100/manifest.txt
echo CURVES_DONE $n $(ls mining/r9-set100/curves/ | wc -l)
