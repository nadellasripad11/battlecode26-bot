# Miner round 25 (builder round 25, 2026-12-05 ~10:00–16:00 EST) — M75 mesh screen, M68 correction, M60 diagnostic, M61/M62 close-outs

Scope (Sripad 09:59 EST Dec 5): "dont rewrite like start from zero do anything u want" — NO from-scratch rewrite; keep M32+M48+M85+M95 base (28/100); try anything else on this framework. Small-only / close-range restrictions LIFTED. Priority queue: M75, M68, M60/M61/M62, then genuinely new mechanisms.

## M75 squeak-mesh — DEAD, REVERTED (kill lost, hard fail)

Design: design/m75-design.md. SQ_MESH = 6; payload `(encodeFullNone(heardEnemy) << 7) | (myHP & 0x7F)`; relays `Micro.heardEnemyLoc` (≤2 rounds old) one hop; sender loc from `msg.getSource()`. Send ONLY in BabyRat's safe-report block (no enemies/cats sensed, allies nearby, `!squeakedThisTurn`), LOWEST priority after symmetry + mine — never displaces the SQ_ENEMY rally wire, never squeaks near a cat. `Comms.listen()` folds SQ_MESH via `foldPresence(heard, hp, 100, sender)` (cap 16, dedup by loc). `G.countsFromSqueaks = true` so `updateTeamCounts()` uses mesh-augmented TRUE counts for `shouldBold()`/`shouldRetreat()`. Movement unchanged in v1.

Ground truth before building: squeak hearing radius = 4 tiles (√16), lasts 5 rounds; baby vision is 5 — a mesh packet is heard only by allies the sender could almost already sense; the ONLY new info is the RELAY leg (sender's sensed/heard enemy up to ~9 tiles from the listener, one hop). Cats hear squeaks within radius 4 and chase them (3Mice scrapped a mesh for this reason).

IDEAS.md falsifier (GST ba: babies@r125 ≥ 12 AND a rat within 5 of GST's king by r200) ALREADY PASSES on the current base — restated as an honest M75-vs-baseline comparison on identical games (determinism): babies@r125 16 (ba), min king dist 5.0 tiles @r150 (ba).

Screen (tag -m75, gate 12/12 PASS, all real games; baselines in parens): **0 wins.**
- GST Medium ab L r320 (r286, **-34**); ba L r327 (r327 EXACT)
- finalsbot Large ab **L r366 — KILL LOST (hard fail)** (was W r245)
- benchbot Medium ab W r1027 (W r835, win held, +192 slower)
- SPAARK Small ab L r204 (+12), ba L r183 (-32)
- GST Small ab L r191 (+60), ba L r226 (+1)
- sprint Small ab L r252 (+34), ba L r375 (-124)
- usquals Small ab L r257 (-23), ba L r270 (-17)
- Small net: **-89 rounds** across 8 games. Best single: GST Small ab +60 (below the +100 bar). No pass-bar leg met.

Falsifier comparison (BabyProbe, GST Medium):
- ba: babies@r125 M75 **15** vs baseline **16**; min king dist by r200 M75 6.3 tiles (r175) vs baseline 5.0 (r150). WORSE on both legs.
- ab: babies@r125 M75 17; min king dist 3.6 tiles @r50 (a rat got close — no conversion, L r320 vs baseline r286).

Mesh liveness PROVEN (simlog `[RAT]` mesh counters): rats sent 75–93 packets and heard 388–750 by r200 (e.g. mesh=93/601, mesh=84/750). The mesh works and is heavily used. It made things worse.

Mechanism: TRUE counts → rats fight MORE cautiously (shouldRetreat more / shouldBold less) → passive fort, the mass grinds you down, the kill's walk-in never happens. Same failure shape as M77/M84 (ring broke the kill) and M91 (economy perturbation broke the kill). Information that makes you cautious is not information that wins — in this framework, cautious = passive = losing. The mesh is the last untested item from the old framework; it is now tested and dead.

Revert verified: 0 code refs to m75/SQ_MESH/squeakMesh/diagMesh in src/ (1 comment in G.java documents the revert), recompiled via `./sim.sh compile src bossbot build/classes-bossbot`, clean base W r245 + GST Small ab L r131 EXACTLY, gate PASS on both clean replays, results-boss.csv untouched (1674 rows).

## M68 ratnap-feed — CORRECTED, CLOSED (carries are COMMON; the throw never fires)

New tool ThrowDump.java (+ `PointsDump.StructActions.throwRatAt` helper): counts RatNap / ThrowRat / ThrowRatAt(cat) actions per team per replay.

Set-#5 GST Medium ba replay (`matches/Version41-vs-bossbot-on-DefaultMedium--x10.bc26`, 327 rounds): we ratnap **81×** (r1–300), throw **0×**; GST ratnaps 83×, throws **83×**. Feeds = 0 in 3 games: GST threw 83× (Medium ba) / 69× (Medium ab) / 36× (Small ab), 0 feeds; we threw 0 / 2 / 0, 0 feeds. Cats are never on a throw line when a throw happens.

**Correction to IDEAS.md (round 19 M68 entry): "Feeds are rare because ratnap CARRIES are rare" is WRONG.** Carries are common (81 in one game). The bottleneck is the THROW, not the ratnap. The feed branch (scoreThrow 200 on a CAT tile, tryThrow ≥15) exists since the Phase 4 throw port and never fires because we never throw.

**M104 (NEW flag): we ratnap 81× but throw 0× while GST throws 83× (same game).** Carrier survival (BabyProbe --step 1 + DebugActions join, GST Medium ba): 41/81 carriers die within 3 turns, **31/81 survive ≥8 turns and STILL never throw** — despite `doMicroInner`'s forced throw at `carryingTurns >= 8` and `tryThrow()`'s health ≤ 20 escape. Root cause UNKNOWN — needs a TEMP-print probe game (carryingTurns, canThrowRat(), bestScore in the carrying branch). Queued after M75/M60–62.

## M60 early second king — DIAGNOSTIC DONE, DEAD (no build)

Gates (`BabyRat.maybeCallForKing`, line 233): round ≥100, no cats sensed, formLoc==null, sensedAllies>3, knownMines > kings*2, globalCheese-50 ≥ (kings+1.5)*600 (1550 for 1 king). Formation path: caller squeaks SQ_BECOME_KING + sets formLoc, then `runBuildKing()` (line 442) transforms when the designated rat reaches formLoc and `canBecomeRatKing()`.

Set #5 benchbot ZeroDay ab replay (W r2000pts, `matches/bossbot-vs-benchbot-on-ZeroDay-ab.bc26`): 2nd king id 11208 formed **~r1080–1100** (baby r1000–1075, king r1100 HP 556). CurveDump (kingsA = teamAliveRatKings = numKings + 10×globalCheese): bank ≈1695 @r100 (gate OPEN), ≈1195 @r150 (CLOSED), ≈1145 @r1050, ≈779 @r1100. Clustering (BabyProbe): maxAlliesWithin5 = 10–14 through r100–500 — allies gate usually satisfied.

Findings:
1. The cheese gate opens only for a ~50-round window around r100 (bank 1695 → 1195 by r150). Early formation needs the call to fire in that window AND the form to assemble before the bank collapses.
2. Even when the call fires, the form takes **~980 rounds to assemble** (call ~r100 → transform ~r1080). The BUILD_KING assembly competes with foraging/fighting and the designated rat rarely reaches formLoc with canBecomeRatKing true.
3. The stale-formlock is the likely binding gate in the set #1 loss (1297 rounds, bank 2550 @r425, no formation): one call sets formLoc, the form never completes, and `if (G.formLoc != null) return;` blocks ALL re-calls forever. (Unverifiable directly — the set #1 replay was overwritten by set #5's game; untagged filename.)
4. The 2nd king is a LATE-game consequence of a winning economy, not a lever: GST forms ~r175 because its bank is 1947 vs our 580 @r100. In this game the 2nd king formed at r1080 in a game already decided on points. Backlog note stands: a 2nd king formed at r125 in a lecture LOSS — formation doesn't imply winning.

Verdict: M60 DEAD as a win mechanism. Relaxing the cheese/round gates (M70b tried r≥50/cheese≥900) doesn't fix assembly time. A fast-form variant (designated rat goes straight to formLoc, no convergence) is low-prior and NOT built — it costs 600+ cheese from a collapsing bank plus a rat from a 16-rat army in the trade window, and M70/M70b showed the 2nd king doesn't change outcomes. Do NOT build.

## M61 map-gated cat mass — DEAD ON EXISTING DATA (no build)

Premise (cats as a points lever) is dead on C27 + miner-17 cat autopsy (0 pounces in 1313 rounds, cats can't be steered, 1 king scratch in 1313 rounds) and on the round-7 finding (no points loss with our pts ≥40). No build.

## M62 backstab engine read — CLOSED by C26 (no build)

Backstab weights verified 62/62 by miner round 17 (C26). The flip is automatic and irreversible on the first bite/ratnap — every combat game is already in backstab; M88 ruled out exploiting it (weights devalue cats where GST dominates and value cheese where GST also dominates; no early cat-death end to exploit while behind on points). Investigation complete, no build.

## Queue status (round 25, after M75/M68/M60–62)

- M75 DEAD. M68 closed (M104 diagnostic queued). M60/M61/M62 closed. The old framework's queue is now EMPTY: every item in IDEAS.md's backlog (M60–M62, M68, M75) is resolved with data.
- Next: M104 throw-asymmetry TEMP-print probe game, then genuinely new mechanisms on the M32+M48+M85+M95 base. Do NOT re-run any closed idea (list in the round-25 brief).
- Best stays M32+M48+M85+M95 at 28/100; all-time 382/1670 (22.9%). results-boss.csv untouched (1674 rows).
