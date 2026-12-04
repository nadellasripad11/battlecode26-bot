# M73b — Stay-home pack (M73 + HARD anchor)

## What M73 got wrong (firsthand, round 12)

M73 pack foraging fixed benchbot's trade (Medium ab W r774 vs M32 W r1314 —
+540, gate PASS) but LOST the finalsbot r245 kill (Large ab L r446). [FORT]
lines: on Large the pack DID form (16 babies at the king at r125) and the
king DRIFTED with it ([15,33]→[16,40] by r125 — `alliesNear10 ≥ 8` gates
the anchor's mine drift in `RatKing.moveKing()`, so the fort walked out to
meet the enemy mass; army 16→3 in the fort fight, king HP 600→450, slow
bleed to r446). The kill is a STAY-HOME mechanism: the enemy king must walk
into the fort alone; an advancing king meets the whole enemy army instead.
On Medium the pack never cohered near the king (babies25=2 at r100), so GST
was unchanged-to-worse (r285/r285 vs M32 r278/r285).

## The fix (two edits, nothing else)

**1. Pack foraging, same as M73.** `BabyRat.runExplore()`: default target
becomes `packMine()` — the single nearest known mine to the nearest allied
king, same for every rat. Nearest-visible-cheese priority
(`nearestCheese()` first) unchanged; falls back to the old per-rat mine /
random target when no king or no mine is known. Untouched: `decide()`
order, M48 guard, traps, spawn, micro, comms.

**2. HARD anchor.** `RatKing.moveKing()`: delete the mine/centre drift
block entirely — the king NEVER drifts to a mine or to the map centre, no
matter how many allies are near. The `alliesNear10 ≥ 8` gate on the drift
is gone with the drift itself. What the king still does (all M32-proven,
all defensive/consolidating, none of them drift): flee cats, kite an
adjacent enemy, cluster kings after r1500 (M7), and close toward the army
centroid under mass threat or when allies are thin (with the pack at the
king the centroid IS the king, so those are near no-ops in the pack games).

## Mechanism (why this should hold both)

The pack still forages next to the fort (M73's benchbot win came from the
trade happening near the king), but the fort itself cannot walk out: the
king stays at spawn, the ring stays dense around it, and the finalsbot king
still walks into the same kill geometry as M32. The two M73 failure modes
are addressed separately — drift by the hard anchor, Medium non-coherence
by nothing (accepted: if the pack doesn't cohere on Medium, GST stays at
baseline and the screen still passes on the benchbot + kill legs).

## Screen

GST Medium ab/ba, finalsbot Large ab (kill MUST hold — hard fail),
benchbot Medium ab (M73 won it +540 — must still WIN). Pass bar: benchbot
win held AND finalsbot kill held AND (GST +50 death rounds on either side,
or army ≥12 at r150 in a GST game). Else revert.
Baselines (M32): GST Medium r278/r285; finalsbot W r245; benchbot Medium
ab W r1314. M73: GST r285/r285; benchbot W r774; finalsbot L r446 (kill
lost). Tag: -m73b.
