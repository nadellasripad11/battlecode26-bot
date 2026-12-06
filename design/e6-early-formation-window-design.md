# E6 — Early formation window (screen 24, tag -b2s24)

## Diagnosis (why this, why now)

E3 proved the formation gates NEVER open on Small — but the
probe exposed the real deadlock: the bank IS deep at r75
(usquals ab 1025, sprint ab ~1220) with cost ≥ 45 met (19 rats
at r75), and the round gate (r≥100) blocks while the bank is
deep, then the cheese gate blocks once it opens (bank 425@r100).
The gates never overlap because the ROUND gate and the BANK
peak are out of phase by ~25 rounds. E6 moves the round gate
100→75, Small-only, WITH E3's lowered gates (cheese 650, cost
45) and the harvest-mine assembly bonus — so the window opens
exactly when the bank is deep. This is E3 + one new variable
(the round gate); E3 alone was PROVEN never to open (TEMP-print
probe, 0 lines), so this is not a re-run of a dead screen.

## The change (formation window, Small-only)

In `RatKing.manageFormation()`:
- Round gate: **75** on Small (area ≤ 529), **100** on
  Medium/Large (unchanged).
- Cheese floor: **650** on Small with kings==1 (E3's number),
  GST formula otherwise.
- Cost floor: **45** on Small with kings==1 (E3's number),
  GST formula otherwise.
- Harvest-mine assembly bonus (+500): **Small-gated** this time
  (E3's bonus was ungated and changed the Medium benchbot game;
  Medium/Large stay bit-for-bit s14).

Everything else in formation is unchanged: knownMines > 2×kings,
clear3x3, nearKing ≥ 36 (6 tiles), threatOf ≤ 60, 120-round
timeout, 100-round cooldown after a failed attempt.

## Why this is not screen 4 again

Screen 4's 2nd-king poison was baby-initiated formation at a
FORWARD mine (~r100), which doubled the spawn drain and died
by r200 while the king was sieged alone. E6 is king-gated at
the rally mine with the blob present (harvest-mine bonus), at
r75 when the bank is deep (1025–1220) and the army is at full
strength (19 rats). The failure mode to watch is the same
shape (bank drained, king dies alone) — the falsifier names
it explicitly.

## Falsifier / pass bar (vs s14 baseline)

- A 2nd king FORMS in a Small screen game (gate output
  kingsSeen shows a 2nd king id, or formLoc completes) AND
  (Small death rounds +100 OR a Small win OR trans@r125 up
  with the bank alive at r200), or the screen pass bar
  (benchbot Medium ab win HOLDS, net Small improves, no s14
  win lost).
- If it forms and dies by r200 with the bank drained (s4
  shape), E6 is dead.
- If the gates STILL never open (bank < 650 or cost < 45 at
  r75 in the screen games — the falsifier numbers from E3's
  probe were single-game samples), E6 is dead as a no-op and
  the formation path is closed for good on Small.

## Verdict — DEAD (no-op) on the bar, REVERTED (screen 24, 2026-12-05 ~22:45 EST)

Screen 24: 1-9, gate 10/10 PASS. GST 122/142 EXACT, SPAARK
166/151 (s14: 166/155, +4), sprint 300/267 EXACT, usquals
181/199 (s14: 181/207, +18 — the same C38 noise game as
s20/s21/s22); finalsbot L r346 (s14: L r344, +2, noise),
benchbot Medium ab W r870 by king destruction (s14: W r2000pts
— win HELD in a better shape; E6 is fully Small-gated, so the
Medium change is C38 noise). Net Small vs s14 +22 (noise).
kingsSeen=[3,4] in ALL Small screen games — no 2nd king ever
formed. Elimination (s24 usquals ab curve identical to s20's):
at r75 the cheese gate passes (bank 1025 → 975 ≥ 650), the
cost gate passes (19 rats → cost 50 ≥ 45), the round gate
passes (75 ≥ 75), clear3x3/nearKing pass for the rally mine by
construction — so the remaining blockers are (a) knownMines ≤ 2
at r75 and/or (b) threatOf > 60 at the rally mine. Revert
verified bit-for-bit (benchbot W r2000pts reproduced exactly);
src/bossbot2 back to the screen-14 build.

## The probe win (same night, ~22:55 EST — NOT a screen result)

The E6 TEMP-probe build (E6 + a print statement in
manageFormation) played usquals ab Small and WON W r2000pts —
the first Small win vs a winner bot on the rewrite — with a
2nd king FORMED (kings=2 by r225) and the bank deep all game
(cheese 2047@r75, 1352@r200). 0 BYTECODE EXCEEDED in the probe
log. The screen build of the SAME mechanism lost the same
matchup r199. C38 magnitude is now up to a full win flip. The
probe win does NOT overturn this screen verdict (dead: 0
formations in 10 screen games), but it PROVES the formation
path is real when the bank stays deep. See E7
(e7-formation-unblock-design.md).

## Risks

- The bank@r75 numbers (1025 usquals, ~1220 sprint) are
  single-game samples from s20 curves — the screen games may
  sit lower. The falsifier checks the actual screen numbers.
- A 2nd king doubles the spawn drain AND the upkeep (2 cheese/
  round per king) — if the blob cannot feed two kings, the
  bank drains faster and both kings starve. The screen's
  bank@r200 and death rounds measure this directly.
- C38 noise: single-game deltas under ~25 rounds are noise.
  Judge by the pass bar + the formation diagnostic (did a 2nd
  king form?).
