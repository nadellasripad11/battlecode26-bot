# M61 — Map-gated cat mass (points snipe v2, ZeroDay/Meow, winners only) — design

## The gap (measured, miner round 12)
- Our only winner wins besides the finalsbot kill are POINTS wins on
  ZeroDay/Meow vs 3Mice/benchbot — and they are narrowing: 3Mice ZeroDay
  ab is 54-46 in set #1 (M32's was ~93% cat share). One bad flip and it
  is a loss. The points path is real but thin.
- M39 (late-only cat r1500+, global) was neutral at 26/100: it widened
  points margins but lost example Meow ba. The loss came from applying
  it everywhere. Gating to the maps/opponents where points wins already
  happen removes the downside.

## What M61 builds (spawn-type change only, after r1000)
- Gate: map is ZeroDay or Meow AND opponent is a winner bot (not a
  starter — starters die by king destruction anyway) AND round ≥1000.
- Inside the gate: when the bank is above the M2 spawn tier, spawn CATS
  instead of rats (same spawn action, different type) until cat count
  reaches a cap (e.g. 4 — the r1900 cat pull already in code suggests
  the scale), then resume rats. No change before r1000, no change on
  other maps, no change vs starters.
- What it is NOT: not a micro change, not a rally/comms change, not
  M27's cat-micro port (dead at 23/100) — the cats use existing cat
  behavior; only WHICH unit spawns changes, and only late, and only
  where points decide games.

## Cluster-safety argument
- After r1000 the r125–250 trade is long over; the kill squad's shape
  is set. Spawning cats instead of rats late cannot peel the kill squad
  (M49's failure mode) because the squad is already formed and the
  spawn point is the king. The only risk is fewer rats late — bounded
  by the cat cap and by the gate (games that reach r1000 on ZeroDay/
  Meow vs winners are already decided on points, not on army size).

## Screen (tag -m61)
- 3Mice ZeroDay ab (margin 54-46 → must widen past 60-40 or hold with
  more cat damage), 3Mice ZeroDay ba (hold 66-34), benchbot ZeroDay ab
  (flip it back to a win — M48 W r2000pts, set #1 L r1297),
  finalsbot Large ab (kill MUST hold — M61 should not touch it, but the
  gate excludes Large anyway; run it as a regression check).
- Pass bar: ZeroDay ab margin widens by ≥5 points OR benchbot ZeroDay
  ab flips to a win, with the other two held. Else revert.
- Expected +0–1. Cheapest points lever left; attacks the thinnest win
  margin in the set.
