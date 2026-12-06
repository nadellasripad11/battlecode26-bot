# F4 — SOS-range harvest circuit, king anchors (screen 28, tag -b2s28)

## Diagnosis (why F3 died, and what survives it)

F3 proved the rotation premise: trans@r100 rose 2–3× (GST ab 55 →
180, SPAARK ab 80 → 150) and the rally cycled. But F3 lost
(net Small ≈ -214, benchbot canary win LOST L r817) because of
two costs, both measured:

1. **The king marched the circuit forward.** The king followed
   the rally to [19,10] (deep in the enemy half) at r100 and got
   sieged there (SPAARK ab king [13,23]@r100, enemyD=5; GST ab
   king [11,23]@r100, enemyD=4) while the blob was strung out in
   transit. F3's circuit branch REPLACED the old rally logic and
   dropped the J1 safe-king gate — the rally advanced to a
   forward mine even as the enemy closed, and L1 (king flees
   TOWARD the rally) then dragged the king into the fight. In
   s14 the rally stayed at [10,19] (near the king) so L1 walked
   the king a short distance; with the circuit, L1 became "walk
   toward the far mine under attack".
2. **Transit stringing.** babies10 fell as the blob marched
   (SPAARK ab 11@r50 → 6@r75 → 4@r100 → 0@r150). The blob
   spends ~25–50% of its time walking between mines with
   stations strung along the path.

What survives: the trans gain is REAL (rested mines pay). The
king's safety and the blob's SOS coverage are the constraints
the circuit must respect. Note also that in s14 the king
anchored at [10,19] WITH the blob and STILL died — the blob
being at the king does not save it; the army loses the fight.
F4 keeps the harvest gain while removing the king-marching
cost; whether the army then wins the fight is what the screen
measures.

## The change — king anchors, blob circuits within SOS range

- **King side: UNCHANGED (s14).** The king's rally stays
  pickRallyMine + P1 anchor: on Small the king anchors at the
  first mine [10,19] and does not follow the circuit. No
  RatKing change in F4.
- **Baby side: SOS-range circuit.** `Phalanx.updateHarvestMine()`
  becomes a circuit over the known mines WITHIN SOS range of
  the king (dist² ≤ 144 from nearestKingLoc — the step-2b
  summon radius), sorted canonically by (dist² to own start
  king, x, y), slice index = (roundNum / 25) % filteredCount.
  On Small the filter admits [10,19], [16,17], [13,12] and
  EXCLUDES [19,10] (12.7 tiles from the anchor — d²=162 > 144,
  just outside SOS range, and deep in the enemy half: harvesting
  it means fighting GST's mass on their turf). The blob
  harvests 3 rested mines, always within summon range; the king
  never marches forward. If the filtered list is empty (king
  unknown), fall back to the nearest known mine to the rally.
- **Why this is not F3 again:** F3 was an unconditional
  round-clock circuit on BOTH sides (king + babies). F4 splits
  them: the rally is the king's anchor (s14), the circuit is
  baby-side only and range-gated. Different mechanism, different
  failure mode addressed (king exposure, not rotation speed).
  It is also not S4 (two sub-blobs — the blob stays ONE body,
  it just moves as a unit through the circuit) and not S2/S3
  (no dry trigger, no radius change).

## Falsifier / pass bar (vs s14 baseline: GST 122/142, SPAARK
## 166/155, sprint 300/267, usquals 181/207; finalsbot Large ab
## L r344; benchbot Medium ab W r2000pts)

- Circuit ENGAGED + gain kept: trans@r100 in GST/SPAARK Small
  ab UP vs s14 (GST ab ~55, SPAARK ab ~80) — bar ≥150 in at
  least one game, higher than s14 in both (F3 reached 180/150;
  F4 harvests 3 mines instead of 4, so ≥150 is the bar).
- King safety (F3's failure leg): king HP ≥ 500 at r100 in GST
  ab AND king loc within ~5 tiles of [10,19] at r100 (king did
  NOT march forward).
- Blob coherence: babies10 ≥ 10 at r100 in GST ab.
- Screen pass bar: benchbot Medium ab win HOLDS (W r2000pts)
  AND net Small improves AND no s14 win is lost.
- If trans doesn't rise → the SOS-range filter gutted the
  circuit (dead).
- If the king still dies early with HP collapsing by r100 →
  king safety wasn't the binding cost (dead — the lesson is the
  fight itself, not positioning).

## Risks

- **Summon lag:** the blob at [13,12]/[16,17] is 6–8 tiles
  from the king; SOS summon takes ~6 rounds of walking. During
  a king rush the king fights alone for 6 rounds. Watch king HP
  at r75/r100.
- **Filter churn:** the filtered list depends on
  nearestKingLoc, and the king moves a few tiles (P1 anchor
  within 3 of the rally). A mine entering/leaving the filtered
  set shifts slice indices. Watch babies10 for fragmentation.
- **Only 3 of 4 mines:** less trans than F3's 180/150. The bar
  (≥150) accounts for it.
- **C38 noise:** single-game deltas under ~25 rounds are noise.
  Judge by the pass bar + the trans/king-HP diagnostics.

## Verdict — DEAD, REVERTED (screen 28, 2026-12-05 ~23:00 EST)

Screen 28: 1-9, gate 10/10 PASS. GST 117/195 (s14: 122/142 —
ab -5, ba +53, net +48), SPAARK 156/143 (s14: 166/155, net
-22), sprint 278/187 (s14: 300/267, net -102), usquals 190/201
(s14: 181/207, net +3); finalsbot Large ab L r317 (s14: L r344,
-27); **benchbot Medium ab L r1480 — canary win LOST again**
(s14: W r2000pts). Net Small ≈ -73.

Falsifier: trans leg PASSED (GST ab 180@r100, SPAARK ab
155@r100 — same as F3's gain); king-safety leg PASSED (king HP
560-600@r100, anchored at [8,20]-[9,21], never marched
forward); blob-coherence leg MIXED (babies10=11@r100 GST ab,
but 2-3 during r50-75 while the blob was out on the circuit —
by design, and the cost). The cost: the blob away from the king
leaves the king undefended; the enemy reaches the king at
r100-125 and the blob walks back too late. GST ab: king HP
560@r100 → dead r117 WITH the blob home (11 within 10) — the
fight at the king is lost even with the blob home. SPAARK ab:
king HP 582@r100 → 548@r125 → 76@r150 → dead r156.

Deeper: trans up 3× but the bank still collapses (82@r100 GST
ab) — the trans is consumed by respawn burn (army 16→2 in the
siege); GST's trans (523@r100) is 3× ours even with the
circuit. The rotation ceiling (~2/round) can't match GST's
dispersed harvesting (~5/round). **The mine-knowledge → trans
→ bank direction is exhausted as a rotation problem: F3/F4
proved trans is movable but doesn't convert; the binding
constraint is fight deaths (respawn burn), not income.**
Revert verified bit-for-bit (benchbot W r2000pts reproduced
exactly); src/bossbot2 back to the screen-14 build.

C39 — CORRECTED (2026-12-05 ~23:30 EST): the "opening clash"
numbers above were a BROKEN awk (sub(/^r/,"",r) left r as the
string "r20", which compares numerically as 0, so every line
fell into the r0-24 bucket). The "44-55 opening bites" NEVER
HAPPENED. Python recount of the same dumps: GST Small ab (s14):
r0-24 ours 0 attacks / GST 4; r25-49 0/5; r50-74 0/7; r75-99
4/6; r100-122 15/40 (13 of ours by the KING). Totals: ours 19
(13 king + 6 baby), GST 62; grabs (actor!=target) ours 7, GST
41. F4 GST ab: ours 17 (13 king + 4 baby), GST 92; grabs 5 vs
43. The REAL gap: baby-rat bites 4-6 vs GST ~62 (10x); grabs
5-7 vs 41-43 (6-8x); the king does 13 of our 19 attacks. There
is NO opening bite gap. The TEMP doAttack probe is still valid:
ONE adjacent-sensed enemy in 30 opening rounds (r29, rat at
[10,16] facing EAST, enemy SE, canAtk=false, canCarry=false,
actReady=true; it placed a trap instead — the fallback, not the
cause). The sensing gap is real. Mechanism for F5: BabyRat.run
step 7 ALREADY does end-turn facing, but faceFightDirection
falls back to the RALLY before the centre — rats at/near the
rally mine face homeward while GST approaches from the centre,
outside the cone. F5 swaps the fallbacks (centre before rally).
Do NOT cite "44-55 opening bites".
