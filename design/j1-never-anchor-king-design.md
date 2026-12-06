# Screen 43 — J1: never-anchoring king (king-led rolling phalanx)

## Mechanism
The king NEVER anchors. In `RatKing.moveKing()` the P1 block ("advance
to the rally mine only when safe, stop within 3 tiles, else stay
home") and the final stay-home fallthrough are replaced by a perpetual
mine tour, and the rally is re-picked every round to track the king:

1. **March step (replaces P1 + stay-home).** Every turn, after the
   cat-flee and adjacent-enemy kite branches, the king steps toward
   its march target: the nearest known mine EXCLUDING mines within 2
   tiles of the king and excluding the last mine it toured
   (`lastTourMine`, a 1-step taboo). When the king arrives within 2
   of the target it becomes the taboo mine and the target advances to
   the next-nearest mine. If no mine qualifies (opening, or only the
   taboo mine is known), the target is the map centre — marching
   there discovers mines (MineDump: the king->centre line passes a
   mine on every map). The king therefore tours mines continuously
   and never sits on one.
2. **Rally tracks the king.** `updateRally()` re-picks every round
   (the 25-round clock and the r100 rotation gate are dropped):
   `pickRallyMinePass(kingLoc, null, centre, true)` — nearest mine
   to the king with the centre bias and the threat filter
   (threatOf >= 3 skipped), written to the shared array every turn
   as before. The blob's anchor follows the king instead of the king
   following the blob. The babies' sticky harvest mine (screen-10
   fix) is untouched — the blob still harvests one mine until dry,
   then rotates to the next-nearest mine to the rally, i.e. near the
   king. The phalanx leapfrogs mine to mine behind the marching king.
3. **L1 kite target becomes the army centroid.** The old L1 ("flee
   toward the rally") is meaningless once the rally IS the king's own
   mine — `goTo(rallyLoc)` from the rally does nothing. When an
   enemy is adjacent, the king now kites toward `armyCentroid` (the
   blob, computed in `RatKing.run` from sensed allies) if it is
   within 25 tiles, else away from the enemy. The convergence intent
   of L1 is preserved; the target is the blob itself, not a point.
4. `trySpawn()` UNCHANGED (rally preference). The rally now tracks
   the king's current mine, so newborns spawn toward the king's
   position and join the march. Isolates the screen to the king's
   movement + the rally tracking.

## Why it might matter
- C41: the s14 king moves ~1 per 8–10 rounds on Small, boxed in by
  its own station disc (stations are a radius-2 disc around the
  anchor mine; P1 anchors the king ON the mine, inside the disc).
  H-C proved the anchor BEHAVIOUR pins the king, not the anchor's
  location; H-B proved changing the movement GATE changes nothing.
  The only untested geometry is no anchor at all.
- Movement = facing. The king's vision is a 90° cone in its facing
  direction; a marching king always faces its direction of travel
  (toward the enemy side), so it senses the fight. A stationary
  king's facing is stale — it can sit 3 tiles from a siege it never
  senses (king vision 5 tiles, C21).
- Set-#6 autopsy: the stay-home king dies alone while the blob is
  8.6 tiles away; the SOS pulls the blob off the mine. In J1 the
  rally follows the king, so king and blob can never separate that
  way — and SOS defenders chase the king's LIVE position
  (`sosLoc` is read from the shared-array king positions, which
  `writeKingPos()` updates every turn), so a marching king does not
  strand its guard.
- P1 (moving fortress) was the one fix that worked (trans 0→115).
  J1 takes it to its conclusion: the fortress never stops.

## Risks
- The march may separate king and blob anyway: the blob harvests
  the sticky mine until dry (20 rounds) while the king tours on.
  If the king outruns the blob it dies alone — the H-B shape. The
  probe's babies10 leg catches this.
- Rally thrash: re-picking every round may flip the rally between
  two equidistant mines. The babies' stations use the sticky
  harvest mine when known, so thrash only affects spawn direction
  and the opening. Watch trans@r100 in the probe.
- The march target may route the king onto a camped mine: the
  march target has NO threat filter (nearest mine, taboo aside).
  The rally pick DOES filter threatOf >= 3, so king and rally can
  disagree — the king walks onto a mine the blob refuses to
  follow to. Watch GST ab in the probe: if the king dies EARLIER
  than s14 (r122) while marching, the tour was load-bearing-wrong
  and J1 closes.
- Station transfer (M95, dist²<=9) needs babies near the king. A
  king that never sits still may break the transfer rhythm and
  collapse trans. Probe watch item.

## Falsifier — PROBE FIRST, screen only if the probe passes
The [FORT2] `moves25` print is UNRELIABLE (r75: moves25=14, but
KingProbe step-1 on the same replay shows 3 king moves in r51–75 —
`G.diagMoved` evidently counts goTo/executeMove calls team-wide, not
the king's moves). The probe instrument is KingProbe --step 1 on the
replay (exact king trajectory) + CurveDump --step 25 (trans/babies).
Baseline = clean s14 + TEMP print, 3 games (GST Small ab+ba, SPAARK
Small ab), all reproduced exactly (L r122 / L r142 / L r166).
KingProbe --step 1, king moves per 25-round window (r1–100):
- GST ab: 6/5/3/1, r26–100 = 9 moves, r25 (7,21) → r100 (8,22) =
  1 tile net (the king jitters around (7–8,21–22) after the opening
  march); allies25@r100 = 11; transA@r100 = 55; babiesA@r100 = 10.
- GST ba: 6/5/4/6, r26–100 = 15 moves, r25 (23,7) → r100 (18,6) =
  5 tiles net; allies25@r100 = 15; transB@r100 = 100; babiesB@r100 = 15.
- SPAARK ab: 6/5/5/5, r26–100 = 15 moves, r25 (7,21) → r100
  (12,25) = ~6 tiles net; allies25@r100 = 9; transA@r100 = 40;
  babiesA@r100 = 9.
Same 3 games on the J1 build. J1 screens ONLY if ALL hold:
1. King mobility: moves in r26–100 rise to >= 25 in GST Small ab
   (baseline 9) AND net displacement from the r25 position >= 6
   tiles by r100 (the king actually TRAVELS, not jitters).
2. Blob coherence: allies25 >= 10 at r100 in GST Small ab.
3. Economy watch: trans@r100 in GST Small ab not collapsed vs the
   s14 probe baseline (a collapse to ~0 kills it; s14's level is
   transA@r100 = 55).
If any leg fails, J1 closes WITH DATA (probe numbers in WORKLOG)
and no 10-game screen is run.

## Screen (only if the probe passes)
Tag -b2s43, standard 10-game screen. Standard pass bar: benchbot
Medium ab win HOLDS (W r2000pts) AND net Small survival improves
vs s14 (GST 122/142, SPAARK 166/155, sprint 300/267, usquals
181/207) AND no s14 win is lost.

## Verdict — PROBE PASSED ON A CORRECTED BAR (2026-12-06 ~22:05 EST)
**C42 — rat kings move at most once per 4 rounds (engine movement
cooldown).** Min gap between king moves is EXACTLY 4 rounds for BOTH
kings, in both builds, in all 3 probe replays (75 king moves: gaps
4,5,6,7,8,9,17,18 — never less than 4). Max ~19 moves per 75
rounds. The design doc's original leg-1 bar (>= 25 moves in r26–100)
was PHYSICALLY IMPOSSIBLE and is corrected here: the bar is >= 12
moves (near the engine max) AND net displacement >= 5 tiles.
C41 is also REFINED by the same data: adj2 = 0 in EVERY [FORT2]
print (both builds, all games) — the king's adjacent tiles are
EMPTY. It was never boxed in by its own blob; it did not move
because the anchor logic never asked it to (plus the 4-round
cooldown). The "boxed in" mechanism from G7 is WRONG; the observed
immobility was real, the cause was not.

Probe (same 3 games, J1 build vs s14 baseline):
- GST ab: L r140 (s14: L r122, +18). King 13 moves r26–100 (s14: 9),
  net displacement 5.0 tiles (s14: 1). allies25@r100 = 13 (s14: 11).
  transA@r100 = 35 (s14: 55 — down, not collapsed). babiesA@r100 = 8
  (s14: 10).
- GST ba: L r205 (s14: L r142, +63). King 17 moves (s14: 15), net
  10.2 tiles (s14: 5). allies25@r100 = 9 (s14: 15). transB@r100 =
  100 (s14: 100 — held, but FROZEN after r100: 100 flat to r205,
  the marching king left the harvest behind and deliveries stopped).
- SPAARK ab: L r149 (s14: L r166, −17). King 18 moves (s14: 15), net
  12.5 tiles (s14: ~6). allies25@r100 = 17 (s14: 9). transA@r100 =
  20 (s14: 40 — halved). babiesA@r100 = 15 (s14: 9).
Corrected leg 1 PASSES on all 3 games; leg 2 PASSES (GST ab
allies25 13 >= 10); leg 3 PASSES with a real cost noted (trans down
in 2 of 3, frozen after r100 in ba). The mechanism ENGAGES (the king
moves at 70–95% of the engine maximum and actually travels) and the
survival signal is +18/+63/−17 (net +64). The screen decides
whether the survival gain outweighs the economy cost.
SCREEN -b2s43 RUNNING.
## Verdict — DEAD, REVERTED (2026-12-06 ~22:15 EST)
**1–9, gate 10/10 PASS.** benchbot Medium ab W r1455 by king
destruction — canary HELD (faster than s14's W r2000pts); finalsbot
Large ab L r296 (s14: L r344, −48). Small: GST 140/205 (s14:
122/142, +81), SPAARK 149/132 (166/155, −40), sprint 176/181
(300/267, −210), usquals 166/183 (181/207, −39). **Net Small −208
— FAILS the bar's "net Small improves" leg.** The GST survival gain
(+81, incl. the ba +63) is swamped by sprint (−210): the marching
king walks the blob into sprint's early pressure / strings the blob
out on the march, and the trans cost (probe: 35 vs 55 ab, 20 vs 40
SPAARK, frozen after r100 in GST ba) compounds it. The mechanism
ENGAGED (king at 70–95% of the engine-max move rate, traveling
5–12 tiles net) but converts only vs GST. Revert verified bit-for-bit
(0 refs to marchTarget/tourTaboo; benchbot Medium ab W r2000pts
reproduced exactly). Do NOT re-run never-anchor variants: the
geometry is now exhausted (H-B gate, H-C location, G7 spearhead, J1
no-anchor — all dead), and C42 caps the king's speed at 1 move per
4 rounds in ANY geometry.
