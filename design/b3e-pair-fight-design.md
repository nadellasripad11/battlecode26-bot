# Item 1(ii) — Pair fight (bossbot3 round 2, tag -b3s8)

## Baseline
Step-(b) close-out build (-b3s5), restored bit-for-bit after item
1(i) was reverted (revert verified by exact reproduction: GST Small
ab ends r331, king HP 600 @r150, cheese 717, loc [1,28], heard
[5,20] — identical to the -b3s5 screen game). Backed up at
`~/workspace/battlecode26-scaffold-backups/bossbot3-b/`.
Screen -b3s5: 0–10, gate 10/10. Fight numbers (GST Small ab, to
r331): our bites 6 (all baby), GST 30; grabs us 5, GST 50.

## Why (i) died (C47)
Rally-then-fight (-b3s7, 0–10, gate 10/10): falsifier FAILED
decisively — GST ab baby bites 1 (bar >= 20), grabs 5 (bar >= 15);
SPAARK ab 9/7. The rally fired (1–5 turns/rat by r100) but
rallyFight almost never fired (0–1): the mass never reached 4 rats
within 3 tiles. C47: the rally point must be a STABLE point, not a
moving average, for a mass to accumulate — and the massing behaviour
must PERSIST across turns in which the rat loses the enemy sense,
or it never accumulates. The centroid moves every turn (each rat
senses a different subset) and the rally is episodic (only while in
combat), so rats walk in circles and fight less than the baseline
(baby bites 1 vs 6 — the rally withheld fights that would have
landed).

## Design — pair fight
The smallest fighting unit is a PAIR, not a mass of 4. Two changes
vs (i), both aimed at C47's first half (stable point):
- Threshold: fight when >= 1 ally baby is ADJACENT (dist² <= 2) —
  self + 1 = 2 rats. Pairs form far more easily than masses of 4.
- Target: the NEAREST sensed ally baby — a specific rat, a stable
  point — not the centroid average. Two rats walk toward each other
  and pair up; the target only moves when the partner moves.
- Hook: same place (BabyRat.run() section 3, before Micro.doMicro(),
  only when an enemy is sensed; cats alone never gate).
  pairReady() = (any sensed ally baby adjacent) OR (allies5 >=
  enemies5 in the 5-tile micro radius, same parity count as (i)).
  If not ready: runPairUp() — Nav.goTo(nearest sensed ally baby);
  if none sensed, sosLoc / nearest king / map centre. Then
  tryPickUp (R1) + Micro.doAttack() if the action is ready +
  faceFightDirection. The turn ends there.
- C47's second half (episodic trigger) is NOT fixed here — the
  pair-up still only runs while in combat. If pairs form but the
  falsifier still fails, the trigger persistence is the next thing
  to test, not the threshold.
- No change to Micro's scoring, bite order, guard/flee/spawn.
- Diagnostics: G.diagPairTurns / G.diagPairFightTurns in the [RAT3]
  print. Bites/grabs via DebugActions on the GST Small ab replay
  (C37 counting rule).

## Falsifier (§5(c), same as (c) and (i)) — judge this FIRST, wins second
- Baby bites per game >= 20 vs GST Small (baseline 6), grabs >= 15
  (baseline 5).
- Secondary (record, do not judge on): wins per screen game, king
  HP @r150 (expect >= 500 to hold), trans@r100, babies@r100,
  net Small vs -b3s5 (2158).
- If the falsifier fails: revert bit-for-bit to the bossbot3-b
  backup and close item 1 with data. If baby bites stay < 12 in
  BOTH shapes (i) and (ii), the fight problem is still open — report
  it and move to item 2 (bank trajectory); do NOT burn the round
  re-trying gate/threshold variants.

## Screen
10 games, tag -b3s8: GST/SPAARK/sprint/usquals Small ab+ba,
finalsbot Large ab, benchbot Medium ab. M24 gate on every replay.
If the falsifier passes with a real screen win profile -> Small
validation set (18), then a full 100-game set. If it fails ->
revert to the bossbot3-b backup.

## Deliberate non-goals
- No shared-array rally point (C33 — only kings can write it).
- No threshold tuning inside the item: adjacent-ally is the
  brief's number. If 2 is wrong, the falsifier says so.
- No formation (item 3) and no points leg.

## Verdict — item 1(ii) FAILS the falsifier, REVERTED bit-for-bit
Screen -b3s8: 1–9, gate 10/10 PASS. GST 285/315, SPAARK 246/244,
sprint 284/306, usquals 275/324; finalsbot Large ab L r385;
benchbot Medium ab W r2000pts (70–30 backstab, gate-verified:
benchbot babies@r25=20, kings [3,4], cheese@r200=280).
- Falsifier FAILS DECISIVELY: GST Small ab baby bites 2 (bar >= 20,
  baseline 6), true grabs 0 (bar >= 15, baseline 5); GST bites 46.
  SPAARK Small ab baby bites 4, grabs 13 (grabs near the bar, bites
  far below). Baby bites stay < 12 in BOTH shapes (i) 1 and (ii) 2.
- Mechanism: pair=0 in every sampled rat by r100 — the pair-up
  branch barely fires for SURVIVING rats (they sit in clusters near
  the king, diff +5..+10, parity non-negative, so pairReady is true
  via the parity leg; pairFight=1–3). The rats that ARE outnumbered
  are the forward foragers — they die before r100, so they never
  appear in the sample. And a lone rat that does pair up spends its
  combat turns walking toward an ally instead of biting — the
  opportunistic doAttack() in runPairUp does not compensate (the
  adjacent enemy is usually a phantom, C40, or facing us).
  Net effect vs baseline: baby bites 2 vs 6 — pairing up withholds
  fights that would have landed, same failure mode as (i).
- BUT: the benchbot win is the FIRST bossbot3 win ever (gate-passed,
  points 70–30). Pair fight flips the weak-bot endgame: games last
  to r2000 and the points leg wins. Survival time is up (net Small
  2279, +121 vs -b3s5) while fight output vs winners is still zero.
  The win does NOT pass the falsifier, so per the brief there is no
  validation set and no full set — and the item is reverted so item
  2 builds on the clean -b3s5 baseline.
- Secondary: king HP @r150 GST ab 600 (holds), SPAARK ab 600
  (holds). transA STILL 0 @r100 in GST ab (bank 995 @r100);
  SPAARK ab bank 1365 @r100 (CurveDump teamAliveRatKings).
- C47 second half STILL UNTESTED: the massing/pairing trigger is
  episodic (only while in combat). No future fight design should
  re-try a threshold or a target without first making the behaviour
  PERSIST across turns in which the rat loses the enemy sense.
- REVERTED bit-for-bit to the bossbot3-b backup (-b3s5 build).
- ITEM 1 CLOSES: the fight problem is still open. Both shapes tried
  (rally-to-centroid mass 4, pair-to-nearest-ally mass 2) move baby
  bites DOWN, not up. Next: item 2 (bank trajectory).
