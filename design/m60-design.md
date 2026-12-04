# M60 — Early second king (formation-gate audit, then lower the binding gate) — design

## The gap (measured, miner round 12)
- GST's army grows 16→44 by r225 while ours sits at 16 through r125
  and only grows when the bank crosses 2000. Two kings = two spawn
  points = faster rebuild after the trade. But in set #1's benchbot
  ZeroDay ab game, NO second king formed in 1297 rounds despite bank
  2550 @r425 and 25 babies. The formation path is failing silently.
- Formation rule (verified in code): king-side `RatKing.manageFormation`
  sets a form only if ALL hold: globalCheese − 50 ≥ (kings+1.5)×600
  (1550 for the 2nd king — PASSES at bank 2550), knownMines > kings×2,
  `getCurrentRatCost() >= 40`, mineCount > 0, round ≥100, kings <
  maxKings. Baby-side `maybeCallForKing` needs the same cheese gate,
  >3 allies sensed, no cats, no form set. A set form EXPIRES after 120
  rounds if no new king appears, then a 100-round cooldown blocks retry
  — a failed form costs 220 rounds before the next attempt.

## What M60 builds (diagnose first, then one gate)
- Step 1 (diagnostic, 1 game): add a temporary SYSOUT in
  `manageFormation` every 25 rounds logging (ratCost, formLoc,
  formSetRound, knownMines, globalCheese) on GST Medium ab. Run once,
  read which gate binds, remove the SYSOUT. Do NOT guess which gate.
- Step 2 (one gate only): lower ONLY the binding gate. Likely
  candidates: (a) ratCost ≥40 → ≥36 (GST's own threshold); (b) form
  expiry 120 → 200 rounds (forms need time to assemble while the army
  is fighting); (c) cooldown 100 → 50. Change one, screen, then the
  next only if the first is neutral.
- What it is NOT: not a spawn-rate change, not a new king behavior.
  The 2nd king, once formed, behaves exactly as today (M32 anchor +
  M48 guard cover it via per-rat nearestKingLoc).

## Cluster-safety argument
- Formation happens away from the fight (best mine ≥6 tiles from any
  king, far from the enemy king). It costs one rat (the transform) and
  cheese already banked. It does not touch the rally, micro, or comms
  wires. The risk is a 2nd king in a bad spot drawing the enemy — the
  ≥6-tile and far-from-enemy-king filters already bound that.

## Screen (tag -m60)
- GST Medium ab+ba (metrics: babies@r200/r250 — the rebuild window;
  death round), finalsbot Large ab (kill MUST hold), benchbot ZeroDay ab
  (2nd king must form before r600 in this rich game, or the diagnostic
  was wrong). Baselines: GST Medium r278/r285; finalsbot W r245;
  ZeroDay ab M32 L r718 / M48 W r2000pts / set #1 L r1297.
- Pass bar: a 2nd king forms before r400 in 2+ games AND babies@r250
  ≥18 in 1+ GST game, or +50 death rounds on 2+ — AND the kill held.
  Else revert.
- Expected +0–1. Rebuild speed is the measured gap; this is the only
  untested lever on it (M41/M42 spawn-side ideas are dead).
