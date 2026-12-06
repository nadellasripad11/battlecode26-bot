# E8 — Mine scouts (screen 26, tag -b2s26)

## Diagnosis (why this, why now)

Every downstream number traces to ONE upstream bottleneck:
mine knowledge. The blob sits on ONE mine because the team
only KNOWS one mine early (E5's autopsy: `myID % mineCount`
clusters all rats on the single known mine; E7's elimination:
knownMines ≤ 2 at r75 is the likely formation blocker). Rats
discover mines by SENSING them (G.java:212) and share via
squeakMine → shared array — but nobody ever goes looking: the
blob marches to the centre probe and sits on the first mine it
finds. The opponents' dispersed foragers discover all 4 mines
by r50 (E6 probe game: shared=4 by r50) and harvest them all
(trans 500@r100 vs our 80). E8 sends scouts to learn the map.

## Considered and rejected: Sustain spawn (M18 port)

SPAARK's mean-reversion spawn rule was the other candidate.
Analysis (IDEAS.md TASK 3): its rich branch spawns at cost ≤
avg+10 ONLY when cheese > threshold (~1700–1950); its poor
branch spawns at cost ≤ cheese/100+25. With OUR bank (~100 in
the fight), the poor branch is STRICTER than our existing cost
clause (≤36) — Sustain would spawn LESS, not more. Its value
comes from SPAARK's deep bank, which comes from high trans —
the same upstream bottleneck E8 attacks. Porting Sustain onto
a shallow-bank economy is a no-op at best. NOT built.

## The change (2 scouts, opening only)

In `BabyRat.runMarch()`, a rat is a scout iff
`G.myID % 8 == 0` (~2 of 16 rats). While `G.roundNum < 75`
AND no enemy sensed, the scout does NOT go to the blob
station — it walks an exploration tour: map centre for r<25,
then the corner opposite the king's start corner
(`(mapW-1-startKing.x, mapH-1-startKing.y)`) for r25–75,
picking up cheese en route (tryPickUp runs first, as usual).
At r75 the scout rejoins the blob (normal MARCH). The
step-2 retreat and step-3 micro valves still apply throughout
(a scout that senses the enemy mass retreats — survival first).
The scout's sensing discovers mines; squeakMine + the shared
array propagate them to the team (the same path that reached
shared=4 by r50 in the E6 probe game).

## Falsifier / pass bar (vs s14 baseline)

- trans@r100 ≥ 200 in GST/SPAARK Small ab (s14: GST ~55,
  SPAARK ~80) AND babies@r50 ≥ 12 (scouts may die, the blob
  may not), or the screen pass bar (benchbot Medium ab win
  HOLDS, net Small improves, no s14 win lost).
- If babies@r50 < 12 (scouts + blob eaten in the field, M73's
  shape), E8 is dead.
- If trans@r100 stays < 150 (mines learned but not harvested
  — the blob never rotates off the rally mine), the bottleneck
  is rotation, not discovery — dead, and the next idea is
  rotation, not discovery.

## Verdict — DEAD, REVERTED (screen 26, 2026-12-05 ~23:05 EST)

Screen 26: 1-9, gate 10/10 PASS. GST 166/187 (s14: 122/142),
SPAARK 143/161 (s14: 166/155), sprint 260/251 (s14: 300/267),
usquals 166/193 (s14: 181/207); finalsbot L r331 (s14: L r344,
+13); benchbot Medium ab W r1240 by king destruction (s14: W
r2000pts — win HELD in a better shape). Net Small vs s14 −13.
Falsifier failed on both legs: trans@r100 40 (GST ab) and 120
(SPAARK ab), bar 200; babies@r50 8 in SPAARK ab, bar ≥ 12.
GST ab's army reached 21@r75 and survived +44 rounds longer,
but trans did NOT rise — survival noise, not the mechanism.
Revert verified bit-for-bit (benchbot W r2000pts reproduced
exactly); src/bossbot2 back to the screen-14 build. Queue
exhausted after this screen — see WORKLOG round-3 close-out.

## Risks

- Scouts walk toward the enemy corner and WILL meet GST/SPAARK
  foragers r25–50. 2 scouts dying is acceptable (14 rats
  remain); the blob dying is not. The babies@r50 falsifier
  draws the line.
- Mine discovery is probabilistic (vision cone, 90°, ~4.5
  tiles) — the tour passes near [16,17] and [19,10] on Small,
  but a scout may miss them. The trans@r100 falsifier measures
  the outcome, not the tour.
- C38 noise: single-game deltas under ~25 rounds are noise.
  Judge by the pass bar + the trans@r100/babies@r50
  diagnostics.
