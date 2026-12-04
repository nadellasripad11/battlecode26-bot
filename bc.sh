#!/bin/bash
# Battlecode 2026 helper for THIS machine (Muse VM).
# Gradle's daemon can't talk to itself here (its client reads garbage from
# the daemon socket), so ./gradlew update/build fails in this sandbox even
# though Java/Python are fine. This script does the same steps directly
# with javac/java. On a normal machine (e.g. your Mac) ./gradlew works fine.
# Usage:
#   ./bc.sh build            compile src/ + verify the bot package
#   ./bc.sh test             build + run the JUnit tests
#   ./bc.sh run [A] [B] [map]  run a match (defaults: examplefuncsplayer
#                              vs examplefuncsplayer on DefaultSmall)
#   ./bc.sh update           check api.battlecode.org for a newer engine/client
set -e
cd "$(dirname "$0")"
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export PATH="$JAVA_HOME/bin:$PATH"
CP="lib/battlecode26-java-1.2.6.jar:lib/scala-library-2.13.11.jar"
TCP="$CP:lib/junit-4.13.2.jar:lib/hamcrest-core-1.3.jar"

cmd="${1:-build}"
case "$cmd" in
  update)
    curl -s https://api.battlecode.org/api/episode/e/bc26/?format=json \
      | python3 -c "import json,sys; d=json.load(sys.stdin); print('latest engine:', d['release_version_public']); print('latest client:', d['release_version_client'])"
    echo "installed engine: $(cat engine_version.txt)  client: $(cat client_version.txt)"
    echo "if a newer version is listed above, tell Muse and it will re-download the jars."
    ;;
  build)
    mkdir -p build/classes
    find src -name '*.java' > /tmp/bc-sources.txt
    javac -cp "$CP" -d build/classes @/tmp/bc-sources.txt
    echo "compiled OK"
    ;;
  verify)
    ./bc.sh build
    java -cp "build/classes:$CP" battlecode.instrumenter.Verifier "${2:-examplefuncsplayer}" build/classes
    echo "verify OK: ${2:-examplefuncsplayer}"
    ;;
  test)
    ./bc.sh build
    mkdir -p build/tests
    javac -cp "build/classes:$TCP" -d build/tests $(find test -name '*.java')
    java -cp "build/tests:build/classes:$TCP" org.junit.runner.JUnitCore examplefuncsplayer.RobotPlayerTest
    ;;
  run)
    ./bc.sh build
    A="${2:-examplefuncsplayer}"; B="${3:-examplefuncsplayer}"; MAP="${4:-DefaultSmall}"
    mkdir -p matches
    java \
      --add-opens=java.base/jdk.internal.misc=ALL-UNNAMED \
      --add-opens=java.base/jdk.internal.math=ALL-UNNAMED \
      --add-opens=java.base/jdk.internal.util=ALL-UNNAMED \
      --add-opens=java.base/jdk.internal.access=ALL-UNNAMED \
      --add-opens=java.base/sun.security.action=ALL-UNNAMED \
      -Dbc.server.wait-for-client=false -Dbc.server.mode=headless \
      -Dbc.server.map-path=maps -Dbc.server.robot-player-to-system-out=false \
      -Dbc.server.debug=false -Dbc.engine.debug-methods=false \
      -Dbc.engine.enable-profiler=false -Dbc.engine.show-indicators=true \
      -Dbc.game.team-a="$A" -Dbc.game.team-b="$B" \
      -Dbc.game.team-a.language=java -Dbc.game.team-b.language=java \
      -Dbc.game.team-a.url=build/classes -Dbc.game.team-b.url=build/classes \
      -Dbc.game.team-a.package="$A" -Dbc.game.team-b.package="$B" \
      -Dbc.game.maps="$MAP" -Dbc.server.validate-maps=true \
      -Dbc.server.alternate-order=false \
      -Dbc.server.save-file="matches/$A-vs-$B-on-$MAP.bc26" \
      -cp "build/classes:$CP" battlecode.server.Main -c=-
    echo "replay saved to matches/$A-vs-$B-on-$MAP.bc26"
    echo "watch it at https://play.battlecode.org/bc26/client (open the .bc26 file)"
    ;;
  zip)
    # Same as ./gradlew zipForSubmit: the file you upload to play.battlecode.org
    ./bc.sh build
    rm -f submission.zip
    (cd src && zip -qr ../submission.zip .)
    ls -lh submission.zip
    echo "upload submission.zip at https://play.battlecode.org (your team's submission page)"
    ;;
  *)
    echo "usage: ./bc.sh [build|test|verify|run [teamA teamB map]|zip|update]"
    exit 1
    ;;
esac
