# M58 — Guard-triggered king traps — design

## The gap (measured, miner rounds 8–11)
- The kill zone is the tiles around our king: the enemy king walks in
  (finalsbot r245 kill), siegers camp there (Meow ab, lecture Small ba).
  Traps on those tiles deal damage without moving any rat — the M6 trap
  carpet already exists in the base, but it is laid during the form, not
  aimed at the king-biter.
- SPAARK precedent (M10): the king drops trap + dirt twice per turn while
  fleeing. Our king anchors instead of fleeing — so drop on the guard
  trigger instead of the flee trigger.

## What M58 builds (one branch in RatKing.run)
- When an enemy is adjacent to our king (the SAME enemyOnKing condition
  as M48: enemy dist² ≤ 2 from the nearest king), the king calls the
  existing `placeTrap2Out(directionToEnemy, true)` to drop a rat trap
  toward the enemy. Reuses `RatKing.placeTrap2Out` — check dirt/cheese
  cost at build time; if the king lacks dirt, no-op (never crash, never
  spend the bank below the starvation guard).
- Cost: the king's action that turn (forgoes one collect/bite). The king
  is under attack when this fires, so the trade is one turn of income
  for trap damage on the attacker.

## Cluster-safety argument
- Nothing moves: only the king's action changes, only while attacked.
  No rat leaves the form, no carrier delivers, no chase. The trap lands
  on the tile the enemy already occupies or is stepping onto.

## Screen (tag -m58)
- finalsbot Large ab (kill MUST hold; look for faster than r245),
  lecture Small ba (hold the r558 speedup), Meow ab (hold the r728 win).
  Baselines: finalsbot W r245; lecture W r558; Meow ab W r728.
- Pass bar: kill held + any win faster, or a win where M48 lost. Else
  revert.
- Expected +0–1.
