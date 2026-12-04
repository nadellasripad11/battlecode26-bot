# Miner round 14 — set #2 mined (M32+M48+M37, 26/100)

Set verified firsthand from results-boss.csv (last 100 rows, ts 1704+1742, 0 BOGUS in the set):
lecture 9/10, example 10/10, benchbot 3/10, finalsbot 1/10 (Large ab W r245 kill held,
12th identical repeat), 3Mice 3/10, GST 0/20 (incl. phase-2 x10), SPAARK/sprint/usquals
0/10. All-time: 315/1370 = 23.0%. Replays preserved in mining/r14/replays/ (set2-*).
Curves/kings in mining/r14/*.txt (CurveDump --step 25, KingProbe --step 25).

## Q1 — Lecture Small ba L r1231: M37's tax, mechanism verified end to end

The tax is an early-economy threshold effect, amplified by the centroid-following king.

1. **Role-lock starves the early economy.** M37 locks ~6/16 rats until r150 (pickets
   myID%5==0 at the mid-map point, escorts myID%5==1 within 10 of the king). vs set #1's
   same game (W r558): transB lags r50 160 vs 220, r75 285 vs 435, r100 465 vs 575;
   babiesB stuck at 16 through r275 vs 19→22→24 in set #1.
2. **The bank never crosses the spawn threshold.** Spawn rule (RatKing.java:314-324):
   target 16 base, 22 above 2000 banked cheese, 32 above 2500, 42 above 3800. Set #2's
   bank peaks at 1990 @r100 — 10 cheese short of the 22-target — and never crosses 2000
   in the first 275 rounds. Set #1's bank crosses 2000 @r200 and grows to 2480. So the
   army never grows to the 24–29 mass that kills lecture's king by r558.
3. **The king follows the centroid into the trap field.** The M32 anchor is NOT a pin to
   spawn (RatKing.java:427-441): anchor = army centroid; the king walks toward it when
   >5 tiles away. M37's pickets/escorts shift the centroid, and king 4 drifts
   (25,5)→(21,1)→(12,2)→(2,2) by r375. Lecture has 25 rat traps down by r150; king 4
   takes 600→440→280→240→200 HP over r250–375 with nearestEnemy 10–20 tiles throughout
   (no adjacent biter — trap damage), and dies ~r610 with bank ~840: a DAMAGE death, not
   starvation. Set #1's king 4 stays at (23–25,5–7), HP 600 all game.
4. **After king 4 dies the game drags to a double-king grind.** A 3rd king (13308) forms
   ~r700–800; the bank collapses twice (1798→233 @r275–450; 687→0 @r875+); babiesB
   craters to 8–9 @r400–575. Both remaining kings die r1231 (bank 0–1). Lecture's king:
   HP 600→550 the whole game, never threatened (nearestEnemy ≥8.1 after r100) — in set #1
   our army camped it from r250 (nearestEnemy 2.0–2.8) and killed it by r558.

**The pickets DID fire as designed vs rushers** (so this is not a no-op): SPAARK Small ab
babies25@r100 = 12 vs M32's 2 (design's ≥6 bar met); survival +68/+62 (r197/r202 vs
r129/r140), GST Small +42/+63 (r255/r241 vs r192/r199). 0 wins flipped anywhere, and the
same roles cost the lecture game. M37's net on Small: +survival vs rushers, −1 lecture
game. Revert correct.

## Q2 — Meow ab W r601 vs r728: real, but NOT systematic (butterfly, not a lever)

- Both games byte-identical through r150; diverge r150–175 (transA 360 vs 420, kingsA
  18701 vs 19301) — exactly when M37's roles dissolve. **C19: M37 fires on Meow too:
  the area ≤900 gate covers Meow, not just Small.** Their bank collapses ~50 rounds
  earlier in the r601 game (12802@r400 → 2@r550 vs 14962@r450 → 62@r675); their king
  dies by damage at r601 (bank 26) vs r728 (bank 200).
- Not systematic: benchbot Meow ab r423→421 (−2), ba r907→847 (−60); 3Mice Meow ba
  points essentially identical, 89–11 → 88–12 (cat 720→650, PointsDump). Net on Meow
  across 4 games: 1 faster, 2 worse, 1 same. The r601 speedup is a real deterministic
  M37 effect (positional divergence at role-dissolve, chaotically amplified), not a
  reliable lever. Do not credit M37 with a Meow improvement.

## Q3 — Benchbot 3/10: the restored win is ZeroDay ab (gate-verified)

- PointsDump: set #2 ZeroDay ab W r2000, 81–19 MORE_POINTS (real win). Set #1 same
  matchup L r1297 RATKING_DESTROYED — and note points were 61–39 in OUR favor at death:
  we were ahead on points and still lost the king. Dropping M50+M51 restored the M48
  win exactly (M48 set: W r2000).
- Controls: benchbot Medium ab r1066 IDENTICAL across M48 / set #1 / set #2 (M50's trigger
  never fires there — confirms r11); ZeroDay ba r595 identical in set #1 and set #2.
- **C20: M59 (drop M51, keep M50) is answered by the sets and closed.** The r625
  boundary firing is M50's alone (r12 proved M50 fired at dist²=4 while M48 didn't);
  keeping M50 keeps the −1. Drop-both is the fix, and it is already in the clean
  M32+M48 src. No M59 screen needed.

## Q4 — Is there an untried lever? Exhausted for additive variants; two structural shots left

What a new mechanism would have to change (all three are the same wall from different
sides): (1) local numbers at the r100–125 trade, 5v16 → parity, WITHOUT breaking the
kill coordination (every release/focus variant breaks it: M38/M46/M49/M69/M64/M31);
(2) the BUILD_KING pin's opportunity cost (11–12 of 16 rats not fighting); (3) their
king's reachability (screened by 16–24 rats; M66's hunters die in the mass, M67's one
trap trigger is 50 of 600 HP).

Untested backlog (not dead, but weak priors — see IDEAS.md round-14 section):
- **M60 early second king** (diagnostic-first): the diagnostic is still open — why does
  no 2nd king form in the ZeroDay ab loss despite bank 2550 @r425 (gate is 1550,
  RatKing.java:214)? But as a WIN mechanism its prior is now poor: a 2nd king formed
  at r125 in the lecture LOSS (and a 3rd ~r700). Formation correlates with winning
  (high bank), it does not cause it.
- **M63 poverty-trap release** (design exists): spawn target 16 + reserve 60 when
  army<12 & bank<600 & r≥250. Attacks the post-collapse rebuild phase — the one phase
  no dead idea addressed. Round gate ≥250 keeps the finalsbot r245 kill byte-identical.
  Screen GST Medium ab/ba + benchbot ZeroDay ab.
- **M15 aimed spawns** (untested, cheap): marginal — ours already spawns toward the
  nearest mine/enemy; gain unclear, no data.

Genuinely NEW structural candidates (designs in design/m71-design.md, design/m72-design.md):
- **M71 king-advance with the formation.** Once army ≥16 and bank >2000, the king
  ADVANCES with the ring toward the enemy king: the 600-HP king becomes the tank, and
  the BUILD_KING pin rides with it (pinned rats arrive WITH the king instead of staying
  home). Differs from M34 (flee), M40 (king alone to a mine), M66 (rats hunt, king
  stays). Falsify on GST Medium ab/ba: king dead before r200, or finalsbot kill lost.
  Prior: LOW — a king that advances dies (finalsbot's did), but ours advances WITH
  16 rats + traps, which is untested.
- **M72 refuse-the-trade turtle (inverse of M69).** At first contact (~r31) ALL rats
  retreat to the king and hold the fort until r150–200, conceding the field. The field
  trade is lost 5v16 every time; the fort is the only geometry where we win. Falsify
  on GST Medium: bank collapses before r200, or the king dies in the fort. Prior: LOW
  — GST banks the free field, forms a 2nd king, starves us — but falsifiable in 2 games
  and it closes the "did we try not fighting?" question.

**Verdict:** the additive queue is truly exhausted — 5 attack ideas, 6 guard variants, and
every micro/tier/economy lever are dead with data. The remaining shots are M71, M72, and
M63, in that order. If all three die, the lever is a full rewrite of the force-allocation
architecture (the pin itself), not another idea inside this framework.
