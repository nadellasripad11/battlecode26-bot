# M44 — Piggyback counts on the rally squeak (M31) — design

## The gap
- `G.updateTeamCounts()` (bold/retreat) counts ONLY sensed robots.
  Rats undercount allies just out of vision → wrong bold/retreat calls
  in the sustained r125–200 fight (retreat when the squad is actually
  up, bold when it is actually down).
- The counts infrastructure ALREADY EXISTS and is switched OFF:
  `G.countsFromSqueaks = false` (G.java:97); `updateTeamCounts()` folds
  the Presence table (`presLoc/presHP/presIsEnemy`, dedup by location,
  cap 16) when the flag is true; `Comms.squeakPresence()` (SQ_PRESENCE:
  nearest-enemy loc 12b + my HP 7b + enemy HP 7b) has ZERO call sites.
  The Phase 2 Presence network was reverted because it DISPLACED the
  SQ_ENEMY rally squeak (one squeak/turn/rat) — M44 must not repeat that.

## Payload arithmetic (the constraint)
- SQ_ENEMY payload is 28 bits: e1 (13b) + e2 (13b) = 26b, 2 bits free.
  Appending real counts to SQ_ENEMY needs 8 bits (ally 0–15 + enemy
  0–15) — it does not fit without dropping e2 (frees 13b). The 2 free
  bits only buy 1-bit buckets (0–1 vs 2+), which is too coarse to change
  a bold/retreat call.

## What M44 builds (primary: Presence-swap, zero protocol change)
- In `Micro.doMicro()`, where fighters currently call
  `Comms.squeakEnemies(e1, e2)` every turn they sense enemies: send
  `Comms.squeakPresence(nearestEnemyLoc, nearestEnemyHP)` INSTEAD —
  but ONLY in a sustained fight (round ≥ 100, enemies AND allies
  sensed, i.e. the r125–250 window where counts decide calls). Outside
  that window the rally squeak stays as-is (shared attack target +
  heardEnemyLoc for movement).
- Flip `G.countsFromSqueaks = true` so `updateTeamCounts()` folds the
  Presence reports (each report adds the sender as +1 ally with its HP
  and its nearest enemy as +1 enemy with its HP, deduped by location).
- Alternative (if the swap displaces the rally target too much):
  drop e2 from SQ_ENEMY and pack ally/enemy counts (4b + 4b) into the
  freed bits; receivers add them in `updateTeamCounts()` the same way.
  Do NOT test both at once — the swap first, the e2-drop only if the
  swap shows signal but costs rally targets.

## Test (tag -m44)
- Screen: GST Medium ab+ba (the bold/retreat window is widest there).
  Baselines (M32): r278/r285.
- Metrics: babies@r125 and @r200, death round, + a SYSOUT count of
  bold-vs-retreat calls per game if cheap (do the calls change at all?).
- Pass bar: the counts change calls measurably AND +50 death rounds on
  1+ of 2, or a win. If the calls don't change, the idea is dead by
  construction (no mechanism) — revert without a 100-set.
- Expected value is LOW (~0): the r125–250 collapse is a damage-output
  gap (M43's territory), not a wrong-call gap — our rats die in place,
  they don't wrongly retreat. Ranked below M43/M45/M46/M47 for that reason.
