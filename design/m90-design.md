# M90 — Cat-waypoint king trap — SPECULATIVE, NOT QUEUED, NOT BUILT

## Status (builder round 19, 2026-12-04 ~17:45 EST)
Do NOT build without a second confirming game. Single-game evidence, vs the
weakest winner, and the mechanism is emergent from the M32 base — there may
be nothing to change at all.

## The observed shape (measured, set #4 finalsbot Large ab, W r245)
- Finalsbot's king advanced to (28,24) and camped there from ~r150 to its
  death at r245. Our king anchored at (14,32) (M32 base, unchanged).
- Cat id=2 (DefaultLarge waypoint loop includes (40,27) → (30,27) →
  (30,10)) parked at (25,22) from r150 on, heading NE toward (30,27),
  blocked by the finalsbot king's 3x3 body at (28,24) (body x 27–29,
  y 23–25). EXPLORE blocked-path scratch: every 3 rounds (action
  cooldown) it scratched the tile ahead, (27,24) = the king's SW body
  tile. 29 scratches × 20 dmg = 580 damage. KingProbe: king HP 600 @r155
  → 300 @r200 on cat damage alone; rat bites only accelerate it after
  r200. Our king took 0 cat damage in the same game.
- Tools: ScratchProbe.java (counts CatScratch actions, resolves tiles to
  kings), CatWaypoints.java (dumps map waypoints), CatProbe.java (cat
  trajectories). Probe outputs: /tmp/bc26/r19-cats/.

## What a build would be
- Anchor OUR king adjacent to a cat waypoint segment (on Large, the
  (30,27)→(30,10) line, 2 tiles east of where finalsbot's king camped)
  so an advancing enemy king's camp sits on the cat's path, and the cat
  scratches it 20 dmg / 3 rounds while blocked.
- Requires per-map waypoint data (have it for all 5 maps now) and a
  Large-only (or map-specific) anchor override.

## Why it was NOT built
1. Single game, weakest winner (finalsbot). GST/SPAARK kings don't advance
   and camp (0.6% cat adjacency in miner round 17's 1313-round sample) —
   the shape may not exist vs the bots that matter.
2. No steering: the cat follows fixed waypoints; we cannot make it go to
   the king, only hope the king camps on its path.
3. The r245 kill already happens with the CURRENT anchor geometry. Moving
   our Large anchor risks the only winner kill we have, for a speculative
   gain on one map vs one opponent.
4. Miner round 17 verdict stands: cats are dead as a BUILDABLE lever.
   M90 is the one exception-shaped observation, recorded here in case a
   second game confirms it.

## Screen (if ever queued)
- Re-run finalsbot Large ab/ba on the CURRENT base first: does their king
  camp at (28,24) again (deterministic bot + map → expect yes)? If the
  ba game also camps on a cat path and takes scratch damage, the shape
  is real and a Large anchor variant becomes worth one screen.
- Pass bar: enemy-king HP < 400 by r200 via scratches alone in 2+ games,
  kill held. Else drop M90 permanently.
