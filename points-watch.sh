#!/bin/bash
# points-watch.sh — backstop recorder: scan matches/ for .bc26 replays not
# yet in points.csv and append their points via points-append.sh.
# Usage: ./points-watch.sh
# Safe to run any time, including while games are in flight: replays whose
# file was modified in the last 5s are skipped (still being written), and
# extraction failures are simply retried on the next run. Idempotent.
# Run it after a cycle finishes, or on a cron (e.g. every 15 min) while
# sim.sh's built-in hook (run_game) is the primary recorder.
set -u
cd "$(dirname "$0")"
now=$(date +%s)
todo=()
for f in matches/*.bc26; do
    [ -f "$f" ] || continue
    base=$(basename "$f")
    if grep -q "^${base}," points.csv 2>/dev/null; then continue; fi
    mtime=$(stat -c %Y "$f")
    if [ $((now - mtime)) -lt 5 ]; then continue; fi
    todo+=("$f")
done
if [ "${#todo[@]}" -eq 0 ]; then
    echo "points-watch: nothing new ($(ls matches/*.bc26 2>/dev/null | wc -l) replays, all recorded)"
    exit 0
fi
echo "points-watch: recording ${#todo[@]} new replay(s)..."
./points-append.sh "${todo[@]}"
echo "points-watch: done — $(wc -l < points.csv) rows in points.csv (incl. header)"
