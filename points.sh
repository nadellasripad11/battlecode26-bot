#!/bin/bash
# points.sh — extract final points from Battlecode 2026 .bc26 replay(s).
# Usage: ./points.sh [--csv] <file.bc26> [more files...]
# Prints one line per file (see PointsDump.java header for the format).
# Compiles PointsDump.java on first use (or when the source is newer).
set -u
cd "$(dirname "$0")"
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export PATH="$JAVA_HOME/bin:$PATH"
CP="lib/battlecode26-java-1.2.6.jar:lib/scala-library-2.13.11.jar"
mkdir -p build/points-dump
if [ ! -f build/points-dump/PointsDump.class ] || [ PointsDump.java -nt build/points-dump/PointsDump.class ]; then
    javac -cp "$CP" -d build/points-dump PointsDump.java || exit 1
fi
java -cp "build/points-dump:$CP" PointsDump "$@"
