#!/bin/bash
# screen-gate.sh — M24 validity gate for bossbot screens (C11-fixed).
# Usage: ./screen-gate.sh <ourPkg> <replay.bc26>...
# Exits 0 if every replay passes all three load checks (opponent babies > 0
# at r25, BOTH starting kings in Turn data r1-5 — king ids detected
# dynamically, no hardcoded ids — opponent cheese > 0 by r200), 1 if any
# replay is BOGUS (opponent never loaded). Run it on every screen BEFORE
# parsing results or claiming any win.
set -u
cd "$(dirname "$0")"
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export PATH="$JAVA_HOME/bin:$PATH"
CP="lib/battlecode26-java-1.2.6.jar:lib/scala-library-2.13.11.jar"
mkdir -p build/screen-gate
if [ ! -f build/screen-gate/ScreenGate.class ] || [ ScreenGate.java -nt build/screen-gate/ScreenGate.class ]; then
  javac -cp "$CP" -d build/screen-gate ScreenGate.java || exit 1
fi
java -cp "build/screen-gate:$CP" ScreenGate "$@"
