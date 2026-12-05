# Miner round 17 (2026-12-04 ~17:15–17:35 EST) — cat probe + C26 verification

Task: probe cats (the only unprobed mechanism family) before anyone builds on them;
verify C26 (combat games are in BACKSTAB mode, not coop). Read-only on `src/`.
No bot code touched. No GitHub push.

## Verdicts (short version)

- **CATS: DEAD as a combat lever.** No herding, no bomb, no bait. Confirms M65 from the
  other side. The combat-idea queue is now genuinely exhausted inside this framework.
- **C26: CONFIRMED — combat games are scored with BACKSTAB weights** (0.3 cat / 0.5 kings /
  0.2 cheese), not coop. But the correction is bigger than the old C26 said: PointsDump's
  kings leg is ALSO wrong — the engine uses the COUNT of living kings, not
  `numKings + 10*globalCheese`. With the correct formula, backstab weights match the
  footer winner in **62/62** points-decided games. PointsDump's old winner was wrong in
  16/62 points games.

## 1. Cat probe

New tool `CatHunt.java` (per-round, step 1): cat trajectories + nearest-rat/king distances,
king HP drops with cat adjacency, rat deaths with cat adjacency at last sighting, counts of
CatPounce/CatScratch/CatFeed actions. Run on 4 current-build Medium replays (M32+M48+M85):
GST ab (286 r), GST ba (327 r), SPAARK ab (354 r), SPAARK ba (346 r). Total **1313 rounds,
2 cats per game, 0 cat deaths**. Files: `mining/r17/r17-{gst,spaark}-medium-{ab,ba}-cathunt.txt`.

### Q1 — Do cats chase rats? No. They wander (random walk).
- Path length ~107–151 tiles over ~300 rounds, moved only ~1/3 of rounds, net displacement
  only ~9.5–14 tiles. Random-walk signature, not directed travel.
- Nearest-rat distance, first half → second half: GST ab 4.81→5.95, GST ba 3.43→5.21,
  SPAARK ab 4.46→4.97, SPAARK ba 4.94→4.47. Three of four INCREASE — no consistent closing,
  no chase.
- Cats are engine-controlled (`InternalRobot.processEndOfTurn`); no bot action steers them.

### Q2 — Do cats scratch kings? Essentially never.
- **Pounce: 0 in all 4 games (0/1313 rounds).** Engine: `canPounce()` requires the landing
  tiles to contain no cat and no RAT KING — a cat CANNOT pounce onto/through a king.
  Pounce landing on baby rats is allowed, yet 0 fired.
- Scratch: 98 total (20 dmg each, adjacent enemy, any type incl. kings in principle).
- Kings adjacent to a cat (≤3.0 tiles): **8/1313 rounds (0.6%)**.
- King HP drops with a cat ≤3.0: 4 of 215 drops; three are 10-drops (starvation pattern).
  **One confirmed scratch on a king: king 12377 (ours, GST Medium ba), r241, 20 dmg**
  — CatScratch loc=1314 = (9,29) = the king's exact tile that round, no RatAttack on it
  anywhere in the game (verified with `ScratchCheck.java`,
  `mining/r17/r17-scratchcheck-12377.txt`). A second 20-drop at r244 has NO recorded
  cause (no bite, no scratch on its tile, no trap) — single unexplained drop, immaterial.
- Net: 1 scratch-on-king in 1313 rounds = 20 damage, once. No cat-caused king death.

### Q3 — Do cats threaten our rats / our king? No.
- Rat deaths with a cat ≤2.5 at last sighting: **36 of 302 deaths (12%)**, vs a base
  proximity rate of 23–46% of rounds with a cat near some rat — BELOW chance. Cats do not
  cause rat deaths.
- CatFeed: the CAT's own end-of-turn action (eats, then sleeps). Cats ate **3 distinct
  rats in 613 GST rounds** (ab: 2 feeds/1 rat; ba: 4 feeds/2 rats), 0 in SPAARK games.
  ~1 rat per 200 rounds per cat — negligible, and autonomous, not directable.

### Q4 — Any usable cat mechanism? No.
- Herding: cats don't chase (Q1). Bomb: cats don't pounce (0/1313) and can't pounce a king
  by engine rule. Bait: cats can't be steered, and they sit ~5 tiles from the nearest rat
  on average. **Cats are dead as a combat lever.**

## 2. C26 verification — mode is BACKSTAB in combat games (CONFIRMED)

### Engine facts (decompiled `lib/battlecode26-java-1.2.6.jar`, `javap`)
- `GameWorld` starts with `isCooperation = true` (constructor, `iconst_1`).
- `backstab(Team)` flips it to false irreversibly and records round + backstabber.
  Callers: `InternalRobot.bite()` (non-cat target), `InternalRobot.grabRobot()` (enemy
  target), `GameWorld.triggerTrap()` (triggered trap is NOT a cat trap; backstabber = trap
  owner's team). Biting a cat does NOT flip. Cat-trap triggers do NOT flip. Ally
  carry/grab does NOT flip.
- `setWinnerIfMorePoints()` branches on `isCooperation()`: coop = 0.5 cat / 0.3 kings /
  0.2 cheese; backstab = 0.3 cat / 0.5 kings / 0.2 cheese. Uses `(int)` truncation
  (PointsDump uses `Math.round` — small margin differences, winners unaffected).
- **Kings leg (the correction inside the correction):** the engine's kings share is
  `TeamInfo.getNumRatKings()` — the plain COUNT of living kings — NOT the
  `numKings + 10*globalCheese` "aliveRatKings" value that `Round.teamAliveRatKings`
  reports and PointsDump uses. (Spec text and engine disagree; the engine decides games.)
- `setWinnerifAllCatsDead()` ends the game on points ONLY while still in coop — in
  backstab mode, all cats dying does NOT end the game (it runs to the time limit).
  C25's early points-end (GST ZeroDay ba r194) therefore happened in a game that had
  never flipped before the cats died.
- End-of-game order (`checkEndOfMatch` at time limit): points → more cheese → more rats
  → arbitrary. Points only decide if the two scores differ.

### Empirical proof
- New tool `ModeCheck.java`: scans a replay in order, reports first cross-team bite /
  grab / enemy rat-trap trigger (traps tracked by location via PlaceTrap) and the implied
  mode. Validated on the 24 discriminating games (`mining/r17/r17-modecheck-disc24.txt`):
  every one has an early flip event (r23–r228).
- Deterministic re-run: `benchbot-vs-v7bot-on-ZeroDay-ba` re-run fresh
  (`-r17rerun`) reproduces the Dec 3 replay BIT-FOR-BIT (same kings/cheese/cat numbers,
  same first contact r23, same 339 bites / 393 grabs / 483 rat-trap triggers) and the
  engine still awards benchbot (A) on points — consistent with engine-backstab (54–46),
  not with PointsDump's old coop+aliveKings reading.
- Full correlation over all 580 ZeroDay+Meow replays (`mining/r17/r17-points580.txt`):
  **62 MORE_POINTS games. Engine-backstab weights (king counts = `teamAliveRatKings mod 10`,
  verified directly by `KingCount.java` on 5 games — the one hp-heuristic miss was a king
  damaged below 100 HP, while mod 10 is exact because banked cheese is integral) match
  the footer winner in 62/62. Engine-coop matches only 46/62. In the 16 games where the
  two weightings disagree, backstab wins 16/16, coop 0/16.**
- The 3 no-contact games (never flipped) are consistent with coop, but both weightings
  agree on their winners, so they don't discriminate.

### What was wrong before (corrects old C26)
- Old C26 said "margins are large enough that no win/loss flips." **Wrong.**
  PointsDump's reported winner (coop weights + aliveKings leg) disagrees with the footer
  in **16 of 62** points-decided games (all v1bot/v2bot-vs-lectureplayer Meow + one
  lectureplayer-vs-v1bot loop game). Any analysis that used PointsDump points — including
  miner round 7's "zero losses decided by points with our pts ≥40" — needs re-checking
  with the corrected formula if reused.
- PointsDump fix needed (NOT applied — tool change, parent's call): detect the mode from
  the first flip event (RatAttack/RatNap/TriggerTrap actions already parsed), use king
  COUNTS (`teamAliveRatKings % 10`) instead of the aliveKings value, and apply backstab
  weights when flipped. `PointsDump.java` StructActions gained `catScratchAt`/`catFeedAt`
  (pure additions, no scoring change).

## 3. Tools written this round (scaffold dir, all read-only probes)
- `CatHunt.java` → `build/cat-hunt` — cat trajectories, king HP drops, rat deaths, actions.
- `ModeCheck.java` → `build/mode-check` — first bite/grab/rat-trap-trigger + implied mode.
- `DebugActions.java` → `build/debug-actions` — dump RatAttack/RatNap/TriggerTrap in a
  round range (with team/HP/king snapshot).
- `KingCount.java` → `build/king-count` — living-king counts in the last round (mod-10
  cross-check vs hp>100).
- `ScratchCheck.java` → `build/scratch-check` — all CatScratch actions + actions on a
  given king + that king's location/HP per round.
- `PointsDump.java`: added `catScratchAt`/`catFeedAt` to StructActions (no scoring change).

## 4. Probe files (`mining/r17/`)
- `r17-gst-medium-ab-cathunt.txt`, `r17-gst-medium-ba-cathunt.txt`,
  `r17-spaark-medium-ab-cathunt.txt`, `r17-spaark-medium-ba-cathunt.txt`
- `r17-modecheck-disc24.txt` (24 discriminating games)
- `r17-points580.txt` (all 580 ZeroDay+Meow replays, raw components + winners)
- `r17-scratchcheck-12377.txt` (king 12377 trace + all scratches in GST Medium ba)
- `r17-points580.err` (empty)

## 5. Queue status for the next builder
- Combat ideas are now genuinely exhausted inside this framework: M78/M79/M80 dead,
  M86 dead, M87/M88/M89 ruled out, M81/M82/M83 demoted, **cats dead (C27)**.
- The only flagged high-leverage item remains the DELIVERY FREEZE (economy, not combat):
  rats carry ~160 raw but never deliver; BUILD_KING outranks RETURN in `decide()`.
  Needs Sripad's say-so (combat-only scope).
- If a new direction is wanted, it needs a genuinely different architecture, not another
  mechanism inside the M32 fort framework — every reach mechanism (M66/M69/M71/M74/M86)
  hits the same wall (screen forms by r25, travel ~30 rounds), and every fort mechanism
  that moves mass breaks the stay-home kill.
