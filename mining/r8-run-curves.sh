#!/bin/bash
set -u
cd "$(dirname "$0")/.."
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export PATH="$JAVA_HOME/bin:$PATH"
CP="lib/battlecode26-java-1.2.6.jar:lib/scala-library-2.13.11.jar"
mkdir -p mining/r8-stack100/curves mining/r8-stack100/kings mining/r8-stack100/carry
for f in mining/r8-stack100/*.bc26; do
  b=$(basename "$f" .bc26)
  [ -f "mining/r8-stack100/curves/$b.txt" ] || java -cp "build/mining:$CP" CurveDump --step 25 "$f" > "mining/r8-stack100/curves/$b.txt" 2>/dev/null
done
echo CURVES_DONE $(ls mining/r8-stack100/curves/ | wc -l)
