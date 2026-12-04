#!/bin/bash
# sim-loop.sh — persistent Battlecode simulation loop (100-hour testing window).
# Runs matches forever across opponents x maps x both sides, appending every
# result to results.csv. Restartable/idempotent: a lockfile guarantees only one
# loop runs at a time; re-running while it is alive exits quietly. Safe to
# restart after a VM reboot (the watchdog cron does this hourly).
#
# Usage:
#   ./sim-loop.sh            # run forever (foreground; use nohup ... & to detach)
#   ./sim-loop.sh once       # run one full sweep (all matchups x maps x sides) then exit
#   ./sim-loop.sh status     # print whether the loop is running + result counts
#   ./sim-loop.sh stop       # stop the running loop (SIGTERM)
#
# Results: results.csv — timestamp,opponent,map,side,winner,rounds,reason
#   side = A means v1bot is team A, B means v1bot is team B.
#   winner = v1bot | <opponent-pkg> | draw | error
# Logs: sim-loop.log (loop activity), simlogs/ (per-match server logs).
# The loop re-reads opponents.conf each sweep so the refine cron can change
# the matchup list without restarting the loop mid-sweep.

set -u
cd "$(dirname "$0")"

LOCKFILE="sim-loop.lock"
RESULTS="results.csv"
LOG="sim-loop.log"
CONF="opponents.conf"

log() { echo "[$(date '+%Y-%m-%d %H:%M:%S %Z')] $*" | tee -a "$LOG"; }

# Default matchup list: "pkg dir" pairs, one per line. Written on first run
# if opponents.conf does not exist; the refine cron may edit this file.
default_conf() {
    cat > "$CONF" << 'EOF'
# opponent-package  classes-dir   (v1bot is always the other team)
lectureplayer build/opp-lecture
benchbot build/opp-food-bench
sprint2bot build/opp-food-sprint2
usqualsbot build/opp-food-usquals
finalsbot build/opp-food-finals
SPAARK build/opp-spaark
v_1_18 build/opp-mice3
Version41 build/opp-gst
EOF
}

# Default map list.
MAPS="DefaultSmall DefaultMedium DefaultLarge Meow ZeroDay"

# Ensure results.csv has a header.
if [ ! -f "$RESULTS" ]; then
    echo "timestamp,opponent,map,side,winner,rounds,reason" > "$RESULTS"
fi
[ -f "$CONF" ] || default_conf

# Opponent package -> classes dir mapping is read from opponents.conf.
# The food bots share one classes dir (build/opp-food) but are different
# packages; the conf above points them at per-package dirs that must exist.
# If a dir is missing, that matchup is skipped (logged) instead of failing.

case "${1:-}" in
    status)
        if [ -f "$LOCKFILE" ] && kill -0 "$(cat "$LOCKFILE")" 2>/dev/null; then
            echo "sim-loop RUNNING (pid $(cat "$LOCKFILE"))"
        else
            echo "sim-loop NOT running"
        fi
        echo "results so far: $(($(wc -l < "$RESULTS") - 1)) games"
        if [ -f "$RESULTS" ]; then
            python3 - "$RESULTS" << 'PYEOF'
import csv, sys, collections
rows = list(csv.DictReader(open(sys.argv[1])))
c = collections.Counter((r['opponent'], r['winner']) for r in rows)
opp = sorted({r['opponent'] for r in rows})
for o in opp:
    w = sum(1 for r in rows if r['opponent'] == o and r['winner'] == 'v1bot')
    n = sum(1 for r in rows if r['opponent'] == o)
    print(f"  {o}: v1bot {w}/{n}")
PYEOF
        fi
        exit 0
        ;;
    stop)
        if [ -f "$LOCKFILE" ] && kill -0 "$(cat "$LOCKFILE")" 2>/dev/null; then
            kill "$(cat "$LOCKFILE")" && echo "stopped sim-loop pid $(cat "$LOCKFILE")"
        else
            echo "sim-loop not running"
        fi
        exit 0
        ;;
esac

# Single-instance guard (idempotent start).
if [ -f "$LOCKFILE" ]; then
    oldpid="$(cat "$LOCKFILE" 2>/dev/null || true)"
    if [ -n "$oldpid" ] && kill -0 "$oldpid" 2>/dev/null; then
        log "sim-loop already running (pid $oldpid); exiting."
        exit 0
    fi
    log "stale lockfile (pid $oldpid dead); taking over."
fi
echo $$ > "$LOCKFILE"
trap 'rm -f "$LOCKFILE"; log "sim-loop stopped."; exit 0' TERM INT EXIT

# Make sure our bot is compiled (cheap if up to date).
./sim.sh compile src v1bot build/classes-v1bot > /dev/null 2>&1 || log "WARNING: v1bot compile failed; loop continues with last good build"

run_one() {
    # $1=opponent pkg, $2=opponent dir, $3=map, $4=side (A: v1bot is A; B: v1bot is B)
    local opp="$1" odir="$2" map="$3" side="$4"
    local tag="loop-$(date +%s)-$$"
    local out winner rounds reason
    if [ "$side" = "A" ]; then
        out="$(./sim.sh match v1bot build/classes-v1bot "$opp" "$odir" "$map" "$tag" 2>&1 | tail -1)"
    else
        out="$(./sim.sh match "$opp" "$odir" v1bot build/classes-v1bot "$map" "$tag" 2>&1 | tail -1)"
    fi
    # out looks like: "<tag> :: [server]  <winner> (<A|B>) wins (round N) :: [server] Reason: ..."
    if echo "$out" | grep -q "v1bot (A) wins\|v1bot (B) wins"; then
        winner="v1bot"
    elif echo "$out" | grep -q " wins (round"; then
        winner="$opp"
    elif echo "$out" | grep -qi "draw\|tie"; then
        winner="draw"
    else
        winner="error"
    fi
    rounds="$(echo "$out" | grep -o "round [0-9]*" | grep -o "[0-9]*" || echo "")"
    reason="$(echo "$out" | sed 's/.*Reason: //; s/ *$//')"
    echo "$(date '+%Y-%m-%d %H:%M:%S %Z'),$opp,$map,$side,$winner,$rounds,\"$reason\"" >> "$RESULTS"
    log "$opp on $map (v1bot=$side): winner=$winner rounds=${rounds:-?}"
}

sweep() {
    local sweep_no="$1"
    log "sweep $sweep_no starting"
    while read -r opp odir; do
        case "$opp" in \#*|"") continue;; esac
        if [ ! -d "$odir" ]; then
            log "SKIP $opp: classes dir $odir missing"
            continue
        fi
        for map in $MAPS; do
            run_one "$opp" "$odir" "$map" "A"
            run_one "$opp" "$odir" "$map" "B"
        done
    done < "$CONF"
    log "sweep $sweep_no done"
}

if [ "${1:-}" = "once" ]; then
    sweep 1
    exit 0
fi

n=0
while true; do
    n=$((n + 1))
    sweep "$n"
    # Recompile v1bot each sweep so refine-cron edits are picked up.
    ./sim.sh compile src v1bot build/classes-v1bot > /dev/null 2>&1 || log "WARNING: v1bot recompile failed; keeping last good build"
    sleep 5
done
