# G7 — king-spearhead: the king marches to mid-map WITH the blob (screen 36, tag -b2s36)

## The idea (held from round 4)

P1 (screen 12) fixed the economy by marching the king to the rally
mine and anchoring on it WITH the blob — but the rally mine is the
NEAR mine ([10,19] on Small), so the king still waits in our half to
be sieged (set #6 autopsy: GST reaches it r43–50, king dies ~r143
alone). The spearhead moves the king's anchor FORWARD: the king
marches to the map centre with the blob, then anchors on the deepest
known mine (enemy half), so the fight happens on ground we choose,
with the king + blob together — instead of a siege at our corner
mine. Side effect: GST's rush targets our king's spawn corner, and
the king is not there anymore — their rush walks into an empty
corner and must re-route.

## Why it might work (and the weak prior, stated plainly)

- Our king is our best fighter (13–16 bites/game, C39). GST's king
  camps mid-map; the mass screens it (M66: 16–24 rats). A meeting
  engagement at mid-map (16 rats + our king vs their mass + their
  king) is the parity fight C37 wants — massing BEFORE sensing —
  instead of the siege shape (king alone, blob split) that loses.
- The march window is real: GST's mass reaches our king r43–50, so
  r25–43 the king is safe (no enemy within 16) and P1's safe-march
  fires. The blob is already marching to the centre (K1/K2) and
  harvests [10,19] en route.
- WEAK PRIOR (do not hide it): this contradicts the P1 anchor, and
  F3 marched the king forward and died (king at [19,10] r100,
  sieged). F3's king marched on a 25-round CIRCUIT and never
  anchored; the spearhead marches ONCE and anchors. If the screen
  shows the same death shape, the march/anchor distinction does not
  save it and the direction is dead. M66's screen (their king behind
  16–24 rats) is the reverse shape: OUR king walking into THEIR mass
  is just as dead if the blob trails behind.

## The change (small, targeted — the destination is the mechanism)

`RatKing.updateRally()` gains a spearhead branch; `Phalanx` gains a
deepest-mine helper. Everything else (P1 march, harvest anchor, SOS
defence, spawn) flows through existing machinery:

1. From r25, the rally is the MAP CENTRE (not a mine). The P1-adopt
   (rally := first sensed mine) is disabled while the king is marching
   to the centre: the adopt only fires once the king is within 3 tiles
   of the centre. The king marches via the existing P1 safe-advance
   (rally is not a mine, so the `!rallyIsMine` leg advances it while
   dRally > 2). The blob keeps harvesting the nearest known mine to
   the rally ([10,19]) while the king marches — economy continues,
   SOS range (12) still covers the king (centre is 5.7 tiles from
   [10,19]).
2. Once the king is within 3 tiles of the centre, the rally adopts the
   DEEPEST known mine: the known mine farthest from our start-king
   position (not nearest the centre — [10,19] and [19,10] tie at
   dist² 41 to the centre; deepest breaks the tie toward the enemy
   half). The king walks there via P1 and anchors on it with the blob
   (station transfer fires; harvest anchor follows).
3. Before r25: unchanged s14 (rally at the near mine, P1 anchor).
   After the adopt: unchanged s14 logic (25-round re-pick, J1 safe
   gate, dry rotation) — the spearhead is a one-way trip forward, not
   a circuit.

NOT changed: spawn, micro, facing, SOS thresholds, L1 (threatened
king still kites toward the rally if within 144 — the deep mine may
be farther, so L1 may not fire there; the march resumes via P1 when
safe again).

## Falsifier / pass bar (vs s14 baseline: GST 122/142, SPAARK
## 166/155, sprint 300/267, usquals 181/207; finalsbot Large ab
## L r344; benchbot Medium ab W r2000pts)

- Spearhead ENGAGED: the king is within 5 tiles of the map centre
  by r100 in GST/SPAARK Small ab (FORT2/KING2 check), AND the rally
  adopts a forward/deep mine by r125.
- Screen pass bar (standing): benchbot Medium ab win HOLDS
  (W r2000pts) AND net Small improves AND no s14 win is lost.
- If the king dies before r100 in ≥2 Small games (marched into the
  mass and died — the M66 shape in reverse, or the F3 shape) → DEAD,
  the anchor was load-bearing. Kill it fast; do not tune the march.
- If the rally never leaves [10,19] (king never marches — the gate
  never opened) → no-op, DEAD.

## Verdict — DEAD, REVERTED (screen 36, tag -b2s36, 2026-12-06 ~12:45 EST)
1–9, gate 10/10 PASS. Net Small +33 (noise, one-game driven); benchbot
Medium ab W r812 by king destruction (was W r2000pts — held, better);
finalsbot Large ab L r195 (was L r344, −149). The rally WAS the centre
(FORT2 rally=[15,15]) but the king never arrived — (14,25)@r100, 10
tiles short, drifting east along the south edge (C41: boxed in by its
own blob, ~1 move per 8–10 rounds). Small validation set 2/18, flat
vs s14's 2/18, with example ab flipping W r1283 → L r337. No full set.
On Medium the king DID reach the centre by r600 and converted to a
kill — the mechanism works where there is room, not on Small. Do not
build another king-march without first solving the boxing-in.
