# M86 — Ratapult (ally airlift: throw OUR rat AT the enemy king) — combat only, NEW

## What it answers

REACH — the binding constraint every dead idea died on. Walk through the
screen: M66/M69/M74 died in the mass. Clear the screen: M79 never fired
(trigger geometry unreachable). Cage at the fort: M78 got ~2 bites, the
king retreated. Trap it: M67 (1 trigger) / M80 (0 on the king) — the king
never steps on one. Flight is the only movement mode that does not fight
through the screen: a thrown rat moves 2 tiles/turn for up to 4 turns
(8 tiles), twice walking speed, and lands where it is thrown.

## Mechanics verified (not assumed)

- Ratnap target can be an ALLY: spec §01 ("target facing away OR lower
  HP OR ally"); GST's own BRCatMicro calls `rc.canCarryRat(ally.location)`.
  food's "ally taxi" already picks up cheese-laden allies — ally carry is
  an established mechanic, just never used by our bot for combat delivery.
- Throw: 2 blocks/turn x4 turns (8 tiles max), `throwRat()` throws in the
  current facing direction. The throw STOPS at the first robot in its path
  (our scoreThrow lineage treats the first robot as the endpoint; spec:
  "5*(4-time in air) dmg to thrown+hit rat, stun 10/30 CD on landing/hit").
  A thrown rat SURVIVES (unless it hits a cat, which eats it) and can act
  the turn after landing (10 CD landing stun = 1 round).
- A king-hit is the best outcome: the thrown rat stops adjacent to the
  king's 3x3 body, deals 5*(4-t) damage to the king + stun, and lands
  adjacent to bite next turn. A clear-path landing adjacent to the body
  is second-best.
- The screen has gaps in principle: 16 rats cannot cover the king's 12
  adjacent tiles plus the ring beyond. Whether a gap exists along a
  straight throw line from OUR fort is what the screen measures.
- King HP is 600 (measured, not the spec's 500). Bite is 10. The king
  retreats after ~40-60 damage (M77/M78) and moves 1 tile per 4 rounds
  (move CD 40) — once a rat is adjacent and biting, the king cannot
  outrun it; the problem is only getting there and staying there.

## The mechanism (Micro.java only + 2 lines in BabyRat.run)

1. **Pickup pre-pass in doAttack()**, before the existing enemy-ratnap
   loops. Gates (all required): `G.nearestEnemyKing != null` (sensed —
   M71 lesson, symmetry prediction is stale and is NOT used for targeting),
   round 75-150 (the approach window), an adjacent ALLY baby rat exists
   with `getRawCheeseAmount() == 0` (never throw our cheese away — it
   drops where the rat dies and GST picks it up) and `getCarryingRobot()
   == null` and HP >= 80. Then scan the 8 throw directions from the
   carrier's tile: walk up to 8 steps; a direction is GOOD if the walk
   reaches a tile with `kingBodyDist <= 2` (adjacent to the king's 3x3
   body) without hitting any robot first, or hits the king's body
   directly (king-hit, preferred). Unsensed tiles are treated as clear
   unless `modelPassable` says wall (same as scoreThrow). Any other robot
   in the path BLOCKS the direction (the thrown rat would stop at the
   screen, 2+ tiles short — that is the M79/breach shape, not a delivery).
   If a good direction exists: `carryRat` the ally, set
   `Micro.m86ThrowDir`, return. The pickup uses the rat's action, so it
   displaces that turn's bite — one rat's bite for a delivery attempt.
2. **Immediate throw in tryThrow()**: if `m86ThrowDir` is set, turn to
   it and `throwRat()` at once (no score >= 15 wait — same rationale as
   M79's immediate throw), reset the flag and `carryingTurns`. The carrier
   spends 2 turns total (pickup + throw) and stays at the fort.
3. **Just-landed latch**: the thrown rat's turns during flight return
   early in `BabyRat.run()` (existing code) — set `Micro.m86WasThrown`
   there. On the first micro turn after landing, if the enemy king is
   adjacent (`kingBodyDist <= 2`): bite it FIRST and hold position (do
   NOT let the M30 cascade flee — the cascade would move the rat to
   safety and the delivery buys zero bites). If the action is not ready
   (landing stun), hold position without moving. If the king is not
   adjacent, clear the flag and fall through to normal micro. The flag
   is per-rat static; an enemy-thrown rat setting it is harmless (biting
   an adjacent enemy king is always good).

No state, comms, king, spawn, or economy changes. The carrier and the
thrown rat are both ordinary fort rats; the fort's appearance does not
change (unlike M77/M84 rings, which DETERRED the walk-in) — M86 only
fires when the king is already there.

Bytecode: the scan runs only when gated (king sensed, r75-150, adjacent
ally exists); 8 dirs x 8 steps with sense calls, same order as
scoreThrow, which already runs every carrying turn. The pickup loop is
one pass over sensed allies. SYSOUT lines only on throw/bite events
(`[M86] throw ...`, `[M86] bite ...`) so the screen logs count
deliveries.

## Screen (tag -m86, 4 concurrent, M24 gate on every replay)

- GST Medium ab/ba — falsifier: >=1 rat within 5 tiles of GST's king by
  r200 AND king HP < 500 by r200 (KingProbe: GST king row, nearestEnemy
  column min over r<=200, HP at r200). Baseline: M78 cage got king
  600->540 by r125 then flat; ba 600 flat to r175, 574 at r200. Diagnostic:
  count `[M86] throw` / `[M86] bite` lines in the SYSOUT logs — deliveries
  are the mechanism, HP is the effect. If throws happen but HP stays
  > 540, the mechanism works and the effect is too small (follow-up: more
  throwers / combine with the cage). If zero throws, the screen is
  gapless along every throw line from our fort — flight-based reach is
  ruled out.
- finalsbot Large ab — r245 kill MUST hold (hard fail). M86 adds damage
  to a king that is already walking in; it should help the kill, not
  break it — the screen verifies that.
- benchbot Medium ab — win must hold (M85 screen: W r842).

If any hard bar fails, M86 is DEAD: revert fully (0 refs to m86 in
src/, kill re-verified W r245). If it PASSES, run set #5 (100 games).

## M86a correction (first screen: 0 events — change never fired)

First screen (tag -m86, 2026-12-04 ~16:55 EST): GST ab L r286, ba L r327,
finalsbot W r245, benchbot W r842 — bit-for-bit the M85 baseline, and ZERO
`[M86]` lines in any log. The change never fired. Two gates are suspects:
the ally filter (raw == 0, HP >= 80) and the path scan (no clear line).
The raw filter is the prime suspect: the delivery freeze means our rats
almost always carry raw cheese (they never deliver — it is stranded on
them until they die in the trade, where GST collects it anyway), so
raw == 0 excludes nearly every ally. The filter's premise (don't feed
GST) is false — the cheese is lost either way. CORRECTED: raw filter
dropped entirely; HP relaxed 80 -> 50 (a 50-HP kamikaze still lands 1-2
bites; a 30-HP one dies before its first bite, so 50 is the floor).
Re-screening with the corrected gates; if still zero events, the scan
(no clear path — screen gapless) is the blocker and M86 is dead.

- **M87 second-king snipe**: GST's 2nd king forms ~r175 on OUR side,
  17 tiles from our king, 600 HP, never threatened — but killing it needs
  60 bites and our army at r175 is ~4-7 rats; by the time they walk 17
  tiles it is defended by the main mass. Numbers do not work.
- **M88 backstab flip**: the flip is AUTOMATIC on the first bite/ratnap
  (spec: "Coop -> backstab on any enemy-rat damage, enemy trap trigger,
  or ratnap" — engine 1.2.6: bite()/grabRobot() call backstab). Every
  combat game is already in backstab mode; the weights (0.3 cat / 0.5
  kings / 0.2 cheese) devalue cats (where GST dominates) and value
  cheese (where GST also dominates), and remove the early cat-death end
  that could only help us if ahead on points — we never are vs GST.
  There is nothing to flip. (Side note C26: PointsDump reports coop
  points, but combat games are actually backstab — margins are large
  enough that no win/loss flips; exact scores are wrong.)
- **M89 breach (throw-at-screen + ratnap-clear)**: the throw damages a
  screening rat (15 dmg, below the 100-HP ratnap bar) so a second rat
  can ratnap it away — but the screen is a MASS, not a lane (M79's
  lesson): GST spawns ~1 rat per 2 rounds and refills faster than we
  can peel. Considered, not built.
- **Cat herding / cat bomb** (my ideas 2/10): cats cannot move onto a
  king, and cat movement rules are unmeasured — needs a probe game to
  establish whether cats chase rats at all before any build. Parked as
  research, not a build.
- **Dirt-wall the retreat**: the king paths around visible obstacles
  (same wall as M80's traps) and our rats cannot reach behind the king
  to place the dirt. Reachability again.
- **King duel**: our king advancing alone meets the 16-25 escort (10
  dmg x 16 = dead in 4 rounds) and abandons the fort. Suicidal.
- **Delivery-freeze fix** (rats carry ~160 raw but never deliver;
  BUILD_KING outranks RETURN in decide()): the highest-leverage fix in
  the codebase — it would fund our spawns AND stop feeding GST dropped
  cheese — but it is ECONOMY, not combat, and this round is combat-only
  by Sripad's 14:28 order. FLAGGED to the parent, not built here.
