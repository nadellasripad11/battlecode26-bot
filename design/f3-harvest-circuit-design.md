# F3 — Harvest circuit (screen 27, tag -b2s27)

## Diagnosis (measured, TEMP probe on the s14 build, GST Small ab)

The probe game reproduced the s14 baseline exactly (L r122). TEMP
prints ([ATLAS] baby + [FORT2] king, reverted after the probe):

- **The atlas COMPLETES — knowledge is NOT the bottleneck.**
  Baby side: mines=1/shared=1 at r25, 3/3 at r50, 4/4 at r100,
  sym=1 by r100. King side: mines=4/shared=4/sym=1 by r75.
  The relay (squeakMine → kingListen → shared array → sync) works.
  E8's premise ("team only knows one mine early") was wrong in the
  relevant sense: the team knows 3 mines by r50 and all 4 by r75–100.
  E6's elimination ("knownMines ≤ 2 at r75") is also wrong for the
  king — manageFormation's knownMines = max(mineCount,
  sharedMineCount) = 4 at r75, so the formation gate passed; the
  remaining E6 blocker was threatOf > 60 at the rally mine (or the
  assembly itself), not knowledge.
- **The harvest NEVER rotates — rotation is the bottleneck.**
  harvest=[10,19] at r25, r50, r100 (baby); rally=[10,19] at r75,
  r100 (king). Baby dryR=0–2, king dry=0–3 the whole game. The
  20-round dry trigger NEVER comes close to firing.
- **Why the dry trigger never fires:** cheese spawns near a mine
  continuously, so some cheese tile is almost always visible
  within 6 of the harvest mine — some rat's cone always sees it
  and resets that rat's dry counter to 0. The mine is "dry" in
  the economic sense (~1 cheese/round for 16 rats) but never
  "dry" in the sensed sense (zero visible cheese for 20 straight
  rounds). The trigger measures the wrong thing: absence of
  VISIBLE cheese, not the RATE of cheese.
- **Bank while sitting on one mine:** 2125@r25 → 1510@r50 →
  82@r100. The blob harvests the trickle while three rested
  mines accumulate cheese untouched. GST spreads across all
  mines and collects ~6.4/round; we collect ~1/round from one.
- Small mines (MineDump on the probe replay): [10,19], [13,12],
  [16,17], [19,10]. From our king [4,24] by distance:
  [10,19] d²=61, [16,17] d²=193, [13,12] d²=225, [19,10]
  d²=421 — a near→far march toward the enemy half.

## The change — deterministic harvest circuit (F3)

Replace BOTH broken rotation mechanisms (baby-side per-rat dry
judgment, king-side 25-round clock + r100 gate + safe-king gate)
with ONE deterministic circuit both sides compute identically:

- **Canonical order:** the known mines sorted by (dist² to own
  startKingLoc, x, y). Every rat knows startKingLoc (shared
  array slot 1) and the same atlas (shared array), so every rat
  computes the same order. Small order: [10,19] → [16,17] →
  [13,12] → [19,10].
- **Slice clock:** circuit mine = sorted[(roundNum / 25) %
  mineCount]. Pure function of the round number and the known
  set — no vision, no per-rat counters, no divergence. Newborns
  joining mid-slice compute the same current mine. Slice 25
  matches the existing 25-round rally clock and the ~25-round
  cheese-accumulation timescale. Travel between Small mines is
  ~6–7 rounds per hop (~13 for the wrap-around), so ~75%
  harvest time.
- **Baby side:** `Phalanx.updateHarvestMine()` becomes the
  circuit computation (harvestMineLoc = circuitMine()). The
  dry-rotation branch is deleted.
- **King side:** `RatKing.updateRally()` sets myRally =
  circuitMine() whenever ≥2 mines are known (the circuit needs
  a list to rotate through). With 0–1 mines known, the existing
  pickRallyMine/centre-probe opening is unchanged. The king's
  MOVEMENT still respects safety (moveKing advances only when
  safe; threatened → kite/defend) — only the published rally
  follows the circuit unconditionally, so king and blob stay
  aligned on the same mine.
- **No threat skip:** the circuit marches onto the next rested
  mine even if the enemy is camped there — the blob arrives as
  a 16-rat unit and fights there (parity gate G2 still applies
  to lone rats; the blob is not lone). The fight IS the point.
- **What this is NOT:** not a dry-trigger tweak (S2 dead), not
  a radius change (S3 dead), not a split (S4 dead), not scouts
  (E8 dead — discovery was never the problem), not a spawn/bank
  tweak (E2/E4 dead), not a formation-gate tweak (E3/E6/E7
  dead). The mechanism is new: rotation by a shared clock
  through a shared atlas, replacing per-rat sensed-dryness.

## Falsifier / pass bar (vs s14 baseline: GST 122/142, SPAARK
## 166/155, sprint 300/267, usquals 181/207; finalsbot Large ab
## L r344; benchbot Medium ab W r2000pts)

- Mechanism ENGAGED: the king's rally (FORT2) changes from
  [10,19] before r100 in both GST Small games (s14: never
  changed all game), AND trans@r100 in GST/SPAARK Small ab is
  UP vs s14 (GST ab ~55, SPAARK ab ~80) — bar ≥150 in at least
  one game, higher than s14 in both.
- Blob coherence: babies10 ≥ 10 at r75 in GST ab (no
  fragmentation from index churn as the atlas grows 1→4).
- Screen pass bar: benchbot Medium ab win HOLDS (W r2000pts)
  AND net Small improves AND no s14 win is lost.
- If the harvest never changes (circuit not engaging — e.g.
  mineCount stuck at 1), F3 is dead as a no-op.
- If trans falls or the blob fragments (babies10 < 8 at r75),
  F3 is dead (travel/churn costs more than the rested mines
  pay).

## Risks

- **Index churn as the atlas grows:** mineCount goes 1→3→4 in
  the first ~50 rounds, so (round/25)%count jumps targets
  (e.g. r50: slice 2 % 3 = 2 → [13,12]; r75: slice 3 % 4 = 3
  → [19,10]). The blob may U-turn early. Watch babies10 +
  trans; if churn shows, the fix is a sticky sequential index,
  not a parameter tweak.
- **Phantom mines:** G.mines can contain symmetric mirrors
  (added by updateSymmetry/sync). On the symmetric default
  maps the mirrors coincide with real mines (Small: rotate of
  [10,19] is [19,10], rotate of [13,12] is [16,17] — all real).
  If symmetry is ever determined wrong (C31), the circuit
  could march to a phantom mine for one slice. Bounded cost
  (one 25-round slice); the screen will show it if it bites.
- **Long shuttle as the circuit advances:** the far mines are
  ~20 tiles from the king; RETURN trips lengthen. GST's rats
  have the same geometry. Watch trans, not trip length.
- **C38 noise:** single-game deltas under ~25 rounds are
  noise. Judge by the pass bar + the trans@r100 / rally-change
  diagnostics.

## Verdict — DEAD, REVERTED (screen 27, 2026-12-05 ~23:00 EST)

Screen 27: 1-9, gate 10/10 PASS. GST 123/141 (s14: 122/142, ~0),
SPAARK 169/121 (s14: 166/155, -31), sprint 197/209 (s14: 300/267,
-161), usquals 180/186 (s14: 181/207, -22); finalsbot Large ab L
r329 (s14: L r344, -15); **benchbot Medium ab L r817 — canary win
LOST** (s14: W r2000pts). Net Small vs s14 ≈ -214.

The mechanism ENGAGED (falsifier's first leg PASSED): the rally
cycled [16,17]@r50 → [13,12]@r75 → [19,10]@r100 → [10,19]@r125
(SPAARK ab FORT2), and trans@r100 rose 2–3× in GST/SPAARK ab
(GST ab 55 → 180; SPAARK ab 80 → 150; CurveDump). But the gain
did not convert: the bank still collapsed (GST ab 1387@r50 →
722@r75 → 167@r100), the blob thinned as it marched (SPAARK ab
babies10 11@r50 → 6@r75 → 4@r100 → 3@r125 → 0@r150; GST ba
babies 11@r100 → 1@r125), and the king marched WITH the circuit
into the fight (king at [13,23]@r100 SPAARK ab, enemyD=5; GST ab
king [11,23]@r100, enemyD=4). The circuit's costs — transit time
strung out between mines, and the king walking a 25-round tour
to forward mines ([19,10] is deep in the enemy half) — exceeded
the rested-mine gain. The fight-phase army collapse persists
independent of trans: more cheese does not save an army that
loses the fight at the mine. Revert verified bit-for-bit
(benchbot W r2000pts reproduced exactly); src/bossbot2 back to
the screen-14 build. Next (screen 28): F4 — threat-gated
circuit rally, babies follow the rally (single source of truth).
