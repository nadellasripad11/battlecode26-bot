# M71 — King-advance with the formation (structural, untested)

## Problem (miner round 14)
The r100–125 trade is fought ~5v16 because 11–12 of 16 rats are BUILD_KING-pinned at
the fort while GST's 16 all maneuver. Every way of freeing the pinned rats breaks the
kill (M38/M46/M49/M69) or never reaches the enemy king (M66: hunters die in the mass).
The pin is the wall. M71 does not free the pin — it MOVES the pin: the king advances
WITH the ring, so the pinned rats arrive at the fight instead of staying home.

## Rule
- Gate: army (alive baby rats) ≥ 16 AND banked cheese > 2000 AND round ≥ 100 AND the
  enemy king has been sensed at least once (no symmetry chase — M43/M45 lesson).
- While gated on, the king's anchor becomes the ENEMY king's last sensed location
  (instead of the army centroid), and the king advances toward it at full speed; the
  BUILD_KING pin, the M48 guard, and the trap carpet all ride with it (no rat-role
  changes at all — only the king's destination changes).
- Gate OFF (king resumes the M32 centroid anchor) if: our king's HP < 300, OR the bank
  drops below 600, OR the enemy king has not been sensed for 50 rounds, OR round ≥ 400
  (the advance is a bounded r100–400 window; after that the fort game resumes).
- Small-map gate: NOT Small (mapW*mapH > 900). Small is a siege map; the king must not
  walk out of the fort there.

## Why it might work (and why it might not)
- FOR: the king is 600 HP that currently contributes 0 damage in the field trade. Advancing
  with 16 rats + traps puts 17 attackers + a tank on the enemy king's screen instead of
  5 hunters. The finalsbot kill shows a king that walks into a prepared form dies; here
  the form walks to the king. The pin — the thing that breaks every other idea — is
  untouched, so the kill coordination should survive.
- AGAINST: a king that advances dies — finalsbot's king advanced and died r238 while our
  army was 8v30. GST's mass deals ~160 damage/round if 16 rats get adjacent; our king
  dies in ~4 rounds of full contact. The advance only works if our 16 rats screen the
  king (they are BETWEEN it and the enemy) — if the mass flows around them, the king is
  dead and the game ends on the spot. This is the highest-variance idea in the queue.
- The M40 lesson (king-on-mine: king died faster wandering alone) does NOT apply: M40
  sent the king ALONE. M71 sends the king WITH the whole formation.

## Test (tag -m71)
- Screen 1: GST Medium ab. Pass bar: our king alive past r250 AND their king HP < 450
  by r200 (sustained contact). Fail (dead, revert): our king dead before r200.
- Screen 2 (only if screen 1 passes): GST Medium ba + finalsbot Large ab (kill must hold
  W r245 — the advance gate is round ≥100 and the kill game ends r245, so the gate should
  barely fire there; if it fires and the kill is lost, the gate is wrong, not the idea).
- If both pass: set #3 on the best stack. If screen 1 fails: dead, do not iterate — the
  king cannot survive the mass, and no tuning of the gate fixes that.

## Builder note (round 11, 2026-12-04 ~13:25 EST) — two deviations, both recorded
- GATE: implemented round 75–400, bank > 300 (design: round ≥ 100, bank > 2000).
  Our bank is 535 by r100 vs GST (KingProbe, M70 screen) — the design gate can
  never fire, so the screen would be null. The implemented gate fires ~r75–130,
  exactly the trade window. If the idea works the gate can be re-tuned; if the
  king dies, the idea is dead at any gate.
- SEED: the SQ_ENEMY_KING network had NO seed — `squeakEnemyKing()` was only
  ever called as a resqueak, so `enemyKingLoc` was the symmetry prediction,
  stale all game, and "sensed within 50 rounds" could never refresh. M71
  seeds it in `RobotPlayer.run`: any robot sensing the enemy king publishes
  the live location. Side effect (accepted): `attackTarget()`'s king
  fallback is now live instead of stale for every rat.
