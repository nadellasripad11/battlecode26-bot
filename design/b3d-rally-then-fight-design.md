# Item 1(i) — Rally-then-fight (bossbot3 round 2, tag -b3s7)

## Baseline
Step-(b) close-out build (-b3s5): flee-early + threat-gated guard +
spawn-first every 4th round + return threshold 20. Backed up at
`~/workspace/battlecode26-scaffold-backups/bossbot3-b/`.
Screen -b3s5: 0–10, gate 10/10. Falsifier PASSED (king HP 600/600
@r150 GST+SPAARK Small ab). Fight numbers (GST Small ab, to r331):
our bites 6 (all baby), GST 30; grabs us 5, GST 50.

## The problem (C46)
Step (c)'s local parity gate is the WRONG SHAPE and is CLOSED — do
not re-run it in any form. GST's mass always outnumbers a dispersed
baby locally, so babies ALWAYS retreat, parity never forms, the king
fights alone and dies r78. The retreat PREVENTS parity from forming:
every rat that would join the fight retreats instead (C37 in a new
form). The missing piece is not the gate — it is the MASS. The blob's
founding bet (massing before sensing) was right in shape and wrong
in scope: a global invariant fails, but a LOCAL, DYNAMIC mass at a
point might work. This item tests exactly that.

## Design — rally-then-fight
Hook: BabyRat.run() section 3 (combat check), BEFORE Micro.doMicro().
Only when an enemy is sensed (cats alone never gate — doMicro as
before). Two local quantities, both from this turn's sense + fresh
heard info:
- localMass = 1 (self) + sensed ally BABY_RATs within dist² <= 9
  (3 tiles) of me.
- local parity in micro radius (dist² <= 25, 5 tiles): allies5 =
  sensed ally babies in radius + 1 (self); enemies5 = sensed enemies
  in radius + 1 if a fresh (<= 3 rounds) heard enemy loc is in
  radius. (Phantoms, C40, inflate enemies5 — conservative: it
  rallies more, not less.)
- fightReady = (localMass >= 4) OR (allies5 >= enemies5).
  - Massed (>= 4 within 3 tiles): fight even outnumbered — the mass
    is the point, and more rats keep rallying to the same point.
  - Non-negative parity: fight as before (1v1 / favourable).
  - Otherwise (negative parity AND unmassed): RALLY, do not fight.
- runRally(): rally target = G.armyCentroid (centroid of sensed ally
  babies) if any allies sensed; else G.sosLoc (distressed king loc);
  else nearest king loc; else map centre. If within dist² <= 9 of
  the target, HOLD (no move); otherwise Nav.goTo(target). Then
  tryPickUp (collect while massing, R1) + Micro.doAttack() if the
  action is ready (opportunistic bites while massing are free
  damage) + faceFightDirection. The turn ends there.
- No change to Micro's scoring, no change to the bite order, no
  change to the guard/flee/spawn. Guards in combat rally toward a
  centroid that is already near the king — the guard function is
  preserved. One gate, one behaviour.
- Diagnostics: G.diagRallyTurns / G.diagRallyFightTurns, added to the
  [RAT3] print. Bites/grabs measured with DebugActions on the GST
  Small ab replay (C37 counting rule: only actor!=target RatNap
  lines are true grabs).

## Falsifier (§5(c), same as step (c)) — judge this FIRST, wins second
- Baby bites per game >= 20 vs GST Small (baseline 6), grabs >= 15
  (baseline 5). Measured with DebugActions on the GST Small ab
  replay; spot-check SPAARK Small ab the same way.
- Secondary (record, do not judge on): wins per screen game, king
  HP @r150 (expect >= 500 to hold), trans@r100, babies@r100,
  net Small vs -b3s5 (2158).
- If the falsifier fails: revert bit-for-bit to the bossbot3-b
  backup and close item 1(i) with data; then try item 1(ii) (pair
  fight) on the clean baseline. If bites stay < 12 in both shapes,
  the fight problem is still open — report it and move to item 2;
  do NOT burn the round re-trying gate variants.

## Screen
10 games, tag -b3s7: GST/SPAARK/sprint/usquals Small ab+ba,
finalsbot Large ab, benchbot Medium ab. M24 gate on every replay.
If the falsifier passes with a real screen win profile -> Small
validation set (18), then a full 100-game set. If it fails ->
revert to the bossbot3-b backup.

## Deliberate non-goals
- No shared-array rally point: only kings can write the shared
  array (C33), and a king-published rally would be the blob's
  S_RALLY again. The rally point is sensed-local (centroid), so
  different rats may rally to different points at first — the
  screen measures whether they converge.
- No threshold tuning inside the item: mass >= 4 is the brief's
  number. If 4 is wrong, the falsifier says so and the item dies.
- No formation (item 3) and no points leg.

## Verdict — item 1(i) FAILS, REVERTED bit-for-bit
Screen -b3s7: 0–10, gate 10/10 PASS. GST 292/294, SPAARK 241/304,
sprint 307/318, usquals 275/350; finalsbot Large ab L r506,
benchbot Medium ab L r1022. Net Small 2381 (+223 vs -b3s5 2158) —
survival up, fight output DOWN.
- Falsifier FAILS DECISIVELY: GST Small ab baby bites 1 (bar >= 20,
  baseline 6), true grabs 5 (bar >= 15, baseline 5); GST bites 41.
  SPAARK Small ab baby bites 9, grabs 7 — also below the bar.
  The rally made baby bites WORSE in GST ab (1 vs 6): rats that
  would have fought (and bitten 6 times) now spend their combat
  turns walking toward a centroid that never massifies.
- Mechanism: the rally FIRED (sampled rats show rally=1–5 turns by
  r100) but rallyFight almost never fired (0–1): the mass never
  reaches 4 rats within 3 tiles. Two reasons. (1) The centroid is a
  moving average — each rat senses a different subset of allies, so
  they chase different points and never converge on one. (2) The
  rally is EPISODIC, not sustained: it only runs while the rat is
  in combat (enemy reachable in 3 moves); the moment it steps away
  and loses the enemy sense (90° cone), it goes back to collecting,
  so the mass never accumulates turn over turn.
- Secondary: king HP @r150 GST ab 566 (was 600 in -b3s5 — slightly
  worse), SPAARK ab 600 (holds). transA STILL 0 @r100 in GST ab
  (bank 795 @r100, from CurveDump teamAliveRatKings 7951 = 1 king +
  10 x 795 global cheese); SPAARK ab transA 20, bank 1365.
  BabiesA 9–11 @r100 in GST ab. The rally did not fix the ab-side
  economy either.
- REVERTED bit-for-bit to the bossbot3-b backup (-b3s5 build);
  revert verified by exact reproduction (GST Small ab ends r331,
  king HP 600 @r150 — see WORKLOG). Per the round-2 brief, item
  1(ii) (pair fight) is tried next on the clean baseline.
- New finding C47 (recorded here, details in WORKLOG): the rally
  point must be a STABLE point, not a moving average, for a mass to
  accumulate — and the massing behaviour must PERSIST across turns
  in which the rat loses the enemy sense, or it never accumulates.
  A centroid that moves every turn + an episodic trigger = rats
  walking in circles. Any future massing design must fix both.
