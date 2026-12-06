# Screen 39 — H-A: GST spawn load-balancing (design/r6-mining.md lead 1)

## Mechanism
Replace RatKing.trySpawn's direction choice with GST's
RKHeadquarter.getBestDir (re-implemented, own code). For each of the 8
directions d:
- ray[d] = distance from the king to the map edge in direction d
  (cardinal: tiles to edge; diagonal: sqrt(2) * min(dx, dy)).
- centre bias: ray[directionTo(centre)] += ray length toward the centre.
- mine bias (round > 150 only): for each known mine, +10 toward the
  mine's direction, +5 to the two neighbouring directions.
- score[d] = (ray[d] + mineBias[d]) / (spawnCount[d] + 1), where
  spawnCount[d] counts builds in that direction (per king, static).
- Try directions in score order (best first); build at king+2d on the
  first canBuildRat. Trying in score order (rather than GST's
  best-only) keeps the spawn RATE identical to the s14 baseline, so
  the screen isolates the DIRECTION choice alone.

Unchanged: the cost gate, reserve (60/150), even-rounds rule, cheese
thresholds (80 / 2000 / 667). One change at a time.

## Why it might matter
GST's newborns spread around the king in all directions, load-balanced.
Ours cluster in a single preference cone (rally -> enemy -> mine ->
centre), so newborns appear between the king and the enemy — exactly
where the mass is — and die alone before joining the blob (the
screen-1 kite-spawn shape). Spread spawns put some newborns on the
safe side, where they survive and march to their stations.

## Falsifier
1. Spawn-direction spread (TEMP probe in GST Small ab, r0-100): no
   single direction accounts for > 40% of spawns. s14 baseline probe
   first: expect the rally cone to dominate (> 60% in one direction).
2. Screen pass bar: benchbot Medium ab win HOLDS (W r2000pts) AND net
   Small survival improves vs s14 (GST 122/142, SPAARK 166/155, sprint
   300/267, usquals 181/207) AND no s14 win is lost.

## Risks
- The direction choice may be irrelevant: newborns march to blob
  stations regardless of spawn tile, so spread spawns may change
  nothing (then the screen dies as a no-op and H-A closes).
- Spreading spawns could put newborns on the far side of the king,
  delaying their arrival at the blob by a few rounds — watch babies@r25
  in the screen games.

## Verdict
**DEAD — regression, REVERTED (2026-12-06 ~16:40 EST).** 1-9, gate 10/10
PASS. GST 53/191, SPAARK 73/194, sprint 224/224, usquals 82/205;
finalsbot Large ab L r259; benchbot Medium ab W r1789 kill (win HELD).
Net Small vs s14 -294. The spread ENGAGED (max direction share 24-36%
vs baseline 47%) but the screen regressed anyway: CurveDump GST ab
shows babiesA 11@r25, transA=0, babiesA 0@r50, king dead r53 — spread
newborns cohere slower and the king, contacted at ~r25, stopped
spawning (trySpawn runs only when !acted). GST's spawn spread works
for GST because its rats disperse by design and its king flees; in the
blob architecture the spawn cone is load-bearing. Do NOT re-run
spawn-direction variants.
