# G6 — phantom filter: count only robots that are actually there (screen 35, tag -b2s35)

## The probe result (G5, closed — the mystery is SOLVED)

TEMP CANATK probe, clean s14 build, GST Small ab + ba (reproduced
L r123/r142 — probe behavior-neutral):

- 33 adjacent-enemy doAttack cases; **18 canAtk=false, 15 canAtk=true**.
- Perfect discriminator: `senseRobotAtLocation(e.location) == null`
  ⟺ canAtk=false (18/18 false, 0/15 true). NOT facing (no facing
  check exists in `assertCanAttackRat`), NOT dirt (tile=1 in all 18),
  NOT cats (catOver=false in all 18), NOT king-center (all 18 are
  BABY_RAT). 7 of the 18 are also outside the current vision cone
  (canSense=false) — the cone explains those 7, the missing robot
  explains all 18.
- Engine ground truth (disassembled `RobotControllerImpl` /
  `InternalRobot` / `GameWorld`, 1.2.6): a grabbed rat is removed
  from the grid (`getGrabbed`: `removeRobot(loc)`,
  `setInternalLocationOnly(grabber loc)`, `remainingCarriedDuration=10`)
  and a thrown rat flies off-grid (`thrownDir`,
  `remainingThrowDuration`). `sense()` still returns them at a
  stale/trajectory location, but `getRobot(loc)` (grid lookup) finds
  nothing there — so `canAttack` fails at "No robot to attack at the
  specified location!". `RobotInfo.carryingRobot` exposes the carried
  state: 6 of the 18 false cases have a carrier; the other 12 are
  mid-throw (carrier released, `carryingRobot==null`, still off-grid).
- **The sensed "enemy" is a PHANTOM: off-grid, unattackable, and
  harmless this turn (it cannot act while carried/thrown).**
- Rate: **18/33 = 55% of adjacent sensed enemies are phantoms.**
  GST's taxi (ferrying rich allies home) + throws manufacture them
  constantly; our 5–7 grabs/game add more on their side.

## Why it matters (the mechanism, not just the mystery)

Phantoms pollute every count the bot fights on:

- `G.updateTeamCounts()` counts ALL sensed enemies → `teamDiff`
  understated by the phantom count → `shouldRetreat()` (diff ≤ −2)
  fires against ghosts. This is the C37-refined retreat trigger with
  a concrete cause: **our rats retreat from rats that are not there.**
- `Micro.buildTile()` counts phantoms in e2/e8/enemyVision/
  canRatnap/canBeRatnapped → the cascade picks worse tiles and the
  `safe()` tiers overrate danger.
- `G.nearestEnemy` can be a phantom → `faceFightDirection` faces a
  ghost, `runFight` marches to a stale location, the king's SOS/bite
  logic keys on a rat that cannot hurt it, `threatOf` blocks rally
  rotation on ghost pressure.
- `doAttack` itself needs NO change: its `canAttack`/`canCarryRat`
  checks already skip phantoms (the loss there is only the trap
  fallback when a phantom is the sole adjacent "enemy").

This is NOT a variant of a dead family: no prior screen filtered
sensed robots by grid reality. M75 made counts "true" by ADDING heard
robots; G6 makes them true by REMOVING non-robots — the complement.

## The change (one mechanism, four application points)

In `G.sense()`, after the sensed arrays are built, compute once per
turn `sensedEnemyReal[i]` / `sensedAllyReal[i]`:

```
isRealRobot(r):
  if r.getCarryingRobot() != null -> false   // carried: off-grid
  if !rc.canSenseLocation(r.location) -> true // unverifiable: trust sense
  return rc.senseRobotAtLocation(r.location) != null
```

- A carried rat at the carrier's tile is a phantom by the first rule;
  the carrier's own entry (carryingRobot==null) counts the tile once.
- A mid-throw rat fails the grid check. A real rat passes it.
- Unverifiable (out of the post-move cone — 7/18 cases) stays real:
  conservative, current behavior for those.

Apply the flags in:

1. `G.sense()`: `nearestEnemy` / `nearestEnemyKing` chosen among
   REAL enemies only (null if none real — no fightable enemy sensed).
2. `G.updateTeamCounts()`: count real enemies/allies only.
3. `Micro.buildTile()`: e2/e8/enemyVision/canRatnap/canBeRatnapped/
   king-attack counts use real enemies/allies only.
4. `Micro.doMicroInner` Presence squeak: squeak `G.nearestEnemy`
   (real) instead of `sensedEnemies[0]` (may be a phantom — the
   SQ_ENEMY rally must not point at a ghost).
5. `G.updateMineThreat()`: threat counts real enemies only.
   (Same principle; the rally filter must not block on ghosts.)

NOT changed: `doAttack` (already filters via can*), `decide()`
structure, spawn, rally, facing.

Cost: ~2 sense calls per sensed robot per turn (bounded: sensed
robots are within vision, dist² ≤ 20). Watch the screen logs for
BYTECODE_EXCEEDED.

## Falsifier / pass bar (vs s14 baseline: GST 122/142, SPAARK
## 166/155, sprint 300/267, usquals 181/207; finalsbot Large ab
## L r344; benchbot Medium ab W r2000pts)

- Filter ENGAGED: the screen must NOT be bit-identical to s14
  (if all 10 games reproduce exactly, the filter never changed a
  decision — dead, like F7/F8). Engagement signal: baby bites/game
  in GST Small ab UP from 6 (bar ≥ 12) and/or teamDiff at contact
  less negative.
- Screen pass bar (standing): benchbot Medium ab win HOLDS
  (W r2000pts) AND net Small improves AND no s14 win is lost.
- If bites rise but death rounds don't → the fight is lost on
  damage/HP, not on ghost-retreat (dead, but the phantom finding
  stands as C40).
- If bites don't move → phantom inflation wasn't the binding
  constraint (dead).

## Verdict — DEAD, REGRESSION, REVERTED (screen 35, 2026-12-06 ~12:35 EST)

Screen 35: 0-10, gate 10/10 PASS. GST 44/194 (s14: 122/142),
SPAARK 70/108 (s14: 166/155), sprint 64/259 (s14: 300/267),
usquals 200/206 (s14: 181/207); finalsbot Large ab L r342
(s14: L r344); **benchbot Medium ab L r613 — canary win LOST**
(s14: W r2000pts). Net Small vs s14 ≈ −395.

Autopsy: babiesA=5 at r25 (s14: 13), 0 by r44; the spawn ring was
blocked r10–r26 while the gate stood open (TEMP spawn probe
reproduced r44 exactly). No BYTECODE_EXCEEDED on our side. The
build is chaotically sensitive (a second probe build played the
same matchup to r154 — C38 up to a full trajectory flip), so the
aggregate screen is the verdict, not any single game. The phantom
finding (C40) stands as engine truth, but filtering counts is
net-negative: the "phantoms" include GST taxi fares whose CARRIERS
are real threats at the same tile, and removing them from
nearestEnemy/teamDiff breaks the opening faster than it fixes the
siege. Do NOT re-run count-filtering variants. Revert verified
bit-for-bit (benchbot W r2000pts reproduced exactly); src/bossbot2
back to screen-14 build.
