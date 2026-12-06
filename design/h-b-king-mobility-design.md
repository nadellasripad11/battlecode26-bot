# Screen 40 — H-B: GST king mobility (design/r6-mining.md lead 2)

## Mechanism
In RatKing.moveKing's P1 advance block, replace the 16-tile "safe"
gate with a DISTRESS-only gate. GST's king (RKHeadquarter +
SimpleRKStateUpdater) moves toward its nearest mine EVERY turn and
only flees when inDistress — and inDistress is the king's OWN vision
(enemy/cat sensed, ~5 tiles). Our P1 froze the king whenever ANY
enemy/cat was within 16 tiles (dist²<=256), so it sat still while the
blob marched on and the king's knowledge lagged the blob by ~50 rounds
(screen-9 autopsy).

Change: the P1 march-to-rally runs unless distressed, where distressed
= nearest enemy/cat within dist²<=25 (~5 tiles, the king's vision).
The enemy branch above (dist²<=18) still kites/flees first when the
enemy is adjacent; the anchor behaviour is unchanged. The rally target
is unchanged (it is already the best mine — nearest to the king +
centre bias) — this screen isolates the GATE, not the target.

## Why it might matter
With enemies 6-15 tiles away, GST's king keeps harvesting (moving
onto its mine, picking up cheese, spawning) while its army defends.
Ours froze: the king sat at its spawn corner, the blob marched to the
mine 8 tiles away, and the SOS pulled the blob back off the mine —
the set-#6 shape (king dies alone at r143 while the blob is 8.6 tiles
away). A marching king converges WITH the blob instead of being
rescued by it.

## Falsifier
1. King mobility: king displacement r25->r100 in GST ab/ba UP vs s14
   (FORT2 king loc), and/or the king spends more rounds ON a mine
   (within 3 tiles of the rally mine).
2. Screen pass bar: benchbot Medium ab win HOLDS (W r2000pts) AND net
   Small survival improves vs s14 (GST 122/142, SPAARK 166/155, sprint
   300/267, usquals 181/207) AND no s14 win is lost.

## Risks
- The king may march INTO the enemy mass (the 16-tile freeze was also
  a safety valve). Watch GST/SPAARK ab: if the king dies EARLIER than
  s14 (r122/r166) while marching, the gate was load-bearing and H-B
  closes.
- The march may change nothing (the king already advances when safe,
  and the 5-16 tile band may rarely occur) — then the screen dies as a
  no-op and H-B closes.

## Verdict
**DEAD — no-op, REVERTED (2026-12-06 ~16:50 EST).** 1-9, gate 10/10
PASS. GST 122/182, SPAARK 166/154, sprint 300/264, usquals 181/207;
finalsbot Large ab L r224; benchbot Medium ab W r2000pts HELD EXACTLY.
Net Small vs s14 +36; 4 of 8 Small games bit-for-bit s14. The march
engaged in GST ba (king [24,2]->[12,5]) but marched ALONE
(babies10=4-6) and died r182 — the +40 is noise. The 5-16 tile band
almost never occurs; the gate was not the constraint.
