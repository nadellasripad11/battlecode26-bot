# M85 — Map-gated subset ring (combat only)

## What M84's death teaches (KingProbe, finalsbot Large ab L r349)

M84 passed 3/4 bars again: GST ab L r286 (+11), ba L r327 (+22),
benchbot Medium ab W r842 (by king destruction — faster than M32's
r1314), gate 4/4 PASS. The kill broke AGAIN, at r349 — essentially
the same round as M77's r350.

KingProbe on the preserved M84 finalsbot replay: their king DID come
in and stay this time — (44,26) → (28,29) @r125 (HP 580) → (25,27)
@r150 (HP 560) → (24,23) @r175 → (25,20) @r200 — but it never
committed: it hovered ~19 tiles from our king while its mass (16–25
rats) camped on our fort from r150 and ground our ring down
(allies25 19 → 8 by r200; bank 1030@r125 → 65@r225). Their king took
no damage after r150. In M32's kill game their king walks IN alone
and dies r238 while our army is 8v30.

Mechanism refined: the kill needs the fort THIN at r125–150 so their
king commits. Halving the ring (M84) did not thin the fort — allies25
was still 16@r125, 19@r150, because the foraging half also converges
near the king (nearest-cheese priority + mines near the king + the
form). Any pre-trade ring keeps the fort dense through the approach
window, so their king holds at range and its mass wins the grind.
The ring's GST gain is real, but it is incompatible with the kill
ON THE SAME MAP. The kill is a Large-map phenomenon in every observed
game (finalsbot's only win ever: Large ab; the kill needs room for
the enemy king to walk in alone).

## The implementation (one gate added to the M84 block, nothing else)

M84's subset ring (even IDs, r25–r125, ring station = king + 2 steps
by myID % 8, nearest-cheese priority unchanged, M32 mine foraging
outside the window) — active ONLY when the map is not Large:
`G.mapW < 60`. Map sizes measured firsthand from replays (MapSize):
Small 30x30, Medium 45x45, Large 60x60, Meow 50x30, ZeroDay 40x34.
Large is uniquely 60 wide, so the gate is exact. On Large the bot is
bit-for-bit pure M32+M48 (kill preserved); on every other map the
subset ring runs.

Untouched: everything M84 left untouched (decide() order, M48
guard, M32 king anchor/drift, traps, spawn, micro, comms,
SOS/fortress). No comms/micro wire touched (M48 template).

## Screen (tag -m79, 4 concurrent, M24 gate on every replay)

- GST Medium ab/ba — pass bar: death rounds ≥ M32+M48 baseline
  (ab r275, ba r305). M84 gave r286/r327 on these maps.
- finalsbot Large ab — r245 kill MUST hold. On Large the code is
  pure M32+M48, so this must reproduce W r245 EXACTLY — anything
  else means the gate leaks, and M85 is dead on the spot.
- benchbot Medium ab — win must hold (M32 W r1314; M84 W r842).

If any hard bar fails, M85 is DEAD: revert fully (0 refs, kill
re-verified W r245) and move to the next combat idea. If the screen
passes, run set #4 (100 games, tag m79).
