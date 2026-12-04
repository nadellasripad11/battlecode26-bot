# Miner round 9 — M32+M43+M45 set mined (task 1 done; screens + final set pending)

**Set:** M32+M43+M45, 24/100 (ts 1332 phase-1 + 1336 x10 GST repeats). results-boss.csv 1069 rows / 1065 real / 232 real wins = 21.8%. Per-opponent: example 10/10, lecture 10/10, benchbot 2/10, 3Mice (v_1_18) 2/10, GST/SPAARK/sprint/usquals/finalsbot 0/10. Sources: mining/r9-set100/ (manifest, 90 curves, kings+carry for 5 key games).

## 1. Round-8 diagnosis CONFIRMED in-set (finalsbot Large ab, L r362)
- Enemy king HP 600 in EVERY row r1–r362. Advanced (44,26)→(30,20) by r75, camped (23–35,19–23), bank 228@r100 → 1503@r225, 469 at end. It came within 2 tiles and lived.
- Our king anchored (15,33), drifted late to (13,26); HP 600 until r325, bank 470@r200 → 0@r362; allies25 9–11 through r300, 2 by r350. King died alone, bank 0.
- Set file is byte-identical in size to the --m43m45 screen file (212059) — screen game IS the set game (determinism). Same shape as round 8's screen mine.
- Curve: our babies 16@r125 → 15@150 → 11@175 → 8@200 → 1@350; trans 240@r125 → 655@325 (stalls); enemy babies 29@r125 → 33, trans 565@r125 → 3680.

## 2. r125 predictor HOLDS on this set (phase-1, 90 games)
- babies@r125 ≤15: 1/27 wins (4%)
- babies@r125 =16: 15/54 wins (28%)
- babies@r125 ≥17: 8/9 wins (89%)
- vs M32 set (round 7): 1/26, 18/55 (33%), 8/9. The ≥17 bucket is INTACT — unlike the full M46/M47 stack (12/17 = 71%). M43+M45 does not waste a ≥17 army; it thins the marginal =16 cluster. The 3 lost M32 wins sat at =16 (benchbot Medium ab 16, ZeroDay ba 16, finalsbot Large ab 16) and ≤15 (benchbot Large ab 14).

## 3. Benchbot ZeroDay ab annotation VERIFIED sound
- Fresh PointsDump: 89–11 on points, decided_by_points=true, kingsA 37631, cheeseA 30896, catA 580. Win counts.
- Gate cheese leg: benchbot babiesB 20@r25, transB 0@r100 AND 0@r200 — first delivery after r200. Gate FAILs on the cheese leg only. Benchbot transferred 12,668 total by r2000. Annotation in results-boss.csv is accurate.

## 4. The 3 lost M32 wins + 1 gained (in-set numbers)
- benchbot Medium ab: babies 16@r125, bank 8901@r125 → dead r679 (M32 W r1314), babies 2 at end.
- benchbot Large ab: babies 14@r125, bank 4651@r125 → dead r456 (M32 W r994), babies 0 at end.
- benchbot ZeroDay ba: OUR babies 16@r125, trans 335@r125 → 1708@r497, bank 13151@r125 → 10@r497, babies 0 at end; benchbot trans 0@r125 → 3400@r497 — out-delivered late, not a frozen start. (M32 W r2000pts.)
- GAINED benchbot ZeroDay ab: delivery NOT frozen — carriedA 140–1475 raw throughout, transA 1225@r200, 2000-round points win.
- 3Mice ZeroDay wins reproduced: ab babies 17@r125, cat 90→1700; ba babies 16@r125, cat 0→390. M43/M45 don't touch the cat/points path.

## 5. Verdict
M43+M45 net −3, do not stack, do not re-test. Pure M32 (27/100) remains the best build. Final-set candidate stays {M32, M32+M48, M32+M48+M49} per round-8 plan.

## 6. Status (08:42 EST)
M48/M49 screens NOT yet landed: results-boss.csv still 1069 rows, no round-8 WORKLOG entry, 0 sim processes. Builder ran a --m32check verify (finalsbot Large, 13:41 UTC, same size as the M32 kill file) — pure M32 base confirmed before M48 work. Standing by to mine M48/M49 screens (lecture Small ba + finalsbot Large ab) and the final 100-set when they land.
