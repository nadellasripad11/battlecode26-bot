# Screen 42 — H-D: gated flee-spawn (design/r6-mining.md lead 3)

## Mechanism
In RatKing.moveKing's enemy branch (king threatened, dist²<=18),
after the trap screen and before the kite: if the king's action is
ready AND locally outnumbered (sensed baby-rat allies - sensed baby-rat
enemies < 4, GST's RKFlee condition) AND the bank is deep (global
cheese - rat cost >= 600, the same deep-bank gate as our distress
spawn), build a rat at the ring-2 tile toward the distress direction
(directionTo nearest enemy), trying rotations if blocked. TEMP print
[FSPAWN rX] on build.

This is GST's RKFlee flee-spawn, gated. Our screen-1 killed the
UNCONDITIONAL kite spawn (it built every round of a siege on top of
the distress spawn — bank bled to zero, newborns died alone 2 tiles
from the king). The gated version fires only when outnumbered AND
rich — the set-#6 shape is a king dying alone while the bank still
holds cheese early in the siege.

## Honest prior: WEAK
H-A just showed newborns spawned toward the enemy die alone, and the
flee-spawn is the same shape (born toward the enemy during a siege).
The differences are the gates (outnumbered + deep bank) and the
timing (the king kites away right after building, so the newborn is
left as a speed bump / reinforcement rather than a second kite-spawn
on top of distress spawning). GST's version works for GST because its
king flees every turn and its rats disperse; ours anchors. This is the
last queued mechanism — if it dies, round 6 closes on the points-max
question.

## Falsifier
1. Flee-spawns happen (TEMP [FSPAWN] lines in GST/SPAARK ab simlogs)
   AND the spawned rats survive: CurveDump babiesA in the siege window
   holds or rises in the 25 rounds after a flee-spawn (vs the s14
   collapse 14->0). If spawns happen but babiesA still collapses,
   the newborns died alone and H-D closes.
2. Screen pass bar: benchbot Medium ab win HOLDS (W r2000pts) AND net
   Small survival improves vs s14 (GST 122/142, SPAARK 166/155, sprint
   300/267, usquals 181/207) AND no s14 win is lost.

## Risks
- The bank gate may never open (the bank is usually empty during
  sieges) — then the screen dies as a no-op and H-D closes.
- The king's action is usually spent by the time moveKing runs (it
  attacked or trapped earlier in the turn) — the flee-spawn can only
  fire when the enemy is near but not adjacent (dist² 9-18, no trap
  placed). That is the intended window, but it is narrow.
- Building costs the action that turn; if the newborn dies alone, the
  king also lost a trap/attack — net-negative (screen-1 shape).

## Verdict
**DEAD — no-op, REVERTED (2026-12-06 ~17:05 EST).** 1-9, gate 10/10
PASS. All 8 Small games bit-for-bit identical to s14 (net 0);
finalsbot Large ab L r351 (+7 noise); benchbot Medium ab W r2000pts
HELD EXACTLY. ZERO [FSPAWN] lines in all 10 simlogs — the gate never
opened. The mechanism cannot fire in the state it was designed for.
Do NOT re-run flee-spawn variants.
