# M43 — Focus fire retest (M5a, shared attack target) — design

## The gap (measured, final deadline 100, miner round 7)
- Every loss vs GST/SPAARK/sprint/usquals has the same shape: army parity
  through r100–125, then a collapse in the r125–250 window (sprint Small ab
  14v14 → 9v14 at r125–150; SPAARK Large ba 15v16 → 8v12 at r200–250;
  GST Medium ab 15v16 → 9v16 at r100–125). After the collapse the bank
  drains, transferred freezes, and the king dies 100–300 rounds later.
  Nothing downstream matters — the r125–250 trade IS the game.
- `Micro.doAttack()` already attacks the LOWEST-HP sensed baby rat — but
  PER-RAT, not shared: each rat picks its own lowest-HP target, so 14
  rats' damage spreads across 3–5 enemies instead of concentrating.
  Killing one rat/round instead of wounding five is the whole margin in
  a 25–100 round grind (IDEAS.md M5/M19).
- The shared-target wire ALREADY EXISTS and is unused for attacking:
  `Comms.squeakEnemies(e1, e2)` (SQ_ENEMY, 2 locations) is sent by
  fighters in `Micro.doMicro()`; `Comms.listen()` sets
  `Micro.heardEnemyLoc = e1`; but `doAttack()` only ever targets SENSSED
  enemies — the heard location is used as a movement destination
  (`StateUpdater.attackTarget()`), never as an attack target.

## What M43 builds (two small edits, no new squeak type)
1. Squeaker (`Micro.doMicro()`, the existing `squeakEnemies` call):
   send the LOWEST-HP sensed baby rat as e1 (the focus target) and the
   second-lowest (or nearest) as e2. Currently e1/e2 are
   `sensedEnemies[0]`/`[1]` — arbitrary order, so the shared target is
   random. The squeaker itself attacks its own lowest-HP, which IS e1,
   so sender and receivers agree.
2. Receiver (`Micro.doAttack()`, in the existing priority chain
   ratnap → enemy king → finish → plain attack):
   after the finish check and BEFORE the own-lowest-HP fallback, if
   `Micro.heardEnemyLoc` is fresh (≤2 rounds) AND a sensed baby rat sits
   at that location AND `G.rc.canAttack()` it, attack THAT rat.
   Finish (health−10 ≤ 0, or ≤3 with extra damage) still outranks focus:
   a guaranteed kill beats a shared target.

## What it is NOT
- Not a new micro architecture (M30's cascade already tried that — not
  the lever). Not a new squeak (no displacement risk — the Phase 2
  failure mode is avoided by construction). Not a movement change:
  rats still go where they go; only the bite target is shared.

## Builder round 6 implementation notes (2026-12-04 ~07:20 EST)
- **Correction to the design as written:** `Comms.listen()` does NOT set
  `heardEnemyLoc` unconditionally — it gates on `G.nearestEnemy == null`
  (only when nothing is sensed). As written, the receiver check would
  almost never fire mid-fight. Third edit (required): drop that gate so
  the heard focus target refreshes every round. Documented here, not
  silently changed.
- **Deviation on the receiver match:** the design says "a sensed baby rat
  sits AT that location" (exact match). A 1–2-round-old squeak is stale by
  a tile (rats in micro move every turn), so exact match would almost
  never hit. Implemented as dist² ≤ 2 of the heard location (the same rat
  or its neighbour — still concentrated fire on one spot).
- Screen per the design: GST Medium ab+ba, SPAARK Small ab+ba, sprint
  Small ab+ba (6 games, tag -m43).
- Screen: GST Medium ab+ba, SPAARK Small ab+ba, sprint Small ab+ba.
  Baselines (M32): GST Medium r278/r285; SPAARK Small r129/r140;
  sprint Small r320/r326.
- Metrics: babies@r150 and @r200 (the collapse window — does the army
  hold 12+ where M32 falls to 8–9?), transferred@r200, death round.
- Pass bar: army holds ≥12 at r150 in 2+ of 6, or +50 death rounds on
  2+ of 6, or a win. Else revert.
- If it passes the screen, it is the #1 candidate for the next 100-set:
  it is the only queued idea that targets the r125–250 trade directly.
