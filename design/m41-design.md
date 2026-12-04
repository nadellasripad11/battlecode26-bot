# M41 — Sustain spawn (SPAARK mean-reversion respawn) — design

## What SPAARK actually does (verified in source, 2026-12-04)
- `Sustain.java`: rolling 100-round window of `getCurrentRatCost()`,
  `total` init 1500, `average = total / 50`. Steady state: avg = 2c − 30
  (the init quirk: window sums to 3000 at 30s but total starts at 1500,
  so avg = 2×mean − 30 — that IS the mechanism, ported exactly).
- `RatKing.run` spawn, BEFORE mode handling, every turn:
  - `spawnCost = (int) Sustain.average`
  - `cheeseThreshold = 200*numKings + (10+c)*(c/10)*2 − max(0, avg−c)*c/4 + max(0, 1500−round)`
  - rich (cheese > threshold): `spawnCost += 10` (if round > 100 or spawnCost < 30)
  - poor: `spawnCost = cheese/100 + 25`
  - `round < 200: spawnCost = min(spawnCost, 30)`
  - spawnTarget = map center, or lastSeenOpponent/Cat within dist² ≤ 30 (+10)
  - spawn iff `ratCost <= spawnCost && canBuildRat(best tile)` (best of 3×3
    by −dist² to target + 1000 if buildable), else removeDirt(best).
- The respawn trigger is the COST DROP: after losses, avg stays high while
  c falls, so `max(0, avg−c)*c/4` LOWERS the threshold → rich branch →
  spawnCost = avg+10 → immediate respawn. While the army grows (c > avg)
  it stops. King spawns AND collects in every mode incl. flee.

## Engine fact (verified by decompiling the 1.2.6 jar)
- `getCurrentRatCost() = 10 + 10 * (numBabyRats(team) / 4)` — integer
  division, TEAM-global. 16 rats → 50, 8 rats → 30. Our
  `aliveRats = ((cost−10)/10)*4` is exact at multiples of 4.

## Why the purist port is REJECTED (documented, not skipped)
SPAARK's gate as-written caps the opener: pre-r200 `spawnCost ≤ 30` (+10
with a nearby target = 40) means spawn only while cost ≤ 30–40, i.e.
army ≤ 8–12 rats. Our M32 opener hits 16 rats by r25 (cost 50) and
that opener is the baseline — M29 proved a 20-rat opener doesn't help,
but nothing says an 8-rat opener survives. The binary was verified to
CONTAIN the cap (javap on build/opp-spaark/SPAARK/RatKing.class shows
`Math.min(spawnCost, 30)` for round < 200, one buildRat site, G.round =
real round num), yet screens show SPAARK at 16 rats by r100 — the cap
as-written cannot be what produces that, and porting it verbatim would
gut our opener on a guess. The purist port is therefore NOT the test.

## What M41 actually builds (override, not replacement)
The novel mechanism is the cost-drop trigger. M41 adds it as an OVERRIDE
on top of the current rule (M2 tiers + reserve gate stay intact, opener
untouched):
- New `Sustain.java` in bossbot (faithful port: 100-slot ring init 30,
  total init 1500, `average = total/50`, `update(cost)` per king-turn).
- `RatKing.run()`: `Sustain.update(ratCost)` at the top.
- `RatKing.trySpawn()`: compute `sustainBoost()`:
  - fires iff `avg − cost >= 10` (army took losses recently) AND
    `cheese > cheeseThreshold` (SPAARK's formula, integer math).
  - when firing: ignore the M2 tier target AND the reserve gate; spawn
    whenever affordable at all (`cheese − cost >= 20` starvation floor).
  - when not firing: current rule unchanged.
- The override can only ADD spawns, never block one the base rule allows.
  Self-limiting: as respawns raise cost back toward avg, the boost turns off.

## Test (tag -m41)
- Screen 4 games: SPAARK Medium ab+ba, GST Medium ab+ba.
- Baselines (M32): SPAARK Medium r302/r465; GST Medium r278/r285.
- Metrics: death round + babies@r150 + transferred@r200 (curve if close).
- Pass bar: +50 rounds survival on 2+ of 4, or a win. Else revert.
