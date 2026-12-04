# Battlecode 2026 — v1bot build + refine worklog
Team: AHS (Sripad + Karam Singh). Bot: Java, package `v1bot` in `~/workspace/battlecode26-scaffold/src/v1bot`.
Engine 1.2.6, client 1.0.7. Gradle broken in this VM — use `./bc.sh` / `./sim.sh`, never `./gradlew`.
All work LOCAL only. No pushes, posts, submissions, or uploads.

## Setup (2026-12-03 ~11:35-12:00 EST)
- Cloned opponents to `opponents/`: food, gst, spaark, mice3, lecture. All compile vs 1.2.6 jar.
- Opponent packages: food/finalsbot, food/usqualsbot, food/sprint2bot, food/benchbot,
  gst/Version41, spaark/SPAARK, mice3/v_1_18, lecture/lectureplayer.
- Engine 1.2.6 constants (authoritative, differ from spec 1.0.3 in places):
  king 600 HP, upkeep 2 cheese/round, cat 4000 HP / scratch 20, cheese spawn 20/mine,
  transfer radius 9, pickup radius 2, rat cost 10+10*floor(n/4), max kings 5 (2 after r1200),
  map 20-60, baby rat 100 HP / bc 17500, king bc 20000.
- Found an existing simple bot in src/v1bot (from another session) — preserved as src/v0bot.

## v1bot design (v1.0, built ~12:00 EST)
Files: RobotPlayer (entry), G (state+sensing+map model+symmetry), Comms (shared array +
squeak, food's layout), Nav (BFS-lite + BugNav, dirt dig-through), Micro (9-move scorer,
food attack priority, throw scoring), BabyRat (EXPLORE/COLLECT/RETURN/BUILD_KING/DEFEND),
RatKing (spawn/move/formation/SOS/heartbeat/traps).
Key rules: return at >=40 cheese (up to 100 near king); target rats 12-20 scaled to map;
king formation first on a discovered mine (cheese >=150); squeak 4-bit type header;
micro squeaks enemy locs; kings move perpendicular to cat path; bytecode checks before BFS.

## Batches
Format: `v1bot W-L vs OPP (games, maps, sides)`.

## 2026-12-03 ~12:30 EST — ROOT CAUSE FOUND: new kings never acted as kings
- Diagnosis chain: formation DID work (7 rats assembled, canBecome=true at r20, becomeRatKing() succeeded, new king 600 HP) — but the new king never ran RatKing code. Decompiled engine's assertCanBecomeRatKing/becomeRatKing (javap) to confirm mechanics: action-ready first, global cheese >=50, <5 kings, 7+ allied baby rats in 3x3 INCLUDING centre rat, all 9 tiles passable + on-map, no cats/kings in 3x3; king HP = min(sum of consumed rats' HP, 600); 50 cheese from team global.
- Root cause: G.myType was set once in G.init() and never refreshed. RobotPlayer dispatches on G.myType, so a rat that became a king kept running BabyRat code (sat at form centre printing FORM, never claimed a king index, never spawned). FIX: refresh myType = rc.getType() in G.sense() every turn. Verified: NEWKING r21 for 10611, kings=2 at r100, v1bot wins DefaultSmall r787.
- Other fixes in this round (all kept for now, need batch validation): Nav resetBug/minDistToTarget bug (resetBug cleared minDist every turn so BugNav never persisted — now only clears lastObstacle on progress, minDist reset on target change); staggered ring slots in runBuildKing (centre rat waits, others take nearest free ring tile, centre taken when it looks free); micro suppressed while assembling (enemyD<=2 / catD<=8 only); form mine prefers distance from enemy king; form timeout 200->300.
- NOTE: diag10-15 (with the myType bug) are INVALID as win-rate measures — v1bot lost 2 of them to lectureplayer/examplefuncsplayer because the 2nd king was a zombie. Re-baseline now.

## 2026-12-03 ~12:40 EST — Batch 2 (first fair baseline): v1bot vs lectureplayer = 8-2 (10 games)
- Maps/sides: DefaultSmall A win r787, B win r853; DefaultMedium A win r944, B win r1130; DefaultLarge A LOSS r434, B win r1033; Meow A win r2000 (points), B LOSS r2000 (points); ZeroDay A win r1310, B win r1320.
- Leaks visible: DefaultLarge A-side early loss (r434, king destroyed) — large-map early game is weak; Meow goes to points both sides (no king kill) and splits — Meow is a slow/points map for us.
- Next: climb the food ladder (bench -> sprint2 -> usquals -> finals), then SPAARK, mice3, GST.

## 2026-12-03 ~12:45 EST — Batch 3: v1bot vs food benchbot = 1-9 (10 games)
- Losses are FAST: Meow r79/r89, DefaultSmall r221 (A) / v1bot win r187 (B), DefaultMedium r434/r372, DefaultLarge r272/r414, ZeroDay r909/r436. All losses "destroyed all rat kings".
- Diagnosis needed: king dies very early to a rush (esp. Meow r79-89). Suspects: (a) king drifts to centre early (moveKing dest=centre for r<300) walking toward the enemy on small maps; (b) no home guard — rats scatter to explore/form, first formation at ~r20 consumes 7 rats leaving few defenders; (c) SOS/DEFEND reacts too late (only when enemy already adjacent, dist^2<=8).
- Next: diag one Meow game vs benchbot to confirm the kill mechanism, then fix early defence.

## 2026-12-03 ~12:55 EST — Batch 4: v1bot vs food benchbot (after defence fixes) = 1-9 (10 games)
- Defence fixes (DEFEND outranks BUILD_KING; form gated on ratCost>=40; no early centre drift) made losses MUCH slower: Meow r79/89 -> r348/298, DefaultSmall r221/187 -> r222/415, Medium r434/372 -> r325/869, Large r272/414 -> r367/331, ZeroDay r909/436 -> r407/302. But win rate unchanged 1-9 (only win: DefaultSmall A r222).
- So the early-rush leak is plugged; the remaining gap is mid/late game (economy/micro/king-count), not instant king death. Next: diag a DefaultMedium game to see cheese/rat/kings trajectory vs benchbot.

## 2026-12-03 ~13:05 EST — Batch 5: v1bot vs food benchbot (abandon stuck forms) = 3-7 (10 games)
- Fix: form timeout 300->120 rounds + 100-round cooldown after a timeout-clear; rats give up BUILD_KING after 60 rounds (was 120) and go back to collecting. Win rate 1-9 -> 3-7. Wins: DefaultSmall A r222, DefaultMedium B r896, DefaultLarge B r650. Losses later (r348-695) — economy no longer collapses early, but benchbot still wins the mid/late game.
- Next: measure the rest of the ladder (sprint2, usquals, finals, SPAARK, mice3, GST) for the baseline, then attack the biggest remaining gap.

## 2026-12-03 ~13:15 EST — Batch 6: v1bot vs food sprint2bot = 0-10 (10 games)
- Sprint2bot is a big step up from benchbot: wins r121-657, mostly <r260. All losses "destroyed all rat kings". The early game is the gap again vs a stronger rusher.
- Next: diag a DefaultSmall loss (r121) to find the kill mechanism before spending time measuring usquals/finals (expected 0-10 too — will sample them cheaply later; loop will fill in).

## 2026-12-03 ~13:30 EST — Batch 7: v1bot vs food sprint2bot (stay-on-my-side) = 0-10 (10 games)
- Safe-formation change did NOT help (still 0-10; some losses faster: DefaultLarge ba r69, DefaultSmall r115/138). Diagnosis from diag19: by r100-120 sprint2bot has 12+ rats at my king while I have ~4-7 total; cheese 2500->62 by r100 (spawn death-spiral: rats die, king respawns them, cheese drains). King dies in ~5 rounds once the enemy mass arrives (12 rats x 10 dmg). Root gap is ECONOMY + RAT SURVIVAL (my rats lose fights / feed the enemy), not formation position.
- Decision: start the persistent sim-loop NOW so it measures all opponents continuously; do manual refine on rat survival/economy alongside it. Remaining manual baselines (usquals/finals/SPAARK/mice3/GST) will come from the loop's sweeps rather than separate batches.

## 2026-12-03 ~14:15 EST — Batch 8: v1bot vs food sprint2bot (king kite + cheese discipline) = 0-10 (10 games)
- Fixes (from reading food sprint2bot): king kites away from enemy rats (dist^2<=18, spawns a rat toward the enemy as it retreats); cheese discipline — below 600 cheese only maintain 8 rats, reserve 150 (was: spawn down to 60). Losses slower on most maps (r132-605; DefaultLarge ba still r66 outlier) but still 0-10. Sprint2bot's gap is structural (micro + economy quality), not one leak.
- Next: economy fix — rats should station at mines (where cheese spawns) instead of wandering to random explore points. Then re-measure vs benchbot (the rung where improvement is visible).

## 2026-12-03 ~14:45 EST — Batch 9: v1bot vs food benchbot (mine-stationing explore) = 3-7 (10 games)
- Fix: EXPLORE rats station at an assigned known mine (spread by id) instead of wandering to random points; random explore only when no mine is known. Result: 3-7, unchanged from Batch 5 (wins moved: DefaultMedium A r671, DefaultLarge A r959, ZeroDay A r912; one fast loss DefaultMedium ba r60). NEUTRAL — kept provisionally (theory sound, food stations at mines); the loop will gather more data and a later refine run should revert it if it proves worse.
- Loop status: RUNNING (pid 26950), sweep 1 in progress, 24 games in results.csv: lectureplayer 9/10, benchbot 4/10, sprint2bot 0/4. Loop + both crons (watchdog hourly, refine every 6h) are live for the 100h window to Mon Dec 7, 11:45 EST.
- Memory note (2026-12-03): Sripad is now a collaborator on Karam's private Team-AHS repo, but Muse cannot read it (GitHub App access not approved — Karam as owner may need to approve). Repo is still just the stock scaffold; nothing to import. Any future push there needs Sripad's explicit approval-card tap (standing gate).

## 2026-12-03 ~15:35 EST — First samples vs the strong rung (DefaultSmall + DefaultMedium, both sides, 4 games each)
- usqualsbot 0-4, finalsbot 0-4, SPAARK 0-4, v_1_18 (3Mice) 0-4, Version41 (GST) 0-4. All expected: these are all well above sprint2bot, which is already 0-10 vs us. The loop will keep measuring them across all 5 maps as the bot improves.
- FINAL MEASURED STATE (this session, manual batches): lectureplayer 8-2 (10g), benchbot 3-7 (10g, latest bot), sprint2bot 0-10 (10g), usquals/finals/SPAARK/mice3/GST 0-4 each (4g samples). Loop running totals will differ (mixed bot versions across sweeps) — see results.csv.
- Session verification: ./bc.sh build OK, ./bc.sh test OK (1 test), ./bc.sh run v1bot-vs-v1bot DefaultSmall finished OK.

## 2026-12-03 ~12:45 EST — 1000-game backtest START (monitor: backtest subagent)
- Sripad asked for a 1000-game backtest of the current v1bot. Bot version FROZEN for a clean sample: refine cron `battlecode-refine-6h` DISABLED (watchdog cron stays enabled). No bot changes during the backtest.
- Freeze point: results.csv had 51 data rows (last: 2026-12-03 17:45:07 UTC, Version41 DefaultMedium A). Bot source checksum (md5 of md5sums, src/v1bot/*.java): 142b6d8ecf83ec77f2f94c7b9fc1ae07. ./bc.sh build passes at freeze.
- Target: 1000 total data rows in results.csv (~949 more games from freeze, ~2 games/min, ETA ~8h, ~20:45 EST). Per-opponent analysis will be computed on the frozen-version subset (rows after the 51-row freeze point) as well as the full file.
- When 1000 reached: report to ~/workspace/goals/battlecode-100-hour-bot-testing/hidden_files/backtest-1000-report.md, then re-enable refine cron.

## 2026-12-03 ~13:01 EST — Backtest monitor note: loop died once, restarted
- Loop (pid 26950) died at 12:47:45 EST (17:47:45 UTC): sim-loop.log shows sweep 1 done at 17:47:21 UTC (60 games), sweep 2 starting 17:47:29 UTC, then "sim-loop stopped." twice at 17:47:45 UTC, no error. Looks like a SIGTERM to the loop (both parent+child shells trapped it). Same window also SIGTERM'd the monitor's first 15-min poll (~12:48 EST) — suggests a runtime/VM background-process cleanup wave, not a loop bug. Watchdog cron body only restarts a dead loop, never stops one, so it is not the culprit.
- Parent restarted the loop at 13:00:37 EST (new pid 3346); it is RUNNING and logging again (63 data rows at 13:01 EST; lectureplayer 12/13, benchbot 4/10, all others 0). New run restarts sweep numbering at 1.
- Row-count caution: an earlier poll reported 66 rows at ~13:00, which cannot be right (max was 60 before restart; 63 verified at 13:01). That reading came from the SIGTERM-killed poll session — treat it as unreliable. Verified counts only from here on: freeze 51, death 60, restart 63.
- Backtest target unchanged: 1000 total data rows; frozen bot version (refine cron still disabled). If the loop dies again, note exact time + sim-loop.log/sim-loop-nohup.log tail before restarting.

## 2026-12-03 ~13:15 EST — Backtest monitor note: opponent set expanded (user-directed, done by parent)
- examplefuncsplayer (scaffold starter bot) compiled to build/opp-example and added to opponents.conf. Loop now plays 9 opponents: lectureplayer, examplefuncsplayer, benchbot, sprint2bot, usqualsbot, finalsbot, SPAARK, v_1_18 (3Mice), Version41 (GST).
- build/opp-mice3 (3Mice) classes dir now exists — earlier "SKIP build/opp-mice3" was because it had not been built yet; v_1_18 games expected this sweep.
- Loop restarted by parent (new pid 12958). Bot version UNCHANGED — src/v1bot checksum still 142b6d8ecf83ec77f2f94c7b9fc1ae07, so the frozen-version sample stays clean; only the opponent set changed mid-sample. Final report will split pre/post-change rows and report examplefuncsplayer + v_1_18 separately.
- Verified at 13:16 EST: 118 data rows, loop RUNNING (pid 12958). Totals then: lectureplayer 22/23, benchbot 7/20, SPAARK 0/15, Version41 0/10, finalsbot 0/10, sprint2bot 0/20, usqualsbot 0/20; examplefuncsplayer + v_1_18 not yet played in this sweep.

## v2 refine (2026-12-03, parallel to the 1000-game v1 backtest — v1bot/results.csv/loop untouched)
- v2 = copy of v1 (package v1bot->v2bot), verified: ./bc.sh build OK, v2bot-vs-v2bot DefaultSmall runs OK. Batches run with sim.sh directly; results logged to results-v2.csv (never results.csv). Baseline assumption: byte-identical code = v1 batch-9 baseline (benchbot 3-7), so no separate v2 baseline batch was run.

## v2-1 (2026-12-03 ~13:30 EST) — Micro scorer rework from food's sprint2bot
- Read food's Micro/scorer (sprint2bot RobotPlayer + Globals). Food's discipline: adjacency to an enemy rat is BAD by default (-100 adjacent, -50 one tile, extra -150/-100 vs higher-HP rats); closing in is only worth it for ratnap (+700), finish (+400), plain bite (+200), protect-own-king (+1000/+500), or enemy king (+500/+200). Cats -2000 adjacent / -800 one tile (/4 if not looking). Allies +75/+25. Strafe -100. Cheese-for-damage table: X extra damage costs (X-1)^2+1 cheese.
- Adopted in Micro.scoreSquare/doAttack: food weights above; cat vision-cone check; ratnap target = HP + 500 if near own king; cheese-for-attack only to finish within 3 damage (cheese>150) or in king fights (cheese>600, up to 5 extra damage).
- Batch 1 vs benchbot (10 games): v2 3-7 — SAME win rate as v1 (3-7), different distribution: wins DefaultLarge A r2000 pts, ZeroDay A r2000 pts, ZeroDay B r1015. BUT losses got much faster: r587, r168, r131, r64, r50, r894, r367 (v1 batch-9 losses were mostly r300+; one r60 outlier). Diagnosis: avoidance without an approach term — rats refuse to close on the early rush and it walks past them to the king (DefaultLarge B king died r50). Food's rats always have a destination pull; mine had none. VERDICT: neutral on wins, worse on early defense — needs the fix below, else revert the scorer.

## v2-1b (2026-12-03 ~13:40 EST) — SOS aggression + intercept pull (same change family)
- Two food-faithful additions: (1) during king SOS, skip the enemy-adjacency penalties entirely (food does this — defenders must close and fight); (2) intercept pull: -8*sqrt(dist) toward any enemy rat within 20 of our king, so defenders drift into position before SOS fires.
- Batch 2 vs benchbot running next.

## v2-1b (2026-12-03 ~13:41 EST) — SOS aggression + intercept pull — KEEP
- Batch 2 vs benchbot (10 games): v2 4-6 (was 3-7). Wins: DefaultSmall A r265, DefaultMedium A r670, DefaultLarge A r854, ZeroDay A r2000 pts. Losses: DefaultSmall B r389, DefaultMedium B r60, DefaultLarge B r53, Meow A r353, Meow B r871, ZeroDay B r1556.
- The two food additions work: A-side went 4-1 (was 2-3), wins are now king kills instead of points. But B-side is 0-5 with the SAME r53/r60 ultra-fast king deaths — the micro fix does not cover the first-rush window, when no SOS has fired yet and rats are scattered. Next change attacks that window directly.

## v2-2 (2026-12-03 ~13:45 EST) — Delayed formation (food's gates)
- manageFormation: no form point before round 100; cheese after the 50-cost must be >= (kings+1.5)*600 (1550 for king #2); known mines > kings*2. Old gate was cheese>=150 + ratCost>=40, which started formation ~r40-60 and pulled 7 rats off defence right as the rush arrived.
- Risk: if our economy cannot bank 1550 by ~r150, king #2 never forms and the late game suffers. Watch the FORMKING logs: if no form by r300 in the batch games, loosen to (kings+1)*600.
- Batch 3 vs benchbot running next.

## v2-2 (2026-12-03 ~14:05 EST) — Delayed formation — KEEP
- Batch 3 vs benchbot (10 games): v2 5-5 (was 4-6, v1 was 3-7). Wins: DefaultSmall A r666, DefaultMedium A r1037, DefaultMedium B r885, DefaultLarge A r887, ZeroDay A r1587. Losses: DefaultSmall B r396, DefaultLarge B r769, Meow A r269, Meow B r631, ZeroDay B r1995.
- The r53/r60 ultra-fast king deaths are GONE (DefaultMedium B flipped to a win; DefaultLarge B loss is now r769). Meow is still 0-2 (0-6 across all v2 batches) — weakest map, investigate separately.
- Diagnostic game (SYSOUT=true, DefaultMedium ab, reproduced the r1037 win): king #2 formed r628, #3 r760, #4 r914; cheese 1312 at r100 -> 6653 at r1000, so the 1550 gate is not binding for long. BUT assembly is slow: first form set ~r180, completed r628 (448 rounds). The 120-round form timeout + 100-round cooldown cycle may be churning forms before rats arrive. Also the first king drifts a lot ([32,40]->[22,22] by r800) chasing mines — worth watching.
- Backtest status at ~14:00 EST: 193/1000 games, loop healthy (v1: lectureplayer 29/30, examplefuncsplayer 10/10, benchbot 10/30, all others 0; v_1_18 now playing, 0/8).

## v2-3 (next) — Climb the ladder: measure vs sprint2bot
- Batch 4 vs sprint2bot (10 games) running next. v1 was 0-10; the question is whether micro+formation fixes move it at all.

## v2-3 (2026-12-03 ~14:35 EST) — Anti-ratnap facing
- Batch 4 vs sprint2bot (10 games): v2 0-10 (losses r172, r200, r317, r377, r149, r404, r280, r343, r421, r496). Still winless, but losses are slower than v1's (r66-260 mostly) — the fixes narrow the gap without closing it.
- Diagnostic (DefaultSmall ab, SYSOUT, lost r172): our king at r100 has cheese 667 (vs 1312 vs benchbot), ratCost 40, kings 1, no enemies near the king yet — the damage is in the FIELD: our collectors are dying/losing their cheese to sprint2bot's rushers before r100 (only 1 rat print at r100). Ratnap is the prime suspect: our collectors walk toward cheese with their backs to the approaching enemy.
- Change: BabyRat faces the nearest sensed enemy before doing its task (turning has its own cooldown, costs no action; Nav still moves without re-facing). Food does the same via possibleEnemyLoc/lastSeenEnemyLoc.
- Batch 5 vs sprint2bot running next. If still 0-10, next candidates: remove the Nav vision-sweep turn (it rotates the rat's back to the enemy on straight moves), then group/buddy collecting.

## v2-3 (2026-12-03 ~14:50 EST) — Anti-ratnap facing — KEEP (weak evidence)
- Batch 5 vs sprint2bot (10 games): v2 0-10 again (losses r225, r258, r416, r350, r174, r96, r222, r439, r787, r483; median ~304 vs ~311 in batch 4). No win-rate change.
- BUT the mechanism metric improved: diag DefaultSmall ab, [KING r100] cheese 792 (was 667) and ratCost 50 = 16 spawns (was 40 = 12). Keep: cheap, food-backed, early economy better. Re-verify vs benchbot later.
- Spawn-target idea REJECTED before testing: raising my target 13->16 is a no-op (the cost-curve estimate jumps in steps of 4, so both stop at 16 spawns). Food's estimate is the same formula (+2). Not a gap.

## v2-4 (2026-12-03 ~15:00 EST) — Dry-mine rotation (food's mine cooldown)
- Field diagnostic (TEMP dense prints, DefaultSmall vs sprint2bot, lost r225): at r100 we have 13-14 rats ALIVE — the old "4-7 rats" diagnosis was wrong. The real leak: all 14 rats clump at one mine area carrying almost no cheese (raw 0-20) because they idle up to 50 rounds at dry mines while the enemy mass arrives and kills them in a brawl (14 -> 9 rats r125-150, king dies r225). Food abandons a mine after 3 rounds without seeing cheese.
- Change: in runExplore, once arrived at the target mine with no cheese seen for 5+ rounds, rotate to the next mine (dryRepicks counter staggers rats). lastCheeseSeenRound is tracked in run() from sensing.
- Batch 6 vs sprint2bot running next (the rung where the leak shows). If it helps, re-measure vs benchbot too.

## v2-4 (2026-12-03 ~15:10-15:30 EST) — Dry-mine rotation — REVERTED
- Batch 6 vs sprint2bot (10 games): v2 0-10 (losses r183, r148, r308, r350, r152, r151, r259, r426, r547, r579; median ~284 vs ~304 batch 5). No help, slightly faster losses.
- Batch 7 vs benchbot (10 games): v2 5-5, same as batch 3 (v2-2), but distribution shuffled (Small 2-0, Large 2-0, Medium B lost r59 — the ultra-fast king death is back; ZeroDay 0-2 after 2-0). Net neutral, no improvement -> REVERTED per method.
- Diag of the r59 loss (DefaultMedium, v2 as B, SYSOUT, dense temp prints): our king at [12,4] sensed the rush at r40 (enemyD=13), kited into the corner [10,1], died r59. Our rats were ~26 tiles away at a distant mine ([36,16]) — nothing screened the rush axis. The dry rule was not the cause; the spawn direction was.

## v2-5 (2026-12-03 ~15:35 EST) — First king spawns toward map centre (food's king-0 rule)
- Change: in RatKing.trySpawn, when this is the only king (countKings()==1) and no enemy is sensed, spawn toward the map centre instead of the nearest mine. Later kings keep mine direction. Enemy-sensed direction (defence) still takes priority.
- Rationale: centre-bound rats walk the rush axis, meet the enemy en route, and buy the king time; mine-bound rats wander off-axis and leave the king naked.
- Batch 8 vs benchbot running next, then vs sprint2bot.

## v2-5 (2026-12-03 ~15:35-15:45 EST) — First-king centre spawn — REVERTED
- Batch 8 vs benchbot (10 games): v2 2-8, down from 5-5 (batches 3 and 7). Small 0-2 (was 2-0), Large 0-2 (was 2-0), Meow 0-2, ZeroDay 1-1. Only Medium A won. Clear regression -> REVERTED.
- Lesson: the spawn tile only sets the birth position; the rat's mine destination dominates where it goes. Centre-spawning just pushes newborns 2 tiles closer to the enemy. Food's king-0 centre spawn works for food because their rats' DESTINATION logic is centre-oriented too (destination pull toward a chosen point); ours is mine-oriented. Copying the spawn direction without the destination logic was a half-copy.
- Note: DefaultMedium ba reproduced r59 exactly across batches 7 and 8 — that game is robust to small code changes (the rush kills the king regardless). The king's own defence is the next lever.

## v2-6 (2026-12-03 ~15:55 EST) — King trap placement was dead code; fix + earlier trigger
- Root cause found: RatKing placed rat/cat traps at myLoc.add(dir) — ONE step out, i.e. on the king's own 3x3 body, where canPlace* always fails. Both trap blocks were dead code since v1. (Food's king cat-trap helper uses 2-step translates; food's 1-step trap code is baby-rat code, where 1 step is fine.)
- Change: new placeTrap2Out() helper tries the direction and neighbours at TWO steps out. Rat-trap trigger widened from enemy dist^2<=8 (adjacent, too late) to <=25 (vision edge) so the rush walks into traps before reaching the king. Cheese gates unchanged (>100 rat, >150 cat, coop-only for cats).
- Batch 9 vs benchbot running next, then vs sprint2bot. The r59 DefaultMedium-ba game is the key test.

## v2-6 (2026-12-03 ~15:55-16:15 EST) — King traps fixed — KEEP (survival), refined below
- Batch 9 vs benchbot (10 games): v2 4-6 (wins Medium A r1127, Large A r867, ZeroDay A r2000 pts, ZeroDay B r771). Win rate slightly down from 5-5, BUT survival is systematically far better in every loss: Medium B r59->r588, Meow A r269->r1189, Meow B r631->r1940, Large B reached r2000 on points. The trap fix is a real mechanism win; the Small 0-2 (was 2-0) looks like spawn starvation (king traps instead of spawning on the small map).
- v2-6b: trap only when at spawn target or enemy adjacent, so the spawn pipeline is not starved. Batch 10 vs benchbot running next.

## v2-6b (2026-12-03 ~16:20-16:35 EST) — Trap gate: spawn first — KEEP
- Batch 10 vs benchbot (10 games): v2 6-4, best benchbot result yet (v1 3-7; v2-2/v2-4 5-5; v2-6 4-6). Wins: Medium A r992, Medium B r579 (the old r59 loss is now a WIN), Large A r664, Large B r1638, ZeroDay A r1231, ZeroDay B r2000 pts. Losses: Small A r451, Small B r286, Meow A r362, Meow B r541.
- Trade-off noted: gating traps on spawn target cost Meow survival (r1189/r1940 in batch 9 -> r362/r541 here) but bought Medium/Large/ZeroDay wins. Net +2 wins. KEEP.
- Remaining weak maps: DefaultSmall 0-2, Meow 0-2 in this batch.
- Batch 11 vs sprint2bot running next.

## v2-6b + batch 11 (2026-12-03 ~17:10 EST) — sprint2bot still 0-10, but slower
- Batch 11 vs sprint2bot (10 games): v2 0-10 (losses r218, r298, r335, r400, r351, r402, r417, r380, r843, r502; median ~391 vs ~304 batch 5, ~311 batch 4). No sub-r150 collapses left; ZeroDay ab lasted r843 (best yet). The gap is now the mid-game field fight/economy, not the early king death.
- Note: food's baby-rat trap placement was ALREADY in our Micro.doAttack step 6 (place when no attack available, >=1 enemy nearby, cheese>100 — more aggressive than food's >=2). Not a missing mechanism.

## v2-7 (2026-12-03 ~17:15 EST) — Cheese courier (food's)
- Change: a rat with 0 raw cheese, no enemies/cats sensed, far from the king (>32), that finds an adjacent ally with 80+ raw cheese picks it up and hauls it home (state RETURN). Couriers skip combat (deliver, don't fight), drop the ally within 16 of the king (toward-king tile first), and updateState keeps RETURN while carrying. Micro.doMicro will not throw a carried ALLY.
- Rationale: field diag showed rats carrying 0-20 cheese idling at dry mines; the courier converts a 0-cheese rat into a delivery vehicle for a 80-100-cheese ally.
- Batch 12 vs benchbot running next (fastest read on economy), then vs sprint2bot.

## 2026-12-03 ~14:55-15:00 EST — Backtest monitor: second loop death + error-row contamination, fixed
- Loop (pid 12958) died again at 14:55:12 EST — same signature: "sim-loop stopped." twice, no error. My 15-min poll was SIGTERM'd in the same minute (~14:55:01), second SIGTERM wave after the 12:47 one. Cause still unknown (not the watchdog: its body never stops the loop).
- A restart attempt at 19:55:38 UTC (pid 1932, started by an unknown shell, pid 1931, NOT this monitor) ran with `java` missing from PATH: every match errored instantly ("./sim.sh: line 33: java: command not found") and the loop spewed 426 error rows into results.csv in ~36s (19:55:39-19:56:15 UTC), then died ~19:56:15 (likely SIGPIPE: it was started piped to `head -8`). It also logged "WARNING: v1bot compile failed; loop continues with last good build".
- Fix by this monitor: backed up the contaminated file to ~/workspace/goals/battlecode-100-hour-bot-testing/hidden_files/results-contaminated-20261203-1955.csv, removed all 426 winner='error' rows (kept 339 real games), verified frozen bot checksum still 142b6d8ecf83ec77f2f94c7b9fc1ae07, restarted the loop properly from a normal exec context (java 21 on PATH) at ~19:57 UTC — new pid 16139, RUNNING, logging real games (341 rows, 0 error rows). The 426 error rows are EXCLUDED from the backtest sample.
- Lesson for future restarts: start the loop only from a shell where `which java` works; never pipe the loop through `head` (SIGPIPE kills it); verify new rows have real winners, not 'error'.

## INCIDENT (2026-12-03 ~14:55 EST) — runtime restart killed the loop + batch 12
- The runtime restarted mid-batch-12 (only game 1 done: Small ab lost r451, same as batch 10). The backtest loop (pid 12958) died too.
- I restarted the loop with bare ./sim-loop.sh, but the post-restart environment briefly lacked java/javac on PATH, so the loop's v1bot compile failed and it appended 426 winner=error rows to results.csv in ~60s (19:55:39-19:56:15 UTC) before I killed it.
- Recovery: verified all 426 error rows were from that window (0 legitimate rows then), removed them with grep -v ',error,' — results.csv back to exactly 339 games + header. Verified v1bot compiles. Restarted the loop detached (nohup, pid 16139); it is playing real games again (lectureplayer DefaultSmall: v1bot won r794). 0 error rows remain.
- Note for the backtest monitor: the backtest lost ~10-15 min of loop time; the sample is otherwise intact (339 games at restart). The watchdog cron would also have caught the dead loop within the hour.
- Batch 12 (courier vs benchbot) re-running from scratch after the restart.

## v2-7 (2026-12-03 ~17:15-15:20 EST) — Cheese courier — REVERTED
- Batch 12 vs benchbot (10 games): v2 4-6, down from 6-4 (batch 10). Wins: Medium A r916, Medium B r948, ZeroDay A r2000 pts, ZeroDay B r715. Losses: Small A r451, Small B r598, Large A r1140, Large B r2000 pts, Meow A r360, Meow B r1884. Large flipped 2-0 -> 0-2.
- Why it hurt (realised on review): a wealthy ally is already in RETURN at raw>=40, so the courier hauls home a rat that was already walking home — zero benefit, minus one field rat for the whole trip. Food's courier works in food's system; in mine it is redundant. REVERTED (all 5 courier sites removed).
- New target from Sripad (15:13 EST): 60-75%+ OVERALL win rate, measured like the backtest (9 opponents x 5 maps x both sides = 90 games). v1 is ~31% (95/339). v2 must start winning vs sprint2bot, then usquals/finals, then SPAARK/GST/3Mice. Full-set measurement now required regularly.

## v2-8 (2026-12-03 ~15:25 EST) — Destination pull in micro (food's, x15)
- Change: Micro.scoreSquare now subtracts 15 * sqrt(dist to destination), with the destination taken from the rat's STATE (DEFEND->sosLoc, BUILD_KING->formLoc, RETURN->nearest king, else G.target mine/explore point). NOT from G.target directly: G.target is only the explore mine and goes stale during RETURN/DEFEND, which would have dragged returning rats back to mines.
- Rationale: food's rats always move toward a destination; mine had none, so avoidance made rats stand off/drift. A constant 15/tile gradient is weaker than the adjacency penalties, so it does not override engagement discipline.
- Gateway test next: sprint2bot batch, then benchbot batch. If it helps, keep and run the full 90-game set; if not, revert to the v2-6b config and run the full set on that.

## v2-8 (2026-12-03 ~15:25-16:10 EST) — Destination pull in micro — REVERTED
- Batch 13 vs sprint2bot (10 games): v2 0-10 (losses r164, r317, r366, r385, r298, r469, r326, r429, r529, r578; median ~376 vs ~391 batch 11). No move.
- Batch 14 vs benchbot (10 games): v2 5-5, down from 6-4 (batch 10, no pull). Wins: Medium A r1056, Medium B r584, Large A r1240, Large B r627, ZeroDay A r2000 pts. Survival longer on Small (r803/r530 vs r451/r286) but still 0-2 there; Meow 0-2 again.
- Verdict: helps neither rung -> REVERTED. v2 is back to the v2-6b config (best measured: benchbot 6-4, sprint2bot 0-10).
- Full-set tooling added: fullset-v2.sh (9 opponents x 5 maps x both sides = 90 games) + parse-batch.py (batch logs -> results-v2.csv rows + per-opponent/overall summary). Running the full set on the v2-6b config next for the honest overall rate vs the 60-75% target.

## v2 FULL SET — CLOSED (2026-12-03 ~17:06 EST) — 25/90 = 27.8%
- Full 90-game set on the v2-6b config (food micro + SOS aggression/intercept + delayed formation + anti-ratnap facing + fixed 2-step king traps gated on spawn target). Ran 15:37-17:06 EST via fullset-v2.sh; all rows in results-v2.csv (230 rows total incl. earlier batches; full-set rows are the 90 with timestamp 2026-12-03 16:30 EST).
- Per-opponent: lectureplayer 9-1, examplefuncsplayer 10-0, benchbot 6-4, sprint2bot 0-10, usqualsbot 0-10, finalsbot 0-10, SPAARK 0-10, v_1_18 0-10, Version41 (GST) 0-10.
- **Overall 25/90 = 27.8% vs the 60-75% target.** v2 beats v1 on benchbot (6-4 vs 3-7) and matches it on the starters, but is still 0-10 vs all six strong bots. The gap is the mid-game field fight/economy, not the early king death (no sub-r150 collapses left in the set; SPAARK losses r142-527, sprint2bot r218-843).
- v2 is CLOSED as a version. Per Sripad's new versioning rule (2026-12-03 ~17:05 EST): every change from here gets its own version (v3, v4, ...), branched from the best so far, each with its own results-v<N>.csv and its own win rate. No more iterating in place. Scoreboard lives in VERSIONS.md.
- v1 backtest for reference at close-out: 187/657 = 28.5% (lecture 89/90, example 70/70, benchbot 28/90, 0 vs sprint2/usquals/finals/SPAARK/3Mice/GST). Backtest still running toward 1000.

## INCIDENT (2026-12-03 ~22:07-22:08 UTC) — VM replacement wiped the JDK; loop spewed 450 error rows
- The runtime/VM was replaced around 22:07 UTC (17:07 EST): /usr/lib/jvm vanished (apt-installed JDK is ephemeral — not under ~). The backtest loop had been restarted at 22:08 (pid 1901, parent shell shows a nohup restart) and, with java missing, appended 450 winner=error rows to results.csv in ~1 minute (sweeps 1-4, all instant failures). Last legit row 22:07:48 UTC (SPAARK ZeroDay A, SPAARK won r427).
- Recovery by this agent: stopped the loop (pid 1901), backed up the contaminated file to ~/workspace/goals/battlecode-100-hour-bot-testing/hidden_files/results-contaminated-20261203-2208.csv, removed all 450 error rows (verified 0 legitimate rows in the 22:08 window), results.csv back to 657 legit rows, 0 error rows. Reinstalling Java 21 via apt (blocked at first: apt lock held by pid 825, the replacement's own setup — waited for it).
- Lesson (add to AGENTS.md): after any VM replacement, FIRST check `which java` and reinstall the JDK before starting/restarting any sim work; the loop's compile failure does not stop it from spewing error rows. sim-loop.sh should also export JAVA_HOME/PATH like bc.sh/sim.sh do.

## 2026-12-03 ~17:07-17:15 EST — Backtest monitor: VM replacement killed Java; loop died twice more, recovered
- Third loop death 17:07:55 EST (22:07:55 UTC) — "sim-loop stopped." x4, same SIGTERM wave that also killed the monitor's poll. Cause found: the VM was REPLACED around then. /usr/lib/jvm and /usr/bin/java were gone — Java 21 (apt-installed Dec 2 into the old VM's ephemeral /usr) did not survive. This also explains the restart failures: any loop started without java on PATH errors every match instantly.
- The platform's os-intent replay (pid 804, from 22:08 UTC) reinstalled the JDK from cache (Temurin 21.0.13.1 at /usr/lib/jvm/java-21-openjdk-amd64) but left no /usr/bin/java symlink, so bare `java`/`javac` still failed. This monitor symlinked them into /usr/bin; `./bc.sh build` passes again.
- Two bad restarts spewed error rows: the 19:55 UTC restart (426 rows, cleaned earlier) and a ~22:08 UTC restart by this monitor (450 rows, 22:08:15-22:08:48 UTC, "java: command not found", loop died 22:08:53). The parent agent cleaned the second batch and restarted the loop properly at ~22:12 UTC (pid 16694, plus Hackatime watcher restart). This monitor's later cleanup pass found 0 error rows — file already clean (662 rows). Note: this monitor's backup labeled results-contaminated-20261203-2208.csv was taken AFTER the parent's cleanup, so it holds clean data; renamed to results-after-cleanup-20261203-2208.csv. The 1107-row contaminated version was not preserved.
- Verified 17:15 EST: loop RUNNING (pid 16694), 663 real games, 0 error rows, bot checksum still frozen 142b6d8ecf83ec77f2f94c7b9fc1ae07. Remaining to 1000: 337 games, ETA ~19:30 EST at ~2.5/min.
- Lessons: after any VM replacement, check `which java` before restarting the loop; if Java is gone, wait for the os-intent replay or reinstall + symlink /usr/bin/java and /usr/bin/javac; never trust a restart until new rows show real winners.

## v3 (2026-12-03 ~17:15 EST) — Early guard radius — REVERTED (1-9 vs benchbot)
- Change (branched from v2-6b, first version under the new one-version-per-change rule): in BabyRat.runExplore, before round 150, an exploring rat whose target was farther than 18 tiles (dist^2>324) from its nearest king redirected to a known mine within 18 tiles of that king (spread by id among the near mines). Only redirected when a near mine was actually known; otherwise the normal pick. Idea: SPAARK counter #1 — early rats screen the king's neighbourhood instead of sitting at a distant mine while the rush walks in.
- Batch vs benchbot (10 games): v3 1-9 (only win: Medium B r1487 king kill). NINE games went to 2000 rounds on points — all losses. v2-6b was 6-4 with king kills at r579-1638.
- Why it failed: the whole-army leash made the bot passive. Rats stayed home, so we never pressured the enemy king, never worked far mines, and benchbot out-collected us — every game drifted to a points loss. The guard fixed the screening problem by removing map control entirely.
- Lesson: escorts must be a SUBSET of rats, not the whole army. The leash idea is dead in this form; a small designated-escort variant (2-3 rats) is still untested and queued behind the role-switching change.
- v3 CLOSED. Best remains v2-6b. Next version (v4) branches from v2.

## v4 (2026-12-03 ~17:25 EST) — Dynamic role switching (SPAARK counter #2) — TESTING
- Change (branched from v2-6b): (1) foraging rats (EXPLORE/COLLECT states) trigger Micro.doMicro at the vision edge (nearestEnemyDist<=20) instead of <=9 — a rat that senses an enemy switches to attacker instead of foraging past it, like SPAARK's rats. RETURN rats keep the tight range (deliver first); assembling BUILD_KING rats keep microRange 2. (2) Micro.scoreSquare gains food's destination pull toward the nearest enemy (-15*sqrt(dist) for foraging/DEFEND rats): without it the widened trigger just makes rats hover at 4 tiles — avoidance pushes them off and nothing pulls them into bite range, where the bite/ratnap/finish bonuses take over. The two parts are one mechanism (switch to attacker = close to fight); food's code has them together (ATTACK destination + scorer pull).
- Note: the switch is NOT a state change — the rat's state stays EXPLORE, so when the enemy leaves vision it resumes exploring immediately, with no sticky ATTACK state to get stuck in.
- Gateway: benchbot batch running next, then SPAARK batch, then the full 90-game set if the gateway holds/improves.

## CORRECTION (2026-12-03 ~17:40 EST) — v3 AND v4 benchbot batches were INVALID
- Root cause: `sim.sh batch` does NOT compile — it plays whatever classes
  are in the dir passed in. `bc.sh build` compiles ALL of src/ into the
  SHARED dir build/classes, not into build/classes-<pkg>. I never ran
  `./sim.sh compile src v3bot build/classes-v3bot` (or v4), so both dirs
  never existed. The engine failed to load our bot ("Error while loading
  player v4bot: ILLEGAL Team is known to have errors", in simlogs), played
  benchbot-vs-nothing, and the "results" were deterministic benchbot-vs-
  nothing games — which is why v3 and v4 produced byte-identical 1-9s
  (same rounds, incl. the phantom Medium-ba r1487 "win" for a team with
  no robots at all: benchbot lost its king and the engine awarded the
  win to the empty team).
- Consequence: v3's 1-9 says NOTHING about the guard radius; v4's 1-9
  says NOTHING about role switching. Both verdicts are void. The 10
  bogus v3 rows were deleted from results-v3.csv (back to header only);
  v4's batch was never parsed, so results-v4.csv is clean.
- Fix: sim.sh `batch` now auto-compiles pkgA from src/<pkgA> into <dirA>
  whenever src/<pkgA> exists (and aborts on compile failure). This can
  never happen again for our own bots. The v2 batches/full set were NOT
  affected — build/classes-v2bot existed and was refreshed per config
  (their varied results prove real behaviour).
- Next: re-run v3 benchbot batch (auto-compiles now), verdict on REAL
  data; then re-run v4 benchbot batch the same way.

## v3 REAL verdict (2026-12-03 ~17:45 EST) — 4-6 vs benchbot — REVERTED
- Re-ran the benchbot batch with the bot actually compiled (sim.sh now
  auto-compiles). Real result: v3 4-6, down from v2-6b's 6-4. Wins:
  Medium A r933, Large B r951, ZeroDay A r2000 pts, ZeroDay B r1194.
  Losses: Small A r820, Small B r536, Medium B r68, Large A r1565,
  Meow A r927, Meow B r591.
- The r68 Medium-B king death is back (v2-6b had eliminated the sub-r150
  collapses). The guard didn't screen the rush — it likely clustered
  rats into one kill zone and/or starved far-mine income. Whole-army
  leash is dead as a mechanism. v3 CLOSED. Best remains v2-6b.
- Queued (untested): small designated-escort subset (2-3 rats, not the
  whole army); king retreat trap-drop; king collects cheese itself.

## v4 verdict (2026-12-03 ~18:05 EST) — benchbot 5-5, SPAARK 0-10 — REVERTED
- SPAARK batch (10 games): v4 0-10. Loss rounds 221, 164, 246, 322, 245, 406, 405, 277, 425, 485 (median ~284) vs v2's full-set SPAARK rounds (median ~358). No wins, and losses came FASTER.
- Benchbot 5-5 is within noise of v2's 6-4, but with zero improvement anywhere and faster SPAARK losses, there is no evidence the change helps. Likely mechanism: chasing rats run into SPAARK's mass piecemeal and die 1v3 instead of fighting as a group; the attack pull also drags foragers off their mines, thinning income. Role switching in this form is dead. v4 CLOSED. Best remains v2-6b.
- Next (v5, branched from v2): king collects cheese itself (SPAARK counter #3).

## v5 (2026-12-03 ~18:10 EST) — King collects cheese itself — TESTING
- Change (branched from v2-6b): RatKing.collectCheese() — each turn the king picks up all cheese on any sensed tile it can reach (SPAARK's attemptCollectCheese, called after the defence bite and again after moveKing). Spec grounding (research report): "king collecting goes straight to global" — no shuttle, no carrying slowdown (carrying slows move/action CD x(1+0.01*raw)). Pickup costs no action (SPAARK calls it twice a turn without gating on action readiness), so it never blocks spawning/traps. The king sits on a mine; cheese spawning adjacent to its 3x3 body is now free income instead of a rat round-trip.
- The test that matters: global cheese at r100 (v2 benchbot diag: 1312; vs sprint2bot: 667-792). If v5's r100 cheese is clearly higher and the win rate moves, keep; if not, revert.
- Gateway: benchbot batch next, then SPAARK batch, then the full 90-game set if the gateway holds/improves.

## v5 benchbot + diag (2026-12-03 ~18:15-18:30 EST) — 3-7, but mechanism verified
- Benchbot batch (10 games): v5 3-7, down from v2-6b's 6-4. Wins: Medium A r802, Large B r1329, ZeroDay A r2000 pts. Losses: Small A r438, Small B r378, Medium B r127, Large A r422, Meow A r576, Meow B r867, ZeroDay B r1509.
- Diag (SYSOUT, DefaultMedium ab vs benchbot, same game v2 won r992 / v5 won r802): [KING r200] v5 cheese=1694 ratCost=50 kings=2 vs v2 cheese=1212 ratCost=50 kings=2. The king's direct collection adds +40% cheese by r200 with IDENTICAL spawn counts (ratCost 50 both) — pickup does NOT throttle spawning, and the income gain is real.
- So the 3-7 is either noise (n=10, high-variance games) or the extra cheese is idle wealth at the easy rung: the spawn target is already met and formation gates are already passed, so richer-but-same-army doesn't win more benchbot games. The economy gain should matter most vs the strong bots, where v2's cheese collapsed (667 at r100 vs sprint2bot). Testing v5 vs sprint2bot and SPAARK before any verdict — if it takes games off them, keep; if still 0-10, revert.

## v5 verdict (2026-12-03 ~18:40 EST) — benchbot 3-7, sprint2bot 0-10 — REVERTED (standalone)
- Sprint2bot batch (10 games): v5 0-10. Loss rounds 187, 270, 335, 436, 364, 324, 391, 430, 851, 569 (median ~378) vs v2's full-set median ~391 — no improvement, same survival.
- The +40% cheese doesn't buy wins because the spawn target (12-20) caps the army: same rats, same field deaths, richer bank. The income gain is real but unusable without spending it. REVERTED as a standalone version; KEPT as the base for v6, which is the companion change: spend the surplus on a bigger army.
- Note the versioning nuance: v6 branches from v5 (a reverted version), not from v2 (the best by win rate), because v6 tests the PAIR (collect + spend) — the pair is the hypothesis, and v6-vs-v5 isolates the spending change while v6-vs-v2 measures the pair. If v6 also fails, the pair is dead and the next version branches from v2 again.

## v6 (2026-12-03 ~18:45 EST) — Surplus-scaled spawn target — TESTING
- Change (branched from v5 = v2-6b + king-collect): in RatKing.trySpawn, the target is now surplus-scaled (food's shape): base map-scaled 12-20, 8 when cheese <600 (unchanged), 22 when global cheese >2000, 32 when >2500. Reserve rule unchanged (keep 150 once 8+ rats alive). Rationale: v5 proved the income is there; now spend it on the field fight, where v2/v5 lose (12+ enemy rats at our king vs our 4-7 by r100-120). Risk: extra rats dying in the field drop cheese the enemy collects — the batches will show it.
- Gateway: benchbot batch next, then sprint2bot batch (the rung that matters), then the full 90-game set if either moves.

## v6 verdict (2026-12-03 ~19:05 EST) — benchbot 5-5, sprint2bot 0-10 — REVERTED
- Sprint2bot batch (10 games): v6 0-10. Loss rounds 244, 297, 361, 382, 364, 324, 288, 458, 409, 503 (median ~363) vs v2 ~391, v5 ~378 — no movement at all.
- The pair is dead: king-collect (+40% cheese) + surplus-scaled army doesn't move the strong rung. Most likely the target never fires vs strong bots (cheese rarely crosses 2000 before the king dies at r244-503), and even when it does, extra rats die at the same rate in the field fight. The binding constraint is NOT income or army size — it is field-fight quality and king survivability under a massed rush. Next levers (untested, queued): king retreat trap-drop (traps on the pursuit path while kiting), small designated-escort subset, reserve-tuned spawn gate, late-game cat play.
- Best remains v2-6b. v2-vs-v1 head-to-head running now to back the replace-v1 recommendation.

## Head-to-head v2-vs-v1 (2026-12-03 ~19:15 EST) — v2 wins 7-3
- 10 games (5 maps x both sides), parsed into results-v2.csv (opponent v1bot). v2 wins: Small A r340, Small B r310, Medium A r440, Medium B r736, Large B r441, Meow A r2000 pts, Meow B r1579. v1 wins: Large A r561, ZeroDay A r2000 pts, ZeroDay B r2000 pts.
- v2 genuinely beats v1 head-to-head even though their overall rates vs the 9 opponents are nearly identical (v2 27.8%, v1 28.5% in the backtest): v2's gains (benchbot 6-4 vs 3-7, king survival) show up against anything at or below its own level; both are 0-10 vs the strong bots, so the overalls tie. Recommendation: v2 replaces v1 as the main bot once the backtest ends.

## v7 (2026-12-03 ~19:25 EST) — Retreat trap-drop — TESTING
- Change (branched from v2-6b): in RatKing.moveKing's kite branch, after a successful kite move, if the action is still free and cheese >100 and rat traps <25, drop a rat trap 2-out toward the enemy from the king's NEW position (G.myLoc refreshed from rc.getLocation() first — it is stale after the move). The run() trap block often doesn't fire while kiting (not at spawn target / enemy not adjacent), so the king used to retreat clean; now the rush walks into a trap on the pursuit path. SPAARK's king does exactly this ("retreats and drops traps or dirt in the way"). Costs the action only on turns the kite spawn didn't already use it.
- Gateway: benchbot batch next, then sprint2bot batch. If either moves, SPAARK batch + full set.

## MEASUREMENT RULE CHANGE (2026-12-03 ~19:35 EST) — 200 games per version
- New rule from Sripad: a version's win rate is its 200-GAME rate. No more 10-game verdicts as the official number. The 10-game benchbot batch stays only as a quick gateway screen (kill a clearly broken change early); it is never the reported rate.
- Actual counts at the change: v4 20 rows (benchbot 5/10, SPAARK 0/10), v5 20 rows (benchbot 3/10, sprint2bot 0/10), v6 20 rows (benchbot 5/10, sprint2bot 0/10), v7 0 rows (benchbot gateway in flight). v3 stays CLOSED (reverted on real 10-game data; re-measuring it for 200 would stall v4).
- Plan: v4 to 200 first (2 full 90-game cycles = 180 more; final split benchbot 30, SPAARK 30, others 20 — the gateway games weight two opponents, noted, not fixable within 200), then v5, then v6, then v7 the same way. A version gets its verdict ONLY at 200 games. Do not branch the next version until the current one has its 200 logged (v5/v6/v7 already exist, so this now means: measure in order v4 -> v5 -> v6 -> v7).
- Cycle mechanics: ./fullset.sh v<N>bot runs one 90-game cycle (logs to fullset-logs-v<N>/); parse each cycle's logs into results-v<N>.csv BEFORE the next cycle overwrites the log files. The 45% watch now waits for a full 200-game version at 45%+ before alerting.
- Scale note: 8 cycles remain (2 per version x 4 versions) at ~55s/game while the backtest loop competes, faster after it stops — roughly 10-12 hours total. This is a multi-hour run, not a single-session job.

## SPEED CHANGE (2026-12-03 ~19:53 EST) — backtest loop paused, full CPU to version measurements
- Parent stopped the v1 backtest sim loop (paused at 864 games in results.csv, NOT killed) and disabled the watchdog cron so it does not restart. Full CPU is now for the v4 -> v5 -> v6 -> v7 200-game measurements. Do NOT restart the loop — the backtest resumes later on Sripad's word or when the version measurements are done.
- v4 cycle 1 survived the loop stop (verified running, on examplefuncsplayer, 2nd opponent) and now runs at full speed. If a fullset cycle dies, restart it from where it left off: parse the finished opponents' logs first, then run only the remaining opponents (never re-run parsed games).

## 2026-12-03 ~18:53 EST — Backtest monitor: fourth loop death, restarted
- Loop (pid 16694) died 18:53:13 EST (23:53:13 UTC), "sim-loop stopped." x2, no error — fourth SIGTERM-style death (12:47, 14:55, 17:07, 18:53). No loop processes remained. Java was intact this time (/usr/bin/java + javac resolve — the symlinks survived).
- Restarted by this monitor at ~19:00 EST from a verified-good context (pid 90606), logging real games again (865 rows, still just the 1 one-off error row from 17:35 UTC). Remaining to 1000: 135 games, ETA ~20:10 EST.

## PARALLEL CYCLES (2026-12-03 ~20:08 EST) — speed change #2
- Machine has 4 cores; the sequential cycle used ~1.5. From v4 cycle 2 onward, each 90-game cycle splits into 3 parallel groups of 3 opponents (g1: lecture/example/benchbot; g2: sprint2/usquals/finals; g3: SPAARK/3Mice/GST), each its own sim.sh batch process, tee-ing to the same per-opponent logs in fullset-logs-v<N>/.
- Safety (parent-verified): simlogs/matches filenames include both teams + map, so disjoint-opponent groups never collide; parse-batch.py reads the tee'd logs, not simlogs; each version has its own classes + log dir.
- Race fixed: sim.sh batch auto-compiles pkgA, so 3 concurrent groups would race javac into the same classes dir. fullset-parallel.sh compiles ONCE up front, and the groups run with SIM_SKIP_COMPILE=1 (new env check in sim.sh batch). The script verifies each opponent log has 10 game lines at the end; a short log means re-run only that opponent after parsing what finished.
- Cycle 1 (sequential) was left running (~64% done at 00:08 UTC, ~27s/game with the loop stopped — already much faster than the 55s/game loop-competing pace). Parse it when it ends, then cycle 2 goes parallel. If the first split cycle is not clearly faster (target ~15-20 min vs ~45 min sequential), fall back to 2 groups and record the observed wall time here.

## INCIDENT (2026-12-04 ~00:23 UTC) — second VM replacement killed cycle 1 + wiped the JDK again
- v4 cycle 1 (sequential fullset.sh) was SIGTERM'd at ~00:23 UTC after 66/90 games (6 opponents done + 6 SPAARK games). Same signature as the 12:47/14:55 kills: a runtime/VM background-process cleanup wave. The single "./sim.sh: line 100: syntax error near unexpected token `;;'" line in its output is a side effect of the SIGTERM teardown, NOT a real bug — bash -n sim.sh passes, and 66 games ran fine through the same code path.
- The replacement also wiped /usr/lib/jvm again (java: command not found on the next run). Restored in ~6s from the persistent stash (cp -r ~/workspace/tools/jdk-21 /usr/lib/jvm/java-21-openjdk-amd64) — the stash paid off vs ~15 min the first time. Wakatime watcher restarted (pid 19509).
- Recovery: parsed the 66 finished games first (v4 at 86 rows), then re-ran the remaining 24 games (SPAARK-rest 4, v_1_18 10, Version41 10) in 3 parallel batches with SIM_SKIP_COMPILE=1 into separate logs. The first re-run attempt failed entirely on the missing java (0 game lines — parse-safe, no bad rows); re-running after the restore into the same (tee-truncated) logs.

## DETERMINISM FINDING (2026-12-03 ~19:40-20:30 EST) — repeat cycles are byte-identical
- Cycle-1 benchbot games are EXACTLY the gateway benchbot batch (all 10 rounds identical: 648, 495, 1334, 61, 920, 1069, 871, 406, 1544, 921). Cycle-1 SPAARK games are EXACTLY the SPAARK gateway batch (6/6 rounds identical: 221, 164, 246, 322, 245, 406). The engine + all bots are fully deterministic given the same code, maps and sides.
- Consequence for the 200-game rule: cycle 2 will be a byte-identical repeat of cycle 1. v4's 200-game rate is therefore (gateway 20 + cycle1 90 + cycle2 90-identical)/200 — the second cycle adds NO new information, it just double-counts cycle 1. The 200-game number is still the rule's number and is still being measured as ordered, but the parent should know: to make extra games informative, a future cycle would need to vary something (different maps, or a nondeterminism source). Flagged, not unilaterally changed.

## 2026-12-03 ~19:12-19:16 EST — Backtest monitor: fifth death + second error flood, fixed
- Fifth loop death 19:12:42 EST (00:12:42 UTC), "sim-loop stopped." x2 — same wave killed the monitor's poll. This time the cause was a SECOND VM replacement: /usr/lib/jvm and /usr/bin/java were gone again. The os-intent replay reinstalled the JDK over the following minutes (this time as the proper Ubuntu .deb: /usr/bin/java -> /etc/alternatives/java, plus java-1.21.0-openjdk-amd64 dir).
- This monitor restarted too early (before the replay finished): the new loop ran with no java and spewed 537 error rows in ~40s (00:13:15-00:13:54 UTC). `./sim-loop.sh stop` did NOT stop it (still RUNNING, still spewing); direct `kill` + `kill -9` on pids 1863/19410 stopped it (status NOT running, ps empty).
- Fix: backed up the contaminated file (results-contaminated-20261204-0013.csv), removed all 538 error rows (537 flood + 1 old one-off), kept 882 real games, verified frozen checksum 142b6d8ecf83ec77f2f94c7b9fc1ae07, confirmed `java -version` 21.0.13.1 works in the same exec, then restarted (pid 20298) — verified logging real games (883 rows, 0 error rows).
- Lessons: after a VM replacement, ALWAYS run `java -version` in the restart exec BEFORE starting the loop; if `./sim-loop.sh stop` fails, kill the pids directly and verify with ps + status. Remaining to 1000: 117 games, ETA ~20:10 EST.

## v4 cycle 1 CLOSED (2026-12-04 ~00:37 UTC) — 24/90 = 26.7%
- lectureplayer 9-1, examplefuncsplayer 10-0, benchbot 5-5, sprint2bot 0-10, usqualsbot 0-10, finalsbot 0-10, SPAARK 0-10, v_1_18 0-10, Version41 0-10. v4 total now 110/200 rows (29 wins, 26.4%): benchbot 10/20, SPAARK 0/20, lecture 9/10, example 10/10, rest 0/10.
- Cycle 1 was interrupted by the VM replacement (SIGTERM at 66 games); recovered by parsing the finished logs first, then the remaining 24 games in 3 parallel batches (13.5 min wall for 24 games — the parallel pattern works, no collisions/errors).
- Cycle 2 running now via fullset-parallel.sh (3 groups). Per the determinism finding, its 90 games are expected to repeat cycle 1 exactly (24 wins); v4's 200-game rate should land at (29 + 24)/200 = 53/200 = 26.5% unless something varies.
