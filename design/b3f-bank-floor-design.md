# Item 2 — Bank trajectory: spawn floor 800 pre-r100 (bossbot3 round 2, tag -b3s9)

## Baseline
Step-(b) close-out build (-b3s5), restored bit-for-bit after items
1(i)/1(ii) were reverted (both reverts verified by exact
reproduction: GST Small ab ends r331, king HP 600 @r150, cheese 717,
loc [1,28], heard [5,20]). Backed up at
`~/workspace/battlecode26-scaffold-backups/bossbot3-b/`.

## Calibration finding — the brief's premise is WRONG (measured, not assumed)
The round-2 brief states the bank is "47–337 @r100" now. Measured
on the clean -b3s5 baseline (CurveDump --step 25 on all 10 screen
replays; bank = (teamAliveRatKings − numKings)/10, cross-checked
against [KING3] prints: GST ab r100 KING3 cheese=1207 vs CurveDump
1205 — the formula holds):
- bank@r100: SPAARK ba 1392, GST ba 1915, SPAARK ab 805, GST ab
  1205, benchbot 940, finalsbot 1260, sprint ab 670, usquals ab 595,
  sprint ba 599, usquals ba 1145. Mean 1053. **>= 800 in 7/10 games
  already.**
- bank@r50: 1238–2224 in all 10 games (all above 800).
- The collapse the brief describes happens AFTER r100 (GST ab bank
  1205 @r100 → 695 @r150 → king dies r227–331), not in the r50–100
  window. The "47–337" figure does not match the -b3s5 baseline on
  any game; it likely dates from an earlier build or a later round.
- Consequence: the brief's falsifier as written (bank@r100 >= 800
  in >= 5/10) is ALREADY MET by the baseline and cannot judge this
  item. It is RE-BASELINED below. The item is still built as
  specified (a small, well-defined change) and judged against the
  CORRECT baseline — a pass must BEAT the baseline, not a fictional
  number.

## Design — spawn floor
In RatKing.trySpawn(), before the GST cost gate: if round < 100
AND global cheese < 800, do NOT spawn — EXCEPT a distress spawn
when the king is under DIRECT attack. Direct attack = a sensed
enemy adjacent (dist² <= 8, bites land there) OR a blind bite this
turn (current HP < prevHP — the cone missed the attacker). The
exception additionally requires inDistress (G.sosActive, the
shared-array SOS bit), so the only spawns allowed below 800 are
distress spawns under direct attack, exactly as briefed.
- The floor binds only where the bank actually dips below 800
  pre-r100 (baseline: sprint ab, usquals ab, sprint ba — and only
  late in the window). Where the bank stays above 800 the item is a
  no-op by construction; the screen measures whether the no-op
  games stay no-ops and the binding games improve.
- No change to the cost gate, the reserve, the spawn direction, or
  spawn-first. The floor is one early return in trySpawn(), so both
  call sites (every-4th-round first, end-of-turn) respect it.
- Diagnostics: RatKing.floorBlocks counter (times the floor
  blocked a spawn), printed in the [KING3] line. Bank measured by
  CurveDump on every replay (bank@r100, bank@r50).

## Falsifier — RE-BASELINED (judge this FIRST, wins second)
- Baseline (measured above): bank@r100 >= 800 in 7/10, mean 1053.
- PASS bar: bank@r100 >= 800 in >= 8/10 games AND mean bank@r100
  >= 1200, with no regression on net Small (baseline 2158) and king
  HP @r150 >= 500 in GST+SPAARK Small ab.
- If the numbers do not move (floor never binds, or binds but the
  bank does not improve): NO-OP — revert bit-for-bit and close item
  2 with data. If the numbers move DOWN (fewer rats → fewer
  transfers → bank falls further): REGRESSION — revert.
- If it passes, it stays as the new baseline for item 3 (formation
  with the lowered trigger).

## Screen
10 games, tag -b3s9: GST/SPAARK/sprint/usquals Small ab+ba,
finalsbot Large ab, benchbot Medium ab. M24 gate on every replay.
If the falsifier passes with a real screen win profile -> Small
validation set (18), then a full 100-game set. If it fails ->
revert to the bossbot3-b backup.

## Deliberate non-goals
- No change to the spawn cost gate or reserve (the floor is the
  only new gate).
- No formation (item 3) — the floor must prove the bank trajectory
  first.
- No re-litigation of the fight problem (item 1 closed: baby bites
  1 and 2 in the two shapes, both < 12).

## Verdict — item 2 NO-OP, REVERTED bit-for-bit
Screen -b3s9: 0–10, gate 10/10 PASS. GST 331/278, SPAARK 240/249,
sprint 284/316, usquals 255/279; finalsbot Large ab L r395,
benchbot Medium ab L r783. Net Small 2232 (+74 vs -b3s5 2158 —
noise: GST ab and benchbot reproduce the baseline EXACTLY, r331
and r783).
- Falsifier (RE-BASELINED): bank@r100 >= 800 in 7/10, mean 1061 —
  baseline is 7/10, mean 1053. The bar (>= 8/10 AND mean >= 1200)
  is NOT met. Per-game bank@r100 vs baseline: 8/10 games
  BIT-IDENTICAL (1392/1915/805/1205/940/1260/599/1145 unchanged);
  sprint ab 670 -> 710 (+40) and usquals ab 595 -> 635 (+40) —
  exactly one blocked spawn's worth of cheese each.
- Mechanism: the floor FIRED (floorBlocks 7–23 in the games where
  the bank dipped below 800) but the bank did not move — a blocked
  spawn only delays the spend by a few rounds; the cheese gets
  spent later anyway, and the r100 snapshot is dominated by
  transfers minus upkeep, not by spawn timing. Spawn discipline
  cannot hold the bank deep because the bank is not drained by
  spawning (ratCost ~30–50 x ~13 rats = ~500 of the ~1450 drop
  from r50 to r100) — it is drained by the army dying and the
  transfers stopping (transA 0 in GST ab). The floor treats a
  symptom (spending) of a disease (the field fight, item 1).
- REVERTED bit-for-bit to the bossbot3-b backup (-b3s5 build).
- ITEM 2 CLOSES as a no-op. Item 3 proceeds on the brief's second
  condition: the bank@r50 window IS usable (baseline bank@r50
  1238–2224 in all 10 games, all above the 800 trigger).
