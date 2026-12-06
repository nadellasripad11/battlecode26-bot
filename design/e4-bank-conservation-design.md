# E4 — Bank conservation (screen 22, tag -b2s22)

## Diagnosis (why this, why now)

The E3 probe exposed the real block: the bank bleeds r50–100
(usquals ab 1865→1025→425) on distress spawning + trap churn
while the army grows 13→19 — and those extra rats do NOT save
the fight (army still collapses 13→2 by r150, s20 curve). The
bank is spent before the fight peaks, so when replacements are
needed most (r100–200) the distress clause (floor 600) is closed
and the bank is ~100. Meanwhile the bank WAS deep while it
didn't matter: 1025@r75, 1865@r50. The opening spends the war
chest on an army that dies anyway.

E2 (spend the bank in the fight) failed because the bank is
already gone by r100. E4 is the opposite bet: CONSERVE the bank
through the opening so it is deep when the fight peaks.

## The change (one clause, Small-only)

In `RatKing.trySpawn()`, the distress floor becomes:
- Small maps (area ≤ 529) AND round < 100: **1200**
  (distress spawning needs bank ≥ 1250+)
- Otherwise (Small r≥100, Medium/Large): **600** (unchanged)

The cost clause (cost ≤ 36) is untouched — the army still grows
to ~10–11 early via the cost clause. Only the DISTRESS top-up
(11→19 rats) is gated. After r100 the floor drops back to 600,
so distress spawning resumes while the bank is deep and sustains
replacements through the fight phase. The reserve (150 at 8+
rats) still applies. The benchbot Medium canary is untouched
(Small-only + the Medium floor never changes).

## Falsifier / pass bar (vs s14 baseline)

- bank@r100 ≥ 800 in GST/SPAARK/sprint/usquals Small ab (s14:
  ~425) AND babies@r150 ≥ 13 in sprint ab (s19: 13), or the
  screen pass bar (benchbot Medium ab win HOLDS, net Small
  improves, no s14 win lost).
- If the smaller opening army loses the early fight faster (net
  Small worse, death rounds fall), E4 is dead: the early mass
  was load-bearing after all.
- If the bank is deep at r100 but the army still collapses
  (spending doesn't convert), the constraint is elsewhere —
  record the bank@r100/babies@r150 numbers and move on.

## Risks

- The early fight (first contact r25–50, enemy mass ~r50–75)
  is fought with ~13 rats instead of ~19. The s19/s20 data says
  19 rats collapse just as fast as 13 would — but the screen
  measures it, not the theory.
- Trap churn (10 rat traps ≈ 200 cheese by r100) still spends
  the bank — E4 does not touch traps. If the bank@r100 falsifier
  fails because of traps, the next screen targets trap limits,
  not spawning.
- C38 noise: single-game deltas under ~25 rounds are noise.
  Judge by the pass bar + the bank@r100/babies@r150 diagnostics.
