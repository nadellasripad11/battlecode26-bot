# M105 heard-enemy convergence (round 25)

## Problem (C37)
Our rats attack 6–15× and grab 0–4× per game; winners attack 77–214× and grab
55–181×. Root cause is FACING / VISION, not micro choice: baby-rat vision is a
90° cone, radius √20 (~4.5 tiles). Our rats forage/retreat facing AWAY from the
fight, so they do not sense GST's rats even when adjacent (probe simlog [RAT
r200]: enemyD=999999 with GST's mass killing our king nearby; [RAT] micro
counters 0–3 by r100–200). The micro gate (BabyRat.run:89) is downstream of
sensing: with nearestEnemy null it stays closed → doMicro never runs → doAttack
never runs. heardInMicro does not convert: doMicroInner's cascade scores only
SENSED robots, so a heard-only micro turn wastes itself (bold on ratio 99, no
steering toward the heard loc). The rally wire (SQ_ENEMY → heardEnemyLoc) works;
nothing makes rats FACE or WALK to what they heard.

## Mechanism
In `Micro.doMicroInner()`, right after the carrying branch, before the M30
cascade: when ZERO enemies are sensed but a fresh heard enemy location exists
(`heardEnemyLoc != null`, `roundNum - heardEnemyRound <= 2`, dist² ≤ 64), take
one step toward heardEnemyLoc via `Nav.goTo` (the rat walks FACING the enemy)
and return. Next turn the rat senses the enemy (within 4.5 tiles, in cone) →
real micro engages → attack/grab.

## Scope guards (do NOT break the kill)
- Fires only inside doMicroInner — micro was already admitted (via
  heardInMicro, since nothing is sensed and no cat is sensed). It cannot
  displace foraging: the rat is already in micro.
- Does NOT fire while assembling (`G.state == BUILD_KING && formLoc != null &&
  myLoc within 18 of formLoc`): the BUILD_KING ring is the kill's fort — pulling
  it out to chase a heard enemy 8 tiles away would thin the ring (M43 lesson).
- One step per turn, then return — no chasing, no state change, no bite
  displaced (there is nothing sensed to bite).
- Turning is cheap (TURNING_COOLDOWN=10 = 1 round, separate track) and Nav.goTo
  is already used everywhere; bytecode cost is one goTo call.

## Why this instead of a bare turn
Movement re-faces the rat toward its destination, so a bare `turn()` toward the
heard enemy is undone by the next move. Steering MOVEMENT toward the heard
enemy is the only way the facing survives the turn.

## Falsifier (GST Medium ab/ba, tag -m105)
- Our RatAttack count rises ≥3× (from ~12–14/game) AND death rounds +100 or a
  win; kill must hold W r245 EXACTLY; benchbot Medium ab win must hold.
- Kill it if: it feeds single rats into the mass (death rounds worse, attacks
  flat), the kill is lost, or the screen is bit-for-bit baseline (branch never
  fires).
- If it converts (attacks up AND survival up), run set #6 (100 games).

## Risks
- Single rats walking into the mass alone (M66 hunter problem). No ally gate in
  v1 — measure first; the falsifier catches it.
- The heard loc could be stale-by-2-rounds (the mass moved). The dist²≤64 gate
  bounds the walk to 8 tiles; a wrong step costs one turn.
