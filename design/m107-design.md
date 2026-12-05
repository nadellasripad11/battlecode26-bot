# M107 face-in-place toward the heard enemy (round 25)

## Problem (C37, M105's failure)
M105 (walk one step toward the heard enemy) is DEAD: kill lost (L r313),
benchbot win lost (L r927), Small net -173, attacks FELL (ab 14→1, ba 12→12).
Walking single rats toward the heard mass feeds them into it alone (M66 hunter
shape) and breaks the kill + benchbot win. But C37 stands: our rats attack
6–15×/game because they face away from the fight and never sense the enemy
(vision is a 90° cone, ~4.5 tiles), so the micro gate never fires.

## Mechanism (M105's actuation, fixed)
Same trigger as M105, different actuation: in `Micro.doMicroInner()`, after
the carrying branch, when ZERO enemies are sensed but a fresh heard enemy is
NEAR (`heardEnemyLoc != null`, `roundNum - heardEnemyRound <= 2`, dist² ≤ 25
— 5 tiles, at vision edge; facing only helps within sensable range), TURN to
face heardEnemyLoc and return — DO NOT MOVE, DO NOT WALK. The rat ends its
turn facing the enemy, so NEXT turn it senses the enemy (if within 4.5 tiles,
in cone) → micro gate fires via enemyInMicro → real micro (cascade + doAttack)
from its CURRENT position, with allies nearby, in the fort. No displacement,
no mass-feeding, no kill-breaking.

## Scope guards
- Fires only inside doMicroInner (micro already admitted via heardInMicro) —
  cannot displace foraging.
- Never while assembling (BUILD_KING ring is the kill's fort).
- Only when not already facing the heard loc (`directionTo != myDir` and !=
  CENTER) — else fall through to the normal cascade (already facing + nothing
  sensed means the enemy is beyond vision or moved; turning again is a no-op).
- Turning is cheap (TURNING_COOLDOWN=10 = 1 round, separate track, does not
  block the action). The turn is the LAST facing action of the turn: doMicro()
  calls faceDefensively() after (no sensed enemies → no turn), and BabyRat.run()
  returns after doMicro, so the rat does not move and the facing survives to
  next turn's sensing.

## Why this should work where M105 failed
M105's failure was DISPLACEMENT (walking into the mass alone + pulling rats
out of the fort). M107 displaces nothing: the rat stays where it is, with its
allies, and only changes what it can SEE next turn. If the enemy is near, the
rat fights from a defensible position; if the enemy is not actually there
(stale heard loc), the rat loses one turn of facing (it was already blind) and
nothing else.

## Falsifier (GST Medium ab/ba, tag -m107)
- Our RatAttack count rises ≥3× (from ~12–14/game) AND death rounds +100 or a
  win; kill must hold W r245 EXACTLY; benchbot Medium ab win must hold.
- Kill it if: attacks flat (branch never converts sensing), death rounds worse,
  or the kill / benchbot win is lost.
- If it converts (attacks up AND survival up), run set #6 (100 games).
