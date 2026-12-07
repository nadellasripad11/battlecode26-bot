
## Muse's own ideas (2026-12-03 ~20:53 EST — unfiltered, including delusional ones)

Sripad: make your own ideas even if delusional. Each has a test. Builder: test these on small screens (a few games vs the relevant winner/map) — keep what wins, evidence over plausibility.

1. **King-as-bait trap** — Our king looks weak/alone on purpose to bait the enemy king-rush (SPAARK babies hunt visible kings) into a pre-laid trap field + dirt walls + hidden mass. Turn "king dies alone" into "king is the bait." Test: SPAARK on DefaultMedium, measure king deaths + trap triggers.
2. **Cat herding** — Cats are half the coop points score. Stop avoiding them: shepherd cats into the enemy's rats with our rats, and park our army so cats path through the enemy. Test: cat damage share in points.csv after a game — if our share jumps, it works.
3. **Points snipe / marathon bot** — Don't fight at all. Turtle, keep every king alive, max cheese transferred, farm cat damage. Win 51-49 on points at round 2000. We already won both ZeroDay games on points — build a bot designed to survive to r2000 every game. Test: full games vs benchbot, count r2000 finishes + points.
4. **Backstab flip (WILD)** — Backstab weights living kings 0.5 (vs 0.3 coop). If we lead on kings, deliberately bite one enemy rat early to flip scoring to backstab. If we trail on kings, never bite/grab anything — stay coop where cat damage counts 0.5. (Caveat: 8 points games had early bites yet scored coop, so the flip may not work as specced — test whether a deliberate early bite changes anything.)
5. **Cheese denial / scorched earth** — Grab ALL cheese in the first 100 rounds, even past our needs, so the enemy starves on upkeep. v5 proved extra cheese is unusable for us — but denial hurts THEM. Test: enemy cheese curve vs baseline.
6. **Trap carpet** — Pre-lay rat traps across the whole midfield before first contact instead of dropping them while retreating. Test: enemy rat deaths to traps in the first 300 rounds.
7. **Synchronized all-in at r1500** — Whole army flips to attack the enemy king at the same round, full mass at once, instead of trickling in. Test: king deaths inflicted r1500-1700 vs baseline.
8. **Focus fire** — Every rat in range attacks the SAME enemy rat (lowest HP) instead of each attacking nearest. Kill 1 rat per round instead of wounding 5. Test: enemy army size curve.
9. **Decoy second king (WILD)** — Spawn the second king early and send it FORWARD as a decoy while the real king hides and farms. Enemy wastes its rush on the decoy. Test: which king the enemy focuses first.
10. **Cat bomb (WILD)** — Herd a cat onto the enemy king. If cats damage kings, that's a free siege engine. Test: does cat damage hit kings at all? One game vs benchbot, watch the king HP near cats.

---

## Mined ideas (replay + points.csv + winners' repos — evidence first, 2026-12-03 ~21:00 EST)

Mined by the idea miner from loss-replay curves (CurveDump, /tmp/bc26/curve), a full
decomposition of all 55 of our points-decided games, and the winners' repos. Each idea
has the observation WITH NUMBERS. Cross-references to Sripad's 10 above where they overlap.

### Spec corrections found while mining (read first — they change Phase 3/6)

- **C1. The "kings" points component is NOT king HP. It is `numKings + 10 × globalCheese`.**
  Proven by decompiling `GameMaker$MatchMaker.addTeamInfo` (called from `GameWorld`):
  the kings value passed in is `getNumRatKings(team) + 10 * getCheese(team)`. Verified
  against replays: r1 `[24881,24881]` = 1 king + 2488 cheese; v8 ZeroDay final
  `[133842,8321]` = 133840+2 kings vs 8320+1. So the points "living kings" share (0.3
  weight) is ~99% a GLOBAL CHEESE share. Banking cheese wins points twice (kings
  share + tiebreak). Any late-game spending (spawn frenzy, 2nd king at r1900) directly
  spends points.
- **C2. Food's surplus spawn tiers (16/22/32/42 at 2000/2500/3800 cheese) were NEVER in
  our code.** They exist in food's `Globals.java`; our `RatKing.trySpawn` (v1/v2/v8) is
  `target = max(12, min(20, 10 + area/300))` — area-capped, no cheese scaling. The spec
  §4 Phase 3 says "count target stays food's surplus tiers" — wrong premise: Phase 3
  must ADD them, not keep them.
- **C3. Phase 1/2 gateways REGRESSED vs v8 (6-4): P1 4-6, P2 3-7.** P1: Medium 2-0,
  ZeroDay 2-0, Large 0-2 (was 2-0), Small 0-2, Meow 0-2. P2: Medium 2-0, ZeroDay 1-1
  (ba lost r974 king death), Large 0-2 (ba lost r1810 — survived 90% of the game and
  still lost), Small 0-2, Meow 0-2. Per the spec's phase rule a regressing phase gets
  reverted or fixed before proceeding. And bossbot vs SPAARK DefaultMedium lost BOTH
  at r246 (army 3 vs 16, cheese 38 vs 996) — the SAME shape as v8's r244 diag game.
  Phase 1's group fight has not moved the SPAARK-Medium outcome at all yet.

### M1. Cat-killer spawn type from round 1000 (3Mice) — the biggest lever in the data
- **Observation.** Our cat damage is 0 in 51 of our 55 points-decided games. 3Mice's
  cat damage (240–1630) is the ENTIRE margin in our ZeroDay points losses: v2 lost
  37–63 to 3Mice with components cat 0–50, kings 24–6, cheese 13–7 — with 3Mice at
  0 cat damage v2 wins 37–13. Same for v7 (36–64 → 36–14). Even lectureplayer's
  20 cat damage = 50 points and flipped a Meow game (61–39) we dominated on cheese
  (kings 79%, cheese 74%). The FIRST point of cat damage is worth up to 50 points
  when the enemy has 0. 3Mice's mechanism (verified in code): `shouldMakeCatKillers()`
  — spawn type 1 (`CatKillerController`) from r1000 in coop (1/3 of spawns), always
  from r1800 if cheese > 400. Their cat damage starts ~r1100 in the replay curve
  (0 through r1000, 1130 at r1100, 1630 at r2000). Our r1900 flip produced only
  30–50 damage in 100 rounds vs benchbot — too little, too late. The spec never
  mentions cat killers (it took "rally/exhaust/flank/dirt" from 3Mice); its Phase 6
  starts cat play at r1700, 700 rounds behind 3Mice.
- **Idea.** Port 3Mice's `shouldMakeCatKillers` + a `CatKillerController` (seek nearest
  known/squeaked cat, bite when adjacent, trap nearby): spawn type 1 from r1000 in
  coop (1/3 of spawns), always from r1800 if cheese > 400. Cheap variant in the same
  test: in micro, bite an adjacent cat when no enemy rat is within range instead of
  always avoiding cats (SPAARK does this — 150 cat damage by r246 vs bossbot).
- **Expected effect.** Our cat damage 0 → 500+ on ZeroDay; the 36–64 / 37–63 losses
  vs 3Mice flip to wins. Even matching half of 3Mice's output flips v2's game
  (53.9 vs 46.1).
- **Test.** bossbot vs 3Mice on ZeroDay, both sides; measure our cat damage at r2000
  + points. Also vs benchbot ZeroDay for the cat share. **Phase:** 6 (moved earlier)
  + 3 (spawn type).
### M2. Spawn target must scale with banked cheese (3Mice linear / food tiers)
- **Observation.** Our army is pinned at 16 in EVERY long game: v8's ZeroDay win
  (93–7 on points) has babies = 16 at every sample r200–r2000 despite global cheese
  13000+. 3Mice on the same map fields 56 rats at r2000 (cheese 9608). Their rule
  (verified): `targetMiceCount = 8 + globalCheese / 200` — 56 rats at exactly 9600
  cheese. Food's tiers are 16/22/32/42 at 2000/2500/3800. Our rule is the area cap
  (see C2). Army size drives income: 3Mice transferred 21310 cheese vs our 2630 on
  ZeroDay (8×), and cat encounters (M1 needs rats to spare).
- **Idea.** Replace the area-capped target with food's tiers (16/22/32/42 — spec's
  numbers, already blessed) OR 3Mice's linear rule. Test both if cheap; tiers first
  (bounded, less starvation risk). Keep the cheese < 600 → 8 minimum and the
  Sustain reserve so the king never starves.
- **Expected effect.** Army 16 → 30+ on ZeroDay; transferred cheese 2–3×; second-king
  races become winnable (more rats to spare 7).
- **Test.** bossbot vs benchbot ZeroDay; measure army at r500/r1000/r2000 + transferred
  cheese. **Phase:** 3 (this is the correction to C2).
### M3. Single-cheese shuttle — return on ANY raw cheese (3Mice)
- **Observation.** On ZeroDay our transferred cheese is 0 until ~r300 (first delivery);
  3Mice has 1185 banked by r200. Same map, same movement speeds — the difference is
  return policy, verified in code: 3Mice returns the moment `rawCheese > 0`
  (`locateCheese`/`pickupCheese` both flip to `returnCheese` on any pickup); we wait
  for raw ≥ 40 (`BabyRat.java:122`). Side costs of waiting: carrying slows rats (CD
  multiplier 0.01×raw — a 40-carrier moves 40% slower) and death drops the carried
  cheese (a killed 40-carrier feeds the enemy 40). The spec rejected the shuttle
  ("no evidence") — the replay data is the evidence. Food's version is conditional
  (return with any cheese only when global cheese is critical) — the shuttle is the
  stronger form.
- **Idea.** Return on raw > 0 when (a) round < 500 (early game), or (b) the mine is
  far from the king. After the early game, revert to the 40-return (or keep the
  shuttle if the test says so).
- **Expected effect.** First delivery ~r300 → ~r50–100; r200 transferred 0 → 500+;
  faster army growth (feeds M2); fewer 40-cheese deaths feeding the enemy.
- **Test.** bossbot vs 3Mice ZeroDay; measure transferred cheese at r200/r500 + army
  at r500. **Phase:** 3 (economy) / BabyRat state rule.
### M4. Bank-cheese points mode + gate the r1950 spawn frenzy (follows from C1)
- **Observation.** Because the kings share is 10× global cheese (C1), spending cheese
  late spends points. Quantified: when cheese is close (1000 vs 1000), spending 600
  costs ~21% kings share ≈ 6 points; when cheese-dominant (13000 vs 800) it costs
  ~0.06 points. The spec's Phase 6 r1950 frenzy ("spawn regardless of count when
  cheese ≥ 600") is safe only in the dominant case. Related: v9 LOST a DefaultLarge
  points game to benchbot 58–42 despite 82.6% kings share and 75.7% cheese share —
  because benchbot's 200 cat damage took the 0.5 component (47.6 pts vs our 2.4).
  Points games are won on cat + banked cheese, not on extra rats.
- **Idea.** (a) Points mode: if r > 1500, both kings alive, and we're ahead on cheese,
  STOP spawning except cat-killers, bank everything, farm cats. (b) Gate the r1950
  frenzy on kings share > 80% (compute it live from the shared-array estimate);
  otherwise bank.
- **Expected effect.** Points in games we already win 46 → 60+; fewer 58–42 style
  losses; the bank also funds a late second king if the enemy king becomes killable.
- **Test.** bossbot vs benchbot ZeroDay + DefaultLarge points games; measure final
  global cheese + points. **Phase:** 6.
### M5. Win the r75–125 early clash — the loser of the clash loses the game
- **Observation (v9 vs sprint2bot, DefaultSmall, corrected for C1).** Both teams burn
  ~600 cheese r75–100 (metric 13051→6151 ours, 13481→8031 sprint — that is cheese
  spent on mass replacements, not king HP). Then the armies diverge: ours 15→9
  r100–125 while sprint holds 15; our income then FLATLINES (transferred 175, stuck
  r150–200) while sprint's grows 395→615; our cheese 330→100, theirs rebuilds
  245→375. Army collapse → income death → cheese death → king death (r210). Same
  shape on Medium (v8 diag: income flat at 325 for 50 rounds r150–200) and in
  bossbot's DefaultLarge loss (army 20→13→7→5→0 r250–480, cheese 1110→310→~0).
  The clash is decided by r125; everything after is the spiral.
- **Idea.** (a) Focus fire — Sripad's idea #8, evidence supports it: every rat in
  range attacks the SAME lowest-HP enemy rat via the shared squeaked target, so the
  clash kills one enemy rat per round instead of wounding five. (b) Forager reserve:
  4–6 rats that NEVER fight (no attack pull, flee from enemies) so income never hits
  zero — if income never dies, cheese rebuilds and the king survives. (c) Do not
  spend the bank replacing rats DURING the clash; hold cheese, fight at parity, then
  reinforce the survivor mass.
- **Expected effect.** Army at r150 stays ≥ 13 on Small (vs 8–9); no 50-round income
  flatlines; tight-map losses turn into r2000 points games (where M1/M4 win them).
- **Test.** bossbot vs sprint2bot + SPAARK on DefaultSmall; measure babies at
  r100/125/150 + transferred cheese at r200. **Phase:** 1 (focus fire) + 3 (reserve).
### M6. Diagnose the r1810 DefaultLarge-ba loss (P2 gateway) before Phase 3
- **Observation.** P2 gateway, Large-ba: bossbot survived to r1810 and STILL lost by
  king death. Every other bossbot loss is r217–988. A 1810-round loss means the
  late-game king defense fails even in long games — different from the early bleed.
  The replay is `matches/bossbot-vs-benchbot-on-DefaultLarge-ba.bc26` (and
  `benchbot-vs-bossbot-on-DefaultLarge-ba.bc26` — check which file holds the ba game).
- **Idea.** Curve that replay (rounds 1400–1810, step 25): army, cheese, cat damage.
  Find what breaks late — king HP race, second-king failure, or a late mass that the
  group fight mishandles. If it's a second-king failure, it strengthens Phase 3's
  emergency trigger (king HP < 100 / r > 1900).
- **Expected effect.** One diagnosed late-game failure mode → one targeted fix.
- **Test.** Curve analysis first (no games needed); then a targeted replay test.
  **Phase:** diagnostic for 3/6.

### Merged priority — test in this order (cheapest + highest-evidence first)
1. **M1 cat killers from r1000** (flips points losses outright; one spawn-type rule).
2. **M2 cheese-scaled spawn target** (unpins the 16-rat cap; one formula).
3. **M5 focus fire + forager reserve** (wins the early clash that decides tight maps).
4. **M3 single-cheese shuttle early** (250-round-earlier income; one state rule).
5. **M4 bank-cheese points mode** (stops spending points late; one gate).
6. **M6 diagnose the r1810 loss** (analysis only, no build cost).
Sripad's #8 (focus fire) = M5a; #2 (cat herding) is the manual version of M1 — test
M1's dedicated killers first, herding second; #3 (marathon/points snipe) is M4
expanded — test M4's gate first, the full turtle second.

---
## ROUND 2 — winners screen mining (2026-12-03 ~21:10 EST)
Screen: bossbot 0–12 vs winners, all DefaultMedium, all king deaths, r210–467. First contact r21–29 in every game. Curves via rebuilt CurveDump (/tmp/bc26/curve/CurveDump.java — step 25; Round vectors teamCheeseTransferred/teamAliveRatKings/teamAliveBabyRats/teamCatDamage/teamRatTrapCount/teamCatTrapCount/teamDirtAmounts). Kings metric = numKings + 10×globalCheese (C1); numKings = metric mod 10.

### M7. DIAGNOSED — the r1810 DefaultLarge-ba loss (M6 closed): won the economy 4.6×, lost both kings in ~20 rounds
- **Observation (curve, step 25, `benchbot-vs-bossbot-on-DefaultLarge-ba.bc26`; A=benchbot, B=bossbot).** Bossbot transferred 15,403 cheese vs benchbot 3,340; held 2 kings r375–r1775 (metric %10 = 2); army pinned at 20 the whole game (P2 area cap); laid 24 rat traps; banked 3,755 global cheese at r1800. Then: 2nd king died between r1775 (metric 43,912 = 2 kings) and r1800 (37,551 = 1 king), last king died r1810 — with **18 babies alive** at r1800 vs benchbot's 12 babies, 153 cheese, 1 king. Benchbot's bank hit 18 cheese at r1525 and 3 at r1550 and its king still lived. Early dip too: bossbot babies 16→11 r125–175 before recovering to 20.
- **Idea.** (a) Fortress mode after r1500: recall the army to the kings and cluster the kings together — the army existed, it just wasn't WITH the kings when the mass arrived. (b) Late 3rd king: `manageFormation` caps maxKings at 2 after r1200 — with a 3,755 bank no 3rd king could form; raise the late cap to 3 on Large maps when bank > 3,000 (engine max is 5; GST caps 2 small / 3 large). (c) Retest this exact game with current code first — M2 tiers (32 rats at cheese > 2,500) may already change it.
- **Expected effect.** The r1810 shape (rich + 2 kings + 20 rats, still loses) disappears; late games become r2000 points games where M1/M4 win.
- **Test.** Re-run Large-ba with current code; then fortress mode on/off; measure babies within 10 tiles of a king at r1700–1800 + king deaths. **Phase:** 3 (formation cap) + 6 (fortress recall).
### M8. The screen, unified: 0–12, cat damage 0 in 11/12, economy 2–4× weaker on Medium
- **Observation (PointsDump finals, all 12 screen games).** Bossbot cheese transferred: 40, 90, 240, 500, 560, 620, 700, 720, 925, 1105, 1240, 1445. Winners: 2,050–3,345. Bossbot cat damage: **0 in 11 of 12** (10 in the sprint r441 game). Winners' cat damage: SPAARK 820/650, GST 580/140, finalsbot 290/230, sprint2bot 140/210, usqualsbot 110/140, 3Mice 40/50. Fastest kills: GST r210 (bossbot transferred 40 cheese all game, army 16→0 by r175) and r277 (90 cheese). Slowest: SPAARK r467, 3Mice r453. Every loss is a king death, never points.
- **Idea.** This is one failure with three faces — early clash lost (M5), economy never starts on Medium, and zero cat fighting. The fixes are M5 (clash), M2 (army scaling, already in code — retest), and M11 (attack cats). No new diagnosis needed: track these three numbers per screen game (babies at r125, transferred at r200, cat damage at end) as the screen scorecard.
- **Expected effect.** A screen game is "competitive" when babies r125 ≥ 13, transferred r200 ≥ 800, cat damage > 0 — none of the 12 hit all three.
- **Test.** Scorecard on every future screen game. **Phase:** diagnostic.
### M9. GST spawn scaling: no army target at all — cheese-gated, uncapped, even rounds, aimed spawns
- **Observation (opponents/gst/src/Version41/RatKingBehaviors/RKHeadquarter.java + RatKing.java constants).** GST has NO target count. It spawns when cheese ≥ 80 AND (ratCost ≤ 36/40 OR inDistress OR cheese ≥ 2,000 after r100 OR cheese ≥ 667 after r1900), on EVEN rounds only. Spawn direction = center bias + mine bias after r150, so new rats go where the fight/mines are. King formation is ratCost-driven: chief rat forms a 2nd king when ratCost > threshold × (1.8 + (n−1)/3) ≈ 65+ — i.e. when the army is big enough that marginal rats are expensive, convert to a king. RKFlee also spawns while fleeing. maxRatKings 2 (map ≤ 2,500 tiles) / 3. Result in the r210 game: GST babies 16→25 by r200 while bossbot's went 16→0.
- **Idea.** (a) Drop bossbot's 42 cap: above 2,000 cheese, spawn whenever affordable regardless of count — the bank IS the cap (M2's tiers already do 16/22/32/42; remove the ceiling). (b) Copy the ratCost-driven formation trigger as a 4th formation trigger (army big → king, not just cheese big → king). (c) Copy even-round spawn pacing only if bytecode pressure shows up — skip otherwise.
- **Expected effect.** Army keeps growing with the bank past 42 on ZeroDay/Large; 2nd king forms on army size, not just cheese.
- **Test.** bossbot vs benchbot ZeroDay + GST Medium; measure babies at r500/r1000/r2000 + 2nd-king round. **Phase:** 3.
### M10. SPAARK's flee package: trap + dirt toward the threat, twice per turn — we drop a trap once, no dirt
- **Observation (opponents/spaark/src/SPAARK/RatKing.java flee() + BabyRatMicro.trapScore + Motion.java).** SPAARK's king, while fleeing an enemy (>1 enemy within flee distance), drops a RAT TRAP + DIRT at the tile 2 steps toward the enemy — TWICE per turn (before and after moving away). Fleeing a cat: CAT TRAP + DIRT toward the cat, twice, with a placedCatTraps counter. Rats place traps inside the micro scorer (trapScore: caps rat < 25, cat < 10, pre-backstab) and REMOVE dirt from their path while moving (Motion lines ~1246–1259, 1270–1313) — dirt is cleared for mobility, placed for defense. Bossbot's king: one trap via placeTrap2Out on kite, NO dirt, and nothing at all when fleeing a cat. Bossbot's rats: trap carpet pre-lay only (r<150, cap 8, KEPT) — no micro-scored trap placement, no dirt clearing in Nav (only one removeDirt at Nav.java:249).
- **Idea.** (a) King flee: trap + dirt toward the threat, before AND after the flee move; cat-trap + dirt toward a closing cat. (b) Rats: clear dirt on the path tile when blocked (SPAARK Motion pattern). (c) Micro-scored trap placement for rats is lower priority — test (a)+(b) first.
- **Expected effect.** Fleeing buys 1–2 extra rounds per encounter and leaves a trapped/dirted tile the enemy mass must cross; king survival r250 → r350+ on Medium screens.
- **Test.** bossbot vs SPAARK Medium; measure king death round + traps/dirt placed while fleeing. **Phase:** 1 (king flee) + 5 (dirt clearing).
### M11. Rats must ATTACK cats, not flee them — cat-flee scatters the army mid-fight
- **Observation (code + 12 screen games).** Bossbot Micro.java scores squares only to AVOID cats until r1900 ("stay out of the path and pounce range"); BabyRat.java flees any closing cat unless r≥1900. There is NO code path where a rat attacks a cat before r1900. Result: cat damage 0 in 11/12 screen games (M8) and 51/55 points games (round 1). Winners' rats deal 40–820. Worse than the points loss: cats wander INTO fights, so fleeing cats mid-fight scatters our rats away from the mass — the same dispersion that feeds the 1v2 bleed. SPAARK's 820-cat-damage game (r355) is the proof: its rats fight cats constantly and still win the rat fight.
- **Idea.** (a) Never flee a cat while enemy rats are near — the fight comes first. (b) Attack an adjacent cat whenever no enemy rat is in range (free cat damage, no scatter). (c) Keep the r1900 cat pull (already in code). This is cheaper than M1's dedicated cat-killer spawn type — test this first, M1 second.
- **Expected effect.** Cat damage 0 → 100+ per game; fewer mid-fight scatters; points games flip (cat is 0.5 of coop points).
- **Test.** bossbot vs SPAARK + GST Medium; measure cat damage + babies at r150 + king death round. **Phase:** 1 (micro).
### M12. King trap spending starves the early army — 21 traps by r100 while losing 8 rats
- **Observation (GST r210 curve).** Bossbot laid 21 rat traps by r100 (RatKing defensive-trap rule, cap 25) while its army went 16→8 in the same window. Each trap costs the king's action (which could have spawned a rat) plus cheese. Traps didn't save the army — the king still died r210 with the traps standing.
- **Idea.** Gate the king's defensive traps before r150: only when an enemy is within 8 tiles of the king (immediate threat), otherwise spend the action on rats. The trap carpet (rats, cap 8) already covers early midfield traps.
- **Expected effect.** Babies at r100: 8 → 12+ vs GST/SPAARK; more rats alive into the r125 clash.
- **Test.** bossbot vs GST + SPAARK Medium; measure babies at r100/r125 + traps placed pre-r150. **Phase:** 1.
### M13. Presence retry with multiplexing — Phase 1 decides on local counts only since the revert
- **Observation (WORKLOG + G.java:88).** Phase 2's Presence squeak network was REVERTED because the Presence squeak displaced the SQ_ENEMY rally squeak (one squeak/turn/robot) — the shared attack target stopped propagating and GST killed faster. The fold code stays dormant in Comms/G for a fixed retry (alternate-turn squeaks). Meanwhile Phase 1's group-fight decision (GST bold/retreat on team totals) runs on LOCAL sensing only — the counts it decides on are not the true totals GST's version uses.
- **Idea.** Retry Presence with alternate-turn multiplexing (Presence on even turns, SQ_ENEMY rally on odd turns) — or pack the enemy location INTO the Presence squeak so one squeak carries both. Re-test vs GST Medium: if GST death round gets FASTER again, revert and keep local counts.
- **Expected effect.** Group-fight decisions made on true totals; fewer false-bold charges into a bigger mass.
- **Test.** bossbot vs GST Medium (the revert detector); measure king death round + false-bold charges. **Phase:** 2 (retry).
### M14. Retest focus fire properly — the "no pulse" verdict rests on ONE game, same side twice
- **Observation (WORKLOG methodology bug).** `sim.sh match` does NOT swap sides for the `ba` tag — the focus-fire screen (r246 vs base r260, "no pulse, REVERTED") and the trap-carpet screen (r355, KEPT) were each the SAME game twice, single side. Focus fire was dropped on one game, 14 rounds of difference, one side.
- **Idea.** Retest focus fire with `batch` (both sides, 2+ games vs SPAARK + sprint2bot DefaultSmall/Medium) before dropping it. Round-1 M5a's evidence (shared squeaked target kills one rat/round) still stands; the test was the weak part, not the idea.
- **Expected effect.** A real verdict instead of a one-game verdict.
- **Test.** batch, both sides, SPAARK + sprint2bot; measure babies at r125 + king death round. **Phase:** 1.
### M15. GST's flee-spawn + spawn direction (small, cheap, untested in bossbot)
- **Observation (RKHeadquarter + RKFlee).** GST's king spawns a rat BEHIND it while fleeing (RKFlee line ~69–85: spawn if cheese ≥ 80 and ratCost ≤ threshold) — a free blocker that costs the enemy a bite. Bossbot's moveKing does build a rat toward the enemy while kiting (RatKing.java ~265) — keep that — but GST also aims ALL spawns: center bias + mine bias after r150, so reinforcements arrive where the fight is instead of behind the king.
- **Idea.** Aim bossbot's spawn direction with a mine bias after r150 (GST's getMineBias pattern: +10 toward known mines, +5 adjacent dirs), on top of the existing enemy/mine preference.
- **Expected effect.** Reinforcements join the fight 20–50 rounds sooner on Medium.
- **Test.** bossbot vs SPAARK Medium; measure babies in the fight zone at r150. **Phase:** 3.

### Spec corrections (round 2)
- **C4.** Presence revert reason is squeak displacement (one squeak/turn/robot), not bad counts — Phase 2's retry must multiplex (M13), not just re-enable.
- **C5.** `sim.sh match` does not swap sides for the `ba` tag — all idea screens must use `batch` (WORKLOG already notes this; restating so the builder's future screens don't repeat it). Single-side verdicts (focus fire, trap carpet, cat herding) are one-game evidence.
- **C6.** Bossbot `manageFormation` caps maxKings at 2 after r1200 — on Large maps with a 3,000+ bank this blocks the 3rd king exactly when it is affordable (M7). GST's own cap is 2 on small maps / 3 on large maps; the engine max is 5.

### Merged priority — round 2 (test in this order; M1/M2/M5 already in code or in flight — these are the NEW items)
1. **M11 attack cats, don't flee them** (one micro rule; cat damage 0 → 100+; also stops mid-fight scatter).
2. **M7 fortress mode + late 3rd king** (fixes the diagnosed r1810 shape: rich, 2 kings, 18 babies, still loses).
3. **M10 SPAARK flee package** (trap + dirt, twice/turn; cat-trap + dirt vs cats).
4. **M12 gate early king traps** (stop spending the first 100 rounds on traps while the army dies).
5. **M9 drop the 42 cap + ratCost-driven formation** (GST: bank is the cap; army big → king).
6. **M13 Presence retry, multiplexed** (true totals for Phase 1's decision).
7. **M14 retest focus fire properly** (one-game verdict is not a verdict).
8. **M15 aimed spawns** (mine-bias direction after r150).

---
## ROUND 3 — mining (2026-12-03 ~21:30 EST / 02:30 UTC)
Tasks: (1) retest r1810 Large-ba loss on current code, (2) GST RKFlee spawn details, (3) SPAARK Sustain economy, (4) GST micro precisely for Phase 4, (5) mine fix-round + screen replays. Curves: /tmp/bc26/r3-curves/ (14 games, step 25; retest step 10). Orig r1810 replay backed up at /tmp/bc26/r1810-ORIG-ba.bc26 (retest overwrote the matches/ file).

### TASK 1 VERDICT — the r1810 loss shape is GONE; the game is now decided by r98 on one side (M16)
- **Retest (current 02:14 code snapshot, isolated classes copy): Large-ba LOSES r98, Large-ab WINS r676.** Same code, same map, opposite sides.
  - ba (`benchbot-vs-bossbot-on-DefaultLarge-ba`): r30 benchbot 20 babies vs bossbot 15; r50 bossbot army 16→9; r60-90 both 15-16, cheese ~600 each; king dies r98 with **16 babies alive** — rush kill, not starvation (cheese 600, cat damage 0). Army existed; it wasn't WITH the king. The M7 diagnosis moved from r1810 to r98.
  - ab (`bossbot-vs-benchbot-on-DefaultLarge-ab`): bossbot holds 16 all game, no r50 dip; benchbot income flatlines (transferred stuck at 20 from r30); bossbot wins r676 with 24 babies, transferred 4,790 vs 280.
- **M7 as specified (fortress recall after r1500 + late 3rd king) does NOT address this** — the ba game never reaches r1500. What is needed is M7 generalized: **early fortress** (below, M16). M2 tiers DID change the game (ab: 24 rats, 4,790 transferred vs P2's capped 20) but do not save the ba king.
- **Caution:** retest used the 02:14 snapshot (Phase 4 partial; builder still editing Micro.java at 02:21). Retest Large-ba again after Phase 4 lands — the shape may move again. Retests overwrite gateway replays (P2's ab game is gone from matches/ now); future retests must use a distinct tag (e.g. `-retest`) to preserve originals. points.csv did NOT gain rows for the retest games (points-append skips already-recorded filenames) — its Large rows are now stale (still show P2's games).

### M16. Early fortress — the army must be WITH the king from first contact, not from r1500 (replaces M7's timing)
- **Observation.** ba r98: king dies with 16 babies alive, cheese 600, cat 0. ab r676: same code wins. The difference is king exposure on the B side: an early skirmish loss (16→9 at r50, ba only) plus the enemy mass reaching the king ~r90 while our 16 rats are elsewhere. M7's r1810 case had the same signature (18 babies alive, kings die) — the failure is "army not with king when the mass arrives", and the arrival round is r90-98 on Large-ba, not r1790.
- **Idea.** (a) Fortress trigger by THREAT, not round: whenever an enemy mass is within ~25 of any king, recall the army to the kings (rally squeak + DEFEND) — at r90 as well as r1500. (b) King must not walk into the mass: gate king cheese-collection/explore moves by enemy proximity (no forward king moves while an enemy mass is within 25). (c) Diagnose WHY the B side is exposed with a SYSOUT diag like the GST one (king loc + enemyD + army centroid per 25 rounds) — possible symmetry/positioning asymmetry, not just tactics.
- **Expected effect.** ba-side r98 deaths disappear; Large becomes 2-0 or 1-1 instead of 0-2.
- **Test.** Re-run Large both sides after the fix; measure babies within 10 tiles of a king at r75-100 + king death round. **Phase:** 1 (rally) + 3 (king gating). M7's late 3rd king (cap 2→3 on Large, bank > 3,000) stays valid as a SEPARATE late item — keep it, but it is not the fix for this.

### TASK 2 — GST RKFlee spawn details (M17)
- **Trigger (SimpleRKStateUpdater + RatKing update):** `inDistress` → RKFlee, else RKHeadquarter. `inDistress` = TRUE on ANY enemy baby rat sensed OR any cat within cat vision of the king. Extremely aggressive: a single enemy rat flips the king to flee mode.
- **RKFlee.execute() order:** (1) Cat seen this round: move away; squeak NearbyCat (loc + dir); if action ready and NO enemy: `tryBuild(distressDir)` = place DIRT toward the cat. (2) Enemy: if action ready: dist ≤ 8 → attack lowest-HP enemy in range 8 (`attemptAttackAsRatKing`); else trap 1–2 tiles AHEAD of the enemy's facing dir (`attemptTrapInFrontOfEnemy`, needs cheese ≥ 100). Send Presence squeak (own health capped at 100, enemy loc/dir/health). Move away. (3) `attemptMoveAway`: if action ready and cheese > 100, MINE dirt in the escape direction first, then move opposite (±45°/±90° fallbacks).
- **Spawn-while-fleeing (the trick):** if `numAllies − numEnemies < 4` (sensed counts — true in almost every losing fight) OR (`nearestCat != null` AND `numAllies < 2`) OR (`ratCost ≤ 36/40` AND `cheese ≥ 80`): build a rat at the adjacent tile whose direction is CLOSEST to the distress direction (`directionalDistance`: 0 same, 1 ±45°, 2 ±90°, 3 ±135°, 4 opposite) — i.e. spawn TOWARD the threat as a blocker. Only if `canBuildRat` (cheese ≥ ratCost is the real floor). Constants: `RAT_COST_THRESHOLD` = 36 (map ≤ 23×23) / 40; `BUILD_ANYTHING_THRESHOLD` = 80 (never build below 80 global cheese — starvation guard).
- **Idea (M17).** Port the flee-spawn verbatim: while the king flees and is outnumbered (allies − enemies < 4), spawn a blocker rat toward the threat whenever affordable. Bossbot's king already builds a rat toward the enemy while kiting (keep that) — GST's version fires on the DIFF condition, not just on kite. Also copy the dirt-mining while fleeing (cheese > 100) — it funds the dirt the flee trap needs.
- **Expected effect.** Fleeing buys 1–2 extra rounds per encounter and leaves a live blocker the enemy must chew through; king survival on GST screens r210 → r260+.
- **Test.** bossbot vs GST Medium; measure king death round + rats built while fleeing. **Phase:** 1 (king flee) + 3 (spawn rule).

### TASK 3 — SPAARK Sustain economy (M18)
- **Sustain.java is 23 lines: a rolling average of `getCurrentRatCost()` over a 100-round window, divisor 50.** `INIT_AVG = 30`, `total` init `1500`. Steady-state value = `2c − 30` where c = current rat cost (changes amplified 2× around the 30 center). `spawnCost = (int) Sustain.average` each turn.
- **Spawn rule (RatKing.run, runs BEFORE mode handling every turn):** `cheeseThreshold = 200×numKings + (10+c)×(c/10)×2 − max(0, avg−c)×c/4 + max(0, 1500−round)`. If cheese > threshold: `spawnCost += 10` (when round > 100 or spawnCost < 30). Else: `spawnCost = cheese/100 + 25`. If round < 200: `spawnCost = min(spawnCost, 30)`. Spawn iff `ratCost ≤ spawnCost` AND `canBuildRat(best tile)`; spawn tile = best of the 3×3 offsets by weight (−dist² to spawnTarget + 1000 if buildable; −1,000,000 if blocked and dirt can't be removed), else remove dirt there. `spawnTarget` = map center, or lastSeenOpponent / lastSeenCat within 30 (then `spawnCost += 10`).
- **How cheese keeps flowing under pressure:** (a) the spawn rule is a MEAN-REVERSION trigger — spawnCost follows the recent average rat cost, so after the army takes losses (cost DROPS below its average) the king immediately respawns; while the army grows (cost above average) it stops. The respawn trigger is the cost DROP, not a cheese threshold. (b) The king spawns AND collects cheese while fleeing: spawn logic runs before the mode switch, and `attemptCollectCheese()` (pick up all adjacent cheese) runs before AND after the mode each turn. Flee mode still banks. (c) King modes: EXPLORE → nearest unclaimed mine (no other king within 15); COLLECT_CHEESE; FLEE on any opponent robots or a cat within 25 (seen ≤ 2 rounds ago) — `FLEE_OPPONENT_DISTANCE = 49`, `FLEE_CAT_DISTANCE = 25`. Fleeing still traps+dirts twice (M10).
- **Idea (M18).** Port the mean-reversion spawnCost: `spawnCost = rollingAvg(ratCost, 100 rounds)` with the cheese/100+25 poor branch and the r<200 cap at 30 — on top of (not instead of) the M2 tiers. And keep the king collecting + spawning in every mode including flee.
- **Expected effect.** Income never flatlines after losses (SPAARK transferred 240→3,100 across the ba screen game while bossbot's stuck at 75→1,240); army rebuilds in the same fight instead of the next one.
- **Test.** bossbot vs SPAARK Medium; measure transferred at r200 + babies at r150 after a clash loss. **Phase:** 3 (spawn rule) + 1 (king collect in flee).

### TASK 4 — GST micro, precisely (Phase 4 build sheet — read this, not the spec's paraphrase)
GST's micro is a PURE LEXICOGRAPHIC CASCADE over 9 tiles (current + 8 adjacent). There are NO additive weights anywhere — `safe()` and `isBetter()` are the entire decision. Food's micro is an additive table; GST's is a decision tree. Do not blend them into one scorer: use GST's `safe()` as a veto layer, or pick one architecture. (Spec §4 Phase 4 item 3's paraphrase is accurate; item 1's food table is a DIFFERENT micro — both can coexist only as veto + table, never as one sum.)
- **Per-tile state (`microInfo`, 9 slots).** For each candidate tile, from every robot in `allRobots`:
  - `updateEnemy(loc, hp, dir, isRatKing)`: `isFacing` = enemy within dist² 20 in a 90° cone of its facing dir. dist ≤ 2: `enemies2/8/17++`; `canRatnap` if enemy HP < own HP OR not facing; `canBeRatnapped` if facing AND enemy HP > own HP AND not a king (also sets `canBeRatnappedNoMove`); ALSO `canBeRatnapped` if facing AND dist == 1; `canKill` if enemy HP ≤ 10. dist ≤ 8: `enemies8/17++`; `canBeRatnapped` if facing AND enemy HP > own HP AND not a king. dist ≤ 17: `enemies17++`. `enemyVision++` if `isFacing` OR (rat king AND dist ≤ 25). `canAttackRatKing` if rat king AND dist ≤ 8.
  - `updateAlly(loc)`: dist ≤ 2: `allies2/8/17++`, `knownAdjacentAllies++`; ≤ 8: `allies8/17++`; ≤ 17: `allies17++`. `minDistToAlly` tracked.
  - `updateCat`: `inCatPath` if tile is on the cat's path (`Utilities.catPath`); `inCatVision` if within 17 in a 180° cone of the cat's dir; `minDistanceToCat` = euclidean distance to cat center. Cats are fed from sensed cats, else the squeaked cat (`NearbyCatSqueakInfo`), else the most-recent cat (cleared after `turnsSinceSeenCat > 2`).
  - `forward` = tile is straight ahead of current facing OR the current tile. `distToAverageAlly` is computed but NEVER compared in `isBetter()` (dead field — don't port it).
- **`safe()` — the tiers, in order (lower = deadlier):** 0 = `canBeRatnappedNoMove` AND `enemyVision > 0` AND NOT ((`canRatnap` OR `canKill`) AND `enemies2 == 1`); 1 = `inCatPath`; 2 = `canBeRatnapped` AND `enemyVision > 0` AND NOT ((`canRatnap` OR `canKill`) AND `enemies8 == 1`); 3 = `enemies2 > 1` AND `allies2 ≤ 1`; 4 = `minDistanceToCat < 3`; 5 = `enemies8 > 1` AND `allies8 == 0`; 6 = safe. (The ratnap exceptions: if you can ratnap/kill the SINGLE adjacent enemy, the ratnap danger is ignored — you kill it first.)
- **`inRange()`:** 4 = `canRatnap` OR `canAttackRatKing`; 3 = exactly 1 enemy within 2 OR `canKill`; 2 = `enemies2 > 0`; 1 = `enemies8 > 0`; 0 = none.
- **`isBetter(other, actionReady, bold, inRetreat)` — the cascade, in order:** (1) passable; (2) HIGHER `safe()` wins; (3) if actionReady, HIGHER `inRange()` wins; (4) rat-trap tile preferred; (5) king-kite special: if bold AND !actionReady AND exactly 1 enemy total, prefer the tile that CANNOT be attacked by the rat king; (6) if actionReady and no trap: prefer dist-2 over dist-1 (and vice versa); (7) if bold: CLOSER to enemy wins; if inRetreat: FARTHER wins; (8) FEWER `enemies8` wins; (9) CLOSER to enemy wins; (10) `forward` wins; (11) tie → stay put.
- **Bold / retreat (`microMovement`):** `diff = numberAllies − (allRobots.size − numberAllies)`; `healthRatio = allyHealth / enemyHealth`. Retreat if `rawCheese ≥ 40` OR `diff ≤ −2`. Bold if `diff ≥ 2` OR `healthRatio > 2` OR (`seeEnemyRatKing` AND exactly 1 enemy total). A distressed king within 25 (`ANSWER_DISTRESS_DIST_THRESHOLD = 25`) FORCES bold and clears retreat.
- **Squeak-augmented counts (`BabyRat.processSqueaks`, every turn):** `allRobots` is a `FastIterableLocMap` capped at 45, keyed by location, value = encoded dir+health (+ratKing flag). Filled from: (a) sensed enemies — REACHABILITY-FILTERED when reachability was updated and ≤ 4 enemies nearby (only reachable enemies count; rat kings always count); (b) sensed allies (dir = CENTER); (c) Presence squeaks from the last round (`round − squeak.round ≤ 1`): an unseen ally sender is added as an ally (HP added, location added); a squeaked enemy location is added as an enemy IF not already known AND not sensable from here. `numberAllies` = sensed ally IDs + squeaked sender IDs, deduped. `allyHealth` = sensed allies' HP + squeaked allies' HP + own HP. `enemyHealth` = Σ HP of enemies in `allRobots` (accumulated in `applyEnemyAll`). Presence squeak content (sent at the END of `BRMicro.execute()` if the nearest seen enemy is still in `allRobots`): own HP, enemy loc/dir/health — sent EVERY turn by every rat in micro.
- **Action order (`BRMicro.execute()`):** throw carried rat if `turnsCarrying > 5` or cats near → ratnap attempt → attack nearest seen enemy → `microMovement()` (or turn toward nearest/average enemy if no movement) → throw/ratnap again → trap toward enemy if action ready AND (no bestMicro OR enemy dist 3–5) AND (`raw ≥ 20` OR `global > 600`) AND NOT bold → attack again → send Presence squeak. After moving: if bestMicro enemy dist is 3–5 AND action ready AND NOT bold AND (`raw ≥ 20` OR `global > 800`) AND `diff ≤ 0` AND `bestMicro.canBeRatnapped` → place a rat trap ON the destination tile. `attemptRatnap()`: adjacent enemy HP ≤ 10 → attack it (finish); else `carryRat` if possible; else reposition outside the rat's vision to carry. `attemptAttackEnemy(target)`: range dist ≤ 2 (rats) / ≤ 8 (rat kings); vs a king, attack the tile BEYOND the king; cheese spend via `bestCheeseAmount(target.health)`. `attemptThrow`: thresholds `turnsCarrying ≥ 8` OR HP ≤ 20 OR score ≥ 15; never throw toward the allied king within 25.
- **Cat micro is a SEPARATE behavior (`BRCatMicro`, chosen by `DefectBRStateUpdater`):** if cats are near and no enemies (or a distressed king + cats) → cat micro. It MOVES TOWARD the squeaked/sensed cat, attacks adjacent cats (`attemptAttackCat` — any actionable adjacent cat), places cat traps (coop), ratnaps/throws, and in rescue mode places dirt on the cat's actionable tiles. That is the 40–820 cat damage source — GST rats seek cats out; they do not merely stop fleeing them. M11 (attack adjacent cat when no rat in range) is the cheap port; the full port is BRCatMicro's seek-and-attack.
- **Bytecode note:** `populateMicroArray` unrolls the apply loop by `allRobots.size` (`handleCase4`…`handleCase20`, default) — a pure bytecode optimization, same semantics as the loop. Port the loop, not the unrolling, unless bytecodes bind.
- **Spec corrections (round 3):**
  - **C7.** GST's micro has NO additive scores — the spec's "port the finals table exactly" (food) and "GST safety vetoes" are two different architectures. The correct hybrid is GST `safe()` as a veto layer over food's table, or pick one. Also `safe()` has NO SOS-rescue exception for the cat path (tier 1 is unconditional) — the spec's "unless SOS-rescue" is not in the code.
  - **C8.** points.csv rows for OVERWRITTEN replay filenames are stale (points-append skips already-recorded filenames). The Large-ba/ab rows still show P2's games after the retest. Never trust a points.csv row without checking the replay's mtime; retests must use distinct tags.

### TASK 5 — loss shapes, all 14 screen + fix games curved (step 25)
Scorecard (bossbot first): r100 babies / transferred / bank~ (= kingsMetric/10); r125 babies; death round; final cat damage.
- **Clash-collapse shape — GST, SPAARK, usquals (7 games):** army 16→7–8 at r100–125, transferred stuck (0–280), bank →0–550 by r200, king STARVES r183–467. GST ab fix2: r100 13v17, transf 120v680, dead r204. GST ba fix2: r100 12v16, transf 120v710, dead r228. GST fix1 ab: r100 9v15, transf 165v650, dead r183. SPAARK ab: r100 15v16, transf 40v205, r125 7v14, dead r355, cat 820. SPAARK ba: r100 16v12, transf 75v240, r125 8v12, dead r467, cat 430. usquals ab: r100 14v16, transf **0**v200, r125 7v16, dead r262. usquals ba: r100 15v17, transf 250v310, r125 15v19 (held!), r200 8v16, dead r336.
- **Attrition shape — sprint2bot, finalsbot, 3Mice (6 games):** army holds to r125–200, then a slow bleed; transferred grows but 2–3× slower; king dies r314–453. sprint ab: parity to r200 (transf 645v635, bank ~595v712), bleed r275–441, cat 10v210. sprint ba: r100 16v16, transf 255v125 (bossbot LEADS), r200 9v18, dead r363. finals ab: r100 16v19 (out-massed), bleed r150–325, dead r345. finals ba: r100 15v16, r125 enemy 22 rats, r200 7v17, dead r351. 3Mice ab: parity army to r175, bank collapses 1180→95 r200–250, dead r314 (income 3× gap). 3Mice ba: parity to r200 (16v15), then economy gap kills, dead r453 (transf 1105v3325).
- **Cross-cutting:** bossbot cat damage 0 in 13/14 (10 in sprint ab). Winners 40–820. Bossbot transferred at r100: 0–280 (median ~140); winners 125–710. Enemy army at r100: 12–22 (finals 19, 3Mice 19–20). **The r125 army is the best single predictor: bossbot ≤ 8 at r125 in all 7 clash games, ≥ 15 in all 6 attrition games.**
- **Fix-round verdict (vs baseline diag r210):** fix1 (M2+M3+M5b+M5c) r183 — r100 army 9 (WORSE than fix2's 13; the reserve removed fighters). fix2 (M2+M3 only) r204/r228 — r100 snapshot better (13/12 rats, ~535 cheese vs baseline 312) but death round unchanged-or-worse. Economy is NOT the lever vs GST; the clash is (M5), as WORKLOG concluded.

### New ideas (round 3)
### M19. Win the attrition games on trade efficiency + cat damage (sprint/finals/3Mice shape)
- **Observation.** 6 of 14 screen games are NOT clash losses: bossbot holds parity to r125–200 (sprint ab: transferred 645v635 at r200, bank ~595v712) then loses a slow 1-for-1.2 trade over 100+ rounds. In these games the enemy's edge is (a) a bigger early army (finals 19, 3Mice 20 rats at r100 vs our 16), (b) 2–3× income (3Mice transf 3325 vs 1105), (c) cat damage (sprint 210, finals 230–290, 3Mice 40–50 vs our 0).
- **Idea.** (a) Focus fire (M5a/M14) matters MOST here — in a 100-round grind, killing one rat/round instead of wounding five is the whole margin. (b) M11 attack-cats: 100+ free cat damage per game flips the attrition math and the points. (c) Early mass: match the 19–20 opener (see M21).
- **Expected effect.** Attrition games reach r2000 as points games (where M1/M4 win) instead of bleeding out at r314–453.
- **Test.** bossbot vs sprint2bot + 3Mice Medium, both sides; measure babies at r250/r350 + transferred at r350. **Phase:** 1 (focus fire, M11) + 3 (early mass).
### M20. Use the r125 army as the fail-fast signal (scorecard, no build cost)
- **Observation.** Across all 14 curved games: bossbot ≤ 8 babies at r125 ⟺ clash loss (7/7); ≥ 15 at r125 ⟺ attrition game (6/6); r100 transferred ≤ 280 in every loss. The r125 count is readable 75 rounds before the king dies.
- **Idea.** Score every screen game at r125: babies ≤ 8 → clash fix needed (Phase 4 micro / M5); babies ≥ 15 but transferred < 50% of enemy → economy/trade fix (M2/M19). Stop a screen at r125 if the count is ≤ 8 on BOTH sides — the game is already decided, save the machine time.
- **Expected effect.** Faster verdicts; no more 200-round waits on decided games.
- **Test.** Apply to the next screen; check the rule holds. **Phase:** diagnostic.
### M21. Match the 19–20 rat opener — spawn FASTER early (opposite of M5c)
- **Observation.** finalsbot fields 19 rats at r100, 3Mice 20 at r25; bossbot fields 16. GST's rule spawns on even rounds whenever affordable (cheese ≥ 80); SPAARK caps spawnCost at 30 before r200 (spawns freely while cheap). Bossbot's early spawn is reserve-gated (M5c held 300 during r75–150 — REVERTED in fix2, but the early pacing was never re-tuned for speed).
- **Idea.** Lower the early reserve (r < 100) and let the king spawn on every affordable even round until 20 rats — the opposite of M5c's hold. The WORKLOG alternate already names this; the new evidence is finals/3Mice opening 19–20 while we open 16.
- **Expected effect.** r100 army 16 → 19–20; the clash starts at parity instead of 16v19.
- **Test.** bossbot vs finalsbot + 3Mice Medium; measure babies at r100 + king death round. **Phase:** 3 (spawn pacing).
### M22. Diagnose the B-side king exposure (follows from task 1 — analysis, no build cost)
- **Observation.** Same code, same map, opposite sides: Large-ba king dies r98 with 16 rats alive; Large-ab wins r676. The ba early fight cost 7 rats at r50 (16→9); ab had no dip. Candidate causes: king walks toward a midfield mine into the enemy mass; symmetry misdetection sending rats to the wrong side; or the B-side king's flee direction.
- **Idea.** SYSOUT diag game on Large-ba (like the GST diag): print every 25 rounds king loc + HP + cheese, enemy distance, army centroid + babies within 10 of the king. Find WHERE the king was when the mass arrived.
- **Expected effect.** One mechanism → one targeted fix (king gating in M16 or a symmetry fix).
- **Test.** Diag first; then the fix retest. **Phase:** diagnostic for 1.
### M23. Verify M3 fixed the zero-income starts (usquals r100 transferred = 0)
- **Observation.** Pre-M3 screen: usquals ab transferred 0 at r100 (income never started); GST ab fix2 (post-M3) transferred 120 at r100. M3 (shuttle) was only ever tested vs GST Medium. The usquals/finals/3Mice screens predate it.
- **Idea.** Re-screen usquals + finalsbot Medium with current code; measure transferred at r100/r200. If still ~0, the shuttle isn't firing on those maps (mine distance / return rule) and needs a map-specific look.
- **Expected effect.** Confirms or kills M3's generality in one screen.
- **Test.** 2 games per winner, Medium, both sides. **Phase:** 3 (verification).

### Merged priority — round 3 (test in this order)
1. **M16 early fortress** (the retest moved the binding failure to r98 — nothing else matters on Large-ba until the king survives first contact).
2. **GST micro build sheet (task 4)** — the exact safe()/isBetter() cascade; the builder's current Phase 4 work. Port safe() as a veto layer; do not rebuild the scorer as a decision tree.
3. **M18 SPAARK Sustain spawn** (respawn on cost drops; king spawns + collects while fleeing).
4. **M17 GST flee-spawn blocker rat** (cheap, one rule in the king flee).
5. **M19 attrition package** (focus fire retest M14 + M11 attack cats — the sprint/finals/3Mice games are winnable on trade efficiency).
6. **M21 faster early spawn** (match the 19–20 opener).
7. **M22 B-side diag** (analysis; explains the retest split).
8. **M20 r125 scorecard** (adopt as the screen rule).
9. **M23 verify M3 generality** (one screen).

## Idea mining round 4 (2026-12-03 ~21:40 EST) — THE WIN IS BOGUS (GST never loaded) + full-screen mining

### HEADLINE: the "first winner win" (bossbot 2-0 vs GST, 88-12 / 86-14) is BOGUS. GST never loaded in the p4tiers screen.
- **Turn-level proof (RobotProbe, new tool /tmp/bc26/r4-curves/RobotProbe.java — dumps Turn-level robots per round from .bc26).** In the preserved ba win replay (/tmp/bc26/r4-curves/evidence/Version41-vs-bossbot-on-DefaultMedium-ba.bc26, 2000 rounds): GST's king (robot id=3, side A) appears in ZERO Turns across all 2000 rounds. Only bossbot's king (id=4, r1-r1656, bcTotal 17.8M), bossbot's promoted kings/babies (170 distinct robotIds total), and the 2 cats (ids 1-2, hp ~4000, engine-driven, bc=0) ever act. In the diag control (baseline loss), both kings (id=3,4, hp 600) are present from r1 with big bcTotals; in builder round 3's re-run 239-round game, both kings are present at r25. GST's king never spawned, never moved, never collected — its team vectors are frozen from r25: 0 babies, 0 cheese transferred, 0 cat damage, 0 traps, 0 dirt, kingsMetric frozen at exactly 25000 (starting cheese untouched, never starves because it never spends).
- **Curve proof (both win games, step 25 + step 5, curves in /tmp/bc26/r4-curves/curves25.txt + curves5.txt).** ab: bossbot babies 16→44, cheese 0→26320, cat 0→2580, bank~ 1870→3702; GST 0/0/0/0 at every sample r25-r2000, first delivery bossbot r30, GST never. ba: bossbot babies 16→32, cheese 0→25720, cat 0→2930, bank~ 1870→2726; GST all zeros, first delivery bossbot r35, GST never. Points decomposition (coop): ab 87.9 = cat 50.0 + kings 17.9 + cheese 20.0; ba 85.6 = cat 50.0 + kings 15.6 + cheese 20.0. The "win" is 100% cheese share + 100% cat share against an inert opponent — NOT a clash victory. The army did not "survive the r75-125 clash": there was no clash (GST fielded no army).
- **Re-run confirmation (same tier build, builder round 3 full screen, GST loading normally).** GST Medium ab LOST r278 (bossbot 16→8 at r125, bank 1855→1, cat 0); ba LOST r239 (16→12 at r125, →2 at r200, bank 1830→25, cat 10). SPAARK Medium ab LOST r241 (16→8 at r125). Tier layer vs GST: r278/r239 vs baseline r210/r277 and P4 r221/r240 — NO improvement (within noise). Full screen so far 0-22 (Small 0-8, Medium 0-8, Large ab 0-4, ba in progress), ALL king deaths. The tier layer's true test is still pending (M25).
- **True bossbot record: 1-25 (3.8%), not 3-23 (11.5%).** results-boss.csv rows 25-26 (the two GST "wins") are bogus and must be excluded from any win-rate computation. The only real win is benchbot Large ab r830 (M7 screen — benchbot played, 830 rounds, king destruction). VERSIONS.md's "bossbot 3-23" needs correcting (C11).
- **Why GST failed to load is UNVERIFIABLE post-hoc.** simlogs for the p4tiers games were overwritten by builder round 3's re-runs (same filenames); the only simlog line for those games is the harmless BindException (WebSocket port, parallel games). No ClassNotFound trace survives. The Turn-level proof stands on its own; the mechanism (wrong dir vs stale classes vs engine quirk) cannot be recovered. Note the builder had ALREADY made a wrong-opponent-dir mistake once tonight (Phase-2 gateway: build/opp-food = finalsbot, bogus 10-0, discarded) — same failure class.
- **C9 (evidence handling).** Replay filenames repeat across screens: the ab win replay was overwritten by builder round 3 at 02:35 before it could be preserved — only the curve dumps survive for ab. The ba win replay is preserved at /tmp/bc26/r4-curves/evidence/ (2000 rounds, verified via DiagEvents). RULE: copy any notable replay IMMEDIATELY (check mtime + size), never assume it survives the next screen. Also: builder round 3's screen overwrote matches/ mid-analysis — mining must copy replays to /tmp FIRST.
- **C10 (simlog handling).** simlogs share filenames with replays and get overwritten by re-runs. Future screens: save simlogs with the screen tag (or copy them before the next screen).

### What the bogus games DO prove (unopposed-farming ceiling)
- With no enemy pressure, bossbot reaches: 44 rats, 26,320 cheese transferred, 2,580-2,930 cat damage, first delivery r30-35, 3 kings by r2000. These are the M2/M3/M11 mechanics working in isolation (tiers scale the army, shuttle delivers early, M11 fires constantly when no enemy rats are near). Use as reference ceilings (M26).
- **M11 correction:** vs real winners bossbot's cat damage is 0-10 (new screen games), NOT 2580+. M11 ("attack adjacent cat when no enemy rat in range") only fires when the enemy is absent — it is a no-op vs winners. The cat-damage lever needs rats that SEEK cats (full BRCatMicro port, M1), not rats that attack cats opportunistically (M27).

### New screen data (builder round 3 full screen, in progress — 0-22 at last check)
- Small 0-8 (SPAARK r190/r185, finals r198/r237, sprint r217/r279, GST r203/r198). Medium 0-8 (SPAARK r241/r342, finals r358/r376, sprint r360/r358, GST r278/r239). Large ab 0-4 (sprint r160, SPAARK r227, GST r185, finals r346). All king deaths. Death rounds got EARLIER on Small (r185-279) and Large-ab sprint r160 is the fastest loss yet.
- **r125 predictor HOLDS and sharpens:** new games bossbot 8 (GST ab), 12 (GST ba), 8 (SPAARK ab) at r125 → all clash losses. Round-3 rule was ≤8 ⟺ clash (7/7); the ba game at 12 still collapsed by r200 (babies 12→2, bank 575→25). Refined: ≤12 at r125 → loss in all 10 clash games curved so far. The collapse window is r125-200, not just r125 (M20 update: score at r125 AND r200).

### New ideas (round 4)
### M24. Screen-validity gate — no win counts unless the opponent loaded (harness, HIGHEST PRIORITY)
- **Observation.** A 2-0 "win" over the 2nd-place bot was reported, verified via points.sh, and handed off — all while GST fielded zero robots. Every check (points, winner, rounds) passed because the engine happily plays 2000 rounds against an inert king. The ONLY signals were in the replay team vectors (opponent babies 0 at r25) and Turn data (opponent king absent).
- **Idea.** Add a validity gate to sim.sh batch / parse-batch.py: after every screen, assert for EACH game: opponent babies > 0 at r25 AND opponent king present in Turn data (or opponent cheese transferred > 0 by r200). Any game failing the gate is flagged BOGUS and excluded from results CSVs; a screen with any bogus game fails loudly instead of reporting wins. Also assert our own babies > 0 (catches our own load failures the same way).
- **Expected effect.** This failure class can never reach the user again.
- **Test.** Re-run the gate over all existing results CSVs + replays (spot-check: every historical "win" must pass it). **Phase:** harness.
### M25. Re-test the tier layer FOR REAL (GST, load-checked)
- **Observation.** The tier layer (GST safe() tiers as a lexicographic layer over food's additive table) has NEVER been tested against a loaded GST. Its "win" is void; the honest re-runs (same build) lost r278/r239 — no better than P4's r221/r240 or baseline r210/r277.
- **Idea.** GST Medium both sides with the M24 load check enforced; compare r125 army + death round vs the P4+M11+M10+M12 baseline (r230/r207). If it still loses, the tier layer is NOT the lever and the clash problem stands as before.
- **Expected effect.** One clean verdict on the tier layer, replacing a void one.
- **Test.** 2 games, GST Medium, both sides, load-checked. **Phase:** 4 (verification).
### M26. Unopposed-farming ceiling as a diagnostic
- **Observation.** Bogus-win values (44 rats, 26k cheese, 2580-2930 cat, first delivery r30-35, 3 kings) are bossbot's unopposed ceiling. Real-game actuals vs SPAARK (16 rats, ~1k cheese, 0 cat) show the deficit is ~28 rats / ~25k cheese / ~2900 cat — ALL of it is enemy pressure cost, none of it is economy tuning (the economy works fine unopposed).
- **Idea.** Score every future screen game against the ceiling: rats@r500, transferred@r500, cat@r2000. The gap quantifies pressure; fixes that don't move the gap aren't working.
- **Expected effect.** Stops economy-side fixes (already proven not the lever twice) from being retried.
- **Test.** Apply to the full-screen games as they land. **Phase:** diagnostic.
### M27. Full cat-micro port (BRCatMicro seek-and-attack) — M11 is a no-op vs winners
- **Observation.** M11 fired 2580-2930 cat damage unopposed but 0-10 vs real winners (GST ab 0, GST ba 10, SPAARK ab 0). Condition "no enemy rat in range" is almost never true vs winners — enemy rats are always near. GST's cats do 40-820 per game because BRCatMicro SEEKS cats (moves toward squeaked/sensed cat, attacks adjacent cats) as a separate behavior, not as a fallback.
- **Idea.** Port BRCatMicro's seek-and-attack (from the round-3 build sheet in IDEAS.md): when cats are near and the fight is not decisive, move toward the cat and attack adjacent cats; keep M11's "never flee a cat while enemy rats are near" as the cheap half.
- **Expected effect.** Cat damage 0 → 100+ vs winners; flips points games (cat is 0.5 of coop points) and stops mid-fight scatter.
- **Test.** bossbot vs 3Mice + SPAARK Medium; measure our cat damage at r500/r1000 + points. **Phase:** 6 (moved earlier) + 1.
### M28. M16 early fortress is now the top unbuilt fix (rally on threat, any round)
- **Observation.** Every new screen game shows the same shape: army 16 at r25, bank collapsing by r100-125 (1855→335-605), army 8-12 at r125, king dead r185-376 with the army NOT with the king. The Large-ba r98 shape (king dies with 16 babies alive) and the GST clash shape are the SAME failure: the army is elsewhere when the king is threatened.
- **Idea.** M16 as specified in round 3 (rally the army to the kings on THREAT — enemy mass within ~25 of any king — at r90 as well as r1500; gate king forward moves by enemy proximity; SYSOUT diag to find why the B side is exposed). Test Large both sides + GST Medium; measure babies within 10 of a king at r75-100 + king death round.
- **Expected effect.** King survives first contact; games reach the attrition/points phase instead of ending r185-278.
- **Test.** Large both sides + GST Medium. **Phase:** 1 + 3.
### M29. Match the 19-20 rat opener (M21, retest with load-checked games)
- **Observation.** New GST games: GST has 16 babies + 60 cheese transferred already at r25; by r100 it is 16 rats + 700-750 cheese vs our 125-160. GST spawns on even rounds whenever affordable (cheese ≥ 80). Our first delivery is r30-35 (good) but our r100 transferred (125-160) is 4-6× behind GST's (700-750) — the gap opens in the first 100 rounds, before any clash.
- **Idea.** M21: lower the early reserve (r < 100), spawn on every affordable even round until 20 rats — the opposite of M5c's hold. The WORKLOG alternate already names this; the new evidence is GST's r25-r100 economy lead in load-checked games.
- **Expected effect.** r100 army 16 → 19-20; transferred gap narrows; the clash starts at parity.
- **Test.** bossbot vs GST + finalsbot Medium; measure babies + transferred at r100. **Phase:** 3 (spawn pacing).

### Merged priority — round 4 (test in this order)
1. **M24 screen-validity gate** (harness — before ANY further win is reported).
2. **M25 re-test the tier layer for real** (GST Medium, load-checked — one clean verdict).
3. **M28 M16 early fortress** (rally on threat — the binding failure in every new screen game).
4. **M27 full cat-micro port** (seek-and-attack — M11 is a no-op vs winners).
5. **M29 faster early spawn** (match the 19-20 opener; GST leads 4-6× on r100 transferred).
6. **M18 Sustain spawn** (still unbuilt; respawn on cost drops).
7. **M20 r125+r200 scorecard** (adopt ≤12 at r125 as the fail-fast signal).

## Idea mining round 5 (2026-12-03 ~21:56 EST) — full 0-60 baseline mined + DEADLINE top 3
Context: Sripad's deadline is 53%+ by Fri Dec 4 10:00 AM EST on a FRESH full-set measurement. Builder round 4 is pushing M28 then M27 overnight; full 100-game set on the best candidate before 10am. All numbers below are from the preserved 60 screen replays (/tmp/bc26/r5-curves/screen/, gate-checked + curved step 25 + points.sh) — NOT from stale points.csv rows (C8).

### C11. URGENT — M24 ScreenGate king-id leg is map-dependent; it false-FAILs all 36 Large/Meow/ZeroDay games (FIX BEFORE THE FRESH SET)
- **Evidence.** Gate run on all 62 preserved replays (60 screen + 2 M25): 26 PASS, 36 FAIL. ALL 36 FAILs fail ONLY on the king leg — babies@r25 = 12-20 and cheese@r200 = 390-3990 in every one (opponents loaded and played). First king id seen in Turn data, by map: DefaultSmall 3 (12 games), DefaultMedium 3 (14, incl. M25), DefaultLarge 5 (12), Meow 1 (12), ZeroDay 1 (12). ScreenGate.java hardcodes opp king id 3 (A) / 4 (B) — correct only on Small/Medium (2 cats spawn first, ids 1-2). Large spawns 4 cats first (kings 5-6); Meow/ZeroDay spawn kings first (kings 1-2). Proof the ids are the initial kings, not promoted ones: on Large kingsSeen is EXACTLY {5,6} — a promoted king would appear alongside the initial kings, and the initial kings act from r1.
- **The 0-60 screen STANDS.** All 60 games end in our king's death — an unloaded opponent cannot kill a king. The losses are real; only the gate's third leg is wrong.
- **Fix (builder/parent).** Replace the fixed id with dynamic detection: take the king ids seen in Turn data at r1 (both initial kings act r1; require ≥2 distinct king ids present) — or drop to the 2-leg gate (babies@r25 > 0 AND cheese@r200 > 0), which already distinguishes the bogus GST game (0/0) from every real game. If the fresh 100-game set is gated with the current ScreenGate, every valid win on Large/Meow/ZeroDay gets discarded as BOGUS.

### Full-screen aggregates (60 games, results-boss.csv rows 27-86)
- **Death round by opponent (mean):** GST 280 (fastest killer), SPAARK 334, usqualsbot 343, sprint2bot 373, finalsbot 448, 3Mice 735 (419 excl. its two r2000 points games). GST is the worst matchup; finalsbot the slowest killer.
- **Death round by map (mean):** DefaultSmall 225 (worst), DefaultLarge 287, DefaultMedium 332, Meow 494, ZeroDay 756 (507 excl. r2000s). Tight maps kill fastest; big open maps survive longest.
- **Death round by side (bossbot side):** A 395, B 443 — NO systematic B-side disadvantage at screen level (M22's "B side exposed" is not a general rule; the r98 ba loss is map-geometry + opponent-opening interaction, not a side effect). Per-matchup side spreads are large though (sprint Large 160 vs 380; usquals Large 370 vs 134; finals Meow 575 vs 864) — side × map × opponent interaction, not noise (loaded games repeat exactly).
- **r125 army predictor — REFINED (M20).** Distribution of bossbot babies@r125: 16 in 31 games, 15 in 6, 12 in 5, 8 in 9, 14 in 2, rest 3/7/9/10/11/13/18. Mean survival when r125 ≤ 12: 238 rounds (19 games); when r125 ≥ 13: 503 rounds. BUT 38/60 games have r125 ≥ 15 and ALL still lost. Correction to round 3: r125 army predicts HOW we lose and how long we survive (clash-collapse vs attrition), NOT whether we lose. Even at 16v16 parity at r125 we lose the attrition war 100% — our rats trade worse over time AND our economy lags (see below). M20 stays valid as a fail-fast signal (≤12 = fast death ~238) but ≥15 is not "competitive", it is "dies slower".
- **Cat damage — CORRECTED (Medium-only samples understated it).** Bossbot: 0 in 30/60 games, max 910, total 8200. Winners: total 41000, mean 683, max 5740 (finalsbot ZeroDay ab) / 5260 (usqualsbot ZeroDay ba). New shape: our cat damage is 300-530 on SMALL maps (incidental, cats in the scrum) but 0 in the long Meow/ZeroDay attrition games — our rats never seek cats where it matters. Winners farm 1000-5740 on ZeroDay/Meow while we deal 0 there. M27 is the fix; see flip math below.
- **First contact:** range r11-94, mean 31.3, median 27. By map: Medium 26.8, Small 27.9, Large 29.4, Meow 32.5, ZeroDay 39.7. Contact is early everywhere — the clash starts ~r25, so the r75-125 window is the whole game.
- **Transferred@r100 gap (boss vs opp, mean):** Small 132 vs 381 (2.9x), Large 190 vs 415, Medium 226 vs 345, Meow 238 vs 504, ZeroDay 404 vs 664. The economy gap opens in the first 100 rounds, before any clash — M29's territory.
- **Longest games (all r125 ≥ 15):** 3Mice ZeroDay both r2000 (points), finals Meow ba r864, usquals ZeroDay ba r765, finals ZeroDay ab r635, 3Mice Meow ab r628, sprint Meow ba r611, finals Meow ab r575. Even in our best games bossT@r125 is 280-560 vs opp 475-1085 (~2x behind) and catB = 0 in 5 of 8.
- **Shortest games:** usquals Large ba r134 (r125: 12 babies, T 190v590), sprint Large ab r160, SPAARK Small ba r185 (r125: 3 babies, T 80v425), GST Large ab r185 (r125: 16 babies, T 220v973 — parity on rats, 4.4x behind on cheese). Small-map games are economic blowouts by r125.

### M25 deep dive — what the ~40 rounds actually changed (vs P4)
- M25 GST Medium: ab r278, ba r239 (avg 258.5) vs P4 avg 230.5 (+28) and vs P4+M11+M10+M12 avg 218.5 (+40). Same outcome, same shape.
- ab curve: r125 8v16, T 125v860, cat 0v90 → r150 8v16 → r200 5v21, kings metric 451 (1 king, ~45 bank) → r225 2v24 → r250 1v26, kings 11 → dead r278 by starvation. ba curve: r125 12v16, T 220v1010, cat 10v410 → r200 2v16, kings 251 → r225 0v19 → dead r239 by starvation.
- What changed: the tier layer kept 5 rats alive at r200 (P4 had 0) and the bank alive slightly longer — a slower bleed, +28-40 rounds. What still breaks: the trade deficit persists — GST's army GROWS 16→26 while ours SHRINKS 8→0; our transferred stalls 125→255 while GST's grows 860→2410. The game is lost at r125 (8v16 / 12v16) and the rest is the spiral playing out slower. M2 tiers cannot help: the spawn target scales with banked cheese we do not have (bank ~45 at r200).

### GST explore randomness — RESOLVED (determinism holds for loaded games)
- Version41 BRExplore.java:193 DOES use Math.random() — but ONLY inside checkDirection(), which fires when an exploring rat's direction would take it out of the map (edge bounce). Initial explore directions come from rng = new Random(rc.getID()) (deterministic per robot id). The random branch is rare, late, and low-impact: it only redirects rats with no target at a map edge, after the game is decided by force ratios. That is why M25 reproduced the screen rounds EXACTLY (278/239) across separate JVM runs.
- 3Mice is the exception: new Random() (no seed) in Pathfinding.java:40 + RobotPlayer.java (3 places) — repeat behavior UNVERIFIED. food (rng = new Random(rc.getID())) and SPAARK (xorshift from rc.getID()) are seeded. Consequence for the fresh set: one full pass is a deterministic measurement per matchup (no repeats needed — repeats cost time better spent on ideas); if any repeat is ever bought for confidence, repeat 3Mice only.

### M30. Full GST micro port — pure lexicographic cascade, ZERO additive weights (NEW, top priority)
- **Observation.** The hybrid tier layer (M25: NOT the lever) keeps food's additive table INSIDE tiers — score = tier*10000 + clamp(additive, ±9999). GST's real micro has NO additive weights at all: the cascade's tiebreak levels (safe() tiers 0-6 → inRange() → trap tile → king-kite special → dist-2-over-dist-1 → bold→closer / retreat→farther → fewer enemies8 → closer → forward → stay) ARE the behavior. The sustained fight r125→r200 is where we lose (army 8→0 while GST grows 16→26); within-tier additive bonuses are the prime suspect for the continued bad trades — food's table encodes food's behavior, and food is the SLOWEST killer (mean 448), i.e. its micro trades worst among winners. The round-3 build sheet (IDEAS.md task 4) has the full cascade spec — no new research needed.
- **Idea.** Port the FULL cascade as an alternative Micro.java (scoreSquare replaced, zero additive weights) and A/B it against the hybrid on GST Medium, both sides. Keep the hybrid as fallback if the pure cascade is worse.
- **Expected effect.** Turns the r125 8v16 into parity by winning the sustained trade, not just the first clash. This is the only micro architecture never tried.
- **Test.** GST Medium both sides; babies@r125 + babies@r200 + death round. **Phase:** 4.

### M32. King anchor rule — king kites TOWARD the army centroid; never advances without mass (NEW)
- **Observation.** r98 rush-kill (king dies, 16 babies alive, army elsewhere) + Small-map blowouts (bossT@r125 60-120 vs opp 425-925) + fastest screen deaths (r134-198) are all king-exposure deaths with the army alive elsewhere. M28 rallies the army TO the king (one-way, takes time); the king must ALSO move to the army. GST has a king-kite special in its micro tiebreaks; SPAARK's king flees while spawning/collecting. Our king's forward moves (EXPLORE/COLLECT) are ungated by army mass.
- **Idea.** Two-way convergence: (a) on threat (enemy mass within ~25 of any king) the king moves toward the ARMY CENTROID (or nearest king-cluster), not a random flee direction; (b) gate king forward moves by army mass — no EXPLORE/COLLECT advance unless ≥8 allies are within 10 of the king. Pair with M28's rally (army → king) so both sides close the distance.
- **Expected effect.** Kills the r98 shape (king dies while army lives) — the king is never caught alone again. Fastest fix for the shortest games, which are the cheapest wins in the fresh set.
- **Test.** Large both sides + GST Medium; babies within 10 of a king at r75-100 + king death round. **Phase:** 1 + 3.

### M27 flip math — the closest win in the screen was lost purely on cat damage (quantified)
- **Observation.** 3Mice ZeroDay ba: lost 48-52 on points. Shares: cat 40/60 (bossbot 200 vs 3Mice 300), kings 56.7/43.3 (bossbot bank ~11754 vs 8988), cheese 55.6/44.4 (bossbot transferred 27025 vs 21570). We WON kings and cheese and lost ONLY on cat. +100 cat damage → cat 50/50 → bossbot points = 0.5*50 + 0.3*56.7 + 0.2*55.6 = 53.1 → WIN 53-47. The ab game (39-61, cat 120v360) needs +240 cat just to tie — ba is the flippable one.
- **Idea.** M27 full BRCatMicro seek-and-attack port (already queued with builder round 4) — now with a precise target: +100 cat damage on ZeroDay flips a known game. Verify the flip directly: 3Mice ZeroDay both sides, points.
- **Expected effect.** +1 known game in the fresh set, and every other ZeroDay/Meow points game gets closer (winners farm 1000-5740 cat there while we deal 0).
- **Test.** 3Mice ZeroDay both sides (points) + SPAARK Medium. **Phase:** 6 (moved earlier) + 1.

### M31. Piggyback ally/enemy counts on the existing rally squeak (NEW, cheap)
- **Observation.** Our group fight decides on LOCAL counts only (Phase 2 Presence network reverted — it displaced the SQ_ENEMY rally squeak). GST's bold/retreat uses squeak-augmented counts (sensed + squeaked, deduped, cap 45). Our rats undercount allies just out of vision → wrong bold/retreat calls in the sustained fight.
- **Idea.** When a rat squeaks an enemy location (existing SQ_ENEMY rally squeak), append its local ally count; receivers add squeaked ally counts to local counts (dedup by sender id + round). NO new squeak type, NO displacement — the Phase 2 failure mode is avoided by construction.
- **Expected effect.** Correct force-ratio calls in the r125-200 window; fewer lone-rat charges and fewer wrong retreats.
- **Test.** GST Medium both sides; babies@r125 + death round. **Phase:** 1 + 2.

### Next queue (already specified, still unbuilt — build after M30/M32/M27)
- **M17 GST flee-spawn:** king spawns a blocker rat TOWARD the threat while fleeing and outnumbered (allies−enemies < 4); cat branch places DIRT toward the cat. Adds a fighter at the point of contact during the clash + buys king survival rounds. Not in builder round 4's list (M28/M27/M29/M18) — pull it forward if M30 stalls.
- **M18 Sustain spawn** (in progress by builder round 4): respawn trigger is the cost DROP. SPAARK RatKing.java:88/105 verified poor branch (spawnCost = cheese/100+25, r<200 cap 30). Open depth question (queued): verify the HP<100 emergency second-king trigger from the playbook in SPAARK code — grep found no HP-threshold line in RatKing.java's first 120 lines; needs a targeted read.
- **M19 attrition package** (focus fire + M11): sprint/finals/3Mice games are winnable on trade efficiency — they reach parity at r125-200 then bleed slowly (die r314-864), unlike the GST clash-collapse. If M30 fixes the clash, M19 is the attrition counterpart.
- **M21/M29 faster early spawn** (in progress): GST leads 4-6x on r100 transferred; match the 19-20 rat opener.

### Merged priority — deadline (test in this order; fresh-set rate is the score)
1. **C11 fix the gate** (measurement blocker — before the fresh set runs).
2. **M30 full GST cascade** (only untested micro architecture; targets the sustained-trade deficit).
3. **M32 king anchor rule** (kills the r98 shape; cheapest wins in the fresh set).
4. **M27 cat-micro port** (quantified flip: ba ZeroDay 48-52 → 53-47 with +100 cat).
5. **M28 early fortress** (in progress) + **M29 faster early spawn** (in progress) + **M18 Sustain** (in progress).
6. **M31 piggyback counts** (cheap; if M30's cascade needs true counts to work).
7. **M17 flee-spawn** (pull forward if M30 stalls).
8. **M20 r125 scorecard** (≤12 at r125 = fail-fast; ≥15 = attrition, not competitive — do not mistake survival for winning).

## Idea mining round 6 (2026-12-04 ~03:50 EST) — M32 100-game set mined: 27/100, FIRST winner wins
Set (tag m32, rows 20261204-0312): lecture 10/10, example 10/10, benchbot 4/10, finalsbot 1/10,
3Mice 2/10, GST 0/20 (phase 1 0/10 + phase 2 0/10), SPAARK 0/10, sprint 0/10, usquals 0/10.
All-time bossbot 29/198 = 14.6% (excl. 2 BOGUS). Deadline: need ~26 more wins, ALL vs winners
(starters maxed 20/20). Death-round means (set): GST 372.6, SPAARK 366, sprint 463.1,
usquals 443.7, finalsbot 464.2 (losses), 3Mice 552.1 (losses), benchbot 535.8 (losses).
Small is the worst map vs EVERY winner (mean ~225 on losses vs ZeroDay ~555).

### What flipped and WHY (all 7 winner wins gate-PASSED)
- **3Mice ZeroDay both sides, points 74-26 / 72-28** (screen: lost 39-61 / 48-52).
  Decomposition (points.sh verbose): ab cat 1330v100 (93.0% share, 46.5 pts), kings 51.3%
  (15.4), cheese 58.2% (11.6); ba cat 650v100 (86.7%, 43.3 pts), kings 59.5% (17.9),
  cheese 55.1% (11.0). The flip was ~95% CAT DAMAGE: screen ba cat was 200v300 (40%
  share, 20 pts); M32 ba is 650v100 (86.7%, 43.3 pts) — +23 pts from cat alone, kings
  +0.8, cheese -0.1. **M27 IS NOT BUILT YET** — this cat damage came from M32's army
  survival (clustered army bumps into cats; M11 fires when no enemy rat in range).
  C13: do NOT credit M27 with this flip. M27 must prove its own marginal gain ON TOP
  of M32, on maps/opponents where the army does NOT survive in a cluster.
- **finalsbot Large ab r245, king destruction — the KING-BAIT KILL (mechanism verified).**
  RobotProbe: our king id=5 sat at (14,32) from r1 to r245 (M32 anchor, NEVER moved);
  finalsbot's king id=6 advanced (44,26)->(28,24) and died r238 (300 HP r200 -> 140 r225
  -> dead). Our army was 8v30 at r200 and we STILL won — the enemy king walked into the
  anchored cluster + traps. Anchor + fortress rally + traps = kill zone. (My idea #1,
  king-as-bait, realized by accident.) Curve: r150 our army halves 16->8 AND finalsbot's
  bank crashes 6381->1731 (~465 cheese: likely a 2nd-king formation spend) — then their
  bank recovers 1731->4231 by r225 on their 30-rat deliveries.
- **benchbot Medium ab r1314 / ba r1153, Large ab r994, ZeroDay ba r2000 points 71-29.**
  Attrition/economy wins. Medium ab: cheese 200v140 at r100 -> 310v140 r125 -> 835v210
  r200 — transferred explodes once the bank passes 2000 and M2 tiers compound. First
  time bossbot out-economied an opponent and grew past 16 rats (2nd king ~r625, army
  22-27 in the fast-screen win shape).

### Still 0 — per-opponent kill shapes (set curves, step 25)
- **GST 0/20 — TWO shapes by map.**
  Small/Medium = CLASH-COLLAPSE: Small ab army 8v16 r100 -> 4v16 r125 -> 0 by r150,
  transferred stalls ~100 vs GST 900-1435; Medium ab 15v16 r100 -> 9v16 r125 -> 4v21
  r200, transferred 150v1015 -> 185v1905.
  Large = PARITY THEN BLEED: ab 14v18 r100 -> 14v17 r125 (cat 140v70, we OUT-damage GST
  on cats here) -> 8v17 r200; ba 16v16 r125 -> 8v16 r200.
  Meow/ZeroDay = FROZEN ARMY: army HOLDS 14-16 through r200 but transferred STALLS —
  ZeroDay ba 440 FLAT r100->r225 (ZERO deliveries for 125 rounds) while GST grows
  16->27 (r125) -> 39 (r200) -> 55 (r400) and transferred 1400->3464; ZeroDay ab
  430->430->530 while GST 16->24->34. The army survives; it just never grows and
  never delivers.
- **SPAARK 0/10 — Small = RUSH KILL, rest = attrition.** Small ab r129 / ba r140
  (fastest deaths in the set). RobotProbe: our king id=3 sat at (4,24) r1-r125 (M32
  anchor, never moved; 600 HP to r100, 154 HP r125, dead r128) while SPAARK's king
  advanced (24,5)->(18,12). M32 REGRESSED Small vs the screen (r190/r185 -> r129/r140,
  ~55 rounds worse): on a tight map the anchor pins the king in its spawn corner and
  the rush kills a stationary target. Medium 302/465, Large 277/466, Meow 350/438,
  ZeroDay 538/555.
- **sprint2bot 0/10 — pure attrition, no game under r300.** Small ab: parity 16v16 r100,
  14v14 r125, 8v8 r200, then slow bleed (r326). Closest Small loss in the set.
- **usqualsbot 0/10 — Small collapse + attrition.** Small ab army 10v16 r100 -> 8v16 r125
  -> 0v16 r200 (r222); rest 359-703.

### The spawn-tier deadlock (GST big maps) — the cheapest GST flip
RatKing.trySpawn(): target = 16 below bank 2000, 22 above 2000, 32 above 2500, 42 above
3800; `if (aliveRats >= target) return;` (aliveRats inferred from rat cost). ZeroDay ba:
bank ~1470-1750 (kings metric 14701-17501) -> target stuck at 16 -> NO SPAWN for 400+
rounds while GST grows 16->55. DEADLOCK: target 16 because bank < 2000; bank < 2000
because 16 rats can't out-collect GST's growing army. GST has NO army target — spawns
whenever cheese >= 80 AND (cost <= 36/40 OR distress OR cheese >= 2000 after r100 OR
cheese >= 667 after r1900). Fix = spawn on FLOW not stock (M33). The delivery stall is
the coupled second deadlock: the 16 rats sit in DEFEND around the anchored king
(fortress rally) and never leave to collect — or GST's mass denies midfield. Either way
the anchor freezes the economy on big maps: it needs a release clause (no threat within
X for Y rounds -> release to collect) or idle rats put to CAT work (M36).

### Verdicts already in WORKLOG (for the record)
- M28 NOT the lever (benchbot Large 0-2, SPAARK Medium 0-2, ba 100 rounds worse).
  Plus 2 BOGUS SPAARK "wins" from wrong package name `spaark` (lowercase) —
  ClassNotFoundException; the fixed gate now fails those 783-byte replays. NEW bogus
  class: wrong package name in the match call — always check the simlog for
  ClassNotFoundException when a game ends in round 1.
- M30 NOT the lever (GST Medium r253/r258, mean 255.5 vs hybrid 258.5, P4 230.5).
  r125 collapse IDENTICAL under three micro architectures (8v16/8v17, transferred
  140-180 vs 820-1035). Micro scorer is NOT the binding constraint. Cat damage rose
  (280v280 at r125 ab) but changed nothing.
- C11 gate fix validated in the set: dynamic king-id detection (both starting kings in
  Turn data r1-5, >= 2 distinct ids) PASSES real games on all 5 maps; the 10 gate FAILs
  are all examplefuncsplayer (Hello-World bot: never spawns babies, never transfers
  cheese — babies@r25=0, cheese@r200=0 BY DESIGN, both kings present and acting).
  Gate FAIL on examplefuncsplayer does not mean bogus; wins count.
- C12: GST phase-2 x10 = EXACT repeats of phase-1 rounds (every death round appears
  twice: 192/192, 199/199, 278/278...). Determinism means a repeat phase adds ZERO
  information. Next 100-set: phase 2 must be a different build or map mix, not repeats.

### TOP 3 for the 10am deadline (ranked by fresh-set impact)
1. **M33 — Spawn on flow, not stock (break the tier deadlock).** Lower M2 tier
   thresholds (22 above ~1200, 32 above ~1800, 42 above ~2500) OR adopt GST's spawn
   rule (spawn whenever cheese >= 80 AND cost <= 36/40 or distress). The GST big-map
   games are the cheapest flips — the army already survives there; it just never
   grows. Test: GST ZeroDay + Meow both sides; babies@r200 (16 -> 25+?), transferred
   @r200, death round. Phase 3.
2. **M34 — Map-dependent anchor (Small = flee, big = anchor).** M32 regresses Small vs
   rush (SPAARK Small 190 -> 129). On Small — or when the enemy king is within ~15
   and our army is smaller — the king must FLEE/kite away (old M10 behavior), not
   anchor. Gate the anchor on map area (or enemy-king distance): anchor only if the
   king can hold >= 15 tiles from the enemy king, else run. Test: SPAARK Small both
   sides (target: survive past r200) + GST Small; confirm no regression on Large /
   ZeroDay. Phase 1.
3. **M35 — King-bait trap (deliberate).** The finalsbot win was an accident: anchored
   king + clustered army + traps killed an advancing enemy king. Make it deliberate:
   when the enemy king advances within ~25 of our anchored king, HOLD the cluster
   (don't chase), keep traps between, focus fire the king. Test: finalsbot Large both
   sides + SPAARK Medium; enemy-king deaths + death rounds. Phase 1/5. (My idea #1,
   now with a verified mechanism.)

### Queue (specified, unbuilt)
- **M36 — Idle-rat CAT work.** During the GST big-map frozen stall, 16 idle rats sit
  around the king for 400 rounds doing nothing. M27's CAT state with a "clustered but
  idle" trigger (no threat within ~25 for 50+ rounds, raw == 0) puts them on cats:
  cat is 50% of points in coop. Test: GST ZeroDay ba — cat damage 40 -> 500+?
  Phase 6/1.
- **M27 cat-micro port — BUILT, in A/B now** (src/bossbot: CAT guards in BabyRat.run,
  runCat(), Micro.doCatMicroMove(); design in /tmp/bc26/m27-design.md). Expected
  marginal gain on 3Mice ZeroDay is now SMALL (M32 already flipped it via incidental
  cat damage); M27's value is SPAARK/finals/Meow-ZeroDay points games where cat is
  still 0. Mine its A/B games as they land (3Mice ZeroDay both sides + SPAARK Medium);
  the pass bar is cat damage UP vs the M32 build on the same matchups, not just wins.
- **M29 faster early spawn** (19-20 rat opener; GST leads 4-6x on r100 transferred) —
  the Small/Medium clash fix. **M18 Sustain spawn** (mean-reversion respawn trigger).
  **M31 piggyback counts** on the rally squeak. **M17 GST flee-spawn** (blocker rat
  toward the threat while fleeing).
- **r125 predictor refined (M20):** r125 <= 12 = fast death; but GST big-map games show
  army 16 at r125 and STILL lose (frozen-army shape). r125 predicts the CLASH shape
  only. Add a r200 check: transferred < 600 at r200 vs a winner = income death even
  with army parity.

## Idea mining round 7 (2026-12-04 ~07:00-07:45 EST) — final deadline 100 mined (27/100) + M41/M42 screens
- Tools REBUILT in the scaffold dir (the /tmp copies were lost to VM wipes):
  `CurveDump.java` (per-round team series, same cols as the lost original:
  $2/$3 transferred, $6/$7 babies, + kings/cat/traps), `KingProbe.java`
  (king HP/pos/bank/nearest-enemy/allies25/enemies25 per sampled round;
  bank decoded from teamAliveRatKings = numKings + 10*globalCheese),
  `CarryDump.java` (raw cheese carried per team per round). All compile to
  `build/mining/` with the points.sh classpath. Curves + probes for the
  final 100 preserved in `mining/r7-final100/` (90 replays, 35M — the
  untagged files ARE the final set; later builder sets will overwrite
  matches/, the copies are safe). Fresh points in
  `mining/r7-final100/points-fresh.csv` (points.csv rows for untagged
  filenames are STALE — C8 confirmed: benchbot wins showed 15-85 from an
  old game; fresh values are 97-3 king kills, 71-29 / 74-26 / 72-28 points).
  Aggregate script: `mining/r7-aggregate.py`.
- **C14 — WORKLOG's all-time count is stale.** The FINAL-100 entry says
  "86 real wins / 849 rows" — 86 was the 00:49 watch count. Verified from
  the file: 184 real wins / 847 real rows (21.7%; 21 duplicate loss rows,
  2 BOGUS excluded). Use 184/847, not 86/849.
- **The final 100, per-opponent x map death-round means:** Small is the
  worst map vs EVERY winner (SPAARK 134.5, GST 195.5, sprint 323, usquals
  227.5, finals 225, 3Mice 243); ZeroDay is the best survival map
  (GST 643, SPAARK 546.5). GST Small 195.5 vs GST ZeroDay 643 — 3.3x.
- **r125 predictor REFINED (M20, supersedes the round-6 version):**
  babies@r125 ≤ 15 → 1 win in 26 games (3.8%; the one win is benchbot
  Large ab at 12); = 16 → 18/55 (33%); ≥ 17 → 8/9 (89%). The threshold
  is 16, not 12 — below 16 you almost never win, at 16 you win a third,
  above 16 you almost always win. (Partly circular: >16 means the bank
  passed 2000 and the M2 tiers let the army grow — but as a fail-fast
  signal it is sharp: ≤15 at r125 = the game is lost.)
- **r200 income check REFINED:** vs GST/SPAARK/sprint/usquals the
  transferred@r200 ratio (ours/theirs) is 0.13–0.61 in ALL 32 games —
  never above 0.61 (closest: usquals ZeroDay ab 1305v2135). Two games
  break the "transferred <600 = death" rule the other way: SPAARK Large
  ba 790v545 and SPAARK Meow ab 760v1775 — we led or nearly led on
  income at r200 and STILL lost. Income is necessary but not sufficient;
  the army collapse that follows is what kills.
- **The unified loss shape (all 40 games vs the big four):** army parity
  through r100–125, then a COLLAPSE in the r125–250 window (sprint Small
  ab 14v14 → 9v14 at r125–150; SPAARK Large ba 15v16 → 8v12 at r200–250;
  GST Medium ab 15v16 → 9v16 at r100–125), then income freeze + bank
  drain + king death by bites/starvation 100–300 rounds later. The
  r125–250 trade IS the game; nothing downstream matters.
- **Small kill shapes (KingProbe, final 100):** TWO shapes, one cause.
  (a) RUSH (SPAARK Small ab r129): enemy mass at the king by r10–20
  (8 enemies within 25 at r10), king HP 600 until r100, bank drains
  2488 → 115 by r100 (no deliveries — the whole army brawls at the
  king), then starvation + bites kill it in 29 rounds. (b) SIEGE
  (sprint Small ab r326): 200-round standoff at the king (allies25
  8–17, enemies25 9–17, king HP 600 until r300), bank bleeds to ~45,
  then the last allies die and the king is bitten down in ~25 rounds.
  In BOTH shapes the king is fine on HP and dies on BANK. The enemy
  king is the mirror image: it ADVANCES to mid-map (~19,10), camps
  there with its army, HP 600 the whole game, bank recovers
  (GST Small ab: 932 at r100 → 1535 at r192) while ours drains to 0.
  The fight happens entirely at OUR king; theirs is never threatened.
- **M37b Small, sharpened:** the picket kept the king's HP up (582 for
  150+ rounds) and the bank higher longer (SPAARK Small ab: 540 vs 115
  at r100) — but the bank STILL hit 0 (r200) and the king starved/died
  (r226). M37 delays the same death; it doesn't change the income.
  Conversion needs INCOME during the siege, not more defenders.
- **CarryDump findings (the delivery failure, quantified):**
  (a) Big maps: our rats DO pick up cheese (7–13 holders, ~160 raw
  carried, FLAT r50–r400 on GST ZeroDay ba) but NEVER deliver it
  (transferred flat 440) — the BUILD_KING pin (StateUpdater.decide:
  branch (d) outranks the RETURN branch (e)). GST's rats hold 400–500
  and deliver continuously. (b) Small: our rats don't even pick up
  (carried 0–20, 0–1 holders) while the enemy carries 55–200 — the
  DEFEND/BUILD_KING pins keep them at the king, and `runDefend()`'s
  idle branch does literally NOTHING when no enemy is sensed that turn.
- **Fresh points (final 100):** NO loss decided by points with our pts
  ≥ 40 — every points loss is a blowout. Points-margin ideas (M27/M39
  cat) cannot flip any loss in this set. Flips must come from
  king-survival / king-kill games, not points.
- **M41 verdict — NOT THE LEVER, REVERTED (screen 2026-12-04 ~06:55 EST).**
  GST Medium ab L r247 (M32 r278, −31), ba L r307 (r285, +22); SPAARK
  Medium ab L r288 (r302, −14), ba L r417 (r465, −48). 0–4, mean death
  round 314.75 vs M32's 332.5. Same collapse shape (army halves
  r100–150, transferred freezes ~200–500). The Sustain override never
  changed the trade. Design in design/m41-design.md (override, not
  replacement — the purist SPAARK port was rejected: its pre-r200
  spawnCost ≤ 30 cap would gut our 16-rat opener). Code fully reverted
  (0 M41 refs in src/).
- **M42 verdict — FIRES 33x, CHANGES NOTHING, DEAD (screen 2026-12-04
  ~07:00 EST, corrected by dbg2 log).** GST Medium ab L r278, ba L r285,
  SPAARK Small ab L r129, ba L r140 — ALL FOUR reproduce the M32
  baselines EXACTLY, to the round. The builder's diagnostic (SYSOUT,
  SPAARK Small ab, tag -m42dbg2) proves the branch DOES fire: 33
  FLEE-SPAWN lines r96–r129 (e.g. r96: threat d2=17, allies 7,
  enemies 1, cost 20, cheese 205, fire=true, acted=true). It fires and
  changes nothing: the blockers spawn adjacent to the king INTO a lost
  brawl and die without effect (allies 7 → 0 by r127; the last spawns
  at r127–129 fire with allies 0, enemies 3, cheese 19–23, while the
  king dies). Same lesson as M29: extra rats die in the same clash.
  The earlier "never fired / anti-correlated action" hypothesis was
  WRONG — the log disproves it. Design in design/m42-design.md.
  Recommend revert (provably inert on the win metric; keep the base
  clean). If the idea is ever revisited, the blocker must spawn EARLY
  (before the brawl is lost) or AWAY from the king — adjacent-to-king
  spawns in a lost fight are free kills for the enemy.
- **C15 — M45's mechanism verified in code:** `BabyRat.run` step 3 sets
  `microRange = 2` for assembling rats — they enter micro ONLY when an
  enemy is ADJACENT to the rat. That is exactly the M38 lecture-Small-ab
  shape (10–17 babies watched 2 rats bite the king to death).
  `runBuildKing()` compounds it (rat within dist² ≤ 2 of formLoc just
  `return`s). M45 raises the range to 9 only when the enemy is already
  at the form.

### TOP RANKING for builder round 6 (by expected wins in the next 100-set)
1. **M43 — Focus fire (shared attack target).** The ONLY queued idea
   that targets the r125–250 trade directly: squeak the lowest-HP
   sensed enemy as e1, receivers attack it before their own-lowest-HP
   fallback. No new squeak, no new micro architecture. Design in
   design/m43-design.md. Expected +1–3.
2. **M45 — BUILD_KING rats fight when the enemy is at the form.**
   Fixes a PROVEN kill shape (M38 lecture Small ab) with a 3-line
   condition (microRange 2 → 9 when the enemy is within 9 of the form).
   Design in design/m45-design.md. Expected +1–2.
3. **M46 — Carrier-first BUILD_KING (surgical M38).** Reorder only:
   a rat holding raw cheese RETURNs before joining a form (no timeout /
   cooldown change — M38's poison isolated out). Unfreezes ZeroDay/Meow
   income (440 → 800+ target). Design in design/m46-design.md.
   Expected +1–3.
4. **M47 — Fortress collect rotation (Small siege income).** Idle
   DEFEND rats (arrived, no enemy sensed, king HP ≥ 500, bank < 1500)
   collect cheese within 12 tiles of the king instead of standing
   still. Sprint Small is the flippable one (parity + income lead at
   r100). Design in design/m47-design.md. Expected +1–3.
5. **M44 — Piggyback counts.** Counts infra exists but is OFF
   (`countsFromSqueaks = false`, zero Presence call sites); the swap
   (Presence instead of SQ_ENEMY in sustained fights) is cheap, but
   the collapse is a damage-output gap, not a wrong-call gap.
   Design in design/m44-design.md. Expected ~0.
- M41/M42: DONE, both dead — do not 100-set either, do not stack them.
  Next 100-set candidate (after screens): M32 + M43 + M45 + M46 (+ M47
  if its Small screen passes) — the stack attacks the trade (M43),
  the king-watch shape (M45), the delivery freeze (M46), and Small
  income (M47) together. Honest expectation for the burst: +2–5 wins
  on the next set (27 → ~30), not 53 — the big four still need the
  trade flipped, and no single idea has done that yet.

## Idea mining round 8 (2026-12-04 ~07:57-08:10 EST) — stack set mined (24/100, REGRESSION)
- Full detail: mining/r8-summary.md. Analysis: mining/r8-analysis.py.
  Curves: mining/r8-stack100/ (reused from failed round 8; kings/carry for 7 key
  games already there). Set: last 100 rows (ts 1252 + 1255 x10). 24/100 vs M32's
  27/100. Per-opponent: example 10/10, lecture 9/10, benchbot 3/10, 3Mice 2/10,
  finalsbot/GST/SPAARK/sprint/usquals 0/10. All-time bossbot 208/944 = 22.0%
  (dedup, excl. 4 BOGUS).
- Lost wins: finalsbot Large ab W r245→L r331, benchbot Large ab W r994→L r592,
  benchbot ZeroDay ba W r2000pts→L r788, lecture Small ba W r742→L r611.
  Gained: benchbot ZeroDay ab L r718→W r2000pts (stack FIXES delivery there:
  trans 1370 vs 510, bank holds 14162 vs 6452 — cluster-vs-income trade, and
  the cluster is worth more).
- **Diagnosis (revises round 6): the kill cluster is fragile — EVERY addition
  thins it.** M32's rats are STICKY (microRange 2, BUILD_KING pin, DEFEND idle =
  stand still) so the enemy king walks into the form + traps and dies. M43
  chases a shared target, M45 sends form rats out to meet enemies, M46 pulls
  carriers out of forms, M47 pulls defenders off to collect. Proof: the
  M32+M43+M45 sanity screen ALSO loses the r245 kill (finalsbot Large ab L r362,
  enemy king HP 600 throughout) — M43/M45 alone break it, no M46/M47 needed.
  KingProbe, finalsbot Large ab: stack curves ~identical to M32 through r200,
  but allies25 at our king 9–11 (r230–250) → 0 by r280, enemy mass (25–30)
  camps our king, HP 580→0 r280–331, bank 1 from r290; enemy king HP 600 all
  game. M43+M45: same shape, slower (allies25 → 2 by r350, our king dies r362).
- **Delivery freeze (CarryDump):** lecture Small ba stack — 17 holders carry 540
  raw at r375, trans FLAT 770 from r125 to game end (M32 delivered to 1450 by
  r200 and won). Likely path: M47 sends idle DEFEND rats to collect; once
  holding cheese they fall into the BUILD_KING branch, which outranks RETURN
  (round-7 finding), so they hold forever. M46 only frees rats already in a
  form — it does not free M47's DEFEND collectors.
- **Lecture Small ba shape:** our king (B, id 4, (15,4)) HP 260→20 while 30
  allies stand within 25 and only 4–6 lecture babies are near — army present
  but passive. Benchbot ZeroDay ba: king dies r788 in corner (38,1) with 2–10
  allies, bank 43. Benchbot Large ab: king chased to (39,35) corner, dies r592.
- **r125 predictor holds (threshold 16):** stack set ≤15: 1/29, =16: 11/44 (25%),
  ≥17: 12/17 (71%) vs M32's 1/26, 18/55 (33%), 8/9 (89%). The ≥17 bucket fell
  89%→71% — the stack wastes a winning army. Failure is positioning/delivery,
  not army size.
- **C16:** CurveDump vs CarryDump babies disagree (finalsbot r125: 16 vs 20).
  Use CurveDump for the predictor; do not mix the two in one table.
- **Ranking for the rest of the burst (~2h40m): pure M32 is still the best
  measured build; expect the final number to stay ~27/100; 53 is out of reach
  this burst.** 1. **M48 — King-guard (NEW, narrow, cluster-safe):** any rat
  within 9 of OUR king attacks an enemy adjacent to the king. No chase, no
  collect, no form exit — cannot disperse the cluster. Screen on lecture Small
  ba + finalsbot Large ab. Expected +0–2. 2. **M49 — DEFEND carriers return
  (NEW, narrow):** a DEFEND rat holding raw cheese RETURNs before collecting
  more (M46's idea where the freeze actually lives). Screen on lecture Small
  ba. Expected +0–1. 3. M43+M45 alone — screened, loses the kill (L r362);
  do NOT 100-set. 4. M44 — still ~0. 5. M46/M47 — do not re-stack without M48.
  Suggested plan: screen M48 (+M49 if M48 passes), then ONE final 100-set on
  the best of {pure M32, M32+M48, M32+M48+M49} before ~10:30 EST. If no screen
  beats M32's lost games, the final set is pure M32.
- **Pending:** M32+M43+M45 100-set (builder round 7, running at ~08:00 EST, 5
  game processes live, results still 969 rows). Mine when it lands — expect
  ~24–26 given the screen keeps the finalsbot loss.

## Miner round 9 (2026-12-04 ~08:42 EST) — M32+M43+M45 set mined: 24/100
- Set (ts 1332 + 1336): 24/100, regression vs M32's 27. All-time 232/1065 real = 21.8%. Detail in mining/r9-summary.md; curves in mining/r9-set100/ (90 games, manifest + kings/carry for 5 key games).
- Round-8 diagnosis CONFIRMED in-set (finalsbot Large ab L r362): enemy king HP 600 all 362 rounds, advanced to (30,20) by r75, camped, bank recovered 228→1503; our king anchored, HP 600 to r325, bank 470→0, allies25 9–11 thru r300 → 2 by r350. Set file byte-identical to the --m43m45 screen file — screen game IS the set game.
- r125 predictor HOLDS: ≤15 → 1/27, =16 → 15/54 (28%), ≥17 → 8/9 (89%) — vs M32's 1/26, 18/55, 8/9. The ≥17 bucket is intact (full stack wasted it: 12/17 = 71%). M43+M45 thins the marginal =16 cluster; the 3 lost M32 wins sat at =16 (benchbot Medium ab, ZeroDay ba, finalsbot Large ab) and ≤15 (benchbot Large ab 14).
- Benchbot ZeroDay ab annotation VERIFIED: fresh PointsDump 89–11, decided_by_points; benchbot babies 20@r25, transB 0@r100 and 0@r200 (first delivery after r200) → gate cheese-leg FAIL only; transferred 12,668 total. Win counts, annotation sound.
- Lost wins: Medium ab 16@r125 → dead r679; Large ab 14@r125 → dead r456; ZeroDay ba ours 16@r125, trans 335→1708, bank 13151→10, babies 0@r497 (benchbot out-delivered late 0→3400, not a frozen start). Gained ZD ab: delivery not frozen (carried 140–1475, trans 1225@r200). 3Mice ZD wins reproduced (ab cat 90→1700, ba 0→390).
- Verdict: M43+M45 net −3, do not stack or re-test. Pure M32 (27/100) still best. Final-set candidate stays {M32, M32+M48, M32+M48+M49}.
- Status 08:42 EST: M48/M49 screens NOT yet landed (results still 1069 rows, no round-8 WORKLOG entry). Builder ran a --m32check verify 13:41 UTC. Standing by to mine screens (lecture Small ba + finalsbot Large ab: M48 cluster intact? allies25 thru r280 + kills? M49 delivery unfreezing? trans past r125?) and the final 100-set.

## Miner round 10 (2026-12-04 ~09:00 EST) — M48/M49 screens mined; final set pending

- Screens (rows ts 1341-1344): M32 verify finalsbot Large ab W r245 EXACT. M48: lecture Small ba
  W r558 (M32 W r742, -184r), finalsbot Large ab W r245 (kill intact), gate 2/2 PASS. M49: lecture
  Small ba W r560, finalsbot Large ab L r322 (kill lost). M49 REVERTED; final build M32+M48.
- M49 finalsbot mechanism (preserved replay mining/r10-screens/m49-finalsbot-Large-ab-L322.bc26
  vs M32 win in mining/r7-final100/): identical thru r100 (transA 220/220, bank 825/825, babies
  16/16). r125 M49 already delivering more (transA 320 vs 280). r150 decisive: their bank 598
  vs 173. M32 r160-245: their king HP 580->40, dies r238 at (28,24); our allies25 grows 18->31.
  M49: their king HP 600 throughout, retreats to (22-24,15-21), bank recovers to 1459; our
  allies25 collapses 10->0, babiesA 0 by r300, our king dies r322 bank 0. M49 delivers MORE
  cheese overall (transA 590 vs 440) but loses the king race — kill traded for ~+150 cheese.
  M49 peels the kill squad off their king at the r125-150 trade; ring thins, king walks out.
- M48 lecture (preserved replay, rounds=558 identifies it as M48's game): our king HP 600 all
  game, bank ~1900-2480, allies25 16->30, enemies25 1-6. Win 184r faster = king-guard killing
  approaching lecture rats, not a delivery change (CarryDump: carriedB 40-180 held throughout).
  M48 vs M49 lecture 558 vs 560 = noise.
- M48 finalsbot: NO replay survives (overwritten by M49's loss). Outcome evidence only: W r245,
  the EXACT round as M32 verify + original set win — in a deterministic engine the game played
  (near-)identically, so M48 most likely never fired there (no enemy adjacent to our king
  before the kill) or fired without effect. M48 does not break the kill (inference, not probe).
- Why M48 keeps the kill and M49 loses it: M48 acts only when an enemy is ADJACENT to our king
  (defensive, no chase, no departure from the form); M49 acts whenever a DEFEND rat holds cheese
  (carriers leave the form/ring to deliver).
- Verdicts: M48 KEEP — first idea that keeps the r245 kill AND speeds a win. M49 DEAD — net
  negative on the finals shape; do not re-test, do not stack. M43+M45 verdict stands (net -3).
- Final set (M32+M48, tag m48) running since ~08:56 EST, must finish by ~10:30. Mine when it
  lands: overall % + per-opponent split + diff vs M32's 27/100. Does M48 add wins or hold 27?
- FINAL SET LANDED 27/100 (09:26 EST, rows ts 1345-1424): TIED with pure M32 — does NOT beat
  it. Phase 1: 27/90, phase 2 GST repeats 0/10. Per-opponent: example 10/10, lecture 10/10,
  benchbot 3/10, finalsbot 1/10, 3Mice 3/10, GST/SPAARK/sprint/usquals 0/10. All-time 263/1170
  = 22.5% (excl. 4 BOGUS). Diff vs M32 (verified row-by-row): benchbot 4->3 (held Medium ba
  r1153->r882 + Large ab r994->r2000pts; lost Medium ab r1314 + ZeroDay ba r2000; gained ZeroDay
  ab r2000); 3Mice 2->3 (held both ZeroDay points wins; gained Meow ab r728); finalsbot Large ab
  r245 kill HELD (exact round, 3rd reproduction); lecture Small ba r742->r558 in-set. Net 27=27.
  M48 is the ONLY stack that does not regress — but adds no wins. C17: run future sets at 4
  concurrent, not 5 — first attempt OOM-killed at 50/90 (5 JVMs > ~6GB cap); resume at 4
  concurrent completed all 50 (plus a VM replacement mid-resume wiped /usr/lib/jvm, restored).
  Burst verdict: M32 and M32+M48 joint-best at 27/100; every other stack regresses; no idea
  flipped a game vs GST/SPAARK/sprint/usquals (0/40 in every set). Burst's real gains: M48
  (cluster-safe template) + delivery-freeze + r125-250-trade diagnoses for the next burst.

## Miner round 11 (2026-12-04 ~10:45 EST) — M48-set games mined; M50/M51/M53/M58 designed
- Mined the M48 set's composition change (detail mining/r11-summary.md; curves/kings/carry
  mining/r11/). 3Mice Meow ab W r728 IS M48's win, mechanism-consistent: our king HP 590
  at end, bank 6 @r675 → 200 @r728 (survived by ~50 rounds of bank); their king died by
  DAMAGE (HP 540→20, r650–728, bank 4150); their army thinned 28→20 while camped on our
  king. M32 baseline L r960: army 16→8 @r650–700, bank 0 @r825, king died with 6–9 allies
  vs 21–26 enemies. Not probe-proven (nearest enemy 2.8–5.7 in step-25 samples, above the
  dist²≤2 trigger) — stated as inference.
- benchbot −1 is NOISE, not mechanism: Medium ab L r1066 — bank never recovered (680 @r100,
  1 @r1000), no second king formed, army 16→11 @r375; M32's W r1314 had bank 13901 @r350
  and army →41. ZeroDay ba L r595 — army died r425–475, bank 85 @r425; M32's W r2000pts
  survived at 4–8 babies r300–600 on cats (200 dmg). M48 trigger never fired in either
  (nearest enemy ≥2.2 / ≥3.6 in samples). M48's true value: +1 (Meow) at 0 cost; 27=27
  understates it slightly.
- M48 code facts (BabyRat.java:67): trigger enemy dist²≤2 from nearest king; guard rat
  within dist²≤81 (9 tiles) that senses the king-biter. `G.nearestKingLoc()` is PER-RAT
  nearest — both kings already covered. M54 (second-king guard) is a NO-OP: dropped.
- New designs (design/): 1. M53 form-anchored focus fire (+1–2) — M43's shared target
  with M48's leash: receiver fires only if rat within 9 of king AND target within 12 of
  king; no movement change, do NOT touch attackTarget. Only idea attacking the r125–250
  trade with the cluster intact. 2. M50 guard radius 2 (+0–1) — trigger dist²≤2→≤4, one
  constant. 3. M58 guard-triggered king traps (+0–1) — king drops a rat trap toward the
  enemy when the guard triggers (reuse placeTrap2Out). 4. M51 guard radius 12 (+0–1) —
  guard 9→12; weakest evidence (inner ring did the work). Dropped: M54 (no-op), M55/M56
  (~0, no data), M57 (M41+M42 dead).
- Builder round 9 status: M46 (carrier-first BUILD_KING, isolated from M38) screening NOW
  (GST ZeroDay ba/ab, Meow ab, lecture Small ba, finalsbot Large ab; 1–4 game processes;
  no rows yet, 1174). Queue after M46 resolves: M53 → M50 → M58 → M51. Screen each
  (finalsbot kill must hold), then a 100-set on the best stack before ~14:30 EST (C17:
  4 concurrent, not 5). Do NOT re-mine the M32+M48 final set (round 10 did it).

## Miner round 12 (2026-12-04 ~12:00 EST) — set #1 mined: 26/100, benchbot driver confirmed
- Set (ts 20261204-1125 + 1145): 26/100. Lecture 10/10, example 10/10, benchbot 2/10, finalsbot 1/10 (Large ab W r245 kill HELD, exact), 3Mice 3/10 (Meow ab W r728 + both ZeroDay r2000pts held), GST 0/20, sprint/usquals/SPAARK 0/10. All-time TRUE: 289 real wins / 1270 non-BOGUS rows = 22.8% (WORKLOG's "293" counts the 4 BOGUS wins — corrected here; pre-set baseline was 263, not 267). Curves/kings/carry in mining/r12/ (set-1 replays preserved there; matches/ replays are being overwritten by M34 screens).
- **Benchbot diff, game by game (M32 ts 0827 → M48 ts 1345 → set #1 ts 1125):** Small A/B, Medium A/B, Large A/B identical rounds in M48 and set #1 EXCEPT ZeroDay ab. Medium ab W1314 → L1066 (flipped in the M48 set; round 11: noise, M48-neutral). ZeroDay ba W2000pts → L595 (flipped in the M48 set; round 11: noise). **The ONLY M48→set-1 flip is ZeroDay ab: W r2000pts → L r1297.** Meow ab 421→423 and ba 847→907 (round shifts, same outcomes) prove the wider guard FIRED and changed trajectories; ZeroDay ba reproduced r595 EXACTLY (guard inert there).
- **ZeroDay ab mechanism (curves + KingProbe + CarryDump, mining/r12/zd-ab-*):** deliveries FROZE r100–250 (transA flat 355; 14 holders carrying 655 raw at r250) vs M32's continuous delivery (410→730); NO 2nd king EVER formed (131 KingProbe samples, only king id 1) vs M32's 2nd king by r125. Mid-game was actually STRONGER than M32 (23–25 rats, bank 2490 @r440, trans 3350 @r500 vs M32's 8 rats / bank 228 / trans 2473 @r500) — then the r525–650 trade collapsed it: enemies25 at our king 7→12 @r520–560, allies25 26→10 by r660, babies 23→8 by r700, bank 2020→322; benchbot out-delivered in the window (their trans 1120→2815 vs ours 3350→3785). King HP 600→574 @r570, 552 through r700, 218 from ~r1100, died r1297 starved/bitten with 5 allies vs 15–16 benchbot rats, bank ~48.
- **Verdict on the guard:** the radius widening (M51, 9→12) is the prime suspect — it pulls collectors/form rats from 10–12 tiles out into king micro, freezing deliveries and blocking formation on the big open map, and the game then hinges on the r525–650 brawl at the king, which benchbot wins on economy. M50's trigger alone (dist²≤4) held all three screen games at EXACT M48 rounds, so the trigger is not the suspect. BUT this is n=1 on a knife's-edge matchup (three builds, three outcomes: M32 L718 / M48 W2000pts / set-1 L1297), and the M48 win replay did NOT survive — so M48-vs-set-1 is outcome-only, and the mechanism is suspect, not probe-proven. Net: M50/M51 = −1 measured, +0 elsewhere. M50/M51 are NOT "confirmed +0" (WORKLOG's set-1 line overstates it).
- **Meow (set-1 curves, mining/r12/meow-*):** ab L423 (was L421 — same shape, king dies with 3 babies vs 16, benchbot out-delivered 2×); ba L907 (was L847 — +60r survival, army pinned at 7–8 babies from r575 on, bank 1000–1500, slow bleed, king dies with 1 baby). Guard buys survival, no win.
- **C18 — Sripad 11:54 EST: "keep improving, use anything, no rules"** — builder told to keep trying past M34 if it fails, wild ideas included, until ~14:45. The dead list below still stands (those ideas are dead on evidence, not on rules); the no-rules opening licenses NEW wild ideas, not re-testing dead ones.

### Ranked queue AFTER M34 (for the remaining ~2h45m; each set ~35–50 min, room for ~2 more sets)
1. **M59 — Drop M51, keep M50 (M32+M48+M50).** One-constant revert (guard radius 12→9, trigger dist²≤4 stays). Directly targets the measured −1: if ZeroDay ab returns to a r2000 finish/points win and the rest holds, the set returns to 27/100 with M50's wider trigger in place. Screen: ZeroDay ab + finalsbot Large ab (kill must hold) + Meow ab (hold r728). Then set #2 on M32+M48+M50 (+M34 if it passes).
2. **M31 — Piggyback ally counts on the rally squeak.** Only untested cheap idea that targets the r125–250 trade with true force ratios. Appends the sender's local ally count to the EXISTING SQ_ENEMY rally squeak; receivers add squeaked counts to local counts (dedup by sender id + round). No new squeak type, no displacement — M44's failure mode avoided by construction. Screen vs GST Medium (r125/r200 army + death round). Design gap: none written yet — builder writes design/m31-design.md from IDEAS.md round 5 (M31 spec) before building.
3. **M65 — Cat-bomb probe (WILD, Sripad's idea #10).** Diagnostic first, zero build cost if it fails: do cats damage kings at all? One curved diag game (KingProbe enemy-king HP vs cat proximity in a long ZeroDay/Meow replay, or a 1-game screen with SYSOUT cat/king tracking). If cats damage kings, build the herding rule (rats push cats toward the enemy king; our king already anchors, so a cat driven into the enemy king's camp is a free siege engine). If no, dead in one game.
- **Not in the top 3:** M39 late-only cat (kept design, but 3Mice ZeroDay wins already held in set #1 — marginal ~0); M15 aimed spawns (untested, cheap, but ours already spawns toward nearest mine/enemy — marginal gain unclear, no data); M4 points mode (round-7 finding stands: no points loss with our pts ≥40 — points-margin ideas flip nothing). Dead, do not re-propose: M43 family (incl. M53), M44, M46, M47, M49, M58, M41, M42.

### Miner round 12 addendum — step-5 KingProbe refutes the freeze mechanism; r625 firing + bytecode hypothesis
- **Correction to the round-12 entry above:** the "M51 pulls rats 10–12 tiles out, freezing deliveries r100–250" mechanism is WRONG ON TIMING. Step-5 KingProbe on set #1's ZeroDay ab (mining/r12/curves/set1-ZeroDay-ab-kings-step5.txt): minimum nearestEnemy in r1–250 is 4.2; NO round ≤2.0 before r625; the only rounds ≤2.0 in the whole 1297-round game are r625 (exactly 2.0) and r1297 (death). The M50 trigger (dist²≤4) NEVER fired before r625, and M51's radius only matters when the trigger fires — so neither can explain a freeze already in effect at r100. (KingProbe's nearestEnemy counts enemy-team robots only — exactly the trigger's set; cats are team 0 and excluded on both sides.)
- **What actually happened:** M48→set #1 builds are bytecode-identical (same guard loop, different constants), so the two ZeroDay ab games MUST be identical until the first trigger firing — r625, where the enemy sits at exactly dist²=4: M50 fires, M48 (≤2) does not. At r625 the game is at bank 552 / babies 14 / king HP 552; M48's game recovered from there to a r2000pts win, set #1's guard firing pulled radius-12 rats into king micro during the collapse and it never recovered (L r1297). So M50/M51 are −1 measured via a LATE boundary firing, not an early freeze. M51's radius AMPLIFIED the r625 firing; M50's trigger is what fired.
- **Prescription consequence:** dropping M51 (radius 12→9) keeps the r625 firing with a smaller ring — it may or may not restore the win; the queued screen arbitrates. Dropping BOTH (pure M48) restores 27/100 EXACTLY by determinism (byte-identical code). If the drop-M51 screen fails, revert to pure M48 — do not burn another set on it.
- **The M32→M48 divergence is separate:** M32's ZeroDay ab vs set #1's differ from r50 (transA 120 vs 155) — before any guard could fire in either build. Only code difference is the guard loop, which runs EVERY rat-turn: leading hypothesis is BYTECODE (the added loop tips rats over the per-turn cap on some turns, truncating actions). Unproven — needs a 1-game bytecode probe. Supporting evidence: M48→set #1 Medium ab curves are BYTE-IDENTICAL (no bytecode delta there — constants only), so determinism holds when the changed code doesn't execute. Consequence: every future per-turn addition must be bytecode-cheap and rarely-executing.
- **M32's 2nd king formed at r110** (KingProbe on the preserved r7-final100 replay, kingId 11865); set #1's never formed in 1297 rounds despite bank 2550 @r425. Formation gates evaluated on already-diverged state — M60's diagnostic covers it.
- **M59 numbering collision (flag for parent):** this file's queue item 1 is "M59 — Drop M51, keep M50" but design/m59-design.md (builder round 10) is "M59 — Poverty-trap release" (trySpawn target 16 + reserve 60 when army<12 & bank<600 & round>250 — a real, different idea from the Meow-ba curve). Proposal: keep M59 = drop-M51, renumber poverty-trap → M63, frozen rally → M64 (design/m64-design.md written).
- **Miner's revised ranking (after the drop-M51 screen):** 1. M64 frozen rally (only new trade idea with data support; implement bytecode-cheap). 2. M60 early second king (diagnostic-first). 3. M62 backstab engine read (investigation only). M61 map-gated cat mass → LOW priority (round-7 finding stands: no points loss with our pts ≥40; 54-46 needs no widening; benchbot ZeroDay ab dies r1297, never reaches points). M31 piggyback counts (parent queue #2) ENDORSED with a bit-budget caveat: squeak is 32 bits (4 type + 13 e1 + 13 e2 = 30 used, 2 spare) — verify the count fits before building.

## Miner round 13 (2026-12-04 ~12:30 EST) — ATTACK intel (Sripad redirect: focus on attacking, make it the best)
- Detail in mining/r13-summary.md; curves mining/r12/curves + mining/r7-final100/curves; KingProbe mining/r13/*-kings.txt; CatProbe (NEW tool, CatProbe.java) mining/r13/*-cats.txt. Builder state: set #2 (M37, defensive) ~70% done; per the redirect, finish it, then pivot to this ranking (M64 first).

### Q1 — How GST/SPAARK attack us (firsthand)
- GST Medium ba (L r305): trade r100–125 (our ring 17→6), bank 660→0 by r250, king starves. GST king ROAMS (32,39)→(36,17), never <4.1 from an enemy, takes 56 dmg ALL GAME; 2nd king forms ~r200–250; army 16→25. Our rats touched their king ONCE (38 dmg, r100–125, ~2 cheese-boosted bites), then lost contact.
- SPAARK Small ba (L r136): 12 rats camp our king from r25; ring 20→13→7→2→0; king dies by DAMAGE (HP −139) with 12 enemies adjacent. SPAARK king sits mid-map (10,19), HP 600 untouched, nearest enemy never <14.2.
- GST Small ba (L r199): same siege, 16 rats; ring 14→12→5→0 by r150; king starves. GST king (10,19), HP 600 untouched.
- What they do that we don't: SPAARK babies hunt a visible king (+100 target weight, dedicated turn-to-king movement; a king within ~10 tiles outranks any adjacent baby). GST micro bites the king when adjacent (priority 4) and the king roams to mines/center. OUR movement destination = nearest sensed enemy BABY; the king is only the fallback when nothing is sensed/heard — our rats NEVER move toward their king.
- The trade loss is NOT the micro rule: M30 ported GST's FULL cascade (design/m30-cascade.java, zero additive weights) and the collapse was IDENTICAL. M30 changed HOW our few fighters fight, not HOW MANY fight or WHERE: 11–12 of our 16 rats are BUILD_KING-pinned at the form while GST's 16 all maneuver. The trade is fought ~5v16 locally. The lever is force allocation + destination, not micro scoring.

### Q2 — How our attack works when it works
- finalsbot Large ab W r245 (only king kill, 10×): their king ADVANCES (44,26)→(28,24) into ~16 tiles of our king and dies to focused damage (600→0 over r150–245, ~6 dmg/round). BOTH kings are sieged at once; we win the race because their king walks INTO our form. Their cats deal 1590 damage TO cats (points, irrelevant to a king kill). Points 11–89 against us — we win by the kill, not points.
- Why it doesn't generalize: it needs the enemy king to walk into our fort. GST/SPAARK kings never do (HP 600 untouched in all 4 kill games). Our rats must GO to their king — a hunt we do not have.
- 3Mice points wins: ZeroDay ab 74–26 (cat 1330v100 = 93%), ba 72–28 (cat 650v100). Points only decide games that REACH r2000 (3Mice/benchbot); GST/SPAARK kill us at r130–300, so cat damage is NOT a kill lever against them.
- CatProbe verdict: cats are a NON-factor in our losses — 0 of our rats within 5 tiles of a cat at every sample in SPAARK Small ba; cats never within 9.5 tiles of our king in any kill game. A cat sat 3.2 tiles from finalsbot's king for 100+ rounds and their army still grew 28→31. M65's premise (herd the cat onto the enemy king) is dead on spec + data: cats CANNOT pounce on a king and scratch a king only when blocked (20 dmg, slow); attack-mode targets are rats. What cats CAN do: pounce/move-over kills ANY baby rat instantly; feeding (throw a ratnapped enemy rat into the cat) kills it instantly AND sleeps the cat 2 turns — that's M68.

### Q3 — Ranked attack upgrades (attack only; defense/economy deprioritized)
1. **M64 frozen rally** (design exists) — pin attackTarget at first contact; inverse of the M53 lesson. Attacks the trade. Bytecode-cheap. Screen per design; kill must hold.
2. **M66 king-hunt** (NEW, design/m66-design.md) — ATTACK-state rats move toward a SENSED enemy king (+100 weight, SPAARK-style) instead of the nearest baby; bite order already favors the king when adjacent. Generalizes the r245 kill: 5 hunters × 10 dmg = 50/round → a 600-HP king dies in ~12 rounds of contact (vs 95 rounds at 0.6 rats in the finalsbot game). Gated: sensed king only (no symmetry chase — repeats M43/M45); ATTACK rats only, ring stays. Screen: GST Medium ab/ba (king HP @r150/r200, death round), finalsbot kill must hold.
3. **M31 piggyback counts** (round 5) — append the sender's ally count to the EXISTING SQ_ENEMY rally squeak; receivers add squeaked counts to local counts (dedup by sender + round). No new type, no displacement. BIT BUDGET VERIFIED firsthand (Comms.java): squeak = 32 bits (4 type + 28 data); SQ_ENEMY uses 13+13=26 bits; **2 spare bits (26–27) — a 4-bucket coarse count (0=0–1, 1=2–4, 2=5–8, 3=9+) FITS**. Targets the trade's force-ratio calls.
4. **M67 trap-carpet** (NEW, design/m67-design.md) — rat trap = 50 dmg + 3-turn stun (spec). ATTACK rats drop traps on the enemy king's path / adjacent to the king when close. 2–3 triggers (100–150 dmg) + bites is the margin a 600-HP king needs. Reuses the trap branch.
5. **M68 ratnap-feed** (NEW, design/m68-design.md) — when carrying an enemy rat and a cat is within throw range, throw INTO the cat's tile: the cat kills it instantly and sleeps 2 turns (spec-verified). Kill-confirm for ratnaps + neutralizes the cat. Reuses ratnap.
6. **M69 synchronized all-in** (NEW, wild, design/m69-design.md) — at first contact, ALL 16 rats flip to ATTACK for ~50 rounds and converge on the symmetry-predicted enemy king; then the ring re-forms. Fights the trade 16v16 at THEIR king instead of 5v16 at ours. Highest variance. Map-gate: NOT Small. Screen GST Medium ab first; kill must hold. Build AFTER M64/M66/M31 (needs the frozen rally's consolidation).
7. **M65 cat-bomb — DEMOTED** (CatProbe + spec, see Q2). Keep as diagnostic-only; do not build the herding rule.
- Deprioritized (not attack): M60 early second king (economy/rebuild), M62 backstab read (investigation), M61 cat mass (no points loss with our pts ≥40), M70 cheese-boosted king bites (tried at +5, removed: bought nothing; only as an M66 finisher if the hunt works and needs it — plain bites at 5 hunters already kill in ~12 rounds).

## Miner round 14 (2026-12-04 ~13:30 EST) — set #2 mined (M32+M48+M37, 26/100)
- **C19: M37 fires on Meow too, not just Small.** The area ≤900 gate covers Meow:
  Meow ab games are byte-identical through r150 and diverge r150–175 (transA 360 vs 420,
  kingsA 18701 vs 19301) — exactly when M37's roles dissolve. Do not assume a map gate
  covers only the map it was designed for; verify by divergence, not by name.
- **C20: M59 (drop M51, keep M50) is answered by the sets and CLOSED — no screen needed.**
  The r625 boundary firing is M50's alone (r12); keeping M50 keeps the −1. Set #1
  (M50+M51) ZeroDay ab L r1297 vs set #2 (neither) W r2000 proves drop-both is the fix,
  and it is already in the clean M32+M48 src.
- **Q1 — Lecture Small ba L r1231: M37's tax is a threshold effect + a wandering king.**
  Role-lock (6/16 rats) → early transfers lag ~30% (r50 160 vs 220, r75 285 vs 435) →
  bank peaks 1990 @r100, 10 short of the 2000 spawn threshold (target stays 16) → army
  never grows to the 24–29 mass that kills lecture's king by r558. Then the M32 anchor
  (king follows the ARMY CENTROID, RatKing.java:427-441 — not pinned to spawn) walks
  king 4 ~20 tiles into lecture's 25-trap field: 600→200 HP r250–375, dead ~r610 (damage,
  bank ~840). A 3rd king forms ~r700; both remaining kings die r1231. Lecture's king:
  HP 600→550, never threatened. Pickets DID fire as designed vs rushers (SPAARK Small ab
  babies25@r100 = 12 vs M32's 2; survival +68/+62, 0 wins flipped). M37's net: +survival
  vs rushers, −1 lecture game. Revert correct.
- **Q2 — Meow ab r601 vs r728: real but NOT systematic (butterfly, not a lever).** Their
  bank collapses ~50 rounds earlier; their king dies by damage r601 (bank 26) vs r728
  (bank 200). But benchbot Meow ab −2 (423→421), ba −60 (907→847); 3Mice Meow ba points
  identical 89–11 → 88–12. Net on Meow: 1 faster, 2 worse, 1 same. Do not credit M37
  with a Meow improvement.
- **Q3 — Benchbot 3/10: restored win is ZeroDay ab (PointsDump gate-verified).** Set #2 W
  r2000, 81–19 MORE_POINTS; set #1 L r1297 RATKING_DESTROYED with points 61–39 in OUR
  favor at death. Medium ab r1066 identical across M48/set #1/set #2 (M50 never fires
  there); ZeroDay ba r595 identical in set #1/set #2.
- **Q4 — The additive queue is truly exhausted; two structural shots left.** A new
  mechanism must change one of: (1) local numbers at the r100–125 trade (5v16 → parity)
  WITHOUT breaking kill coordination; (2) the BUILD_KING pin's opportunity cost (11–12
  rats not fighting); (3) their king's reachability (screened by 16–24 rats).
- **M71 king-advance with the formation (NEW, design/m71-design.md).** Once army ≥16 and
  bank >2000 (r≥100, enemy king sensed at least once), the king ADVANCES with the ring
  toward the enemy king — the 600-HP king becomes the tank, the pin rides with it. No
  rat-role changes (kill coordination untouched). Gate off if king HP <300, bank <600,
  no sense for 50 rounds, or r≥400. NOT Small. Falsify on GST Medium ab/ba: king dead
  before r200, or finalsbot kill lost. Prior LOW (a king that advances dies — but ours
  advances WITH 16 rats + traps, untested).
- **M72 refuse-the-trade turtle (NEW, inverse of M69, design/m72-design.md).** At first
  contact (~r31) ALL rats retreat to the king and hold the fort until r150–200, conceding
  the field — the fort is the only geometry where we win. Falsify on GST Medium: king
  dead before r300, or bank <200 at r200. Prior LOW (GST banks the free field and starves
  us anyway) but falsifiable in 2 games; closes the "did we try not fighting?" question.
- **Untested backlog (weak priors, not dead):** M60 early second king — diagnostic still
  open (why no formation in the ZeroDay ab loss despite bank 2550 > 1550 gate?), but as a
  WIN mechanism its prior is now poor (a 2nd king formed at r125 in the lecture LOSS);
  M63 poverty-trap release (design exists; spawn target 16 + reserve 60 when army<12 &
  bank<600 & r≥250; round gate keeps the r245 kill byte-identical); M15 aimed spawns
  (cheap, marginal — ours already spawns toward the nearest mine/enemy).
- **Ranking for builder round 11:** 1. M71 king-advance. 2. M72 turtle. 3. M63 poverty
  reserve. If all three die, the lever is a full rewrite of the force-allocation
  architecture (the pin itself), not another idea inside this framework.

## Miner round 15 (2026-12-04 ~13:37–14:10 EST) — M73 pack foraging mined

Detail in `mining/r15-summary.md`; new tool `BabyProbe.java` (ground-truth
baby positions per round; fix: process ALL rounds for SpawnAction
bookkeeping, print only sampled ones). Curves `mining/r15/curves/`,
KingProbe `mining/r15/kings/`, baby positions `mining/r15/babies/`.

- **C21 — [FORT] is a 5-tile-vision artifact.** King vision sqrt(25) = 5
  tiles, baby sqrt(20) ≈ 4.5 tiles 90° cone (spec). `babies25`/`enemyD`/
  `mass25` count only what the king itself senses. Probe r100 ground truth:
  allies25=16, enemies25=12 vs [FORT] babies25=1, enemyD=999. The king's
  whole defensive machinery (SOS, fortress, M48, drift gate) sees only a
  5-tile bubble; the battle is at 10–25 tiles. The king is blind, not alone.
- **C22 — the M73 pack DID cohere on Medium.** Ground truth r100: ab 16/18,
  ba 14/15, benchbot 16/16 in one cluster each. "Never cohered" was bot-eye.
  What differs is pack–king distance: Medium 9–17 tiles vs Large ~2–3.
  Mines are learned only by sensing + symmetry, per rat, by random-walk
  discovery (~75–100 rounds to converge). Medium → drift gate never fires
  (king stays home, no SOS either); Large → gate fires r125 → king walks
  out → kill breaks. Pack fragments over time as the mine depletes
  (ba 14 → 7+3 by r125).
- **Q1 — dispersion VERIFIED, refined.** Probe babiesB 16→15 (r100) →8
  (r125) →8→6→2→1; bank 18301→6601→5001→901→1; transB flat after r125.
  BabyProbe r100: 6 clusters (6,5,2,2,2,1) spanning x=11–34; worst local
  odds (0 allies, 2 foes), (1,3), (1,3); 13/18 babies have foes ≤5. Only 3
  of our babies are within 10 tiles of the king; 0 foes within 10, 12
  within 25. The fort is empty; the army dies at 10–25 tiles in local
  minorities.
- **Q3 — benchbot +540 REAL, not generalizable.** PointsDump: M73 W r774
  RATKING_DESTROYED (46–4, cheese 3115v685); M32 W r1314 RATKING_DESTROYED
  (97–3, cheese 13733v2350). Pack holds 16v16 through r450 while benchbot
  declines 16→11. Vs GST the same pack loses identically (ab/ba L r285);
  at m73ba r100 the pack fights GST's 11-mass at even local odds (median 8
  allies vs 4–5 foes ≤5) and still loses 5v1 by r125. GST's edge is
  compound: mass (16→25, 2nd king ~r190) + economy (bank 1947 vs 580 at
  r100; GST transA 775→2975, ours flat 115→190 — pack does not fix the
  delivery freeze) + micro. Benchbot never masses and never out-economizes.
- **M73b PRELIMINARY (round 13 owns the verdict; replay outcomes only).**
  GST ba/ab both L r285; benchbot W r2000 on points (not a king kill);
  finalsbot Large ab L r369, our king dead, pack wiped 16→1 by r150 despite
  the king held at [16,34]. Worse than M73 on the kill game (r369 vs r446).
  Screen bar: kill held W r245 AND benchbot W ≤ r900 AND GST ba death ≥ r350
  or babies@r125 ≥ 12. If confirmed, M73b is dead — no further M73 variants;
  the fort fight itself is lost even at home.
- **M74 nomadic mobile mass (NEW architecture).** Abandon the fort: king +
  army move together as one mass toward the enemy spawn from ~r25, navigating
  by symmetry/dead reckoning (no sensing needed). Attacks all three
  constraints: no stay-home kill to break (accept losing the finalsbot kill);
  no sensing needed (sidesteps the reachability wall); no 2nd king needed
  (the mass IS the win condition). Falsify on GST Medium ab/ba: our king
  alive past r400 AND babies@r200 ≥ 10; finalsbot Large ab: kill may be lost
  but our king alive at r300. If the mass dies en route like M66/M69 hunters,
  dead.
- **M75 squeak-mesh information layer (NEW architecture).** Every rat squeaks
  position + enemy contact every turn; movement uses the mesh instead of
  5-tile local sensing ("move toward the largest reported allied cluster",
  "flee toward the fort when the mesh shows a superior enemy mass"). Attacks
  the root cause (blindness), not the symptom (dispersion). Falsify on GST
  Medium ba: babies@r125 ≥ 12 AND ≥1 rat within 5 tiles of GST's king by
  r200. Risk: bytecode (GST's model is squeak-every-turn at bytecode cost).
- **Ranking for builder round 13:** 1. M73b screen (in flight — confirm or
  kill it, no variants). 2. M74 nomadic mass. 3. M75 mesh. If M74 and M75
  both die, there is no lever left inside this bot's framework — the next
  step is a genuinely different bot architecture (new packages, new roles,
  new information layer from scratch), not another mechanism.

## Miner round 16 (2026-12-04 ~14:48–15:10 EST) — set #3 mined (M76, 11/100) + COMBAT-ONLY ranking
- **Set #3 (tag m76): 11/100, REGRESSION by 16.** lecture 7/10, example 4/10, benchbot 0/10, finalsbot 0/10 (kill lost), 3Mice 0/10, GST 0/20, SPAARK/sprint/usquals 0/10. All-time 326/1470 = 22.2%. Every loss is king destruction except GST ZeroDay ba L r194 on points (C25). Detail + probe files in mining/r16-summary.md, mining/r16/.
- **Q1 — survival bought zero wins because the ring collects NOTHING.** transA = 0 for the entire game (GST Medium ab 777 rounds, ba 880, 3Mice Medium ab 770; 3Mice ZeroDay ab 20 cheese in 1030 rounds). BabyProbe r125: all 16 babies sit in a 6×5 box around the king — the station is 2–3 tiles from the king, mines are far, nothing is visible, so nearest-cheese priority never fires. The bank is a pure countdown: king upkeep 2 cheese/round (engine 1.2.6 measured, exactly −50/25 rounds; spec says 3, food says 2 — engine says 2); opening 2488 buys ~700–880 rounds; at bank 0 the king loses 10 HP/round. M76 ab: bank 0 ≈ r720 → dies r777 (57 rounds ≈ 570 HP — EXACT). King HP flat 570 from r100 to the end: pure starvation, zero combat after r100. GST's economy compounds unopposed (transB →10210, babies 16→49, bank ~1980 flat). The ring didn't change the trade — it AVOIDED it entirely. After r125 there is NO combat in the game (both kings' HP flat, both armies alive).
- **Q2 — trade window + predictor.** M32: babies 15@r100 → 7@r125, intermingled mid-map, our rats dying. M76: 16@r100 → 16@r125, all within 3 tiles of the king. Post-r125 GST's king is guarded by 25–42 allies within 25 tiles all game — the screen never disperses (kills the post-trade hunt, M81). GST 2nd king forms ~r175 at (34,24), on our side, never threatened (HP 600 flat).
- **C23 — r125 predictor needs a delivery leg.** babies@r125 alone is INVALIDATED (M76: 16@r125, 0 wins). Use babies@r125 ≥ 16 AND trans@r125 > 0 (M32 winners: trans@r125 110–280; M76 probed: 0).
- **C24 — vs example, the game is a starvation race.** Their king's death round is build-independent (Medium A r1310 in sets #1, #2 AND #3; ZeroDay ~1304–1310); the variable is purely whether OUR king survives past ~r1310. M32: 10/10. M76: 6/10 died first (r658–r1235).
- **C25 — ZeroDay early points-end = cat deaths.** GST ZeroDay ba ended r194 on points (87–13) with all kings alive at full HP and healthy banks. Final Turn: cats at −60 HP (dead) and 10 HP. Spec: all cats dead in coop → game ends, points decide. All four sub-2000 points-ends in 1474 rows are on ZeroDay. GST farms the cat leg (8000 dmg by r194; ours 0). CSV carries this row twice — duplicate, count once.
- **Ranking (COMBAT ONLY — Sripad 14:28; M75 on hold; builder round 15 screening M77 time-boxed ring).** Spec facts: bite = 10 dmg base; M74's rush did 46 dmg in 50 rounds ≈ 5 bites landed — binding constraint is ADJACENCY DURATION, not damage. A full 8-adjacent cage = 80 dmg/round → 600-HP king dies in ~8 rounds. Rat trap = 5 cheese, 50 dmg + 20-CD stun. Kings are 3×3 (12+ adjacent tiles).
  1. **M78 king-cage (surround + bite-and-hold at the fort) — FIRST.** Enemy king within ~6 tiles of our king (r75–125 window where GST's king actually came to 4.5 tiles): all nearby rats fill the king's adjacent ring and STAY (no chasing babies, no retreating); every adjacent rat bites every round. 4 bites/50 rounds → up to 80/round. Only fires when the enemy king is already at the fort — the finalsbot kill shape, so the kill is preserved. Falsifier (GST Medium ab/ba): enemy king HP < 400 by r200 OR death rounds +100 vs M32+M48 baseline (r275/r305); finalsbot Large ab kill must hold W r245. Risk: cage pulls rats off babies; if the king retreats, the cage must NOT follow (M64/M66's death — fort-anchored, release past 10 tiles).
  2. **M79 ratnap-and-throw screen-clearing — SECOND.** Our rat adjacent to an enemy baby screening the enemy king (or our fort) ratnaps it and throws it away / into a wall (5–15 dmg on hit) — opens a bite lane for the cage. Attacks REACH, the binding constraint (M66/M69/M74 all died in the screen). Uses throw/ratnap, a mechanic our bot never touches. Falsifier: ≥1 rat within 5 tiles of GST's king by r200 AND king HP < 500 by r200; kill must hold. Risk: bytecode; thrown rats can't be attacked while flying.
  3. **M80 fort-edge trap ring (dense, king-anchored) — THIRD.** Rat traps (5 cheese) dense at 5–10 tiles from our king + rats hold the edge so the king steps onto traps while caged rats bite. Each trigger 50 dmg + 20-CD stun (stun stops the retreat). M67's one trigger says the ceiling is placement — the ring must be where the king actually walks (r75–125 contact zone, measured). Cheap, can't break the kill. Falsifier: ≥3 trap triggers in the GST screens OR death rounds +50.
  4. **M81 post-trade king-hunt — DEMOTED.** GST's king guarded by 25–42 allies within 25 tiles all game post-r125; screen never disperses. Hunters die in the mass like M66/M69/M74. Do not build.
  5. **M82 late king push (r300+, M76's untested nomadic half) — DEMOTED.** No fuel: bank is 0 by r300 in every losing shape. Do not build.
  6. **M83 cat-damage farming — DEMOTED.** Cats are 50% of coop points and GST farms them while we score 0 — but dealing cat damage accelerates the cats' deaths, and when the last cat dies the game ends on points (C25). We're behind on the cheese leg (3350–0) in every such game, so an early end locks in a loss. Do not build.
- **What M77 must show:** ring only r25–r125, then M32 foraging. Pass bar: GST death rounds ≥ baseline r275/r305 AND bank@r200 not collapsed AND kill held AND benchbot win held. The release at r125 is the whole bet: if the army doesn't resume collecting within ~25 rounds of release (trans@r150 > 0), M77 is M76 with a later clock.

## Builder round 15 (2026-12-04 ~14:48–15:10 EST) — ring variants screened, set #4 launching
- **M77 time-boxed ring (all 16 rats, r25–125) — DEAD.** GST r335/r337 (+60/+32), benchbot W r2000pts, finalsbot L r350 — kill lost. KingProbe: dense ring DETERRED the walk-in (their king approached (21,16), took 40 dmg, retreated, never walked in). Design in design/m77-design.md.
- **M84 subset ring (was M78; even IDs only, r25–125) — DEAD.** GST r286/r327 (+11/+22), benchbot W r842 (king destruction, faster than M32 r1314), finalsbot L r349 — kill lost again. KingProbe: their king hovered ~19 tiles out while its mass ground the ring down; halving the ring did NOT thin the fort (allies25 16@r125, 19@r150). Any pre-trade ring is incompatible with the kill on the same map. Design in design/m84-design.md.
- **M85 map-gated subset ring (was M79; M84 + `G.mapW < 60`) — SCREEN PASSED, set #4 running.** GST r286/r327, finalsbot Large ab W r245 EXACTLY, benchbot W r842. Gate 4/4 PASS. Trans watch PASSES (trans@r150 ab=145, ba=90). Map sizes measured firsthand (MapSize.java): Small 30x30, Medium 45x45, Large 60x60, Meow 50x30, ZeroDay 40x34. Design in design/m85-design.md.
- **NUMBERING:** miner round 16 took M78/M79/M80 for king-cage/ratnap/trap-ring; this round's M78/M79 renumbered M84/M85. Screen scripts/replays keep historical -m78/-m79 tags.
- Next combat queue (miner-ranked, unchanged): M78 king-cage FIRST, M79 ratnap-and-throw SECOND, M80 fort-edge trap ring THIRD. Do NOT build M81/M82/M83.

## Builder round 18 (redirected ~16:44–17:09 EST) — M86 invented, DEAD; queue status
- **M86 ratapult (ally airlift: throw OUR rat AT the enemy king) — DEAD.** Design in design/m86-design.md. Ally carry + 8-tile flight + just-landed bite latch. Screen (tag -m86, gate 4/4 PASS, TWO screens): GST ab L r286, ba L r327 (bit-for-bit M85 baseline); finalsbot W r245 EXACTLY; benchbot W r842. **Zero [M86] events in 8 games** — no pickup, no throw, no bite; the change never fired even with the ally gates relaxed (M86a: raw-cheese filter dropped, HP 80→50). WHY: no clear throw line exists in real combat geometry — every straight line from every eligible rat to the king is blocked by a robot within the first few steps (the melee/screen is gapless along throw lines). Flight-based reach is ruled out, same wall as M67/M78/M79/M80. Reverted (0 refs, compile OK, kill re-verified on clean compile).
- **Ruled out while designing M86 (do NOT build):** **M87** second-king snipe (GST's 2nd king forms ~r175 on our side, 600 HP — 60 bites needed, ~5 rats at r175; numbers do not work). **M88** backstab flip (the flip is AUTOMATIC on the first bite/ratnap — every combat game is already in backstab; weights devalue cats where GST dominates and value cheese where GST also dominates; no early cat-death end to exploit while behind on points). **M89** breach (throw-at-screen + ratnap-clear — the mass refills faster than we peel). **Cat herding / cat bomb** (my ideas 2/10): cats cannot move onto a king, and cat movement rules are unmeasured — needs a probe game first. **Dirt-wall the retreat** (king paths around visible obstacles, same wall as M80's traps; our rats can't reach behind the king). **King duel** (our king alone meets 16–25 escorts; suicidal).
- **C26 — VERIFIED by miner round 17 (see mining/r17-summary.md):** combat games ARE scored with backstab weights (0.3 cat / 0.5 kings / 0.2 cheese). Engine 1.2.6: `bite()`/`grabRobot()`/enemy-rat-trap-trigger call `backstab()`, flipping `isCooperation` irreversibly; `setWinnerIfMorePoints()` branches on it. Proof: engine-backstab weights match the footer in 62/62 MORE_POINTS games (all 580 ZeroDay+Meow replays); in the 16 games where weightings disagree, backstab wins 16/16, coop 0/16; a deterministic re-run of benchbot-vs-v7bot ZeroDay ba reproduces bit-for-bit. **Bigger correction:** PointsDump's kings leg is ALSO wrong — the engine uses the COUNT of living kings (`TeamInfo.getNumRatKings`), not `teamAliveRatKings` (numKings + 10*globalCheese). Counts = `teamAliveRatKings % 10` (verified by KingCount). **The old "no win/loss flips" claim was WRONG:** PointsDump's reported winner disagrees with the footer in 16/62 points games. PointsDump fix needed (not applied): detect mode from first flip event, use king counts, apply backstab weights when flipped. Any past analysis that used PointsDump points (e.g. miner round 7's "zero losses decided by points with our pts ≥40") needs re-checking if reused.
- **FLAGGED to parent (economy, combat-only scope excludes it):** delivery freeze — rats carry ~160 raw but never deliver (BUILD_KING outranks RETURN in decide()); fixing it funds our spawns AND stops feeding GST dropped cheese. Highest-leverage fix in the codebase; not a combat idea.
- **Queue status:** miner-ranked queue EXHAUSTED (M78/M79/M80 dead); invented queue nearly exhausted (M86 dead; M87/M88/M89 ruled out). Only unprobed mechanism family left: CATS (do cats chase rats? scratch kings? — needs a miner probe game before any build). If the probe is negative, the combat ideas are genuinely exhausted.

## Miner round 17 (2026-12-04 ~17:15–17:35 EST) — cat probe + C26 verification (mining/r17-summary.md)
- **C27 — CATS ARE DEAD as a combat lever.** Probe: 4 current-build Medium replays (GST ab/ba, SPAARK ab/ba), 1313 rounds, 2 cats/game, 0 cat deaths. **Pounce: 0/1313** (engine: a cat CANNOT pounce onto/through a king — landing tiles must contain no king). Scratch: 98 total (20 dmg), but kings are adjacent to a cat in only 8/1313 rounds (0.6%); **one confirmed scratch on a king in 1313 rounds** (king 12377, GST Medium ba r241, 20 dmg, exact tile match). Cats do NOT chase rats — random walk (net displacement ~11–14 tiles over ~300 rounds; nearest-rat distance increases in 3/4 games). Rat deaths with a cat ≤2.5 at last sighting: 36/302 (12%), BELOW the 23–46% base proximity rate — cats don't cause rat deaths. Cats ate 3 rats in 613 GST rounds (CatFeed = the cat's own end-of-turn eat-and-sleep), 0 in SPAARK. Cats are engine-controlled; no bot action steers them. No herding, no bomb, no bait. Confirms M65 from the other side.
- **C26 verified (see corrected entry above):** backstab weights 62/62; PointsDump kings leg wrong (use counts, not aliveKings); PointsDump winner wrong in 16/62 points games.
- **Queue status:** combat ideas are now genuinely exhausted inside the M32 fort framework. Only flagged high-leverage item is the DELIVERY FREEZE (economy, not combat — needs Sripad's say-so). Any new direction needs a genuinely different architecture.

## Builder round 19 (2026-12-04 ~17:35–17:50 EST) — cat refinements to miner round 17
- **C28 — King scratches CAN be large, in one shape (refines C27's "essentially never").** Miner probed 4 MEDIUM games vs GST/SPAARK (1 scratch/1313 rounds). Builder's own ScratchProbe on set #4 replays: finalsbot Large ab (the r245 kill) has **29 CatScratch actions on the enemy king, 580 damage** — every 3 rounds r158–r245, tile (27,24) = the king's SW body tile; KingProbe confirms the HP curve (600 @r155 → 300 @r200, exactly 20/scratch, rat bites only after r200). Mechanism: cat id=2 parked at (25,22), heading NE to waypoint (30,27), blocked by the finalsbot king camped at (28,24) — EXPLORE blocked-path scratch, not ATTACK chase. 0 king scratches in 6 ZeroDay games (3Mice/SPAARK/GST). Verdict: real, but NOT engineerable — cats can't be steered, and the camp is the enemy's choice; the geometry is already the M32 base. No build. Waypoints for all 5 maps extracted (CatWaypoints.java): Large 4 cats, others 2.
- **C29 — Pounces are UNMEASURABLE from replays (corrects miner r17 Q2).** `MatchMaker` has NO `addPounceAction` method; `pounce()` records nothing. "Pounce: 0 in 1313 rounds" is 0 by construction, not evidence. Pounce kills would show only as unexplained rat disappearances. Does not revive cats as a lever (landing rule still blocks kings; no steering). Also: CatFeed counts are sleep-turns, not feed events (action fires every turn while sleepTimeRemaining > 0; sleep = 2, so events = feeds/2).
- **M68 ratnap-feed — CORRECTED TWICE (round 25b): the "carries are common" correction was ITSELF WRONG.** Micro.scoreThrow() returns 200 (cat jackpot) on any throw path hitting a CAT tile; tryThrow() fires at ≥15. The feed branch exists since the Phase 4 throw port. ThrowDump (round 25, set-#5 GST Medium ba replay): we ratnap **81×** (r1–300) but throw **0×**; GST ratnaps 83× and throws **83×** — that count was by ACTOR team and is WRONG. **C37 counting rule: DebugActions' RatNap lines include victim-turn self-naps (actor==target); only actor!=target lines are grabs.** True grabs in the probe replay (bit-for-bit set-#5 baseline): **GST 83, us 0.** The 81 T2 "ratnaps" were all self-naps — our rats being carried by GST. Cross-game true grabs: us 0–4/game vs winners 55–181; our attacks 6–15/game vs winners 77–214. **We almost never grab and almost never attack — the bottleneck is the GRAB + SENSING, not the throw** (GST's grab→throw is 1:1, so tryThrow works when a grab lands). Root cause is C37 (vision cone / facing), not the throw logic. **M104 diagnostic CLOSED; the mechanism it points to is M105.**
- **M90 cat-waypoint king trap — SPECULATIVE, NOT QUEUED.** Anchor our king adjacent to a cat waypoint segment so an advancing enemy king camps on the cat's path (the finalsbot Large shape: their king camped at (28,24), cat path (30,27)→(30,10) passes 2 tiles east). Not built: single-game evidence, weakest winner, GST/SPAARK kings don't advance+camp (0.6% adjacency), and moving our Large anchor risks the only kill. Design in design/m90-design.md; needs a second confirming game before any build.

## Builder round 20 (2026-12-04 ~17:40–17:58 EST) — M91 delivery-freeze fix, DEAD
- **M91 delivery-freeze fix — DEAD, REVERTED (kill is knife's-edge).** Two clauses: (1) station transfer — a BUILD_KING/DEFEND rat already within dist²≤9 of a king transfers all carried cheese; (2) post-r500 sweep — raw≥20 returns after r500 when local cheese is exhausted. FreezeProbe: the frozen cheese is NOT next to the king (in-range holders 0–1/sample on GST Medium/ZeroDay; carried 120–575 sits in the field), so clause 1 can only reach ~20–60 cheese/game. Screen (tag -m91, gate 4/4 PASS): GST ab L r285, ba L r327 (exact); finalsbot Large ab **L r353 — KILL LOST** (was W r245); benchbot Medium ab W r2000pts (was W r842). Bisect: clause 1 alone reproduces L r353 (-m91c1); clean base re-verified W r245 EXACTLY (-m91clean). CurveDump: transA +20 at r120 (260→280), bank +40 — **the r245 kill breaks on a +20-cheese economy perturbation.** Do NOT retry any transfer-at-the-king clause, and do NOT retry the M91 release-gate variant (full carriers leaving the ring after 60 rounds — same family, same knife's-edge kill; M46/M49 already proved ring-peeling kills it). Design in design/m91-design.md. Full record in WORKLOG.md/VERSIONS.md round 20.
- **C30 — robot SYSOUT prints can be lost.** 0 `[M91-*]` lines in the -m91c1 simlog despite a proven +20 transfer in the replay (CurveDump). Never use print absence as proof a branch didn't fire — use replay tools (CurveDump/KingProbe/ScratchProbe). M79/M86 "never fired" verdicts unaffected (bit-for-bit reproductions are the real proof).

## Builder round 20 (continued) — M92 points-max architecture, DEAD
- **M92 points-max (abandons the kill) — DEAD, REVERTED.** Stack: (a) M76 full ring stations replacing M85's subset ring (all IDs, r≥25, all maps, no end); (b) M36 RETURN hoist (whole (e) block above SOS/BUILD_KING/ATTACK, incl. M91 sweep) + idle-DEFEND collect; (c) M38 form timeout 120→40 + no new form during SOS/fortress. Screen (tag -m92, gate 5/5 PASS): GST Medium ab **L r802** (+516 survival), ba **L r947** (+620) — survival legs pass big — but trans@r200 **75/55, FLAT from r100, WORSE than baseline ~250**; babies@r200 16/16 flat (no spawns, no deaths); benchbot Medium ab **LOST r430 (was W r842)**; 3Mice ZeroDay ab **W r2000pts held**; finalsbot Large ab L r549 (kill lost, expected). **NO SET.** Why: ring rats never collect (nothing visible from the station), so there is nothing to deliver — the M36/M38 clauses are dead code without carriers. **Coherence vs collection is the fundamental opposition in this framework:** the ring starves, the spread disperses, M85's half-and-half split (28/100) is the best compromise found. A pack-at-one-mine variant (M73 + hoist) is dead on existing data (M73b bank 755@r125 → 0@r325 — a hoist doesn't raise the mine's spawn rate). Design in design/m92-design.md.
- **Framework exhausted (round 20 close-out):** M91 + M92 dead with data, combat dead, cats dead, 2nd king closed. Sole remaining untested item: **M75 squeak-mesh** (info layer — every rat squeaks position + contact every turn; falsify on GST ba: babies@r125 ≥ 12 AND a rat within 5 of GST's king by r200). Not built: its falsifier doesn't imply wins, and M71 proved knowing the king's location changes nothing measurable. A 40%+ set would need a full rewrite from scratch, not another mechanism in this framework. Best stays M32+M48+M85 at 28/100; all-time 354/1570 (22.5%). **UPDATE (round 25, Dec 5): M75 was built and screened — DEAD (kill lost L r366, Small net -89, mesh liveness proven but net-negative). The old framework's queue is now EMPTY (M60–M62, M68, M75 all resolved with data). See "Builder round 25" section at the end.**

## Builder round 21 (2026-12-04 ~18:45 EST–2026-12-05 ~00:50 UTC) — NEW delivery variants (a)/(b)/(c), set #5
- **M93 post-trade delivery (decide-level RETURN, r>=300, no enemy near, not assembling) — SAFE BUT NET-NEGATIVE, REVERTED.** Screen: kill W r245 EXACTLY, GST ab L r286 / ba L r327 EXACTLY, benchbot W r1234 (held, 392r slower). CurveDump: trans LOWER post-r300 (r800 7348 vs 8280), babies lower — converting fighters into deliverers thins the army; delivery-by-conversion loses to the collection it displaces.
- **M94 dedicated carrier caste (myID % 8 == 0, collect+deliver only) — DEAD, REVERTED.** Screen: kill LOST r446 (hard fail), GST ba L r290 (−37), benchbot W r1266 (424r slower). CurveDump: carriers DID deliver more early (trans r100 145 vs 90) but babies/bank lower mid-game — 2 fewer fighters per trade costs more than the carriers add.
- **M95 post-trade station transfer (M91 clause-1 transfer gated r>=300) — KEPT, new base.** Screen: kill W r245 EXACTLY, GST ab/ba L r286/r327 EXACTLY, benchbot W r835 (7r faster). CurveDump: trans HIGHER post-r300 at every sample (r800 8925 vs 8280), babies higher — first delivery variant net-positive with zero regressions. **Set #5: 28/100, TIED with set #4** (identical per-opponent splits; kill held r245; all-time 382/1670 = 22.9%). Delivery is now a WORKING layer (+0 wins in a set, but real mechanism). Delivery variants exhausted: (a)/(b)/(c) all done. 40%+ still needs a full rewrite.

## Builder round 22 (2026-12-04 ~22:10–23:00 EST) — SMALL-ONLY king-hunt M96/M97/M98/M99, all DEAD
- **M96 Small king-hunt (6 hunters myID % 8 in {1,3,5}, decide → ATTACK, retreat exemption, king-loc seed) — DEAD, REVERTED.** Screen (gate 10/10): kill W r245 EXACTLY, benchbot W r835; Small SPAARK 148/169 (worse than baseline 192/215), GST 176/253, sprint 320/338, usquals 269/261. Their king HP 600 flat — zero bites. Hunter went to the WRONG symmetric point (flipX). Design in design/m96-design.md.
- **C31 — symmetry determination is WRONG.** Bot determined flipX on a rotate-symmetric map (DefaultSmall: enemy king at (24,5), rotate point (25,5), flipX point (25,24)). updateSymmetry() votes with all tile types including destructible dirt; once dirt is destroyed asymmetrically (cats), the TRUE symmetry gets eliminated. Invalidates M71's "seed changes nothing" (seed fed a wrong baseline) and explains why M66/M74 hunts never found the king.
- **M97 wall-only symmetry voting + diagonal sweep (phases 0/1/2) — DEAD, REVERTED.** Wall-only: a mismatch eliminates a candidate only when a side is a wall (walls permanent, dirt not). Sweep: hunter reaching the predicted king loc without sensing the king walks the diagonal prediction→home (king advances toward our king, camps ON that line). Screen (gate 10/10): **kill LOST r375 (hard fail)** — the GLOBAL symmetry fix changed Large behaviour; benchbot W r1287. Small SPAARK 182/224, GST 228/265. Hunter reached 7.6 tiles then retreated (12-tile exemption too small; cascade inRetreat standoff at 7–8 tiles). Design in design/m97-design.md.
- **M98 Small-gated wall-only symmetry + no-retreat-while-hunting + hunter-bold override in Micro — DEAD, REVERTED.** Screen (gate 10/10): kill W r245 EXACTLY (restored by Small-gating), benchbot W r835. Small SPAARK 182/224, GST 228/265 — identical to M97. Diagnostic (TEMP-DBG prints, one GST Small ab game reproducing L r228): symmetry determined r31, rotate (correct), by NON-hunter id 14046; **ZERO hunt lines** — the hunt NEVER ran. Propagation chain broken: symmetry is per-robot; sharing needs a squeak (4-tile range, allies nearby + no enemies sensed) that the KING must hear (within 4 tiles) to write the shared array; SQ_SYMMETRY is NOT resqueaked (only the king loc is). Determiner was at (12,10), 16.1 tiles from the king, HP 8 — far, dying, unreachable. Design in design/m98-design.md.
- **M99 direct shared-array symmetry write (Small-gated) — DEAD ON ARRIVAL, REVERTED.** Determiner writes S_SYMMETRY directly in updateSymmetry(), bypassing the squeak→king chain. Screen (gate 8/8, Small only): SPAARK 182/224, GST 228/265 — identical to M97/M98. Simlog: `[EXC] CANT_DO_THAT Only rat kings can write to the shared array!` **C33: engine forbids baby-rat shared-array writes** — only rat kings can write. The approach is impossible by engine rule. Design in design/m99-design.md.
- **C32 (latent, NOT fixed):** Comms.sync() reads S_SYMMETRY BEFORE S_START_KING, so a rat born after symmetry is written gets symmetry without enemyKingLoc (startKingLoc null at that moment), and nothing later fixes it. Doesn't affect the hunters (spawned r1–25, symmetry ~r31). Fix if ever needed: set enemyKingLoc in sync() whenever symmetry != 0 && enemyKingLoc == null && startKingLoc != null (Small-gated).
- **Small hunt family EXHAUSTED (round 22 close-out):** M96–M99, 4 screens, 0 Small wins, 0 bites on the enemy king in ~2000+ Small rounds, mechanism never engaged once. Structural blockers: (1) symmetry knowledge cannot reach the hunters (per-robot determination ~r31 + broken propagation); (2) the closing problem is unproven (hunters never got within rat vision 4.47 tiles of the king, let alone bite range 2.8). Remaining untested options (NOT built): symmetry COURIER (a healthy rat that determines symmetry navigates home to within 4 tiles of the king and squeaks unconditionally — fragile, determiner-dependent); CENTRE AMBUSH (hunters wait spread around the map centre, no symmetry needed, ambush the king as it advances along the diagonal — only covers the rotate diagonal, closing still unproven); a MINER round to ground-truth hunter state/symmetry timing. Revert verified: 0 refs in src/, compile OK, GST Small ab L r131 = set #5 baseline exactly. Best stays M32+M48+M85+M95 at 28/100; all-time 382/1670 (22.9%).

## Builder round 23 (2026-12-04 ~22:48–23:10 EST) — M100 CENTRE AMBUSH, DEAD
- **M100 centre ambush (6 hunters, stations t = 0.55..0.90 on the rotate diagonal, decide → ATTACK, station fallback, no-retreat, hunter-bold, cascade pre-level, bite-king-first) — DEAD, REVERTED.** Screen (gate 8/8 PASS, Small only): **0–8** — SPAARK 195/178 (baseline 192/215), GST 161/244 (131/225), sprint 201/280 (218/499), usquals 254/241 (280/287). No win, no +100; 5 of 8 worse, sprint ba 499→280. Their king HP 600 flat — zero bites. 5 [M100-STATION] / 0 [M100-KING] lines in 8 games. BabyProbe: hunters in transit r25, retreated home by r50, 0 alive by r150. Design in design/m100-design.md.
- **C34 — the station is only a destination when nothing is sensed.** (1) runAttack() walks to the station ONLY when nearestEnemy == null; the corridor is full of enemies from r25, so hunters chase the sensed mass instead — and the mass advances toward OUR king, so the chase drags them home. (2) The micro cascade retreats outnumbered hunters: inRetreat is true whenever the hunter is outnumbered and the king isn't sensed; every micro turn walks the hunter backward. The king camps at (19,10), the station is (20,10), and no hunter ever held (20,10).
- **C35 — the courier is DEAD on this evidence (do NOT build it).** It would only change HOW hunters learn the king's location; M100 already had the location geometrically (the station IS the camp, within ~0–3 tiles) and still failed — the failure is reachability + holding, not knowledge. The courier fixes neither the chase-drag (C34.1) nor the cascade retreat (C34.2).
- **Small close-combat family EXHAUSTED (round 23 close-out):** M96–M100, 5 screens, 0 Small wins, 0 bites on the enemy king in ~2800+ Small rounds. The mechanism never engaged once in any of the five. One untested idea remains, honest odds poor, needs a parent/Sripad call (do NOT build unprompted): hold-the-station (hunters ignore sensed enemies, never micro-retreat, only engage when the king is sensed — a substantial rewrite; the mass passing through the corridor r25–50 would likely kill most hunters before the king arrives). Revert verified: 0 refs in src/, compile OK, GST Small ab L r131 = set #5 baseline exactly. Best stays M32+M48+M85+M95 at 28/100; all-time 382/1670 (22.9%).

## Builder round 24 (2026-12-04 ~23:05–23:55 EST) — M101 / M102 / M102b / M101c, all DEAD
- **M101 hold-the-station — DEAD, REVERTED.** 6 holders (myID % 8 in {1,3,5}), M100 diagonal stations, BabyRat.run hold branch bypassing rally/retreat/micro/cat-flee/state behaviour; king-sensed convergence + holdAttack (king first, else lowest-HP adjacent baby, NO ratnap). Screen (gate 8/8 PASS): **0–8** — GST 122/236, SPAARK 173/188, sprint 275/411, usquals 258/268. First Small mechanism that ENGAGED (19 [M101-STATION] / 9 [M101-KING]) but 0 bites. Design in design/m101-design.md.
- **C36 — the closing problem is PROVEN (M101 autopsy, mining/r24/).** Holders reached near stations r20–27, sensed the GST king at (19,10) r61–66, then died walking/converging — all holders dead by r75; king HP 600 flat at every sample. A holder sensing the king at ~4 tiles needs 3–4 steps to adjacency while the mass (16–20 rats) bites 10–30/round; 100 HP lasts 3–10 rounds. Far stations (t=0.69–0.90, incl. the camp station t=0.76) never reached. SPAARK's king did not camp at (19,10) in the ab game (retreated to the east edge (28,5)/(25,1)) — the camp is not universal for SPAARK.
- **M102 fort focus fire (after ratnap) — DEAD, REVERTED.** Lowest-HP king-biter bite in Micro.doAttack (Small-gated, Lanchester concentration). Screen (gate 8/8 PASS): 6/8 bit-for-bit baseline. Diagnostic (TEMP prints, 2 GST games): **0 [M102-FOCUS], 11 [M102-NOFOCUS]** — ratnap shadows the branch: it is only reached on turns with no adjacent carriable baby, i.e. no attackable king-biter either. Design in design/m102-design.md.
- **M102b focus fire FIRST — DEAD, REVERTED.** Same branch moved before the ratnap loops. Screen (gate 8/8 PASS): GST 153/225, SPAARK 192/189, sprint 224/492, usquals 257/278. **2 [M102-FOCUS] in 8 games**, both late/trivial. The M30 cascade holds our rats at dist-2 standoff, so they are almost never adjacent to king-biters; attack-choice overrides cannot fix a positioning problem.
- **M103 trap-dense fort — DEAD ON EXISTING DATA, do NOT build.** TrapScan on the clean-base GST Small ab replay: our traps placed 58, triggered 32 (1600 damage) — the trap layer is already saturated (king's defensive traps + carpet + doAttack branch); the 25-alive cap binds. M103b king spawn-first (traps OFF) reasoned out: during a siege the king's action is consumed by BITING adjacent enemies, not trapping — traps do not displace spawns there, so gating them off buys ~2–5 spawns.
- **M101c paired holders — DEAD, REVERTED.** M101 code restored with 12 holders (myID % 8 in {0..5}), 2 per station (idx myID % 6). Screen (gate 8/8 PASS): **0–8** — GST 198/186 (ab +67, best single game in the Small family), SPAARK 216/188, sprint 181/214 (ba −285), usquals 173/248 (ab −107). Most engagement yet (16 STATION / 21 KING) but GST king HP 600 flat through r198; SPAARK king 600→582 (~2 bites max). Pairs buy survival, not bites; the 12-holder economy cost (4 foragers) collapses sprint ba / usquals ab. Design in design/m101c-design.md.
- **Small close-combat family EXHAUSTED (round 24 close-out):** M96–M102b + M101c, 9 screens, 0 Small wins, ~0 bites on the enemy king in ~4000+ Small rounds. Every mechanism either never engaged (M96–M100), engaged but died closing (M101/M101c, C36), never engaged (M102/M102b), or is dead on existing data (M103/M103b). The mass screens the king, holders die closing, the fort fight cannot be won on focus fire or traps. The only remaining path to 40%+ / Small wins is the full rewrite — NOT authorized (Sripad: "close range for now nothing else"). Revert verified: 0 refs in src/, compile OK, GST Small ab L r131 = set #5 baseline exactly (ops: `bc.sh build` does NOT refresh build/classes-bossbot — always `./sim.sh compile src bossbot build/classes-bossbot` before verification games). Best stays M32+M48+M85+M95 at 28/100; all-time 382/1670 (22.9%).

## Builder round 25 (2026-12-05 ~10:00–16:00 EST) — M75 DEAD; M68 corrected; M60/M61/M62 closed; M104 queued
- **M75 squeak-mesh — DEAD, REVERTED.** Slot-safe mesh send (safe-report block only, lowest priority, never near a cat) + TRUE counts for bold/retreat. Screen (gate 12/12 PASS): **0 wins** — GST Medium ab L r320 (r286), ba L r327; **finalsbot Large ab L r366 — KILL LOST**; benchbot W r1027 (W r835, slower); Small net -89 rounds (best +60 GST Small ab). Mesh liveness PROVEN (sent 75–93, heard 388–750 by r200) — it works and makes things worse: true counts make rats fight more cautiously, cautious = passive = the mass grinds you down. Falsifier legs worse on ba (babies@r125 15 vs 16; min king dist 6.3 vs 5.0). Design in design/m75-design.md. Reverted (0 refs; clean base W r245 + L r131 exact).
- **M68 ratnap-feed — CORRECTED, CLOSED.** ThrowDump (new tool): we ratnap 81×, throw 0× (GST Medium ba); GST throws 83× in the same game. Feeds 0 in 3 games. The "carries are rare" claim is WRONG — the bottleneck is the THROW. **M104 (NEW):** 31/81 carriers survive ≥8 turns and still never throw despite the forced-throw branch — root cause unknown, TEMP-print probe queued.
- **M60 early second king — DIAGNOSTIC DONE, DEAD.** 2nd king formed ~r1080 in the set #5 ZeroDay ab game; cheese gate opens only ~r100 (bank 1695→1195 by r150); form takes ~980 rounds to assemble; stale formLoc likely blocks re-calls (set #1 loss, 1297 rounds, no formation — replay overwritten, unverifiable). A fast-form variant is low-prior, not built. The 2nd king is a late-game consequence of a winning economy, not a lever.
- **M61 cat mass — DEAD ON EXISTING DATA** (C27 + miner-17 autopsy; no points loss with pts ≥40). **M62 backstab read — CLOSED by C26** (weights 62/62; M88 ruled out exploitation).
- **Old-framework queue EMPTY.** Every backlog item (M60–M62, M68, M75) resolved with data. Next: M104 probe, then genuinely new mechanisms on the M32+M48+M85+M95 base. Best stays M32+M48+M85+M95 at 28/100; all-time 382/1670 (22.9%). Full record in mining/r25-m75-summary.md.
- **M104 — RESOLVED (round 25b, see mining/r25-m104-summary.md).** TEMP-print probe: zero [M104-*] lines — the carrying branch never runs. Re-grab join: true grabs GST 83, us 0. The "81 ratnaps by us" was victim-turn self-naps. GST grab→throw is 1:1, so tryThrow works; there is never anything for us to throw. Cross-game: our attacks 6–15/game, grabs 0–4/game vs winners' 77–214 attacks, 55–181 grabs.
- **C37 — the binding constraint is FACING / VISION, not micro choice.** Baby-rat vision is a 90° cone, radius √20 (~4.5 tiles). Our rats face away from the fight (foraging/retreating) → sense nothing even when adjacent (enemyD=999999 at r200; micro counters 0–3) → micro gate stays closed → doAttack never runs. canCarryRat needs victim facing away / less HP / ally: GST's rats are full-HP facing us (not grabbable); ours face away + wounded (grabbable). heardInMicro doesn't convert (cascade scores sensed robots only). Turning is cheap (TURNING_COOLDOWN=10 = 1 round, separate track) but movement re-faces the rat, so the fix must steer movement. Corrects M79 ("trigger geometry unreachable" — wrong, the trigger is SENSING), M68 (both readings), M102/M102b ("positioning problem" — refined: the positioning problem is FACING).
- **M105 heard-enemy convergence — DEAD, REVERTED (round 25c).** doMicroInner: zero sensed + fresh heardEnemyLoc (≤2 rounds, dist²≤64) → one step toward it + return; never while assembling. Screen (gate 12/12 PASS): **0 wins** — GST Medium ab L r334 (r286), ba L r327; **finalsbot L r313 — KILL LOST**; **benchbot L r927 — WIN LOST**; Small net -173. Attacks FELL (ab 14→1, ba 12→12 flat). Walking single rats into the heard mass feeds them alone (M66 shape) and breaks both canaries. Design in design/m105-design.md.
- **M107 face-in-place toward the heard enemy — DEAD, REVERTED (round 25c).** Same trigger (dist²≤25) but TURN to face + return, do not move. Screen (gate 12/12 PASS): **0 wins** — GST Medium ab L r325, ba L r345; **finalsbot L r369 — KILL LOST**; **benchbot L r2000pts — WIN LOST on points**; Small net -144. Attacks fell identically (ab 14→1, ba 12→12 flat). Design in design/m107-design.md.
- **C37 refined (round 25c):** sensing without parity triggers RETREAT, not fighting — the cascade uses sensed counts; a dispersed rat sensing the mass has diff very negative → flees, while GST's massed rats have diff positive → attack. The fix needs massing BEFORE sensing (coherence-vs-collection, M92 — fundamental). M106 (group convergence) and M108 (ring + face-outward) are low-prior variants of dead families, NOT built.
- **Round 25 close-out: queue genuinely EXHAUSTED.** Every mechanism family on the M32+M48+M85+M95 base is dead with data. The only remaining path to 40%+ / Small wins is a full rewrite from scratch — explicitly ruled out by Sripad (Dec 5 09:59). Best stays M32+M48+M85+M95 at 28/100; all-time 382/1670 (22.9%). No builder running.

## Rewrite builder round 3 close-out (2026-12-05 ~23:10 EST) — QUEUE EXHAUSTED AGAIN
- **D1 DEFEND-release — DEAD (screen 19).** The pin is BabyRat step 2b (M1 SOS walk), not decide()'s dead DEFEND clause; SOS is hair-trigger (any enemy/cat within 16). Gated release (r≥100, king safe, HP>200, ≥8 rats): benchbot transformed (W r967 kill vs W r2000pts) and trans grew, but Small net −34, no win. REVERTED.
- **E2 fight-phase spawn — DEAD (screen 20).** Distress floor 600→150, Small-only: bank falls through the window in ~25 rounds, buys ~1–2 rats. Net +18 (noise). REVERTED.
- **E3 early 2nd king — DEAD (screen 21).** Gates (cheese 650, cost 45) never opened — TEMP probe 0 lines, kingsSeen=[3,4] everywhere. Bank < 650 at r100 while cost ≥ 45. REVERTED.
- **E4 bank conservation — DEAD (screen 22).** Distress floor 600→1200 before r100: bank@r100 UNCHANGED (790 sprint / 425 usquals) — the bleed is cost-clause spawns + traps + upkeep, not distress. REVERTED.
- **E5 opening foragers — DEAD, REGRESSION (screen 23).** Dispersed r1–50: canary win LOST (benchbot L r1785), net Small −134, ba babies@r50 9/6 (early wipe). Root cause: mine KNOWLEDGE is the bottleneck — rats know ~1 mine early, so myID % mineCount clusters them. REVERTED.
- **E6 early formation window — DEAD (screen 24).** Round gate 100→75 + E3 gates: still never formed (kingsSeen=[3,4] in all Small games). Net +22 (noise). REVERTED.
- **E7 formation unblock — DEAD (screen 25).** knownMines ≥ 2 + threatOf exemption for the harvest mine: STILL never formed. maxKings=5 (not the blocker). Formation path CLOSED for good on Small. REVERTED.
- **E8 mine scouts — DEAD (screen 26).** 2 scouts tour the opening: trans@r100 40/120 (bar 200), babies@r50 8 in SPAARK ab. Scouts cost early rats without buying harvesting. Net −13. REVERTED.
- **C38 — CROSS-BUILD NOISE (updated).** Same-build re-runs reproduce exactly; a build differing only in never-executed code (or a print statement) can shift an individual game by ~2–20 rounds — and the E6 TEMP-probe build WON usquals ab Small W r2000pts (first Small win vs a winner bot on the rewrite, 2nd king formed by r225) while the screen build lost the same matchup r199. 0 BYTECODE EXCEEDED on our side, so not truncation; likely engine RNG seeded per build (unverified). RULE: judge screens by the pass bar + firing diagnostics, never by single games; a probe build's game is NOT a screen result.
- **Ruled out without building:** Sustain spawn (M18 — needs a deep bank we don't have; poor branch stricter than our cost clause), asymmetric 13/3 detachment (E5's mine-knowledge finding), return threshold 20→40 (addresses no measured gap).
- **Round 3 close-out:** no screen passed → no Small validation set, no set #8. bossbot2 best stays set #6, 24/100; all-time 42/200 = 21.0%. src/bossbot2 = pure screen-14 build (benchbot W r2000pts reproduced 8×); src/bossbot/ + results-boss.csv untouched; results-boss2.csv still 200 rows. Next step needs Sripad's call.

## Rewrite builder round 4 (2026-12-05 ~22:35 EST) — NEW DIRECTION: mine knowledge → trans → bank
- **Round-4 probe — the atlas COMPLETES; rotation is the bottleneck.** TEMP [ATLAS] prints on one GST Small ab game (s14 build, reproduced L r122 exactly): baby mines 1→3→4 (r25→r50→r100), king mines=4/shared=4/sym=1 by r75 — knowledge is NOT the bottleneck (E8's premise wrong; E6's knownMines elimination wrong for the king). The harvest NEVER rotates: harvest=[10,19] all game, dryR=0–2 — the 20-round dry trigger measures absence of VISIBLE cheese, not the RATE; cheese trickles in and resets the counter forever. Bank 2125@r25 → 82@r100 while three rested mines accumulate cheese untouched.
- **F3 harvest circuit — DEAD (screen 27).** Deterministic round-clock circuit on both sides (king + babies), slice 25, canonical mine order. ENGAGED (rally cycled, trans@r100 55→180 GST ab, 80→150 SPAARK ab) but net Small −214 and the benchbot canary win LOST (L r817). Costs: transit stringing (babies10 11→0 across the march) + the king marching the circuit forward into the fight ([19,10] at r100, enemyD=4–5). Reverted bit-for-bit.
- **F4 SOS-range circuit — DEAD (screen 28).** King anchors (s14); the blob circuits baby-side only through mines within SOS range (dist²≤144 of the king) — [10,19]/[16,17]/[13,12], excluding deep [19,10]. Trans gain KEPT (180/155@r100), king safety FIXED (HP 560–600@r100, anchored), but net Small −73 and the canary win LOST AGAIN (L r1480). Cost: the blob away from the king (babies10=2–3 during slices) leaves the king undefended; GST ab king died r117 WITH the blob home (11 within 10) — the fight at the king is lost even with the blob home. Bank still collapses (82@r100): trans is consumed by respawn burn (army 16→2 in the siege); GST's trans (523@r100) is 3× ours even with the circuit.
- **The rotation direction is EXHAUSTED.** F3/F4 proved trans is movable (3×) but doesn't convert; the binding constraint is fight deaths (respawn burn), not income. Rotation ceiling (~2/round) can't match GST's dispersed harvesting (~5/round) because the blob is at one mine at a time while GST harvests everywhere at once. Coherence-vs-collection (M92) again, now proven on the rewrite.
- **C39 — THE SENSING GAP (CORRECTED: the first bucket counts were a BROKEN awk — "44-55 opening bites" never happened).** Python recount of the DebugActions dumps: GST Small ab (s14): r0-24 ours 0 attacks / GST 4; mid-game quiet both sides; siege r100+ ours 15 (13 by the KING) vs GST 40. Totals: ours 19 (13 king + 6 baby), GST 62; grabs (actor!=target) ours 7, GST 41. F4 GST ab: ours 17 (13 king + 4 baby), GST 92; grabs 5 vs 43. The REAL gap: baby-rat bites 4-6 vs GST ~62 (10x); grabs 5-7 vs 41-43 (6-8x); the king does 13 of our 19 attacks. TEMP doAttack probe: ONE adjacent-sensed enemy in 30 opening rounds (r29, rat facing EAST, enemy SE, canAtk=false — the sensing gap is real). Mechanism for F5: BabyRat.run step 7 ALREADY does end-turn facing, but faceFightDirection falls back to the RALLY before the centre — rats at the rally mine face homeward while GST approaches from the centre, outside the cone. F5 swaps the fallbacks (centre before rally). Do NOT cite "44-55 opening bites".

## Rewrite builder round 4 close-out (2026-12-06 ~00:15 EST) — QUEUE EXHAUSTED
- **F3 harvest circuit — DEAD (screen 27).** Round-clock circuit, both sides. ENGAGED (trans@r100 55→180) but net Small −214, canary lost. Costs: transit stringing + the king marching forward into the fight.
- **F4 SOS-range circuit — DEAD (screen 28).** King anchors; blob circuits within SOS range. Trans gain kept (180/155), king safety fixed, but net Small −73, canary lost again. Cost: the blob away from the king leaves it undefended; the fight at the king is lost even with the blob home. The rotation direction is EXHAUSTED: trans is movable but doesn't convert; the binding constraint is fight deaths (respawn burn), not income.
- **F5 centre-facing — DEAD (screen 29).** faceFightDirection fallbacks swapped (centre before rally). Net −226, canary lost. Opportunities in r<30: 1→2 (bar ≥10). The centre covers only the approach direction; in the siege GST surrounds the king from all sides.
- **F6 facing sweep — DEAD (screen 30).** No-information facing rotates 45°/turn. Net −199, canary HELD (W r1080 kill, 2nd king formed). Opportunities 7→14 (bar ≥20, not met) but two catastrophic early losses (SPAARK ba r62, finalsbot r100) — march scatter. Baby bites 6→2.
- **F7 fight-before-collect — DEAD, NO-OP (screen 31).** All 10 games bit-identical to s14. Its gates addressed spenders that don't fire in s14's game.
- **F8 stand-and-bite — DEAD, NO-OP (screen 32).** All 10 games bit-identical to s14. The override never fires: rats in contact aren't in retreat-in-contact.
- **F9 king facing — DEAD (screen 33).** Turn-before-bite + sweep on the king. Net −12, canary lost, 0-10. King bites 13→10. The SWEEP poisoned the march (spent the turning cooldown, king drifted to the corner, sensed nothing until r125). Turning and moving cannot coexist in the king's turn.
- **F9b turn-before-bite only — DEAD (screen 34).** Net −188, canary lost, 0-10. March intact (king anchored), king bites 13→15 (bar ≥20, not met), GST ab exact. The king's bite rate is NOT the binding constraint; the bite-vs-trap/spawn trade is net-negative in long games.
- **C39 corrected (awk bug):** the "44-55 opening bites" never happened. True numbers (python-counted): GST Small ab baby bites 4-6 vs GST ~62 (10x); grabs 5-7 vs 41-43 (6-8x); the king does 13 of our 19 attacks. 7 bite opportunities per siege; 2 do nothing on facing (NONE); 1 spent action; canAtk=false with exact facing in 2 cases (diagonal-ness ruled out — unknown gate). Do NOT cite the awk numbers.
- **Round 4 close-out:** no screen passed → no Small validation set, no set #8. bossbot2 best stays set #6, 24/100; all-time 42/200 = 21.0%. src/bossbot2 = pure screen-14 build (persistent backup at ~/workspace/battlecode26-scaffold-backups/bossbot2-s14/ — /tmp backups are wiped by VM replacements, never use /tmp for the only copy). src/bossbot/ + results-boss.csv untouched; results-boss2.csv still 200 rows. Held, not built: king-spearhead (weak prior — M66 measured their king screened by 16-24 rats; contradicts P1), siege-only sweep (F6 variant), canAtk gate mystery. Next step needs Sripad's call.

## Rewrite builder round 5 (2026-12-06 ~12:19 EST) — Sripad: "Keep going" (ANOTHER DIRECTION)
- **G5 canAtk probe — SOLVED.** Engine first (javap 1.2.6): canAttack gates on action-ready, vision-cone sense (90°, r²20), dist² ≤ 2, passable tile (no wall/dirt/no cat overhead), a robot actually at the tile, enemy team. TEMP probe (s14, GST Small ab+ba): 33 adjacent-enemy cases, 18 canAtk=false — perfect discriminator `senseRobotAtLocation==null` (18/18). 6 carried (`carryingRobot` set), 12 mid-throw. **C40 — PHANTOM ENEMIES:** ~55% of adjacent sensed enemies are carried/thrown rats, off-grid, unattackable and harmless that turn. GST's taxi + throws manufacture them constantly.
- **G6 phantom filter — DEAD, REGRESSION (screen 35).** Count only grid-real robots (nearestEnemy, teamDiff, buildTile, Presence squeak, threatOf). 0-10, gate 10/10 PASS, net Small −395, benchbot canary win LOST (L r613), GST ab L r44 (army 5 at r25 vs 13; spawn ring blocked r10–r26 with the gate open). No BYTECODE_EXCEEDED on our side. The phantom finding stands as engine truth, but filtering counts is net-negative — taxi fares' carriers are real threats at the same tile, and removing phantoms from nearestEnemy/teamDiff breaks the opening faster than it fixes the siege. Do NOT re-run count-filtering variants. Reverted bit-for-bit (benchbot W r2000pts reproduced exactly).
- **G7 king-spearhead — DEAD (screen 36).** From r25 the rally is the map centre until the king arrives; then it adopts the deepest known mine (farthest from our start king). 1-9, gate 10/10 PASS, net Small +33 (noise), benchbot Medium ab W r812 kill (was W r2000pts — held, better), finalsbot Large ab L r195 (was L r344, −149). The rally WAS the centre (FORT2) but the king never arrived on Small — (14,25)@r100, 10 tiles short, drifting east along the south edge (C41). Small validation set 2/18, FLAT vs s14's 2/18, example ab flipping W r1283 → L r337 (starvation loss to the Hello-World bot). No full set. On Medium the king DID reach the centre by r600 and converted to a kill — the mechanism works where there is room, not on Small. Reverted bit-for-bit (benchbot W r2000pts reproduced exactly).
- **C41 — THE KING IS BOXED IN BY ITS OWN BLOB.** The king moves ~1 tile per 8–10 rounds on Small: adjacent tiles are occupied by its own M48 guard ring + blob stations, so goTo's move fails most turns and the king drifts toward whichever tile happens to be free. The P1 march to the near mine worked only because it was short (~8 tiles) with the blob ahead of the king. **Do not build another king-march without first solving the boxing-in (clear a path / move the guards aside).**
- **G8 siege-only sweep — DEAD, NO-OP (screen 37).** F6's facing sweep gated to the siege only (SOS active + rat within 12 tiles of the distressed king). ALL 10 games bit-for-bit identical to s14 (net Small 0). The sweep never fired: the sweep leg and the siege gate are mutually exclusive in practice — rats near the distressed king always carry heard/avg/sensed enemy info (legs 1–3 take priority), so the no-information branch never executes for them; F6's opportunities came from no-information rats AWAY from the king (transit/shuttle), which the siege gate excludes. **Facing-sweep family CLOSED** (F5, F6, G8). Do NOT re-run sweep variants. Reverted bit-for-bit.
- **G9 post-move attack — DEAD (screen 38).** After the step-6 behaviour movement, sense adjacent enemies FRESH (radius² 2) and run doAttack over them — F7's decide-time gate never fired because at decide time the rat is not adjacent YET. 1-9, gate 10/10 PASS, net Small −33 (noise, sprint-driven), benchbot Medium ab W r1620 kill (held, better), finalsbot L r344 exact. Falsifier FAILED: baby bites in GST ab 5 (s14: 6; bar ≥12). It fired on the ratnap leg: true grabs 11 (s14: 5–7), throws 4 (rewrite DOES throw — M104's 0/81 was old-base; GST 36/41). Trans guard passed (55@r100). The bite gap is phantoms (C40, ~55% of adjacent sensed enemies off-grid) + ratnap-first ordering (taxi rats get grabbed, not bitten). Reverted bit-for-bit.
- **Ruled out without building:** "last stand" (already in code — distressedKingNear forces bold + no-retreat within 25 tiles of a distressed king); throw-early (gate is load-bearing — landing damage needs a hit; our carriers are at the edge so throws would land on empty tiles for ~0 damage and free the victim early; the throw-rate gap is a position gap, not a gate gap); bite-before-ratnap flip (grab > bite; phantoms absorb the opportunities — flipping converts grabs into bites, a wash at best).
- **Round 5 close-out:** queue exhausted. G5 solved (C40 phantoms); screens 35–38 all dead, all reverted bit-for-bit. Best stays set #6, 24/100; bossbot2 all-time 42/200 = 21.0%. src/bossbot2 = pure screen-14 build; src/bossbot/ + results-boss.csv untouched (382/1670 = 22.9%); results-boss2.csv still 200 rows. Next step needs Sripad's call.

- **Round 6 close-out (2026-12-06 ~17:10 EST):** mining-first round.
  GST Version41 read firsthand (design/r6-mining.md); SPAARK/food
  re-checked, no new leads. Four screens, all dead, all reverted
  bit-for-bit: H-A spawn load-balancing −294 (REGRESSION — spread
  newborns cohere slower; GST ab king dead r53, fastest in the rewrite
  line; the spawn cone is load-bearing in the blob architecture; do NOT
  re-run spawn-direction variants); H-B king mobility +36 (no-op — the
  5-16 tile band almost never occurs); H-C king-behind-blob −79 (wash —
  the king parked at the new anchor; C41 is the anchor BEHAVIOUR, not
  its location; do NOT re-run anchor-relocation variants); H-D gated
  flee-spawn 0 (no-op — ZERO firings in 10 games; the gate never
  opens; do NOT re-run flee-spawn variants). Best stays set #6, 24/100;
  bossbot2 42/200 = 21.0%. Ruled out without building: points-max
  endgame (cannot pass the Small-first bar — Small games end by king
  death before points decide; needs Sripad's call to change the bar);
  unsafeMines (the H-C separation shape, just died -79); explore-away
  dispersion (S23/S4 falsified adjacent shapes). Round-6 lesson: GST's
  mechanisms work for GST because its army DISPERSES and its king
  FLEES — ported into the blob they are neutral or negative; the
  blob's coherence constraints (spawn cone, anchor, single mine) are
  load-bearing. New hidden constraint: the king's action economy
  during a siege — it attacks/traps every turn, so no
  spawn-during-siege mechanism can fire.

## Round 7 (2026-12-06 ~22:15 EST) — J1 never-anchoring king DEAD (-208)
C42 (NEW, engine-verified): rat kings move at most once per 4 rounds —
min gap exactly 4 across 75 king moves, both teams, both builds. Max
~19 moves per 75 rounds. C41 REFINED: adj2 = 0 in every [FORT2] print —
the king's adjacent tiles are EMPTY; it was never boxed in by its own
blob. It did not move because the anchor logic never asked it to (plus
the 4-round cooldown). The "boxed in" mechanism from G7 is WRONG.
J1 (perpetual mine tour + rally tracks king every round + L1 kite to
army centroid): probe PASSED on the corrected bar — king at 70-95% of
the engine-max move rate, traveling 5-12 tiles net (s14: 1-6); but the
10-game screen went 1-9, net Small -208 (GST +81 swamped by sprint
-210; trans down 35 vs 55 ab, 20 vs 40 SPAARK, frozen after r100 in GST
ba). The mechanism ENGAGED but converts only vs GST. King-movement
geometry is now EXHAUSTED (H-B gate, H-C location, G7 spearhead, J1
no-anchor — all dead); do NOT re-run never-anchor variants. The
[FORT2] moves25 print is UNRELIABLE (diagMoved counts goTo calls
team-wide) — use KingProbe --step 1 + CurveDump for king-mobility
probes. Best stays set #6, 24/100; bossbot2 42/200 = 21.0%. Next in
round 7: (2) points-max endgame, Medium/Large-only variant; (3) fresh
food source mining (opponents/food-fresh/ cloned read-only — do NOT
build/run its content, read-only text review only).

J2 (points-max endgame, Medium/Large-only): CLOSED WITH DATA, NOT BUILT.
Baseline (screen-j2.sh, tag -j2base, clean s14): 1-9, gate 10/10 PASS —
only benchbot Medium ab W r2000pts (83-17); the other 9 end by king
destruction r159-344 (GST Medium 238/251, SPAARK 210/187, sprint Large
334/159, usquals Large 241/324, finalsbot Large 344). Engine fact
(javap TeamInfo): teamCatDamage = damage YOUR team deals TO cats, farmed
by biting cats + cat traps; GST farms it after r1700. But J2's mechanisms
all gate at r>=1500, and in 9/10 games the game is over 1200+ rounds
before the first gate opens — J2 would be bit-for-bit s14 there, and the
+10 mean-margin bar is mathematically unpassable (+3.4 max). Premise
false: Medium/Large games do NOT reach the cat leg; the king dies ~r250
vs winners, the same shape as Small. Points-max is not a separate lever
until some build survives to r1500 vs a winner. Do NOT re-run on this
build.
J3 (baby-initiated formation, food's trigger): CLOSED WITH DATA, probe
failed, NOT SCREENED. Food finalsbot RobotPlayer.java:2337-2340 — a baby
with no formation centre AND bank (kings+1.5)*600 AND round>=100 AND
kings<max AND dist^2>40 from a king AND no sensed cats AND known mines
>= kings*2 AND at a chosen mine with clear 3x3 AND >3 sensed ally babies
squeaks its own location as the formation centre. Genuinely unported:
our only initiation is the king's manageFormation with the extra ratCost
>= 1.8x gate (65 on Small — needs ~26 robots; ratCost ~50 at 17 robots,
engine BUILD_ROBOT_BASE_COST=10 +10 per 4 robots). Probe (3 Small games):
ZERO [J3-INIT] lines — the 1550 bank gate never opens (max bank 1497/1457/
892, collapsing to 72-82 by r100-125). Binding constraint is the bank, not
the initiator. Formation family now closed on BOTH initiators (king-gated
E3/E6/E7 + baby-initiated J3). Do NOT re-run formation variants.
Food mining (opponents/food-fresh/, read-only text): no standalone "food"
bot package — food's bots ARE finalsbot/usqualsbot/sprint2bot. Already
ported: ally-carry taxi, resqueak propagation, shared-array mines/symmetry/
SOS/formation, spawn tiers (M2), shuttle 20/100, lexicographic micro, king
collects (P1), 9-tile transfer (M95). Cheese-boost: food REMOVED it.
Closed by data: all cat/points mechanisms (J2 premise), face-heard-enemy
(facing family), damage-turning (sensing family), spawn-spread (H-A), king
cat escape (cats dead, miner r17), mine cooldowns (our dry counters).
SPAARK re-scan: lastSeenCat is micro positioning (avoid the cat's 180-degree
cone) + shared cat locations — a micro detail, M30 says micro is not the
lever. 3Mice re-scan: v_1_18 CatKiller at r1000 (M1) — points leg, dead on
the J2 premise. Nothing else unported.
C43 (NEW): the bank gate for formation is 1550 on Small and the bank
never gets there — max 1497 in the J3 probe (GST ba), 53 short, then it
collapses on distress spawning. The formation path is bank-gated on Small
regardless of initiator. Any future formation work must first fix the
bank trajectory r50-100, not the trigger.
ROUND 7 CLOSED. All three items done with data; all queues exhausted.
Best stays set #6, 24/100; bossbot2 42/200 = 21.0%. Next deliverable:
design/bossbot3-dispersed-design.md (DESIGN ONLY). A second rewrite needs
Sripad's explicit tap. Push owed on his tap: rounds 3-7 records.

## BOSSBOT3 BUILD — closed Dec 6 ~19:30 EST (Sripad's tap 18:17 EST)
- Step (a) ECONOMY: PARTIAL PASS. Food 5-state + heuristic micro + GST spawn + shared mine list. trans@r100 mean 142 (-b3s1) -> 179 (-b3s3, threshold 20); mines 7/8 Small @r50; babies@r50 11–18. Return threshold 20 (GST) KEPT. Leave-corner DEAD (king walks into the enemy, net Small -119). Spawn bug: engine builds rats at distance 2, not adjacent (zero spawns until fixed). Cleanup bug: alive bit is a heartbeat TOGGLE — clearing slots on a 0 read deletes the king's own position.
- Step (b) KING SURVIVAL: PASS (king HP 600/600 @r150 GST+SPAARK Small ab, -b3s5). Flee-early (sensed/heard/blind-bite) + threat-gated guard + spawn-first every 4th round + Presence relay toward the king. Always-on guard DEAD (C44, beacon + pipeline trap, benchbot r54). Threat-gated guard costs net Small -340 vs always-on (spawn-first eats a bite every 4th round) and the ab-side trans stays 0 (threat nearly always present on the A side). Baseline = -b3s5.
- Step (c) FIGHT GATING: FAIL, reverted. Local parity gate (C46 — the gate is the WRONG SHAPE: GST's mass always outnumbers a dispersed baby locally, so babies always retreat and parity never forms; baby bites 6 -> 0, grabs 5 -> 0 vs GST Small ab; king fights alone and dies r78). Do NOT re-run parity-gate variants.
- Steps (d)/(e): NOT BUILT. (d) precondition-blocked ((c) failed) + C43 applies to bossbot3 (bank 1500 @r100 never overlaps). (e) precondition-blocked (J2 premise holds: king dies r227–447 vs winners, never reaches r1000).
- C44 (NEW): a STANDING guard traps the pipeline. Newborns spawn 2 tiles from the king, are instantly among the 3 nearest, and hold near the barren corner with raw=0 (nav=87, moved=9) while mine discovery collapses (mines=1, sym=0 @r100, transA=0 for 150 rounds). The guard set only turns over when new rats spawn nearer, and spawning stalls mid-siege. A guard must be threat-gated AND must not include rats that have never left the king's radius — or it starves the economy it is meant to protect.
- C45 (NEW): the king gets ONE action per turn, and bite sets acted=true — so during a siege the king bites every turn and NEVER spawns (H-D again). Reinforcements stop exactly when they are needed most. -b3s5's spawn-first-every-4th-round fixes the stall but costs the king a bite every 4th round (its bites are our best damage); net Small -340 vs the always-on guard. Spawn-vs-bite is a real trade-off, not a free fix.
- C46 (NEW): a local-parity FIGHT gate cannot work when the enemy always has local parity and we never do. The gate makes every dispersed rat retreat, so the cluster never forms and the fight never starts — the king fights alone and dies (GST ab r78, baby bites 0). Parity must be BUILT (by massing before contact, as the blob did) before it can be GATED. Do not build another fight gate on a dispersed army.
- BOSSBOT3 QUEUE EXHAUSTED. 0 wins in 60 screen games. Best build -b3s5 (step (b) baseline): king HP 600 @r150 vs GST/SPAARK Small ab, dies r227–331; ab-side trans 0 @r100; baby bites 6 / grabs 5 vs GST Small ab. No results-boss3.csv, no set. src/bossbot3/ = -b3s5 (revert-verified by exact reproduction).
- C47 (NEW): a massing behaviour needs a STABLE rally point AND persistence across turns in which the rat loses the enemy sense. The centroid rally (-b3s7) failed on both: each rat senses a different subset so the centroid moves every turn, and the rally only runs while in combat, so rats walk in circles and fight less than the baseline (baby bites 1 vs 6). The pair-up (-b3s8) fixed the point (nearest ally, a specific rat) but not the persistence, and pair=0 in every sampled rat — the outnumbered forward rats die before r100. Any future fight design must fix persistence first, not the threshold or the target.
- Item 2 calibration correction (NEW): the "bank collapses to 47–337 @r100" figure does not match the -b3s5 baseline — measured bank@r100 mean 1053, >= 800 in 7/10, bank@r50 1238–2224 in all 10. The collapse happens AFTER r100. Any future bank work must measure the baseline first and judge against it; a falsifier the baseline already meets is vacuous.
- Item 3 (NEW): the formation trigger with bank 800 / r50–75 fired exactly once in 10 games (SPAARK ab r68, mine [10,19], bank 1339, 6 allies). The relay worked (form published globally), but the assembly was killed en route and the guard branch blocks assemblers during a siege (guards run before the state switch, so a guard rat in BUILD_KING never walks to the form). Formation is now closed on the lowered trigger too — the positional conditions bind, not the bank.
- ROUND 2 CLOSED. Fight replacement (rally-then-fight, pair fight) both move baby bites DOWN (1, 2 vs baseline 6); bank floor is a no-op (8/10 games bit-identical); lowered formation trigger fires once and forms no king. First bossbot3 win: benchbot Medium ab W r2000pts 70–30 in the -b3s8 screen (pair fight) — a screen result, not a set. Best set anywhere stays set #6, 24/100.
- C48 (NEW, two findings sharing the number — record separately in future rounds):
  (a) A rally point at the KING accumulates a mass that never engages. The enemy comes to the king only at r250+, so the mass sits idle in the corner while the field fight is lost (baby bites 4 vs baseline 6 in -b3s11, though both C47 halves fired: 240 latches, clusters formed). A mass that forms must ADVANCE toward the last known enemy location (rallyEnemyLoc was stored and never used), or the rally point must be AT the fight, not at the king. The blob's S_RALLY at the mine worked better as a fight locus precisely because the mine IS where the fight is.
  (b) There is NO healing in engine 1.2.6 (verified firsthand via javap: no heal/regen constant in GameConstants; InternalRobot.addHealth only ever called with negative values). A wounded rat NEVER regains HP. Any brief that assumes healing is wrong; re-engagement after a retreat can only be parity-gated.
- Item 2 (NEW): the guard override WORKS (assemblers move now, moved=6 vs 0 in -b3s10) but the formation failure moved downstream: the assembly converges to within 2 tiles of a CONTESTED centre and cannot occupy it, because the combat check (section 3) runs before the state behaviour (section 6) — an assembler with a reachable enemy fights in micro and never steps onto the form point. The formation family is now closed on both triggers AND on the guard override. Untested shape: BUILD_KING movement before the combat check.
- Item 3 calibration correction (NEW): the "babies@r150 ~0 now" premise is wrong for the -b3s5 baseline — measured 11 (GST ab) / 9 (SPAARK ab). The real gap is transfers: transA is 0 (GST ab) / 20 (SPAARK ab) at EVERY sample r50–r200 in both baseline and item. Transfers STOP; the surviving rats sit near the king with raw=0. The economy dies because the mines are contested/lost, not because rats die mid-carry. The wounded retreat barely engages (37 latches in 10 games; GST ab byte-identical to baseline): a rat at 8 HP dies to the next bite, and most wounded rats die the same round they are wounded or never sense their attacker (blind bites, 90° cone). Survival without conversion is worthless (M76 again).
- ROUND 3 CLOSED. All three items dead/reverted with data; 0 wins in 30 screen games. bossbot3 total: 1 win in 100 screens (the -b3s8 benchbot points win). Best set anywhere stays set #6, 24/100. Current build = -b3s5. Untested candidates for a future direction: advance-on-formation (formed cluster walks to rallyEnemyLoc), BUILD_KING-before-combat (assembler steps onto a contested centre).
- C49 (NEW, round 4 item 1): advance-to-last-known-enemy-loc does NOT engage. The latch opened (212 [RALLY-INIT] in 10 games) and the advance fired (sampled rallyAdv=4), but baby bites stayed 5 vs baseline 6 (GST ab). rallyEnemyLoc is a stale fix: the cluster forms at the king in the corner and must walk 10+ tiles to a point the enemy left long ago; it arrives at an empty tile and the rally clears. A formed mass needs a LIVE enemy fix (sensed this turn) or a fight locus that does not move (a mine), not a stale point. The fight problem's MASSING family is now CLOSED: parity gate (C46), moving centroid (C47), stable rally at the king (C48), advance to a stale loc (C49). Do NOT re-try another rally/massing variant — the next fight lever, if any, is not massing.
- Item 2 (NEW, round 4): BUILD_KING-before-combat closes the formation family OUTRIGHT. Trigger fired once (same deterministic SPAARK ab r68 firing), relay worked, guard override held, combat skip held (sampled assembler micro=0 — never entered micro while assembling) — but the assembler was bitten to 39 HP at r118, GRABBED at r119, dead by r128, 3.6 tiles short of the form. Every link in the chain has been fixed and measured firing; still no king forms, because the binding constraint is OCCUPATION of a contested centre: the assembly walks to a forward mine while the enemy mass is already there, and the rats are grabbed and killed on the walk. A 2nd king cannot form at a mine the enemy already owns. Do NOT re-try formation in any ordering, trigger, or relay variant.
- Item 3 (NEW, round 4): mine rotation does NOT restart transfers — trans@r150 GST 0 / SPAARK 20, byte-identical to baseline at every CurveDump sample. The trans problem is MINE-OWNERSHIP, not mine-choice: the king knows only 2 mines in GST ab (sharedMines=2, r50–r200) and the productive mine [10,19] is enemy-held (transB 0→1195 by r150 while transA stays 0); rotation has nowhere to go. Babies survive (13/8 @r150) without converting — the M76 shape. The one unbuilt lever the records point at: MINE DISCOVERY — no round has ever built a mine-discovery mechanism (scouts died in the blob as S26; SQ_MINE sharing exists but discovery itself is passive).
- ROUND 4 CLOSED. All three items dead/reverted with data; 1 win in 30 screen games (the -b3s14 benchbot Medium ab W r2000pts, 66–34 coop — the SECOND bossbot3 win ever, a screen result, not a set). bossbot3 total: 2 wins in 130 screens. Best set anywhere stays set #6, 24/100. Current build = -b3s5. Closed this round: the fight problem's MASSING family (C46–C49), the formation family OUTRIGHT, and mine rotation (trans is mine-ownership, not mine-choice).
