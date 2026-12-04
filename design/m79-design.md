# M79 — Ratnap-and-throw screen-clearing (combat only; miner round 16, SECOND-ranked)

## What it answers

The binding constraint the last three rounds confirmed: our attacks can't
REACH through the screen. M66/M69/M74 died in the screen; M78's cage got
~2 extra bites (GST king 600→540 by r125) and then the king retreated
past the 10-tile release and never came back. Bite = 10 dmg; the
constraint is adjacency, not damage. M79 removes the rat that stands
between our rats and the king.

## The mechanism (miner spec)

When our rat is adjacent to an enemy baby that is SCREENING the enemy
king, ratnap it and throw it away from the king / into a wall (5–15 dmg
on hit) — opens a bite lane for the cage and clears GST rats off our
fort. Uses throw/ratnap, a mechanic our bot never touches for this
purpose. Note the bot DOES already ratnap (doAttack, food port) and DOES
already throw (tryThrow, GST hold rule) — M79 changes WHICH baby gets
ratnapped and WHERE the carried rat goes, not whether ratnap/throw
exist.

## Implementation (Micro.java only — no state, no comms, no king changes)

Two narrow additions, both gated on the enemy king being SENSED
(G.nearestEnemyKing != null). If the king is not sensed, behaviour is
bit-for-bit the current bot (safe default; the symmetry-predicted
G.enemyKingLoc is stale — M71 lesson — and is used ONLY as a throw
direction fallback, never for target selection).

1. **Ratnap pre-pass in doAttack()**, before the existing ratnap loops:
   if the sensed enemy king exists, look for an adjacent enemy BABY_RAT
   within dist² ≤ 8 of the king centre (dist² ≤ 8 = adjacent to the
   king's 3×3 body). Take the closest-to-king one, carryRat it, set
   static flag Micro.m79CarriedScreen = true. This only reorders target
   selection among babies — doAttack ALREADY prefers ratnap over
   king-bite, so no action-type displacement vs the kill (M78's
   displacement class does not apply here; the kill is still the hard
   fail in the screen).
2. **Immediate throw in tryThrow()**, when m79CarriedScreen is set:
   throw NOW (no score ≥ 15 wait, no 8-turn hold — the lane matters
   this turn, before the king retreats), in the direction whose landing
   spot is farthest from the enemy king (sensed loc, else symmetry
   fallback), +100 for a wall/map-edge hit, −1000 if the landing spot is
   within 25 of our own king (never feed our fort). Reset the flag after
   throwing. If no king loc is known at all, clear the flag and fall
   through to the normal hold rule.

Scope cut (deliberate): the spec's "(or screening our fort)" case is
NOT built — the fort-screening throw direction (away from OUR king)
conflicts with the enemy-king throw, and the falsifier is about GST's
king. It is a follow-up if this passes.

Bytecode: the pre-pass is one loop over sensed enemies (few); the throw
walk is 8 dirs × 8 steps with sense calls — the same order as the
existing scoreThrow, which already runs every carrying turn.

## Screen (tag -m79throw, 4 concurrent, M24 gate on every replay)

- GST Medium ab/ba — falsifier: ≥1 rat within 5 tiles of GST's king by
  r200 AND king HP < 500 by r200 (KingProbe: GST king row, nearestEnemy
  column min over r≤200, HP at r200). Baseline: M78 cage got king
  600→540 by r125 then flat; ba 600 flat to r175, 574 at r200.
- finalsbot Large ab — r245 kill MUST hold (hard fail).
- benchbot Medium ab — win must hold (M85 screen: W r842).

If any hard bar fails, M79 is DEAD: revert fully (0 refs to m79 in
src/, kill re-verified W r245). If it PASSES, do NOT start a set
(deadline 17:00 EST) — leave the tree in the passing state and hand
off the screen result for the next session.

NOTE: screen-m79.sh is round 15's OLD M79 (map-gated subset ring,
renumbered M85) — do not reuse that name or tag. This screen uses
screen-m79throw.sh.
