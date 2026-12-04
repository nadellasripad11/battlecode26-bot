# Miner round 16 (2026-12-04 ~14:48–15:10 EST) — set #3 mined (M76, 11/100)

## Set #3 recap (verified firsthand from results-boss.csv last 100 rows, ts 20261204-1941)
- **11/100 — REGRESSION by 16 vs M32+M48's 27/100.** lecture 7/10 (was 10/10), example 4/10 (was 10/10), benchbot 0/10 (was 3/10), finalsbot 0/10 (kill lost, as expected), 3Mice 0/10 (was 3/10), GST 0/20, SPAARK/sprint/usquals 0/10. All-time 326/1470 = 22.2%.
- Phase-2 GST x10 exactly reproduces phase 1 (Medium r777/r880 = the screen rounds) — determinism, no new info (C12 again).
- Every loss is king destruction except one: GST ZeroDay ba L r194 on POINTS (see C25).
- Fastest loss: benchbot Small ba L r101 — too fast for starvation (bank 2488 at 2/round lasts ~1200 rounds), so that one is damage, not starvation; no replay survived to confirm the mechanism. The ring's passivity lets benchbot kill the king outright on Small.

## Q1 — Why +499/+595 survival bought ZERO wins (builder's diagnosis CONFIRMED and sharpened)
Builder: "ring stations starve the economy — rats sit near the king instead of collecting." The data says worse than that: **the ring collects NOTHING AT ALL.**
- **transA = 0 for the entire game:** GST Medium ab (777 rounds), ba (880), 3Mice Medium ab (770); 3Mice ZeroDay ab delivered 20 cheese in 1030 rounds (one delivery); finalsbot Large ab 20 until r350, then 80. Set #3's probed games: our total deliveries ≈ 0.
- **Mechanism (BabyProbe r125, GST Medium ab, mining/r16/r16-gst-medium-ab-babies125.txt):** all 16 babies sit in a 6×5 box around the king (x 28–34, y 39–44). The ring station is 2–3 tiles from the king; mines are far away; nothing is visible from the station, so the "nearest-cheese priority" never fires — rats idle at the station forever. The design's claim that nearest-cheese priority is "unchanged" is true but vacuous: it only fires on visible cheese, and at the station there is none.
- **The bank is a pure countdown.** King upkeep is **2 cheese/round** (engine 1.2.6 measured: bank falls exactly −50/25 rounds from r150 onward, KingProbe; spec says 3, food says 2 — the engine says 2). Opening 2488 buys ~700–880 rounds of life and nothing else; at bank 0 the king loses 10 HP/round. M76 ab: bank 0 ≈ r720 → king dies r777 (57 rounds ≈ 570 HP at 10/round — EXACT). ba: dies r880. 3Mice Medium ab: bank 0 @r725 → dies r770. Our king's HP is flat 570 from r100 to the end (only 30 damage ever, from the early clash) — a **pure starvation death, zero combat after r100**.
- **GST's economy compounds unopposed:** transB 0→10210, babies 16→49, bank ~1980 flat; 3Mice's bank explodes to 6275. The survival gain is just a longer starvation clock: GST doesn't need to kill the king — it waits.
- **The early clash still happens, then nothing.** GST's king comes to 4.5 tiles at r100, takes 40 damage (600→560), retreats to 12–16 tiles and never returns. After r125 there is NO combat: our HP flat, their HP flat, both armies alive, enemies25 up to 35 near our king but never biting. **The ring didn't change the trade — it AVOIDED it entirely.**
- **finalsbot Large ab (L r561):** our king took 72 damage by r350 (600→528), bank burn accelerates late (allies25 16→12 by r475 — rats dying late, respawn costs). Finalsbot formed THREE kings by r325; their king never came within kill range (stays (23,21)/(33,25), 20+ tiles from our king) while their mass grows to 39–40 babies. The kill is lost because their king stays home with a mass — the exact shape M76 can't touch.
- **The example losses are the same mechanism in its purest form (C24):** example never spawns babies, so the only way to lose is our own king starving. Set #3: wins Small A r1310, Small B r1253, Meow A/B r1310; losses Medium A r1062, B r1005, Large A r661, B r1032, ZeroDay A r658, B r1235.

## Q2 — r125 predictor and the trade window
- **C23: the raw r125 predictor is INVALIDATED as a standalone signal.** M76 GST Medium ab/ba: babies@r125 = 16 (the predictor's "31% wins" leg) — and the set went 0/100 with those armies. The count is right; the STATE is wrong (idle, trans=0). **Refined predictor: babies@r125 ≥ 16 AND trans@r125 > 0.** M32's winning games had trans@r125 110–280; M76's probed games had trans@r125 = 0 (finalsbot: 20, from a single r50 delivery, then flat). Use the two-leg version or don't use it.
- **The trade window:** M32 — babies 15@r100 → 7@r125, intermingled mid-map, our rats dying (HP 6, 20 at r125). M76 — babies 16@r100 → 16@r125, all within 3 tiles of the king, GST babies foraging elsewhere; the only contact is the early clash (our rats HP 2–100 at r125, GST king 560). Post-r125, GST's king is guarded by **25–42 allies within 25 tiles for the rest of the game** (KingProbe) — the screen does NOT disperse after the trade. That kills the "hunt after the trade" idea (M81 demoted below).
- GST's 2nd king forms ~r175 at (34,24) — on OUR side of the map, 17 tiles from our king — and is never threatened (HP 600 flat). Their 2nd king is the mass engine (babies 16→25 at formation, →49 by r700).

## Q3 — ranked COMBAT ideas only (M78+)
Context: builder round 15 is screening M77 (time-boxed ring r25–125). Sripad 14:28: combat/attack only; M75 on hold. Deadline 5pm: one screen + one set max after M77.

Spec facts that set the ranking (research notes + measured):
- **Bite = 10 dmg base** (+ceil(log X) if you spend X cheese). M74's 16-rat rush did 46 dmg in 50 rounds ≈ 5 bites landed — the binding constraint is **ADJACENCY DURATION, not damage per bite**. A full 8-adjacent cage = 80 dmg/round → a 600-HP king dies in ~8 rounds of full adjacency. That is the quantitative case for M78.
- **Rat trap = 5 cheese, 50 dmg + 20 move-CD stun**, trigger radius √2. Cheap; the stun is worth as much as the damage (a stunned king can't retreat).
- Kings are 3×3: 12+ adjacent tiles, so a cage needs ~10–12 rats to seal.
- food's micro: ratnap highest-HP enemy / throw at enemies; boosted bites only to finish (always-boost dropped as meaningless). Throw: carried rat flies 2 tiles/turn × 4 turns, 5·(4−time) HP on hit; a thrown rat hitting a cat is eaten.

### 1. M78 king-cage (surround + bite-and-hold at the fort) — FIRST
When an enemy king is within ~6 tiles of our king (the r75–125 window where GST's king actually came to 4.5 tiles), all nearby rats converge to fill the king's adjacent ring and STAY (no chasing babies, no retreating); every adjacent rat bites every round. Fixes the measured 40-damage ceiling (4 bites in 50 rounds → up to 80/round). Preserves the stay-home kill: it only fires when the enemy king is already at the fort — the finalsbot kill shape. Falsifier (GST Medium ab/ba): enemy king HP < 400 by r200 OR death rounds +100 vs M32+M48 baseline (r275/r305); finalsbot Large ab kill must hold W r245. Risk: the cage pulls rats off babies → the screen gets through; and if the king retreats, the cage must NOT follow (that's M64/M66's death — cage is fort-anchored, release when the king leaves 10 tiles).

### 2. M79 ratnap-and-throw screen-clearing — SECOND
When our rat is adjacent to an enemy baby that is screening the enemy king (or screening our fort), ratnap it (pick it up) and throw it away from the king / into a wall (5–15 dmg on hit) — opens a bite lane for the cage and clears GST rats off our fort. Attacks REACH, the binding constraint (M66/M69/M74 all died in the screen). Uses a mechanic our bot never touches (throw/ratnap). Falsifier: ≥1 rat within 5 tiles of GST's king by r200 AND king HP < 500 by r200; kill must hold. Risk: bytecode (ratnap/throw decisions every rat-turn); thrown rats can't be attacked while flying.

### 3. M80 fort-edge trap ring (dense, king-anchored) — THIRD
Rat traps (5 cheese) in a dense ring at 5–10 tiles from our king + rats hold the edge so the king steps onto traps while caged rats bite. Each trigger 50 dmg + 20-CD stun (stun stops the retreat). M67's one trigger says the ceiling is placement, not damage — the ring must be where the king actually walks (the r75–125 contact zone, measured). Cheap, can't break the kill (traps already live in the fort). Falsifier: ≥3 trap triggers in the GST screen games OR death rounds +50. Lower than M78/M79 because traps alone never finished a king (M67: 50 dmg total).

### DEMOTED — M81 post-trade king-hunt (send surplus after r150)
KingProbe kills it: GST's king is guarded by 25–42 allies within 25 tiles for the whole game post-r125; the screen never disperses. Hunters would die in the mass like M66/M69/M74. Do not build.

### DEMOTED — M82 late king push (r300+, M76's untested nomadic half)
No fuel: the bank is 0 by r300 in every losing shape (M76: 0 at r325; M32: 35 at r200). A push needs a bank; there is none. Do not build.

### DEMOTED — M83 cat-damage farming
Cats are 50% of coop points and GST farms them (8000 dmg by r194 on ZeroDay) while we score 0 — BUT dealing cat damage accelerates the cats' deaths, and when the last cat dies the game ends on points (C25). We're behind on the cheese leg (3350–0) in every such game, so an early end locks in a loss. Do not build; the correct response is to keep the game alive by winning the trade, not to feed the early end.

### Already dead, do not rebuild
M70/M70b (2nd king never forms), M30 (GST micro port — micro isn't the constraint), M64 (frozen rally), M66/M69/M74 (attack-first family), M65 (cats can't pounce a king), M31 (heard counts aren't local).

## New corrections
- **C23 — r125 predictor needs a delivery leg.** babies@r125 alone is invalidated (M76: 16@r125, 0 wins). Use babies@r125 ≥ 16 AND trans@r125 > 0.
- **C24 — vs example, the game is a starvation race.** Their king's death round is build-independent (Medium A r1310 in sets #1, #2 AND #3; ZeroDay ~1304–1310); the variable is purely whether OUR king survives past ~r1310. M32: 10/10 survived. M76: 6/10 died first (r658–r1235).
- **C25 — ZeroDay early points-end = cat deaths.** GST ZeroDay ba ended r194 on points (87–13) with all kings alive at full HP and healthy banks (GST 1996, ours 1612). Final Turn: cats at −60 HP (dead) and 10 HP. Spec: all cats dead in coop → game ends, points decide (the last cat's death in r194 is the only game-end condition that fits). All four sub-2000 points-ends in 1474 rows are on ZeroDay. GST farms the cat leg (8000 dmg by r194; ours 0). (The CSV carries this row twice — a duplicate; count once.)

## What M77 must show (builder round 15, in flight)
Ring only r25–r125, then M32 foraging. Pass bar (VERSIONS): GST death rounds ≥ baseline r275/r305 AND bank@r200 not collapsed AND kill held AND benchbot win held. The r16 evidence says the release at r125 is the whole bet: if the army doesn't resume collecting within ~25 rounds of release (trans@r150 > 0), M77 is M76 with a later clock.

## Files
- mining/r16/r16-set3-rows.csv — set #3, last 100 rows of results-boss.csv
- mining/r16/r16-gst-medium-curves.txt — CurveDump, GST Medium ab/ba screen + revert + x10
- mining/r16/r16-gst-medium-ab-king.txt — KingProbe, GST Medium ab screen + revert
- mining/r16/r16-gst-medium-ab-babies125.txt — BabyProbe r125, GST Medium ab screen + revert
- mining/r16/r16-3mice-curves.txt — CurveDump, 3Mice Medium/ZeroDay/Large ab (set #3)
- mining/r16/r16-finalsbot-large-curves.txt + r16-finalsbot-large-m76-king.txt — finalsbot Large ab screen + revert
- mining/r16/r16-gst-zeroday-curves.txt + r16-gst-zeroday-ba-king.txt + r16-gst-zeroday-ba-babies194.txt + r16-points.txt — the r194 points-end evidence
