# F9b — Turn-before-bite only, no sweep (screen 34, tag -b2s34)

## Diagnosis (F9 post-mortem — what actually failed)

F9 died (0-10, canary lost, net Small -12) but its two halves
did not fail together. FORT2 isolates the poison: the SWEEP
branch (no enemy sensed → rotate facing) fired every turn in
the opening and spent the turning cooldown, BLOCKING moveKing's
march turns — the king drifted to the corner ([12,28]@r150)
instead of anchoring at the rally mine ([10,19]), sensed NO
enemy until r125 (enemyD=-1 through r100), and bit less
(13 → 10) because fewer GST rats were around it and its cone
rotated away from the approach half the time. The
turn-before-bite branch (enemy sensed → face it, then attack)
never had a clean test: no enemy was sensed until r125.

F9b deletes the sweep and keeps only the turn-before-bite. In
the opening (no enemy sensed) the king turns not at all, so
the march to the mine is intact (the F9 failure mode is
removed by construction). In the siege (enemy sensed) the king
faces its nearest enemy before the bite check — converting
facing-blocked turns (canAttack=false on a sensed adjacent
enemy) into bites. The king does not move in a siege (unsafe),
so the turn cannot block movement where it matters. This is a
4-line delta on F9, not a new mechanism family — but it
isolates the half of F9 that was never tested.

## The change

In `RatKing.run()`, right before the defence bite check: if a
sensed enemy exists, turn toward the nearest one (if turning
ready). No else branch, no sweep — when nothing is sensed the
king keeps its march facing. Everything else in RatKing is
unchanged (s14).

## Falsifier / pass bar (vs s14 baseline: GST 122/142, SPAARK
## 166/155, sprint 300/267, usquals 181/207; finalsbot Large ab
## L r344; benchbot Medium ab W r2000pts)

- March intact (the F9 failure leg): the king's FORT2 loc at
  r75/r100 is within ~3 tiles of the rally mine [10,19] in GST
  ab (F9: [5,23]/[7,28] — drifted; s14: [8,20]/[9,21] —
  anchored).
- Combat (python-counted, king separated): KING bites in GST
  ab rise from 13 toward ≥20; baby bites hold (6) or rise.
- Survival: the king's death round in GST ab extends from 122
  toward ≥150, OR the king deals measurably more damage before
  dying at the same round.
- Screen pass bar: benchbot Medium ab win HOLDS (W r2000pts)
  AND net Small improves AND no s14 win is lost.
- If king bites stay ~13 → the turn never fires usefully
  (turning never ready at the bite check, or canAttack gates
  on something other than facing — dead, and the canAtk
  mystery stands: 2 probe cases had exact facing +
  canAtk=false).
- If the king drifts again → the turn-before-bite itself
  blocks movement (dead — turning and moving cannot coexist
  in the king's turn, and the king's bite check is not worth
  the march).

## Risks

- The turn spends the turning cooldown before moveKing() runs
  — in the siege the king doesn't move, so no cost; in the
  opening the branch doesn't fire (no enemy sensed). The risk
  is confined to the transition (enemy just sensed, king still
  marching) — one turn's movement at most.
- Converting trap/spawn turns into bites: when the king CAN
  bite it does (acted=true, skipping traps/spawn that turn).
  Fewer traps/spawns is the price of more damage; the screen
  will show whether the trade is net-positive.
- C38 noise: judge by the pass bar + the king-bite counts and
  the FORT2 march check, never by single games.

## Verdict — DEAD, REVERTED (screen 34, 2026-12-06 ~00:15 EST)

Screen 34: 0-10, gate 10/10 PASS. GST 122/161 (s14: 122/142
— ab EXACT, ba +19, net +19), SPAARK 127/123 (s14: 166/155,
net -71), sprint 224/237 (s14: 300/267, net -106), usquals
158/200 (s14: 181/207, net -30); finalsbot Large ab L r318
(s14: L r344, -26); **benchbot Medium ab L r1649 — canary win
LOST** (s14: W r2000pts). Net Small ≈ -188. F9b DEAD on the
bar.

Falsifier: march-intact leg PASSED (king [8,21]@r75,
[8,22]@r100 — anchored at the rally mine, no F9 drift), but
king bites in GST ab rose only 13 → 15 (bar ≥20 — NOT met)
and baby bites FELL 6 → 3. GST ab reproduced EXACTLY (L r122)
despite +2 king bites — 20 extra damage spread across GST's
rats changes nothing (100 HP each; no kill). The turn fired a
little but does not convert: the king's bite rate is NOT the
binding constraint. The benchbot canary loss (L r1649) says the
trade — bites instead of traps/spawns on the turns the king
can bite — is net-negative in long games (acted=true skips
trap placement and spawning that turn). Revert verified
bit-for-bit (benchbot W r2000pts reproduced exactly).
ROUND 4 CLOSED with this screen: 8 screens, all dead, queue
exhausted (see WORKLOG/IDEAS round-4 close-out).
