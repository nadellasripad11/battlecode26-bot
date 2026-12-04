# Miner round 8 — stack set (M32+M43+M45+M46+M47) mined

**Set:** last 100 rows of results-boss.csv (ts 1252 phase-1 + 1255 x10 GST repeats).
**Score: 24/100 vs pure M32's 27/100. REGRESSION of 3.**
Per-opponent: example 10/10, lecture 9/10, benchbot 3/10, 3Mice (v_1_18) 2/10,
finalsbot 0/10, GST 0/10, SPAARK 0/10, sprint 0/10, usquals 0/10.
All-time bossbot (dedup, excl. 4 BOGUS rows — 2 GST Dec 3 + 2 sprint Dec 4 12:05,
sprint pair is a wrong-opp-dir build, gate FAIL): 208/944 = 22.0%.
Sources: mining/r8-stack100/ (100 replays + curves + kings/carry for the 7 key games),
mining/r8-analysis.py. M32 comparison set: mining/r7-final100/ (curves + kings).

## The 4 lost wins + 1 gained win (stack vs M32)

| Game | M32 | Stack | What changed |
|---|---|---|---|
| finalsbot Large ab | W r245 (king-bait kill) | L r331 | Kill never happens; our king dies alone |
| benchbot Large ab | W r994 | L r592 | Army decays 13→8 (M32 grew 12→16); king chased to (39,35) corner, dies r592 |
| benchbot ZeroDay ba | W r2000 pts | L r788 | Army 16v16 + bank healthy at r200; king dies in corner (38,1) with 2–10 allies, bank 43 |
| lecture Small ba | W r742 | L r611 | Army 22v4 + bank ~1770; king slowly killed (HP 574 flat for lecture king; OUR king 260→20) while 30 allies stand by; trans frozen at 770 after r125 |
| benchbot ZeroDay ab | L r718 | W r2000 pts (GAIN) | Stack FIXES delivery here: trans 1370 vs M32's 510, bank holds 14162 vs 6452 |

## Diagnosis: the kill cluster is fragile — every addition thins it (revises round 6)

Round 6 blamed M46 (carriers out of forms) + M47 (defenders off collecting).
That is PART of it, but the M32+M43+M45 sanity screen (builder round 7) ALSO loses
the r245 kill (finalsbot Large ab L r362, enemy king HP 600 throughout) — so
M43/M45 alone also break the cluster. Evidence, finalsbot Large ab:

- M32: enemy king walks in (44,26)→(28,24), dies r238, our army 8v30.
- Stack: curves nearly IDENTICAL to M32 through r200 (babies 16@125→7@200,
  trans 220→320, bank 6651→2751) — but the kill never lands. KingProbe:
  our king anchored (15,33), allies25 9–11 at r230–250, then 0 by r280;
  enemy mass (25–30) camps our king from r220; our king HP 580→0 r280–331,
  bank 1 from r290. Enemy king sits (23–25,20), HP 600 all game, bank recovers.
- M43+M45: same shape, slower — allies25 8–11 through r300, then 2 by r350;
  our king HP 600→550→118→dead r362; enemy king HP 600 throughout,
  nearestEnemy 2.2 at r250 (it came within 2 tiles of one of our units and lived).

Mechanism: in M32 the rats are STICKY (microRange 2, BUILD_KING pin, DEFEND idle
= stand still) — they stay on the form + traps and the enemy king walks into the
meat grinder. M43 sends rats chasing a shared target, M45 sends form rats out to
meet enemies within 9, M46 pulls carriers out of forms, M47 pulls defenders off
to collect. Each thins the cluster below the critical mass that killed the king
in M32. KingProbe radius counts (allies25) can't prove exact micro-positioning,
but the collapse of allies25 at the king + the enemy king surviving at HP 600 in
BOTH the stack and the M43+M45 screen, against the M32 kill, is the test.

## Delivery freeze, quantified (CarryDump)

- Lecture Small ba (stack): 17 holders carry 540 raw at r375, trans FLAT 770
  from r125 to game end. Rats pick up and never deliver. In M32 the same game
  delivered to trans 1450 by r200 and won r742.
- Finalsbot Large ab (stack): our carried 0 at r100–125 (nobody carrying), 20–40
  after; enemy carries 360–775 with 7–18 holders and delivers continuously.
- Likely path: M47 sends idle DEFEND rats to collect; once holding cheese they
  fall into the BUILD_KING branch, which outranks RETURN (round-7 finding), so
  they hold forever. M46 only frees BUILD_KING rats that were ALREADY in a form
  when they picked up cheese — it does not free M47's DEFEND collectors.
- The one gain (benchbot ZeroDay ab) shows the stack CAN fix delivery on big
  maps (trans 1370) — the trade is cluster-vs-income, and the cluster is worth
  more than the income on Large/Small.

## r125 predictor on the stack set (CurveDump babies, 90 phase-1 games)

- babies@r125 ≤15: 1/29 (3%) — round 7 (M32 set): 1/26
- babies@r125 =16: 11/44 (25%) — round 7: 18/55 (33%)
- babies@r125 ≥17: 12/17 (71%) — round 7: 8/9 (89%)
Threshold 16 HOLDS in shape. But the ≥17 bucket fell 89%→71%: the stack loses
5 of 17 games it "should" win on army count — it wastes a winning army.
The failure is positioning/delivery, not army size.

## C16 — CurveDump vs CarryDump babies disagree

finalsbot Large ab r125: CurveDump babiesA=16, CarryDump babiesA=20. The tools
count differently (CarryDump counts spawned ids). Use CurveDump for the predictor
(round 7 did); do not mix the two in one table.

## Ranking for the remaining burst (~2h40m to ~10:48 EST)

Pure M32 (27/100) is STILL the best measured build. The stack regressed and
M43+M45 alone also lose the kill. Realistic burst expectation: the final number
most likely stays 27/100; the remaining ideas are +0–2 each at best, and 53 is
out of reach this burst.

1. **M48 — King-guard (NEW, narrow, cluster-safe).** Any rat within 9 of OUR king
   attacks an enemy adjacent to the king. Targets the lecture disease (king bitten
   while 30 allies stand by) and reinforces the finalsbot cluster WITHOUT moving
   any rat away from the king — no chase, no collect, no form exit. Screen on
   lecture Small ba + finalsbot Large ab first. Expected +0–2.
2. **M49 — DEFEND carriers return (NEW, narrow).** A DEFEND rat holding raw cheese
   RETURNs before collecting more (M46's idea applied to DEFEND, where the freeze
   actually lives). Targets the lecture trans freeze. Screen on lecture Small ba.
   Expected +0–1.
3. **M43+M45 alone** — already screened: loses the r245 kill (L r362). Do NOT
   100-set; only worth revisiting if M48 changes the cluster math.
4. **M44 piggyback counts** — still ~0 (damage-output gap, not a wrong-call gap).
5. **M46/M47** — do not re-stack without M48; they trade cluster for income and
   the cluster is worth more.

Suggested burst plan: screen M48 (+M49 if M48's screen passes) on the two lost
games, then ONE final 100-set on the best of {pure M32, M32+M48, M32+M48+M49}
before ~10:30 EST. If no screen beats M32's lost games, the final set is pure M32.

## Pending

- M32+M43+M45 100-set (builder round 7, running now — 5 game processes live at
  ~08:00 EST, results-boss.csv still 969 rows). Mine it when it lands: the
  headline question is whether M43+M45 without M46/M47 scores above or below
  the stack's 24 (screen says it keeps the finalsbot loss, so expect ~24–26).
