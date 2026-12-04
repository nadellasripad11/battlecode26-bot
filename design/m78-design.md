# M78 — King-cage (combat only; miner round 16, FIRST-ranked)

## What it answers

The measured 40-damage ceiling: when GST's king comes to 4.5 tiles
at r100, it takes 40 damage (600→560) and retreats — 4 bites landed
in 50 rounds. Bite = 10 dmg base (+ceil(log X) if you spend X
cheese), so the binding constraint is ADJACENCY DURATION, not damage
per bite. A full 8-adjacent cage = 80 dmg/round → a 600-HP king dies
in ~8 rounds of full adjacency. Kings are 3x3 (12+ adjacent tiles),
so a cage needs ~10–12 rats to seal.

## The mechanism (miner spec)

When an enemy king is within ~6 tiles of our king (the r75–125
window where GST's king actually came to 4.5 tiles), all nearby rats
converge to fill the king's adjacent ring and STAY (no chasing
babies, no retreating); every adjacent rat bites every round. It only
fires when the enemy king is already at the fort — the finalsbot kill
shape — so the kill is preserved. Fort-anchored only: release when
the king leaves 10 tiles, NEVER follow (that's M64/M66's death).

## Implementation warning (builder round 15, ~16:00 EST — read before building)

This is NOT an M48-template additive guard. `G.nearestEnemyKing` /
`G.nearestEnemyKingDist` already exist (StateUpdater senses
`UnitType.RAT_KING`), so DETECTION is free — but `Micro.doMicroInner`
is a pure lexicographic cascade (M30): movement is decided by tile
safety tiers and `doAttack()` picks the target. Adding a
micro-entry boolean (like M48's kingGuard) only gets rats INTO
micro; it does NOT make them target the king — the cascade will
still prefer safe tiles / nearest screening babies. To actually cage,
`doAttack()` (or the cascade's target preference) must be overridden
to target the sensed enemy king while caged. That is a micro-core
change — the exact class that broke the kill in M43/M53/M44. Build it
as its own screen with the kill as a hard fail, and revert at the
first sign of micro displacement. Do NOT bolt it onto the micro-entry
condition alone and assume it cages — verify from the replay that the
king actually takes >40 damage (KingProbe HP column).

## Screen (tag -m78, 4 concurrent, M24 gate on every replay)

- GST Medium ab/ba — falsifier: enemy king HP < 400 by r200 OR
  death rounds +100 vs M32+M48 baseline (ab r275, ba r305).
- finalsbot Large ab — r245 kill MUST hold (hard fail).
- benchbot Medium ab — win must hold.

If any hard bar fails, M78 is DEAD: revert fully (0 refs, kill
re-verified W r245). If the screen passes, run a 100-game set.
