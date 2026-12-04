# M64 — Frozen rally (pin attackTarget at first contact) — design

## The gap (measured, miner rounds 8–12)
- M43/M53 proved the rally destination is the kill's load-bearing wire:
  M32's rally (e1 = first-sensed contact) reproduces the finalsbot r245
  kill exactly, over and over. M43/M53 moved e1 to the lowest-HP enemy
  and refreshed the heard location every round — the kill died at the
  EXACT same round (r362) in both, and GST Medium ab at the exact same
  round (r268). The leash on the receiver changed nothing, so the poison
  is the rally POINT moving, not the bite choice. Code path verified:
  SQ_ENEMY squeak = the rally squeak (`BabyRat:375-378` squeaks
  `attackTarget()`); unsensed rats walk toward the heard location
  (`G:376-381` folds heard into `teamEnemyLoc`; `Micro:131`,
  `StateUpdater:106-109`). The lowest-HP enemy is usually a wounded,
  retreating rat — the rally chases it and the form arrives at the
  r125–250 trade strung out instead of consolidated.

## What M64 builds (the inverse play: freeze, don't move)
- In `StateUpdater.attackTarget()` (or the BabyRat rally block): latch
  the FIRST non-null attack target once per game (or once per 100-round
  epoch) and return the latched location until the latch expires.
  Latch conditions: only latch a SENSED location (teamEnemyLoc from own
  senses, never a heard-only location — heard is the jitter source).
  Expiry: latch clears after 100 rounds, or when no enemy has been sensed
  anywhere for 25 straight rounds (fight genuinely over), or when our
  king takes damage (king threatened — fall back to live targeting).
- What it is NOT: not a new squeak, not a new target, not a movement
  speed change. It only STOPS the rally destination from updating. No
  new wire is added, so it cannot displace the rally squeak the way
  M43/M44/M53 did — it removes updates rather than adding them.
- BYTECODE WARNING (miner round 12): the M32→M48 divergence is best
  explained by the guard loop's per-turn bytecode cost tipping rats over
  the cap. Implement the latch as ONE cached static value + one
  comparison — no loops, no allocation, no per-rat scan.

## Cluster-safety argument
- The kill squad's destination becomes MORE stable, not less. Rats that
  sense nothing walk toward a fixed point instead of a jittering one.
  The risk is a stale rally: the enemy moves and our form holds old
  ground. That is bounded by the 100-round expiry and the king-damage
  release. If the latch hurts, the screen shows it immediately as
  shorter GST death rounds or a lost kill.

## Screen (tag -m64)
- GST Medium ab+ba (the trade shape; metrics babies@r150/r200, death
  round), finalsbot Large ab (kill MUST hold — hard fail if lost),
  benchbot Medium ab (M53 broke this win; M64 must not).
  Baselines (M32): GST Medium r278/r285; finalsbot W r245; benchbot
  Medium ab W r1314.
- Pass bar: army holds ≥12 at r150 in 2+ of the GST games, or +50 death
  rounds on 2+, or a win — AND the finalsbot kill held AND benchbot
  Medium ab held. Else revert.
- Expected +1–2. The only queued idea that attacks the r125–250 trade
  with a mechanism the data supports (rally stability flips the kill
  in both directions).
