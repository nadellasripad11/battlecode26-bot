# Screen 41 — H-C: king-behind-blob geometry (C41)

## Mechanism
The king anchors 3 tiles BEHIND the rally mine toward its start
corner (G.startKingLoc), instead of ON it (P1). New helper
RatKing.kingAnchorTarget(): rally + 3 steps in the direction
rally->startKingLoc (clamped to the map; falls back to the rally when
the start location is unknown). Used in both places the king moves
toward the rally: the L1 flee-toward-rally branch (enemy adjacent) and
the P1 advance block (safe march). The P1 stop condition becomes
dist²>2 to the ANCHOR point (instead of the old mine-aware rally
stop), so the king ends up 3-4 tiles from the mine with the blob
between it and the enemy.

## Why it might matter
C41 (round 5): the king is boxed in by its own blob (~1 move per 8-10
rounds on Small) because P1 anchors it ON the mine and the blob's
stations are a radius-2 disc around the same mine — the king sits
INSIDE its own station disc, so its 8 adjacent tiles are station
tiles. G7 (king-spearhead) died on this: the king never arrived at the
centre, 10 tiles short. H-A (spawn spread) did not fix it — the
stations are the crowd, not the spawns (design/r6-mining.md). Putting
the king 3 tiles behind the mine frees its adjacent tiles, so it can
kite/flee when threatened instead of standing and being bitten.

## What it costs (known trade-offs)
- Station transfer (dist²<=9) still fires for near-side rats (a rat ON
  the mine is 3 tiles from the king, dist²=9, exactly at the boundary)
  but NOT for far-side rats (5 tiles, dist²=25). Partial loss of
  transfer coverage.
- The king collects less cheese itself (it sits 3 tiles from the mine,
  outside pickup range). It never collected much; the shuttle is the
  economy.
- SOS defence: the blob is 3 tiles from the king instead of on top of
  it — still inside the 12-tile SOS radius. Fine.

## Falsifier
1. King mobility: king moves/round on Small UP vs s14 (C41: ~1 move
   per 8-10 rounds) — measured via FORT2 king locations r25->r100 in
   GST ab/ba (displacement + number of distinct tiles occupied).
2. Screen pass bar: benchbot Medium ab win HOLDS (W r2000pts) AND net
   Small survival improves vs s14 (GST 122/142, SPAARK 166/155, sprint
   300/267, usquals 181/207) AND no s14 win is lost.

## Risks
- The king 3 tiles behind the mine may be MORE exposed from the home
  side (GST's foragers come around the flank) — watch enemyD in the
  screen games.
- The transfer-coverage loss may starve the bank (trans@r100 down) —
  watch CurveDump transA in GST ab.
- The geometry may change nothing (the king may still not move: the
  anchor holds it once it arrives, and the kite branch may still find
  no free tile if the blob is dense) — then the screen dies as a no-op
  and H-C closes.

## Verdict
**DEAD — wash, REVERTED (2026-12-06 ~17:00 EST).** 1-9, gate 10/10
PASS. GST 180/179, SPAARK 139/126, sprint 217/215, usquals 201/204;
finalsbot Large ab L r272; benchbot Medium ab W r1530 kill (win HELD).
Net Small vs s14 -79. Falsifier leg 1 FAILED: the king parked at the
new anchor ([6,22]@r50 and r75) — C41 is the anchor BEHAVIOUR, not its
location. Separation cost transfer coverage and the king's bites in
the fight (sprint -135). Do NOT re-run anchor-relocation variants.
