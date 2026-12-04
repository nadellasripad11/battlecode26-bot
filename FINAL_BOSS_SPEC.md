# FINAL BOSS — full-rewrite build spec (Battlecode 2026, engine 1.2.6)

**Status:** 2026-12-03 ~20:36 EST. Written for the refine/builder agent. Build it the
moment this lands — do not wait for anything else.

**The decision that changes everything:** Sripad lifted ALL build rules — "do anything
you want to make it win everything, no rules at all." So this is NOT another patch on
the v1 lineage. v1's architecture has capped every version at ~28% (best full set:
v2 27.8%; v8 19.4% over 31 games; v9 4-6 gateway and falling). The next bot is a
**fresh package (`bossbot`) built from the best COMPATIBLE winner ideas**, with the
decision logic rewritten clean. The versioning rule, the 200-game gate, and
one-change-per-version are all lifted for this build.

**What "steal" means — originality line (do not cross it):** Battlecode culture is
explicit that copying *macro and ideas* from teams above you is the way to improve
(GST postmortem §5.1: "copy whatever strategy we gleaned"). Numbers, thresholds,
protocols, and mechanisms from public postmortems/repos are fair game and this spec
cites them. **Verbatim winner code is not.** Do not copy-paste any winner's source
file into our repo — implement every mechanism below in OUR OWN code, in our own
structure, with our own variable names. Submitting another team's bot as ours would
get Team AHS disqualified. If a mechanism can only be had by pasting, leave it out
and note it here.

**Honest expectations (read this before building):** combining the 2nd-place (GST),
5th–6th US Quals (food), 8th-uni (3Mice), and HS-4th (SPAARK) bots cannot be "90%
likely to win" against those same bots — they beat us 0-10 *with these exact
strategies*, and the actual 2026 champion (subscribe to caterpillow) has NO public
repo or postmortem, so the best bot in the world is not in this spec at all. What
this synthesis CAN do: close the four structural gaps that lose us games by
rounds 150–500 (rats fighting alone, king dying alone, wall-ghost charges on tight
maps, no second king). Milestones, in order: **1 win vs a winner bot → 45% on a
full set → 60–75% overall.** Anyone promising 90% from this material is guessing.

**Branch base:** new package `src/bossbot/`, clean slate. Salvage as *reference
only* (re-implement, do not copy): the Comms slot layout + lossy encode/decode,
G's tile/symmetry/mine model, Nav's greedy→BFS-lite→BugNav skeleton, 2-step king
traps, king-collect-cheese, dry-mine cooldown, mine load-balancing by id. Everything
else — state machine, micro scorer, SOS/rally, formation triggers, spawn gating —
is new code in the new architecture (§3). Do NOT branch from v9bot. Do NOT touch
src/v1bot–v9bot, results CSVs, the sim loop, or the v1 backtest (still paused).

---

## §1. What each winner actually does (condensed — full detail in the three research reports)

### 1.1 GST — 2nd overall. Repo `opponents/gst/`, final version `src/Version41/`
Postmortem: `opponents/gst/Battlecode_2026_Postmortem.pdf`. Architecture: Strategy
pattern — `StateUpdater.decideBehavior()` picks a singleton `Behavior.execute()`
(`Version41/StateUpdater.java`, `BabyRatStateUpdaters/DefectBRStateUpdater.java`,
`RatKingStateUpdaters/SimpleRKStateUpdater.java`). This separation is WHY they
iterate fast — steal the pattern, not the code.

| Mechanism | Pointer | Why it is strong |
|---|---|---|
| Team-counted bold/retreat | `BabyRatBehaviors/BRMicro.java` `microMovement()` | `diff = allies − enemies`, `healthRatio = allyHP/enemyHP` from squeak-augmented counts. Retreat if `diff ≤ −2` or carrying ≥40 cheese; bold if `diff ≥ 2` or ratio > 2. **Distressed king within 25 forces the whole squad bold.** Decisions on team totals, not vibes — the direct antidote to our 1v2 bleed. |
| Squeak maximisation in micro | `BRMicro.execute()` end-of-turn Presence squeak; `BabyRat.java` `processSqueaks()` → `allRobots` | Every rat squeaks (my HP, nearest enemy loc/dir/HP) every turn in micro. Micro sees around the vision cone — this is what makes the counts in the row above TRUE instead of guessed. GST accepts blowing the 17,500 bytecode budget in crowded fights for it. |
| Lexicographic micro (`safe()` > `inRange()` > trap > king-kite) | `BRMicro.java` `microInfo.safe()/inRange()/isBetter()` | Safety is absolute before aggression — rats never trade 1-for-1 into a ratnap. The ORDERING is the strategy, not the weights. |
| Ratnap via vision cone | `Utilities.java` `attemptRatnap()`; `microInfo.updateEnemy()` | Step outside the victim's facing cone BEFORE carrying — converts "I see an enemy" into a kill instead of a suicide. |
| Throw scoring + hold rule | `Utilities.java` `attemptThrow()`, `scoreThrowPath()` | Cat = 200 (jackpot), enemy 8×dist, wall 4×dist, ally −4×dist (×5 if king). HOLD the carried enemy until `turnsCarrying ≥ 8` or HP ≤ 20 or score ≥ 15 — wait for a cat or a 2nd enemy instead of throwing for chip damage. |
| Cheese-to-kill economy | `Utilities.java` `attemptAttack()`, `bestCheeseAmount()` | Cheese spent as `(enemyHP − bite)²`, only to secure a kill / prevent a ratnap; vs a king max 17 raw / 2 global per attack. Economy and micro share one wallet. |
| Separate cat micro + rescue inversion | `BabyRatBehaviors/BRCatMicro.java` `betterCatMicro()` / `betterCatMicroRescue()` | Cats get their own scorer (vision/path first); when the king is threatened the priority INVERTS — rats close with the cat to feed it enemies. |
| Cat path/vision geometry | `Utilities.java` `catPath()`, `withinCatVision()`, `catVisionSquares()`, `attemptLeaveCatPath()` | The 2–3 squares ahead of a cat are treated as lethal — the actual danger zone, not "near the cat". |
| 3-bit squeak protocol | `Communication/Communicator.java` `SqueakTypes`, `sendSqueak()`, `decodeSqueak()` | Tiny typed messages (LURE/ENEMY_RAT_KING/NEARBY_CAT/SYMMETRY/PICKUP/FORM_RAT_KING/PRESENCE/CHEESE_MINE) — baby rats coordinate without the shared array at all. |
| King heartbeat + distress + avg-enemy slot | `Communication/Communicator.java` `storeRatKingInSharedArray()`, `getInDistressRatKing()` | Kings self-clean (stale > 2 rounds evicted); rescuers get a LOCATION (shared slots 46–47), not just an alarm. |
| Mine threat levels + formation scoring | `Communicator.java` `storeCheeseMineToArray()`, `getBestFormationLocation()`; `BabyRat.java` `updateMineThreatLevels()` | Mines priced by danger (enemies+cats within 41); 2nd king and foragers both avoid hot mines automatically. |
| Symmetry by bitmask elimination | `SymmetryManager.java` `checkSym()`, `getSym()` | One bitmask comparison per sensed tile deduces symmetry early → mirrored mines, enemy-king guesses, mine traps. |
| Unrolled 7×7 BFS, dirt cost 20 | `Pathfinding/BabyRatBFS.java` `pathfind()`; `Pathfinding/Pathfinding.java` `attemptMove()` | Fast enough every turn; dirt is a PRICE (20), not a wall — rats dig to buried mines instead of stalling. |
| BugBFS fallback, per-location turn memory | `Pathfinding/Pathfinding.java` `bugBFS()`, `bugNav()`, `bestTurnDirection()` | 5-step lookahead picks the good side of an obstacle; remembering/flipping the turn per location kills infinite loops. |
| Bit-shift reachability filter | `Reachability.java` `updateReachability()`, `query()`, `bitBFS()` | ~300 bytecodes to know whether a sensed enemy is actually reachable through walls. **The cheapest fix for tight maps** — stops rats charging ghosts through walls on DefaultSmall/Meow. Applied in `BabyRat.updateInfo()`; kings exempt. |
| King spawn direction (ray + centre + mine bias) | `RatKingBehaviors/RKHeadquarter.java` `getBestDir()`, `doDirs()` | Spawns fan out toward open space/mines instead of piling into a wall. Rat built 2 tiles out (not on the 3×3 body). |
| Flee-builds on the threat side | `RatKingBehaviors/RKFlee.java` `execute()` | Reinforcements spawn BETWEEN king and danger — a flee becomes a counter-attack. |
| Chief-directed 2nd-king race | `RKHeadquarter.java` chief block; `Communicator.java` `getBestFormationLocation()`; `BRFormRatKing.java` | Only the chief king nominates, when `currentRatCost > threshold × 1.8` (rats expensive = economy can afford a king). Mine scored far from kings, threat ≤ 60, ≥ 8 from any king. Rat promotes only if > 25 from the old king. Cap 2 kings (small map) / 3 (large); no formation after r1200 with 2 kings. A timed ECONOMIC decision, not a random promotion. |
| Return thresholds + taxi | `BabyRat.java` (20/100); `BRScavengeRatPickup.java` (ferrying) | Return at 20 if no cheese in sight, 100 unconditionally. Taxi: a ≤40-cheese rat ferries a ≥100-cheese ally home. Small impact (only matters 150+), honest postmortem. |
| Late-game cat hunt r1700 + spawn frenzy r1900 | `BabyRat.java` `ATTACK_CAT_ROUND`; `RatKing.java` `SPAM_BOTS_FRENZY_ROUND` | Win condition flips at a fixed round: cats become targets, rats become expendable. |

### 1.2 food — solo, Top 6 US Quals, 9th–12th Finals. Repo `opponents/food/`, final `src/finalsbot/`
Postmortem: `opponents/food/Battlecode_Postmortem_2026.pdf`. Ladder in one repo:
rushbot → sprint1bot → benchbot (frozen benchmark) → sprint2bot (rewrite: heuristic
micro + 5 states) → usqualsbot (retune, NO new systems) → finalsbot (polish). Arc:
**rush → fundamentals → one good micro + one small state machine → two rounds of
tuning.** The late changes are ratio fixes inside the scorer, not new features.

| Mechanism | Pointer | Why it is strong |
|---|---|---|
| 5-state macro, ordered `decideState()` | `finalsbot/RobotPlayer.java` `decideState()` | FIND_KING / COLLECT / EXPLORE / BUILD_RAT_KING / RETURN, fixed priority order — one decision point, shared behaviours, coordinated global shifts. |
| 9-square micro scorer, finals ratios | `RobotPlayer.java` `calculateMoveHeuristics()` + `Globals.java` | One additive score fuses terrain/cats/enemies/king/ratnap/destination. **Finals ratios (÷10 rescale from sprint2):** enemy adjacent −10 (−15 vs higher HP), one tile −5 (−10 vs higher HP); enemy king +50/+20; destination −3×√dist; ally bonus 0; strafe −5; cat −200/−80 (÷10 when not looking: −20/−8); dirt −60; impassable veto −99999. Our scorer is still sprint2-faithful (−100/−50, ratnap +700, dest ×15, allies +75/+25) — stale-ancestor copy, see §5. |
| Ratnap split: position +50 > HP +35 | `calculateMoveHeuristics()`; `Helpers.java` `isRatnappableByPosition/HP` | Position is reliable (you choose the square); HP can change when you step on a trap. Pricing them apart stops trap suicides. |
| **SOS penalty inversion** | `calculateMoveHeuristics()` (`kingSOS` branch) + `checkSOSBits()` + `manageKingLifecycle()` | When the king is threatened, enemy proximity flips sign: **+10 per adjacent enemy, +5 per one-tile enemy.** The whole field turns from avoiders into closers with one sign flip. Our v2-1b only SKIPS penalties — a half-copy. Inversion is what makes defenders close instead of hover. |
| Hair-trigger SOS + RETURN | `manageKingLifecycle()`; `decideState()` | King sets SOS on ANY sensed enemy (ours needs 2+ within 25 or adjacent — later). Baby within 16 of an SOS king is forced to RETURN for 2 rounds (`KING_SOS_DURATION`). |
| Numbers scaling > 2:1 | `calculateMoveHeuristics()` (ally ratio) | Penalties halved when outnumbering 2:1+. **Quirk — do NOT copy:** food counts `allyIDs` = squeak-sender IDs heard in 2 rounds, not sensed allies. Use SENSED allies. |
| BFS combat-entry gate | `Helpers.java` `canReachEnemyInMoves()` (depth 3) | Rats never enter combat against enemies behind walls — no wasted turns, no feeding unreachable fights. Same idea as GST's reachability filter, cheaper to port (bounded BFS, no bit tricks). |
| Defensive facing | `RobotPlayer.java` `calculateDefensiveDirection()` + `Helpers.java` `findRatnapDirection()` | End-of-turn facing covers the most enemies (ratnap override first) so a move never leaves an enemy in the blind spot. |
| Ambush reaction | `RobotPlayer.java` `checkAmbush()`, `identifyAmbushDirection()` | Damage from an unseen attacker still yields a facing (+ a step for cat damage) — converts a blind hit into micro entry. |
| Cardinal-enemy penalty | `calculateMoveHeuristics()` (`HEURISTIC_IS_ENEMY_RAT_CARDINAL`) | An enemy standing cardinally can always step into your blind spot and ratnap you next turn. Non-cardinal squares get +5 relative. |
| Cheese-boost only to finish / erase deficit | `RobotPlayer.java` `getCheeseForAttack()`; cost `(X−1)²+1` | Spend cheese only where it changes the outcome (a kill, or not being ratnappable). Finals REMOVED the always-+2-cheese bite and the king-fight up-to-5 rule — "a 2 HP advantage was essentially meaningless." |
| Throw scoring + safe throw | `RobotPlayer.java` `findBestThrowDirection()`, `safeThrow()`, `tryLastResortThrow()` | Carried enemy becomes AoE (into enemies/walls); never thrown onto an ally or next to our king; last resort throws AWAY from the king. |
| Trap placement (max-enemy front tile) | `RobotPlayer.java` `handleTrapPlacement()` | Front 3 tiles only; place only if ≥2 enemies adjacent to the tile (or ≥1 with 600 cheese). 30 cheese for a near-guaranteed 50-dmg + stun kill. Traps LAST in the attack order — never if a ratnap/bite/throw is available, never before moving if a ratnap after moving is possible. |
| Distance-scaled carry cap | `RobotPlayer.java` `cheeseThreshold()` (500/140/100) | Near the king rats can gorge (cheap return); far rats stay light and fast — the cap IS the return policy. |
| Dry-mine cooldown (3 rounds) | `runBabyRat()` (`CHEESE_TOLERANCE_ROUNDS`) + `findMine()` | Stops the classic stall: 14 rats idling at a dry mine while the rush arrives. Already in our code — keep. |
| Mine load-balancing by id | `findMine()` (`id % size` offset) | Spreads rats across mines with zero communication. Already in our code — keep. |
| Surplus-scaled spawn target | `shouldSpawnRats()` / `spawnRats()`; tiers 16/22/32/42 | Spends windfalls on the field, 8-rat floor in poverty. **Known flaw (postmortem): no map-size scaling** — 16 rats on small maps means paying more per traded rat than the enemy. |
| King-on-a-mine + king collects | `runRatKing()` + `findKingMine()` | King is an economy node on a mine, not a wanderer; cheese next to its 3×3 body is free income. Ours (v5, SPAARK-sourced) is equivalent — keep. |
| Baby-initiated formation | `runBabyRat()` (`squeakBecomeKing()` when >3 allies + conditions) | A rat meeting the formation conditions with >3 allies squeaks BECOME_KING **at its own location on the spot** — no round-trip to the king. The fast path when a group finds a rich mine together. We only have the king-written path. |
| Formation-point assembly logic | `decideDestination()` (BUILD_RAT_KING) + `findEmptyAdjacentTile()` | Exact-centre vs nearest-empty-adjacent-tile handled separately; rats don't fight over the centre tile. 30-round timeout. |
| King SOS + heartbeat + dead-king cleanup | `manageKingLifecycle()`; `Comms.java` `toggleAliveBit/setSOSBit` | One bit-toggle per turn gives liveness, danger signalling, and corpse cleanup for free. Already in our code — keep. |
| Enemy-king resqueak | `Comms.java` `babyRatListenForSqueaks()` | Farther rats re-squeak the enemy-king location — info walks home without flooding. Already in our code — keep. |
| Two-enemy squeak packing | `Comms.java` `squeakEnemies()` (finals) | Two full-precision enemy locs in one 32-bit squeak. Already in our code — keep the packing, WIRE IT (see §4 Phase 2: our `heardEnemyLoc` is a dead wire, verified by grep — set in `Comms.listen()`, never read). |
| Symmetry by WALL/MINE only | `Map.java` `checkTileSymmetry()`, `tilesCompatible()` | Dirt/empty never falsely eliminate a symmetry; only hard features vote. Already in our code — keep. |
| BugNav + state-loop detection | `Nav.java` `goTo()`, `checkState()`, `checkRotate()` | Greedy when possible, wall-follows when not, escapes loops by remembering (obstacle, rotation) per tile. Already in our code — keep. |
| Dirt-as-passable + justDug flag | `Nav.java` `canPass()`, `executeMove()` | Dig through frequented dirt; `justDug` flag stops the dig-turn-around bug. **Exception: if any enemy is sensed, dirt is impassable** (never dig toward an enemy). Already in our code — keep. |
| King blocked-by-unit (finals) | `Nav.java` `isKingBlockedByUnit()`, `getKingFrontTiles()` | If any of the king's 3 front tiles holds a unit, the king pretends the move succeeded and does NOT reroute — stops the 3×3 king's BugNav thrashing around its own rats. |
| Vision sweep (alternate L/R turn) | `RobotPlayer.java` `rotateRandomlyAfterMove()` + `visionChanged` re-sense | Free extra vision every turn without strafing; re-sensing on facing change makes it pay off same-turn. Already in our code — keep. |
| King perpendicular cat kite | `RobotPlayer.java` `evadeCat()` (smart-evade ray metric) | Escapes a faster cat pinned against a wall — two escape chances (cat turns, or cat passes by). |
| King 2-step traps/dirt/dig | `Helpers.java` `kingTryPlaceRatTrapInDirection` et al. | 1-step placement on a 3×3 king is dead code; 2-step is the only correct reach. Already in our code (fixed v2-6) — keep. |
| Late-game panic spawn (r≥1950) | `shouldSpawnRats()` | Spends the stockpile on tiebreaker farming when rats' deaths stop mattering. |

### 1.3 SPAARK — HS 4th. Repo `opponents/spaark/`, final `src/SPAARK/`
(Variants glanced: `SPAARKaggressive/` = all rats spawn in ATTACK; `CatRewrite/` ≈ same
micro. Final = aggressive variant + `Sustain`, `RatKingMicro`, form/defend comms.)

| Mechanism | Pointer | Why it is strong |
|---|---|---|
| ATTACK-on-contact, always engage | `BabyRat.java` `exploreCheckMode()` / `actuallyExploreCheckMode()` / `collectCheeseCheckMode()` | Any enemy seen → ATTACK immediately. No hesitation, no 1v1 math at contact; the army commits as one. **Only safe because of the squeak rally below — without it, this IS v4's failure.** |
| Enemy-king priority (+100) | `BabyRat.java` `attack()` | Focuses the win condition instead of trading rats. |
| Squeak ATTACK rally (≤40) | `Comms.java` `readSqueakMessage()` | A heard squeak from an ATTACK-mode rat with an enemy within 40 makes the listener switch to ATTACK with the SAME `attackLocation`. One rat's contact becomes a gang fight. |
| DEFEND_RAT_KING pre-check | `BabyRat.java` `run()` top + `defendRatKingCheckMode()` | Whatever its job, a baby diverts to a threatened king within range. King is never left alone. |
| King SOS publish + SOS squeak | `Comms.java` `writeDefendRatKingLocations()`; `BabyRat.defendRatKing()` | Threat location is global within a round. (**Quirk — do NOT copy:** `readDefendRatKingLocations()` always sets the defender count to 2, so the radius is effectively fixed at 12. Fix it: use the real count.) |
| Retreat traps + dirt | `RatKing.java` `flee()` | Fleeing king litters its own trail: rat trap + dirt toward rats, cat trap + dirt toward cats, two tiles out. |
| Reserve-tuned spawning (Sustain) | `RatKing.java` `run()` + `Sustain.java` | Rolling average of `getCurrentRatCost()` (50-round window). Spawn price tracks the ACTUAL marginal rat cost and the cheese reserve — never bankrupts into the cost spiral, never sits on idle cheese. Spawn-cost cap 30 before round 200 (cheap early flood). |
| King forages | `RatKing.java` `collectCheese()`, `attemptCollectCheese()` | King is an economy unit, not a parked spawner. Already in our code — keep. |
| Planned + emergency 2nd king | `Comms.java` `writeFormRatKingLocations()`; `BabyRat.formRatKing()` | Planned: mines ≥ 2×kings, cheese > threshold−100, rats ≥ 24, round > 600; mine farthest from other mines. Emergency: 1 king + (HP < 100 or round > 1900) → FORM at a ring offset chosen for ally density. |
| Cat 20× from r1900 | `BabyRatMicro.java` `micro` (`TARGET_CAT_ROUND = 1900`) | `scorePerCatHp` 5 → 100: cat attack ≈1000, cat-trap ≈5000. Late game flips cats from threat to farm. Already in our code (v8) — keep. |
| 9-square micro with vision cones | `BabyRatMicro.java` `micro` + `isInRobotVision()` | Rats don't walk into facing arcs; they flank. Ratnap +70×scorePerOpponentHp +1000 flat; throw scoring aims at walls/enemies. |
| Bug2 + 10-step rotation simulation | `Motion.java` `bug2Helper()` + `simulateMovement()` | Picks the correct wall side first time (simulate 10 steps clockwise vs counter-clockwise before committing). Pathing and combat scoring are one decision (`microMove`). |
| Dirt-as-passable + auto-dig | `Motion.java` `canMove()` / `move()` | Never path-blocked by dirt. Already in our code — keep. |
| Tight-map "rush" — honest caveat | — | There is NO map-size branch in final SPAARK. The "rush" is the aggressive variant (spawn in ATTACK, king spawns toward centre, round-<200 cost cap 30) — on a small map that combination = instant contact, instant ATTACK, instant king focus. **Port it as "cheap early flood + born fighting", never as a map-size check.** |

### 1.4 3MiceWalkIntoABar — 8th among university teams, finalists. Repo `opponents/mice3/`, final `src/v_1_18/`
Postmortem: https://www.outercloud.dev/blogs/battlecode-2026/ — candid that their micro
was their ceiling in finals. Copy their *rally/exhaust/pathfinding* ideas, not
their weights.

| Mechanism | Pointer | Why it is strong |
|---|---|---|
| BFS on 5-bit/tile map | `Pathfinding.java` `getNextMove()` + `Map.java` `get()/update()` | True shortest paths for ~25 tiles with almost no per-step map reads (char packs impassable + N/E/S/W impassable). (Minor bug spotted: `iterate()` case `0b01000` adds east twice, never west — don't copy that.) |
| Dirt-as-passable + dig-while-moving | `BabyController.java` `senseEnvironment()`; `moveSmart()/moveDumb()` | Dirt never blocks the economy. Already in our code — keep. |
| Temporary obstacles (5-tick expiry) | `Map.java` `updateTemporary()/tick()` | Units don't permanently clog paths — congestion clears in 5 ticks. |
| King 3×3 via obstacle dilation | `KingController.java` `senseEnvironment()` | Same BFS serves the king (every sensed obstacle marked 3×3). |
| Bugnav fallback, 30-round lockout | `Pathfinding.java` `getNextMove()` (`backupMode`); `Bugnav.java` | BFS failure degrades gracefully instead of stalling. |
| Micro squeak rally | `Micro.java` `runMicro()` squeak; `BabyController.java` micro-squeak trigger | One rat's contact summons neighbours into the same fight. Same idea as SPAARK's rally, different encoding. |
| Flank bonus (+30 outside front arc) | `Micro.java` `updateMicroAt()` | Rats attack from behind/side, not head-on. |
| Exhaust timer (12) + cooldown (5) | `Micro.java` `enterMicro()/runMicro()` | Rats stop attacking through walls — leave micro after 12 rounds without acting, locked out 5 rounds. |
| Defensive micro for loaded rats | `Micro.java` `runDefensiveMicro()` (raw > 20) | Cheese carriers survive instead of feeding the enemy. |
| Careful strafing | `Micro.java` `runMicro()` tail; `BabyController.java` `moveSmart()` | Turn after moving / face backwards — free vision without the strafe movement penalty. Already in our code — keep. |
| King centroid positioning | `KingController.java` `run()` | King sits at the centre of its food supply (average of spawn + known mines). |
| King dirt screen vs cats | `KingController.java` `tryPlaceDirtOptimized()` | 3-wide dirt wall 2 tiles out facing the cat. Postmortem: "extremely effective at protecting the king." |
| Bricked-cat 4×4 wall marking | `BabyController.java` `fleeCat()` | A cat stuck against a wall stops paralysing the economy — mark its neighbourhood impassable and ignore it. |
| Cat-avoid steering (±45°) | `Cats.java` `avoid()` | Cheap, local, no replanning. |
| Rat-trap chance scaled by distance from king | `BabyController.java` `attemptPlaceRatTrapNearby()` | Traps go where the enemy is (up to ~55% far from king, ~5% on top of it), only if cheese ≥ 800. |
| Late 2nd king (r1950) + cat-killers (r1800) | `BabyController.java` `run()`; `KingController.java` `shouldMakeCatKillers()` | Endgame-only role switch, no mid-game distraction. **Caveat:** shipped code is just the r1950 gate, and the shared array holds only ONE king location — a 2nd king overwrites the 1st's. Multi-king support is minimal; do not copy the comms part. |

---

## §2. Compatibility analysis — what combines, what conflicts, what depends on what

V8 proved naive combining hurts: it stacked v4's attack pull + v5's king-collect +
v7's trap-drop + bodyguards and got WORSE vs SPAARK (losses faster, median r284 vs
v2's r358) because the pull made rats charge 1v2/1v3. The rule for this build:
**every combination below must name its dependency and its conflict-resolution.**
If two ideas want the same decision, only one wins — stated here, not discovered
in a batch.

### 2.1 Combines cleanly (same decision, three angles — take all three)
**Group fight (the core of the bot).** GST team-counted bold/retreat + food SOS
inversion + SPAARK squeak rally are ONE idea from three angles:
- *Decision* (GST): fight iff team totals say so (`diff ≥ 2` or healthRatio > 2 → bold;
  `diff ≤ −2` or carrying ≥ 40 → rally home; distressed king ≤ 25 → whole squad bold).
- *Scorer* (food): during SOS, enemy proximity flips to +10/+5 — defenders close.
- *Information* (SPAARK/GST/3Mice): a squeaked enemy location is a SHARED target;
  every witness converges on it.
These do not overlap — they occupy different layers (decision / score / info).
Port all three together, in that order.

### 2.2 Conflicts (one must win — the loser is named)
| Conflict | Winner | Loser and why |
|---|---|---|
| v4's ×15 pull toward NEAREST ENEMY vs food's −3 pull toward STATE DESTINATION | **food's destination pull** | The enemy pull IS the poison (v4/v8 diagnosis: rats charge superior numbers piecemeal, army halves r100–200, cheese 1177→82, broke king dies). Food's pull is toward the mission (DEFEND→sosLoc, BUILD_KING→formLoc, RETURN→nearest king, else target mine) at −3×√dist — 5× weaker than our ×15 and pointed at the job, not the enemy. The ×15 enemy pull is deleted outright, not tuned down. The intercept −8 pull dies with it. |
| SPAARK always-engage vs food "passive usually wins 1v1" | **Conditional engage** | SPAARK's always-engage is only safe because every rat converges on the SAME squeaked location. Without the rally it is v4 again. Rule: engage on contact ONLY toward the shared squeaked/known target, or when the GST team count says bold. A lone rat with no shared target and `diff < 0` rallies home — it never 1v1s by choice. |
| GST lexicographic `safe()`-first vs food additive scorer | **Hybrid: safety vetoes on top of food's additive scorer** | A full lexicographic rewrite is a big port with its own bugs. Instead: keep food's additive scorer (finals ratios) and add GST's safety tiers as VETOES before it — a square where you can be ratnapped right now (and can't ratnap/kill the single adjacent enemy) is vetoed (−9999); a square in the cat path is vetoed unless SOS-rescue. Same effect, 10 lines. |
| food RETURN-at-40 (conditional 40–79) vs GST return 20/100 | **food's** | Already our policy and food-proven; GST's 20 is more trips, 100 is the same cap. Keep food's, including the distance-scaled carry cap 500/140/100. |
| 3Mice single-cheese shuttle vs food 40-cheese return | **food's** | 3Mice tried multi-cheese, reverted to single, and "never investigated it later" — no evidence behind single. Food's 40 is measured. |
| GST cat entry r1700 vs SPAARK cat flip r1900 | **Both, staggered** | r1700: enter cat micro on any cat sighting (bite/trap, GST). r1900: full 20× flip (SPAARK — already ours). They are the same flip at two intensities; staggering them costs nothing. |
| GST chief-directed 2nd king vs food baby-initiated vs SPAARK emergency | **All three — they are OR-triggers on one formation system** | Chief-directed (economic), baby-initiated (opportunistic), emergency (HP<100 or r>1900). Same S_FORM slot, same assembly logic. No conflict; a formation fires on whichever trigger hits first. |
| SPAARK Sustain cost-cap vs food surplus tiers | **Both** | Sustain gates WHETHER to spawn (cost vs rolling average + reserve); tiers set HOW MANY (16/22/32/42). Different decisions, no overlap. |

### 2.3 Duplicates (pick ONE implementation)
- **Reachability gate:** GST bit-shift BFS (~300 bc, needs the passable bitmask) vs
  food depth-3 BFS (`canReachEnemyInMoves`, plain bounded BFS). Same idea. **Pick
  food's** — our `Nav.bfsStep` machinery already does bounded BFS; porting GST's
  bit-shift version is a second implementation of the same check. Revisit GST's
  only if bytecode becomes the binding constraint.
- **Dirt cost:** GST +20 per dirt tile in BFS vs food "dirt passable, dig if
  cheese > 600, impassable when enemies sensed". **Pick food's** — it is already
  our rule and simpler; GST's +20 needs a weighted BFS (ours is unweighted).
- **King positioning:** food king-on-mine vs 3Mice king-centroid-of-mines.
  **Pick food's** (nearest mine, already ours). Centroid is a fine idea but the
  king-on-mine also collects; don't run two positioning rules.
- **Squeak rally encoding:** SPAARK (mode + enemy loc in 32-bit squeak) vs 3Mice
  type-3 micro squeak vs GST Presence squeak. **Pick one wire:** our existing
  `SQ_ENEMY` (two locs) + new `SQ_PRESENCE` (see §4 Phase 2). One rally channel,
  not three.

### 2.4 Dependencies (port in this order or not at all)
1. GST bold/retreat **DEPENDS ON** squeak maximisation — the counts must be true.
   Port the Presence squeak FIRST (Phase 2), the bold/retreat decision second
   (Phase 1 uses sensed-only counts until Phase 2 lands, then switches to
   squeak-augmented counts — the code must have one flag for the source).
2. SPAARK always-engage **DEPENDS ON** the squeak rally — same ordering: rally
   wire first, engagement rule second.
3. Baby-initiated formation **DEPENDS ON** the BECOME_KING squeak (we have it) +
   assembly logic (we have it) — cheap, no ordering constraint.
4. Reachability gate **DEPENDS ON** the passable map model (`G.tile` — we have
   it) — cheap.
5. Sustain spawning **DEPENDS ON** nothing except a rolling-average variable —
   cheap, but it REPLACES the fixed reserve rule; do not run both gates.
6. Micro rescale **DEPENDS ON** nothing — but do it AFTER the rally work, so a
   gateway regression is attributable to the rescale, not the rally.

---

## §3. The rewrite architecture (`bossbot` package)

Steal GST's *shape* (Strategy pattern: macro picks a behaviour; micro/pathfinding/
comms are separable modules) and food's *small state machine*. Our own code
throughout; file names are ours.

```
RobotPlayer.run()            sense → Comms.sync() → Comms.listen() → dispatch by type
  G                          per-robot state: loc/dir/type, sensed arrays, nearest
                             enemy/cat/king + distances, tile model (0 unknown/1
                             passable/2 wall/3 dirt), symmetry (0/1/2/3 + candidates),
                             mines[53], kingLocs[5], sos/formLoc, target, diag counters
  Comms                      shared array (food's slot layout — a public protocol,
                             slots 0..63, see §3.1) + squeak protocol (4-bit type
                             header; types below) + lossy encode/decode
  StateUpdater               GST-style macro: ONE function decide() → Mode, from
                             (sensed + squeaked counts, SOS, heard enemy, round,
                             cheese, kings). Modes: EXPLORE / COLLECT / RETURN /
                             BUILD_KING / DEFEND / ATTACK / CAT. Priority order is
                             the strategy — see §4 Phase 1.
  BabyRat                    thin: StateUpdater.decide() → behaviour fns
                             (runExplore/runCollect/runReturn/runBuildKing/runDefend/
                             runAttack/runCat). No decision logic inline.
  RatKing                    HQ behaviour: positioning, Sustain spawning, SOS/
                             heartbeat, formation chief, flee-builds, dirt screen,
                             trap litter, collectCheese, moveKing.
  Micro                      GST safety vetoes + food finals additive scorer +
                             GST throw table + hold rule. One scorer, all 9 squares.
  Nav                        greedy → BFS-lite (60 expansions) → BugNav w/ loop
                             state; canPass (dirt rules); executeMove (vision sweep);
                             canReachEnemyInMoves(depth 3) for the combat gate.
```

### 3.1 Shared-array layout (food's public layout — keep verbatim as a protocol)
```
0 symmetry | 1 start king pos | 2–6 king positions | 7 alive bits | 8 SOS bits |
9 form loc | 10 mine count | 11–63 mine locs (lossy: divisor 1 if area ≤1024 else 2)
```
Mine threat is NOT in the array (no free slots for 53 threats): track it locally
in G (enemies+cats within 41 of each mine, refreshed when sensed — GST's
`updateMineThreatLevels` idea, our code). The chief king reads local threat when
scoring formation mines and writes only the chosen location to slot 9.

### 3.2 Squeak protocol (4-bit type header — ours; add one type)
```
0 BECOME_KING (lossy loc) | 1 ENEMY_KING (full 12-bit loc) | 2 CHEESE_MINE (lossy)
3 SYMMETRY | 4 ENEMY (two full locs, 13+13 bits) | 5 PRESENCE (NEW: enemy loc 12
bits + my HP 7 bits + enemy HP 7 bits = 26 bits — fits the 28-bit payload)
```
Rules (from the winners, adapted): squeak only when no cat is sensed (cats hear
squeaks and hunt the source); enemy-king resqueak only if farther from the enemy
king than the sender (food); Presence squeak every turn while in micro (GST);
ATTACK-mode squeaks carry the shared attack location (SPAARK rally).

### 3.3 Per-turn order (fixes a real bug in our code)
Our v9 `BabyRat.run()` runs the micro check BEFORE `updateState()` — a rat near a
fight never switches to DEFEND, it fights alone where it stands (WORKLOG v8
diagnosis). The rewrite order is food's order, enforced in `BabyRat.run()`:
**1. StateUpdater.decide() (SOS/DEFEND first) → 2. rally/retreat check (GST
team counts) → 3. micro (if in combat) → 4. cat flee (unless r≥1900) →
5. behaviour for the decided state.** No combat before the state decision. Ever.

---

## §4. The synthesis, in build order (phases — gateway-test after each)

Build in this order. After each phase, run a 10-game benchbot gateway on a
SCRATCH log (not the version's record). If a phase regresses the gateway vs the
previous phase, revert that phase before proceeding — this is how we avoid a
second v8 (all-at-once, unattributable). The version's record (results file)
starts only when the full synthesis is assembled (§6).

### Phase 1 — Group fight: the decision (highest leverage, fixes the 1v2 bleed + king dies alone)
Files: `StateUpdater.java` (new), `BabyRat.java`, `RatKing.java`, `Micro.java`.
1. **State first, micro second** (§3.3 order). `StateUpdater.decide()` priority:
   (a) carrying/thrown → handle throw; (b) SOS king within 25 → DEFEND;
   (c) heard-enemy / sensed enemy + reachable → ATTACK (only if GST bold, else
   rally — see 3); (d) formation available + conditions → BUILD_KING;
   (e) raw ≥ 40 (food's conditional 40–79 rule) → RETURN; (f) cheese visible /
   mine known → COLLECT/EXPLORE; (g) cat visible + (coop or r > 1700) → CAT.
2. **Hair-trigger SOS** (food): king sets SOS on ANY sensed enemy or cat within
   16 — not 2+ enemies (v8's late trigger). Baby within 16 of an SOS king is
   forced to RETURN/DEFEND for 2 rounds. SOS bit cleared when the threat is gone.
3. **GST team-counted bold/retreat** (replaces v9's per-rat rally rule — delete
   the `nE > nA` rule, do not keep both): each turn in/near combat compute
   `diff = allies − enemies` and `healthRatio = allyHP / enemyHP` from sensed
   counts (Phase 2 switches the source to squeak-augmented counts — one flag,
   `countsFromSqueaks`). Retreat = rally to the nearest king iff `diff ≤ −2`
   or carrying ≥ 40 cheese. Bold = close to fight iff `diff ≥ 2` or
   `healthRatio > 2` or the only enemy is a lone king. **Distressed king within
   25 forces the whole nearby squad bold, overriding retreat.** Even fights
   (`diff` −1..+1) hold position and micro — no charging, no fleeing.
4. **SOS inversion in the scorer** (food): while SOS is active, enemy proximity
   terms flip sign — +10 per adjacent enemy, +5 per one-tile enemy (instead of
   merely skipping the penalty, which was our v2-1b half-copy). Defenders close.
5. **DELETE the ×15 enemy pull and the −8 intercept pull** (v4 poison — §2.2).
   Replace with food's destination pull: −3×√dist to the STATE destination
   (DEFEND→sosLoc, BUILD_KING→formLoc, RETURN→nearest king, else target mine).

### Phase 2 — Information: make Phase 1's counts true (squeak network + reachability)
Files: `Comms.java`, `Micro.java`, `BabyRat.java`, `Nav.java`, `G.java`.
1. **Wire the dead wire.** Our `SQ_ENEMY` squeak already packs two enemy locs
   and `Comms.listen()` already stores `Micro.heardEnemyLoc` — but nothing ever
   reads it (verified by grep: only set + declared). Wire it: (a) `Micro`
   counts heard enemies (freshness ≤ 2 rounds) in `diff`/`healthRatio`;
   (b) `BabyRat` turns toward the heard enemy loc and enters micro when a heard
   enemy is within 8 AND reachable (gate below); (c) `StateUpdater` treats a
   fresh heard enemy like a sensed one for ATTACK decisions.
2. **Presence squeak (GST, new type 5, §3.2).** Every rat in micro squeaks
   (my HP, nearest enemy loc/dir/HP) every turn. `BabyRat.processSqueaks()`
   folds 1-round-old Presence squeaks into an `allRobots`-style map (keyed by
   location; value = packed dir+HP+isKing) plus `averageAlly` / `allyHealth` /
   `numberAllies`. Flip `countsFromSqueaks` on. Accept the bytecode cost in
   crowded fights — GST's explicit trade, worth it.
3. **Reachability gate (food's `canReachEnemyInMoves`, depth 3).** Before
   entering micro AND before any attack pull: bounded BFS (Chebyshev prefilter,
   walls/dirt/null impassable) proving the enemy is reachable within 3 moves.
   Unreachable enemies are ignored entirely — no fighting through walls. This
   is the tight-map fix (DefaultSmall/Meow) alongside the rally.
4. **Enemy-king resqueak** (food, already ours — keep): farther rats re-squeak
   the enemy-king location so it walks home without flooding.

### Phase 3 — King + second-king race + economy (the macro swing)
Files: `RatKing.java`, `BabyRat.java`, `Comms.java`, `G.java`.
1. **Formation triggers (OR — any one fires, same S_FORM slot, same assembly):**
   (a) Chief-directed (GST): chief king only, when `currentRatCost >
   threshold × 1.8` (threshold 36 small map / 40 large — GST's numbers);
   mine scored far from kings, threat ≤ 60 (local threat, §3.1), ≥ 8 from any
   king; rat promotes only if > 25 from the old king. Cap 2 kings (area ≤ 2500)
   / 3 (larger); no formation after r1200 with 2 kings.
   (b) Baby-initiated (food): a rat meeting the formation conditions
   (r ≥ 100, cheese after 50-cost ≥ (kings+1.5)×600, mines ≥ 2×kings, no cats
   sensed) that senses > 3 allies squeaks BECOME_KING at its own location.
   (c) Emergency (SPAARK): 1 king + (king HP < 100 or round > 1900) → FORM at
   a ring offset (±3) chosen for ally density (+100 ally / −100 enemy).
   Keep v8's loosening as the floor: when cheese > 2500 the round gate drops
   100 → 75 and the cheese gate (kings+1.5)×600 → (kings+1)×600 (food's own
   postmortem says its static threshold was a shortcoming).
   Assembly: food's destination logic (exact-centre vs nearest-empty-adjacent
   tile, 30-round timeout) — already ours, keep.
2. **Sustain spawning (SPAARK, replaces the fixed reserve rule — do not run
   both).** Rolling average of `getCurrentRatCost()` over ~50 rounds. Spawn
   while `currentRatCost ≤ rollingAvg + margin` and cheese stays above the
   reserve (150 once 8+ rats alive, else 60). Spawn-cost cap 30 before round
   200 (cheap early flood — the tight-map opener, NOT a map-size branch).
   Count target stays food's surplus tiers: 16 base, 22 above 2000 cheese,
   32 above 2500, 42 above 3800; 8 minimum when cheese < 600. SPAARK's spawn
   direction: best of the 16 ring tiles (Chebyshev 2), weighted toward the
   target (centre, or last-seen enemy/cat within 30), +1000 if buildable.
3. **King behaviour (keep + add):** keep king-on-mine positioning + king
   collects cheese twice a turn + 2-step traps + retreat trap-drop (v7) +
   kite-spawn toward the enemy while retreating (already ours). ADD:
   (a) king dirt screen vs cats (3Mice): when a cat is within 25, place dirt
   on the 3 ring tiles facing the cat — "extremely effective", 5 lines;
   (b) flee-builds on the threat side (GST): reinforcements spawn between king
   and danger (already ours in the kite branch — verify it survived the
   rewrite, don't re-add blindly);
   (c) perpendicular cat kite (food `evadeCat` ray metric) instead of pure
   flee — two escape chances when pinned against a wall.
4. **King SOS/heartbeat** (food, already ours — keep): alive-bit toggle per
   turn, SOS bit, dead-king cleanup when a bit stops toggling (2-round stale).
   Avg-enemy location to shared slots 46–47 (GST) so rescuers get a location —
   new, cheap, uses currently-unused slots.

### Phase 4 — Micro scorer rescale (food finals ratios + GST safety vetoes)
Files: `Micro.java` only. Our scorer is sprint2-faithful; finals changed the
RATIOS, not just the values. Port the finals table exactly:
1. Enemy adjacent −10 (−15 vs higher HP); one tile −5 (−10 vs higher HP).
   Enemy king +50/+20. Destination pull −3×√dist (from Phase 1). Ally bonus
   → 0 (delete +75/+25). Strafe −5. Dirt −60. Impassable veto −99999.
   Cat −200/−80, ÷10 when the cat isn't looking (−20/−8). King-protect
   +100/+50 (rescaled from +1000/+500; the SOS inversion in Phase 1 does the
   heavy lifting now).
2. Ratnap split: position +50, HP +35 (was a single +700). Finish +20, plain
   bite +10. Attack priority order (food, unchanged in shape): ratnap by
   position → ratnap by HP → attack enemy king → finish → plain attack.
3. GST safety vetoes BEFORE the additive score: square where you can be
   ratnapped right now (and can't ratnap/kill the single adjacent enemy) →
   −9999; square in the cat path → −9999 unless SOS-rescue. (Compact port of
   GST's lexicographic `safe()` — do not rewrite the scorer as a decision
   tree.)
4. Cardinal-enemy term: non-cardinal squares +5 relative (an enemy standing
   cardinally can always ratnap you next turn).
5. Defensive facing (food): end-of-turn facing covers the most enemies;
   ratnap-direction override first. Replaces our face-nearest-enemy rule.
6. Cheese-boost: keep cost `(X−1)²+1`, but align to finals — spend ONLY to
   finish (≤3 overkill, cheese > 150) or erase an HP deficit (1–3, cheese >
   600). DELETE our king-fight up-to-5 cheese spend (finals removed it).
7. Throw: raise cat to 200 in `scoreThrow` (was 100); add GST hold rule —
   throw only if `turnsCarrying ≥ 8` or HP ≤ 20 or best score ≥ 15 (ours throws
   at ≥ 40 immediately; holding lets a cat or 2nd enemy appear). Never throw
   toward the allied king within 25. Last resort after 8 turns: throw away
   from the nearest ally king (food), never next to it.
8. 3Mice exhaust timer: leave micro after 12 rounds without acting, 5-round
   cooldown — stops wall-attack stalls (pairs with the Phase 2 reachability
   gate).

### Phase 5 — Pathfinding + tight maps (small, targeted)
Files: `Nav.java`, `G.java`.
1. Reachability gate is Phase 2 — the main tight-map fix. This phase adds:
2. Dirt rules (food, already ours — verify, don't re-add): dirt passable, dig
   if cheese > 600, `justDug` flag stops the dig-turn-around bug,
   **impassable when enemies are sensed** (never dig toward the enemy).
3. King blocked-by-unit (food finals): if any of the king's 3 front tiles
   holds a unit, pretend the move succeeded — stops the 3×3 king's BugNav
   thrashing around its own rats.
4. King 3×3-aware pathing (known gap — our Nav treats the king as 1×1, the
   same bug GST's separate `RatKingBFS` exists to fix): in `Nav.goTo`, when
   `myType == RAT_KING`, check the 3-wide leading edge before stepping
   (3Mice `clear()` idea). Lower priority than Phases 1–4 — do it last, and
   only if the gateway hasn't already passed.
5. Rat-count tuning knob (food's warning): our target is already map-scaled
   (12–20 by area). Do NOT raise it on small maps. If DefaultSmall/Meow still
   lose after Phases 1–4, test 8–12 there — food's postmortem names
   over-spawning as the cause of its own small-map regression.

### Phase 6 — Late game (keep ours, extend slightly)
Files: `Micro.java`, `RatKing.java`, `BabyRat.java`.
1. KEEP v8's r1900 cat flip (avoidance ÷20, cat pull ×15, no flee, cat bite)
   — it is STRONGER than food's cat play (food's postmortem regrets its own
   passivity; do not regress toward food).
2. ADD GST's r1700 cat-micro entry: after round 1700, any cat sighting enters
   cat micro (bite/trap) even in cooperation — bridges 1700→1900.
3. ADD food/GST late spawn frenzy (r≥1950): spawn regardless of count when
   cheese ≥ 600 — tiebreaker farming when rats' deaths stop mattering.
4. ADD 3Mice bricked-cat rule: if the same cat is fled from repeatedly without
   moving, mark its 4×4 neighbourhood impassable in the tile model and attack
   it if in range — a stuck cat stops paralysing the economy.
5. The r1900 emergency second-king trigger (Phase 3.1c) covers 3Mice's r1950
   king gate — do not add a second one.

---

## §5. What to leave OUT and why (the section that decides whether this works)

| Left out | Why |
|---|---|
| v4's ×15 enemy pull + widened micro trigger as a standalone | THE poison. v4 SPAARK losses got faster (median r284 vs v2's r358); v8's army bled out r100–200 (ratCost 50→30, cheese 1177→82). Replaced by food's destination pull + GST team counts (§2.2). |
| SPAARK always-engage (without the rally) | Only safe with a shared squeaked target. Blind always-engage IS v4. Ported as conditional engage (§4 Phase 1.3). |
| SPAARK's DEFEND radius quirk (count always 2) | Bug in their code — radius effectively fixed at 12. Use the real enemy count. |
| GST's 5,000-line unrolled BFS + codegen tables | Bytecode optimisation, not strategy. Our BFS-lite + BugNav is the compact port; codegen later ONLY if bytecode becomes the binding constraint. Same for Om Nom Jinja — multiplier, not strategy. |
| GST's baby-rat taxi | Honest small impact (only matters for 150+ cheese carriers). Defer; revisit only if replays show rich carriers dying. |
| food's cheese courier | Correctly reverted in v2-7: our RETURN already fires at raw ≥ 40, so the courier hauls a rat already walking home. In food it pays only because food's 40–79 return is conditional. Do not re-add. |
| food's king-0 centre spawn | Correctly reverted in v2-5: the spawn tile only sets the birth position; the rat's mine destination dominates. Copying spawn direction without destination logic was a half-copy. Do not re-add. |
| food's cat play (gated, passive) | Weaker than ours. Food's postmortem regrets it. Keep our r1900 flip (§4 Phase 6). |
| food's `allyIDs` squeak-sender proxy for numbers scaling | Quirk, not a feature — a silent nearby ally doesn't count. Use SENSED allies (+ squeaked Presence counts). |
| food's +2-cheese-per-bite rule + king-fight cheese spend | Finals removed both ("a 2 HP advantage was essentially meaningless"). |
| 3Mice's exact micro weights | Their own postmortem says micro was their ceiling in finals. Take rally/exhaust/flank/dirt ideas, not weights. |
| 3Mice's single-cheese shuttle | No evidence behind it (never re-tested multi-cheese). Keep food's 40-return. |
| 3Mice's single-slot multi-king comms | A 2nd king overwrites the 1st's location. Our 5-slot layout already handles this. |
| 3Mice `Pathfinding.iterate()` case `0b01000` | Bug: adds east twice, never west. |
| Lorem Ipsum's 1v3-avoidance rule | Their postmortem: implementing it made their bot WORSE. Cautionary, not a mechanism. |
| Rush openings (any version) | Dead by finals in every postmortem ("rush is a Week-1 weapon"). SPAARK aggressive variant is a trap at our level — born-in-ATTACK without the rally = feeding. |
| The 2026 winner (subscribe to caterpillow) | No public repo or postmortem exists. Nothing to combine. Biggest gap in the material, flagged — do not invent a "caterpillow strategy". |
| Any verbatim winner code | Disqualification risk (§0). Ideas/numbers/protocols are fair game; code is ours. |

**Already in our lineage — keep, do not re-port:** Comms slot layout + lossy
encoding + enemy-king resqueak + heartbeat/SOS + dead-king cleanup; symmetry by
wall/mine only + mine mirroring; dry-mine cooldown (3 rounds); mine load-balancing
by id; king collects cheese; 2-step king traps; retreat trap-drop (v7); king
perpendicular cat kite (verify it survived — v9's `moveKing` has it); vision
sweep; dirt-as-passable + justDug; BugNav loop-state detection; cheese-boost cost
table `(X−1)²+1`; r1900 cat flip.

---

## §6. Test plan (fast loop — the 200-game gate is lifted for this build)

Rules lifted for THIS build only: no one-change-per-version, no 200-game gate for
intermediates, no fail-fast thresholds. What replaces them is a fast loop with
attribution (phase gateways on scratch logs, §4). The 45% watch still fires only
on a full 200-game version — that rule stands (Sripad confirmed 20:16 EST).

1. **Build check:** `./bc.sh build` must pass; `./bc.sh run bossbot bossbot
   DefaultSmall` must finish. If the build fails, fix it before any games.
2. **Phase gateways:** after each §4 phase, 10 games vs benchbot (5 maps × both
   sides) on a scratch log. Regress vs previous phase → revert that phase.
3. **Final gateway:** assembled bot, 10 games vs benchbot, logged to
   `results-bossbot.csv`. Expect ≥ 6-4 (v8's gateway); Small/Meow are the
   watched maps (0-2 in v7/v8/v9 gateways — the rally + reachability gate must
   move these first).
4. **Winners-only screen (the real test, straight to it):** 60 games — 6 winner
   bots (SPAARK, Version41/GST, sprint2bot, usqualsbot, finalsbot, v_1_18/3Mice)
   × 5 maps × both sides, parallel groups (max 5 concurrent games — memory
   ceiling, 4 cores / ~8GB). **Success = ≥ 1 win vs a winner bot** (the standing
   goal; v8+v9 screens went 0-37). If 0 wins: diagnose from ONE replay (SYSOUT
   diag game, like the v8 r244 diagnosis — find the mechanism, don't guess),
   fix it, re-screen. Do NOT run a full 200 on a 0-win bot.
5. **Full 200 (final candidate only):** once a candidate takes a winner win,
   run the full 200 (2 × 90-game cycles + gateway) for its official rate and
   per-opponent split. **Determinism caveat (WORKLOG, verified):** repeat cycles
   are byte-identical — cycle 2 adds no new information, it just double-counts
   cycle 1. For the final candidate, consider varying the maps in cycle 2
   (custom maps exist in opponents' `maps/` dirs) — flag it to the parent
   rather than deciding unilaterally; default is the repeat.
6. **Watch:** the 45% watch cron fires on a full 200-game rate ≥ 45% — it
   already covers the newest `results-v*.csv` generically, so `results-bossbot.csv`
   is covered automatically. Do not touch the cron.
7. **Never:** restart the v1 backtest loop (paused at 906 games — stays paused);
   touch `src/v1bot`–`src/v9bot`; push to GitHub (standing gate — Sripad's tap
   only). Points recording (`points.sh` / `points-append.sh`) runs automatically
   via the `sim.sh` hook — verify new games land in `points.csv`.

## §7. Builder checklist
- [ ] `mkdir src/bossbot`, implement §3 architecture in our own code (no
      verbatim winner files). Re-implement kept mechanisms from §5's keep-list.
- [ ] Phase 1 → scratch gateway → Phase 2 → scratch gateway → … → Phase 6.
- [ ] `./bc.sh build` + self-match OK. Final gateway → `results-bossbot.csv`.
- [ ] Winners-only screen (60). First winner win → full 200 → hand off with
      overall + per-opponent rates + points average from `points.csv`.
- [ ] 0 wins on the screen → one SYSOUT diag game → mechanism fix → re-screen.
      (Do not iterate blind; v3–v9 proved blind iteration caps at ~28%.)
- [ ] Log every phase + verdict in WORKLOG.md and add a row to VERSIONS.md.
      Note the originality line in WORKLOG: ideas cited, code ours.
