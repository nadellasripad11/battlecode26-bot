#!/bin/bash
# sim.sh — Battlecode 2026 local simulation harness (bc.sh can't run two
# different class locations, so this script does full matches directly).
# Usage:
#   ./sim.sh compile <srcdir> <pkg> <outdir>   compile one bot package
#   ./sim.sh match <pkgA> <dirA> <pkgB> <dirB> <map> [tag]
#       run one headless game, print winner + rounds, save replay + log
#   ./sim.sh batch <pkgA> <dirA> <pkgB> <dirB> <maps...>
#       run each map both ways (A-vs-B and B-vs-A), print a summary table
# Maps are built-in engine maps (see `jar tf lib/battlecode26-java-*.jar | grep map26`).
set -u
cd "$(dirname "$0")"
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export PATH="$JAVA_HOME/bin:$PATH"
CP="lib/battlecode26-java-1.2.6.jar:lib/scala-library-2.13.11.jar"
mkdir -p build matches simlogs

compile_bot() {
    local srcdir="$1" pkg="$2" outdir="$3"
    mkdir -p "$outdir"
    # shellcheck disable=SC2207
    local files=( $(find "$srcdir/$pkg" -name '*.java') )
    if [ "${#files[@]}" -eq 0 ]; then echo "COMPILE FAIL: no java files in $srcdir/$pkg"; return 1; fi
    javac -cp "$CP" -d "$outdir" "${files[@]}" 2>&1
}

run_game() {
    local pkgA="$1" dirA="$2" pkgB="$3" dirB="$4" map="$5" tag="${6:-}"
    local sysout="${SYSOUT:-false}"
    local name="${pkgA}-vs-${pkgB}-on-${map}${tag:+-$tag}"
    local log="simlogs/${name}.log"
    java \
      --add-opens=java.base/jdk.internal.misc=ALL-UNNAMED \
      --add-opens=java.base/jdk.internal.math=ALL-UNNAMED \
      --add-opens=java.base/jdk.internal.util=ALL-UNNAMED \
      --add-opens=java.base/jdk.internal.access=ALL-UNNAMED \
      --add-opens=java.base/sun.security.action=ALL-UNNAMED \
      -Dbc.server.wait-for-client=false -Dbc.server.mode=headless \
      -Dbc.server.map-path=maps -Dbc.server.robot-player-to-system-out=$sysout \
      -Dbc.server.debug=false -Dbc.engine.debug-methods=false \
      -Dbc.engine.enable-profiler=false -Dbc.engine.show-indicators=true \
      -Dbc.game.team-a="$pkgA" -Dbc.game.team-b="$pkgB" \
      -Dbc.game.team-a.language=java -Dbc.game.team-b.language=java \
      -Dbc.game.team-a.url="$dirA" -Dbc.game.team-b.url="$dirB" \
      -Dbc.game.team-a.package="$pkgA" -Dbc.game.team-b.package="$pkgB" \
      -Dbc.game.maps="$map" -Dbc.server.validate-maps=true \
      -Dbc.server.alternate-order=false \
      -Dbc.server.save-file="matches/${name}.bc26" \
      -cp "$dirA:$dirB:$CP" battlecode.server.Main -c=- > "$log" 2>&1
    local rc=$?
    local line
    line=$(grep -a "wins" "$log" | head -1)
    local reason
    reason=$(grep -a "Reason:" "$log" | head -1)
    if [ $rc -ne 0 ]; then
        echo "ERROR $name (exit $rc) -- see $log"
        tail -5 "$log"
    else
        echo "$name :: $line :: $reason"
    fi
    # Record final points (never affects the game's return code).
    # Safe for in-flight cycles: this file is replaced atomically, so a
    # running batch keeps reading the old version via its open fd.
    if [ $rc -eq 0 ] && [ -f "matches/${name}.bc26" ]; then
        ./points-append.sh "matches/${name}.bc26" || true
    fi
    return $rc
}

cmd="${1:-}"
case "$cmd" in
  compile)
    compile_bot "$2" "$3" "$4"
    ;;
  match)
    run_game "$2" "$3" "$4" "$5" "$6" "${7:-}"
    ;;
  batch)
    pkgA="$2"; dirA="$3"; pkgB="$4"; dirB="$5"; shift 5
    # Our own bots live in src/<pkg> and MUST be compiled into <dirA>
    # before playing: bc.sh build compiles everything into the shared
    # build/classes dir, NOT into build/classes-<pkg>, and a missing dir
    # makes the engine fail to load the player (team flagged ILLEGAL) —
    # the game then plays benchbot-vs-nothing and the "result" is garbage
    # (v3/v4 benchbot batches were both invalidated by exactly this).
    # Set SIM_SKIP_COMPILE=1 when the caller already compiled (parallel
    # groups must NOT compile concurrently into the same dir — javac race).
    if [ -d "src/$pkgA" ] && [ -z "${SIM_SKIP_COMPILE:-}" ]; then
        echo "compiling $pkgA into $dirA..."
        compile_bot src "$pkgA" "$dirA" || { echo "COMPILE FAIL for $pkgA"; exit 1; }
    fi
    winsA=0; winsB=0; total=0
    for map in "$@"; do
        out=$(run_game "$pkgA" "$dirA" "$pkgB" "$dirB" "$map" "ab"); echo "$out"
        total=$((total+1))
        case "$out" in *"$pkgA (A) wins"*) winsA=$((winsA+1));; *"$pkgB (B) wins"*) winsB=$((winsB+1));; esac
        out=$(run_game "$pkgB" "$dirB" "$pkgA" "$dirA" "$map" "ba"); echo "$out"
        total=$((total+1))
        case "$out" in *"$pkgB (A) wins"*) winsB=$((winsB+1));; *"$pkgA (B) wins"*) winsA=$((winsA+1));; esac
    done
    echo "SUMMARY: $pkgA $winsA - $winsB $pkgB (of $total games)"
    ;;
  *)
    echo "usage: ./sim.sh compile <srcdir> <pkg> <outdir> | match <pkgA> <dirA> <pkgB> <dirB> <map> [tag] | batch <pkgA> <dirA> <pkgB> <dirB> <maps...>"
    exit 1
    ;;
esac
