# F9 — King facing management (screen 33, tag -b2s33)

## Diagnosis (C39 + king bite counts)

Python-counted combat (king separated): GST Small ab (s14):
baby bites 6, KING bites 13, total 19; GST 62. F4/F5/F6: king
bites 13-16, baby bites 2-6. **The king is our best fighter —
it deals 13-16 of our 19 attacks — while our baby rats deal
4-6.** GST bites our king 40-51× in the siege; our king bites
back ~13× (~50% of siege turns).

Read in the code: the king NEVER turns. There is no turn()
call anywhere in RatKing.java. Its facing is whatever
moveKing() left it as (the P1 advance faces it toward the
rally mine; the L1 kite faces it toward/away from threats).
The defence bite (RatKing.run, before collectCheese) attacks
the nearest sensed enemy within dist²≤8 IF canAttack — but
canAttack needs the target inside the king's 90° cone, and in
a siege the king is stationary (anchored — moveKing advances
only when safe, and a siege is not safe), so its facing is
stale: it bites only the ~1/4 of surrounding GST rats inside
its cone, and does nothing the other turns while being bitten
from behind. The baby-rat facing fixes (F5 centre, F6 sweep)
failed because baby rats' MOVEMENT re-faces them every turn
(the march/movement overwrites the end-turn facing). The king
does not move in a siege, so facing management actually sticks
on the king — the F5/F6 failure mode does not apply here.

## The change — turn the king toward its nearest enemy

In `RatKing.run()`, right before the defence bite check: if a
sensed enemy exists, turn toward the nearest one (if turning
ready); else sweep 45° per turn (per-king phase via
turnCount+myID) so next turn's sensing covers all directions.
Turning is its own cooldown; it never displaces movement or
the action. In a siege the king does not move (unsafe), so the
turn persists to the bite check (and to next turn's sensing);
when safe (no enemy within 16) there is nothing to bite and
moveKing's movement re-faces the king anyway. The sweep is the
same rotation as F6, but on the stationary king — where
movement cannot undo it — instead of on marching baby rats.

Why this is not F5/F6: those changed BABY-rat facing, whose
movement re-faces them every turn (the march overwrites the
end-turn facing before doAttack runs). The king's facing is
unmanaged and stable in a siege. This is the first facing
change on the king, and it targets our only reliable damage
source (13-16 bites/game) rather than the baby rats' 4-6.

## Falsifier / pass bar (vs s14 baseline: GST 122/142, SPAARK
## 166/155, sprint 300/267, usquals 181/207; finalsbot Large ab
## L r344; benchbot Medium ab W r2000pts)

- Combat (python-counted, king separated): KING bites in GST
  ab rise from 13 toward ≥20; baby bites hold (2-6) or rise
  (the king's bites don't displace baby bites — different
  robots). GST's king HP at r122 (via DebugActions target hp
  on our king bites — informational only).
- Survival: the king's death round in GST ab extends from 122
  toward ≥150 (more bites = fewer GST rats left standing =
  slower siege), OR the king deals measurably more damage
  before dying at the same round.
- Screen pass bar: benchbot Medium ab win HOLDS (W r2000pts)
  AND net Small improves AND no s14 win is lost.
- If king bites stay ~13 → the turn never fires (turning
  never ready at the bite check, or canAttack gates on
  something other than facing — dead, and the canAtk mystery
  deepens: 2 probe cases had exact facing + canAtk=false).
- If king bites rise but games still lose → the fight is lost
  on numbers even with the king biting every turn (dead — the
  gap is army size, not bite rate).

## Risks

- The turn spends the turning cooldown before moveKing() runs
  — if move() needs a turn first, the king might not move that
  turn. In a siege the king doesn't move anyway; when safe
  there is nothing to bite. Accept the risk; the screen will
  show it (king's rally adoption / march timing in FORT2).
- The sweep (no enemy sensed) could face the king away from
  the approach direction half the time — but it currently
  senses ~1/4 of surroundings with a stale facing, so the
  downside is nil; and the sweep only runs when NOTHING is
  sensed (the turn-toward-enemy branch wins whenever an enemy
  is sensed).
- C38 noise: judge by the pass bar + the king-bite counts,
  never by single games.

## Verdict — DEAD, REVERTED (screen 33, 2026-12-06 ~00:05 EST)

Screen 33: 0-10, gate 10/10 PASS. GST 165/206 (s14: 122/142
— ab +43, ba +64, net +107), SPAARK 152/125 (s14: 166/155,
net -44), sprint 250/217 (s14: 300/267, net -100), usquals
213/200 (s14: 181/207, net +25); finalsbot Large ab L r265
(s14: L r344, -79); **benchbot Medium ab L r825 — canary win
LOST** (s14: W r2000pts). Net Small ≈ -12. F9 DEAD on the bar.

Falsifier FAILED: king bites in GST ab FELL 13 → 10 (bar ≥20);
baby bites 6 → 1, grabs 7 → 3. The mechanism backfired, and
FORT2 isolates why: the king WANDERED off the rally mine in
the opening (king [5,23]@r75, [7,28]@r100, [12,28]@r150 vs
s14's [8,20]-[9,21] at the mine; enemyD=-1 through r100 — the
king sensed NO enemy until r125). The SWEEP branch (no enemy
sensed → rotate facing) fired every turn in the opening and
spent the turning cooldown, BLOCKING moveKing's march turns
(the Micro code's explicit turn-before-move pattern exists
because movement needs a turn first) — so the king drifted to
the corner instead of anchoring at [10,19]. The king survived
longer (GST found it later, at the corner) but bit less (fewer
GST rats around it, and its cone rotated away from the approach
half the time). The turn-before-bite branch (enemy sensed) never
had a clean test — no enemy was sensed until r125, by which
time the king was cornered. The sweep was the poison, not
necessarily the turn. Next (screen 34): F9b — turn-before-bite
ONLY, sweep deleted; in the opening (no enemy sensed) the king
turns not at all, so the march is intact.
