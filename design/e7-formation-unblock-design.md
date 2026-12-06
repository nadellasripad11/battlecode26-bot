# E7 — Formation unblock (screen 25, tag -b2s25)

## Diagnosis (why this, why now)

E6's elimination (screen 24): at r75 in the screen games the
cheese gate passes (bank 1025 → 975 ≥ 650), the cost gate
passes (19 rats → cost 50 ≥ 45), the round gate passes (75 ≥
75), and clear3x3/nearKing pass for the rally mine by
construction — yet formLoc NEVER set in any screen game
(kingsSeen=[3,4] throughout). The remaining blockers are:
(a) knownMines ≤ 2 at r75 — the blob never leaves the rally
mine, so the team may know only 1–2 mines (the gate demands
> 2×kings = > 2, i.e. ≥ 3); and/or (b) threatOf > 60 at the
rally mine — the enemy swarm is AT the king, 7.8 tiles from
the rally mine, so the king's sensed enemies make the rally
mine look threatened. E7 addresses both, Small-only, on top
of E6's window (round 75, cheese 650, cost 45, harvest-mine
assembly bonus).

The probe win (E6 + TEMP print, usquals ab Small, W r2000pts,
2nd king formed by r225, bank deep all game) proves the
formation path is REAL when the bank stays deep. E7 is the
direct follow-up: unblock formation in the screen games'
conditions.

## The change (two gates, Small-only, on top of E6)

In `RatKing.manageFormation()`:
1. knownMines gate: `knownMines <= kings * 2` → on Small,
   `knownMines <= kings` (2 known mines suffice for the
   1st→2nd king — Small has only 4 mines total; GST's >2×kings
   rule assumes a bigger map). Medium/Large keep >2×kings.
2. threatOf gate: the `threatOf(m) > 60` rejection is skipped
   for the HARVEST mine on Small (`m.equals(G.harvestMineLoc)`)
   — the blob is massed there, so assembling under the blob's
   guard is the point, not a risk. Other mines keep the cap;
   Medium/Large unchanged.

Everything else in formation is unchanged (E6 window, 120-
round timeout, 100-round cooldown, clear3x3, nearKing ≥ 36).

## Falsifier / pass bar (vs s14 baseline)

- A 2nd king FORMS in a Small screen game (gate output
  kingsSeen shows a 2nd king id, or a king count of 2 in the
  curve) AND (Small death rounds +100 OR a Small win OR
  trans@r125 up with the bank alive at r200), or the screen
  pass bar (benchbot Medium ab win HOLDS, net Small improves,
  no s14 win lost).
- If it forms and dies by r200 with the bank drained (s4
  shape), E7 is dead: the formation path is poisoned, not
  blocked.
- If it STILL never forms, the formation path is closed for
  good — both candidate blockers are ruled out, and the queue
  is exhausted on this axis. Do NOT re-run formation variants
  after that.

## Risks

- Two sub-changes in one screen (knownMines + threatOf).
  Justification: the goal is unblocking a path that has NEVER
  fired; the falsifier (2nd king forms) distinguishes
  "unblocked" from "still blocked" regardless of which
  sub-change did it. If it forms and the game improves, both
  changes are credited together and recorded as such.
- The threat exemption lets the king assemble a 2nd king
  while the enemy swarm is 8 tiles away. If the assembly
  (7+ allies in the 3x3 for up to 120 rounds) gets eaten, the
  bank drains for nothing — the falsifier's s4-shape clause
  catches it.
- C38 noise: single-game deltas under ~25 rounds are noise,
  and win SHAPE can flip in knife's-edge games (E6 probe).
  Judge by the pass bar + the formation diagnostic (did a 2nd
  king form?).
