#!/bin/bash
# points-append.sh — append extracted points rows for given .bc26 replay(s)
# to points.csv, skipping replays already recorded (idempotent).
# Usage: ./points-append.sh <file.bc26> [more...]
# Called by sim.sh run_game after every game, and by points-watch.sh.
# Quiet on success; never exits non-zero (must not break the sim loop).
# A lock file serialises concurrent appends (parallel sim groups).
set -u
cd "$(dirname "$0")"
CSV="points.csv"
HEADER="replay,team_a,team_b,map,points_a,points_b,points_a_coop,points_b_coop,points_a_backstab,points_b_backstab,mode,winner,rounds,decided_by_points,first_enemy_contact"
[ -f "$CSV" ] || echo "$HEADER" > "$CSV"
LOCK="$CSV.lock"
exec 9>"$LOCK"
if command -v flock >/dev/null 2>&1; then flock 9 || true; fi
tmp=$(mktemp)
trap 'rm -f "$tmp"' EXIT
for f in "$@"; do
    base=$(basename "$f")
    if grep -q "^${base}," "$CSV" 2>/dev/null; then continue; fi
    if [ ! -f "$f" ]; then echo "points-append: missing $f" >&2; continue; fi
    if ! ./points.sh --csv "$f" > "$tmp" 2>/dev/null; then
        echo "points-append: extraction failed for $f (skipped, will retry next run)" >&2
        continue
    fi
    cat "$tmp" >> "$CSV"
done
exit 0
