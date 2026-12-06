# bossbot2 — full rewrite design (2026-12-05)

Package `src/bossbot2/`. Old bot untouched in `src/bossbot/`. Own code
throughout; mechanisms/numbers cited from GST/food/SPAARK postmortems and
repos are re-implemented, never pasted. Results in `results-boss2.csv`
(HEADERLESS, winner value `bossbot2`).

## 0. The one-sentence bet

**The army is one body that always faces the enemy side.** A tight blob
(radius ≤ 4) marches as a unit onto a mine, harvests it, shuttles cheese
home, and rotates to the next rested mine — so the mass exists BEFORE any
rat sees the enemy (massing before sensing, C37), and every rat ends its
turn facing the fight.

## 1. Why the old framework died (do not re-derive — build on this)

- **C37 (binding):** baby-rat vision is a 90° cone, ~4.5 tiles. Our rats
  face away (foraging toward mines, retreating) so they never sense the
  enemy even when adjacent (enemyD=999999 at r200; micro counters 0–3).
  The micro gate is downstream of sensing, so doAttack almost never runs:
  our attacks 6–15/game, grabs 0–4, vs winners' 77–214 attacks, 55–181
  grabs. Sensing without parity triggers RETREAT, not fighting.
- **Coherence vs collection (M92, fundamental):** a ring at the king
  coheres but collects nothing (M76, transA=0, pure starvation); a
  dispersed army collects but dies 1v2/1v3 in the field (M73, runExplore
  one-rat-per-mine). Every patch that touched one side broke the other.
- **The r245 kill is a knife's-edge accident** (M91: a +20-cheese
  perturbation breaks it). Do NOT build around reproducing it. Build a bot
  that wins fights.
- **Delivery freeze:** BUILD_KING pin outranked RETURN; rats carried ~160
  raw and never delivered (trans flat 440). RETURN must actually happen.
- **C31/C33:** symmetry determination votes with destructible dirt and can
  be WRONG; only rat kings can write the shared array; the SQ_SYMMETRY
  chain is broken (determiner 16 tiles from the king, never resqueaked).
  NOTHING in this bot may depend on hunters knowing the enemy king's
  location via symmetry or shared-array writes.
- **C26/C27:** combat games score BACKSTAB weights (0.3 cat / 0.5 kings /
  0.2 cheese); the kings leg is the COUNT of living kings. Design for
  backstab. Cats are dead (0 pounces in 1,313 rounds) — do not build
  around cats. 2nd king forms only when the economy allows (~r175–200
  for GST) — don't depend on it early.
- **r125 health check (not a mechanism):** babies@r125 ≥ 16 AND
  trans@r125 > 0 predicts wins; ≤ 15 → 0 wins. Use it to judge the new
  architecture on screens.
- **What GST actually does (read firsthand, Version41):** state machine
  is simple and contact-first — ANY seen enemy → MICRO immediately (no
  team-count gate at state level); bold/retreat lives INSIDE micro on
  TRUE counts (every rat squeaks Presence in micro every turn, folded
  into an allRobots map). Rats END the turn facing the nearest seen
  enemy (dist ≤ 4) or the average enemy — the facing discipline. Economy
  is a shuttle: return at raw ≥ 20 (no cheese here) / 100 absolute,
  transfer when close to the king, taxi (≤40-cheese rat ferries a
  ≥100-cheese ally home). Spawn is gated on COST, not count: cheese ≥ 80
  AND (ratCost ≤ 36/40 OR distress OR cheese ≥ 2000 after r100 OR cheese
  ≥ 667 after r1900), even rounds only; spawn direction best-of-8 with
  center bias and mine bias after r150. 2nd king is economic (ratCost >
  threshold × 1.8). King distress + avg-enemy location from the shared
  array summons the squad into micro.
- **What SPAARK does:** ATTACK-on-contact, always engage; enemy-king
  priority +100; squeak ATTACK rally (≤40) — one rat's contact becomes a
  gang fight at the SAME attackLocation; DEFEND_RAT_KING pre-check;
  Sustain spawning (rolling-average rat cost, cap 30 before r200 = cheap
  early flood); king forages.

## 2. Architecture (GST Strategy-pattern shape, our code)

```
RobotPlayer.run()   sense -> Comms.sync() -> Comms.listen() -> dispatch
  G                 per-robot state: loc/dir/type, sensed arrays, tile model
                    (0 unknown/1 passable/2 wall/3 dirt), symmetry
                    (wall/mine only vote), mines[53] + threat, kingLocs[5],
                    rallyLoc (king-published), blob stations, team counts
  Comms             shared array (food's public layout, slots 0..63 — a
                    protocol, kept so replays/tools keep working) + squeak
                    protocol (4-bit type header; same types as bossbot:
                    BECOME_KING / ENEMY_KING / MINE / SYMMETRY / ENEMY /
                    PRESENCE) + readSqueaks folding
  StateUpdater      ONE function decide() -> Mode. Priority IS the strategy.
  Phalanx           the blob: rally-point selection (king), station
                    assignment (by id), mine rotation, facing discipline
  BabyRat           thin: decide() -> behaviour fns
  RatKing           HQ: stay-home anchor, cost-gated spawn, distress/SOS/
                    heartbeat, rally publishing, formation (economic),
                    collect, traps, kite
  Micro             GST lexicographic cascade (safe > inRange > trap >
                    king-kite > dist-2 > bold/retreat > fewer e8 > closer >
                    forward > stay) + end-turn facing + attack/ratnap/throw/
                    trap + Presence squeak in micro
  Nav               greedy -> BFS-lite (60 expansions) -> BugNav w/ loop
                    state; dirt rules (passable, dig if cheese > 600, never
                    dig toward a sensed enemy); reachability gate
                    canReachEnemyInMoves(depth 3)
```

Modes (6, simpler than bossbot's 7): MARCH / RETURN / FIGHT / DEFEND /
FORM / CAT. Priority in decide() (GST's order, adapted):

1. Carried/thrown -> nothing (stunned).
2. Carrying an enemy -> FIGHT (micro handles the throw).
3. Distressed king within 25 AND (sensed enemy OR heard enemy OR cat)
   -> FIGHT (micro, squad-bold override inside).
4. Sensed enemy (any) AND reachable within 3 -> FIGHT.
5. Loaded (raw >= 20 and no cheese adjacent, or raw >= 100) -> RETURN.
   **RETURN outranks FORM** — the delivery-freeze lesson. A rat already
   assembling (within 18 of formLoc) stays FORM; a loaded rat not yet
   assembling returns first.
6. Form available + gates pass -> FORM.
7. Cat sensed and round >= 1700 -> CAT.
8. Default -> MARCH (blob station; pick up adjacent cheese).

## 3. The phalanx (the core mechanism — massing before sensing)

- The king publishes ONE rally point `rallyLoc` (shared array slot 9 is
  formLoc; rally uses slot 46/47 area — see §7 — or a squeak: the king
  squeaks the rally every ~25 rounds and babies hold the last heard one;
  simpler: shared-array slot, kings only, babies read it in sync()).
  Default rally: the richest known mine within ~15 tiles of the king,
  biased toward the map centre (the enemy half). Recomputed every 25
  rounds or when the current mine is dry.
- Every baby rat's MARCH station is a fixed offset around the rally
  point: offset by `myID % 8`, radius 2–3 tiles (a tight disc, diameter
  ~6). Stations are assigned so the blob is a disc, not a ring — all 16
  rats within ~4 tiles of the rally point.
- **Facing:** rats move toward their station, so they face the direction
  of travel — and the rally point is always on the ENEMY side of the
  king, so the blob's leading edge faces the enemy. At first contact the
  front rats face the enemy -> sense -> FIGHT. Rats behind face the same
  way (same destination) -> their cones also cover forward. **This is
  the C37 fix, built into movement, not bolted onto micro.**
- **Rotation (harvest, not camp):** a mine is a battery — cheese
  accumulates near it while unattended (spawn probability grows with
  rounds since last spawn). When the rally mine is dry (no cheese sensed
  within ~6 tiles of the rally point for 20 consecutive rounds), the king
  picks the next mine: nearest mine with cheese sensed recently or
  unvisited, preferring the centre/enemy direction, within ~15 tiles of
  the king. The blob moves as a unit. Rotation is WHOLE-BLOB (not
  per-rat re-targeting — M73c's churn) and the dry trigger is
  conservative (20 rounds of NO cheese in the whole footprint).
- **Collection:** at the rally mine, rats pick up adjacent cheese
  (dist² ≤ 2, up to 100 raw). The blob sits ON the mine, so pickup is
  free — no travel to collect. When a rat is loaded (raw ≥ 20), it
  breaks off to RETURN (short trip: rally ≤ 15 tiles from the king),
  transfers, and comes back to its station. The blob keeps ~14 rats
  even while 2 shuttle. **No carrier caste** (M94 dead) — carrying is a
  temporary state, every rat is a forager-fighter.
- **Station transfer (M95 as a core rule, not a patch):** ANY rat within
  dist² ≤ 9 of a king, carrying raw cheese, transfers immediately — no
  trip, no state change. This runs before the state behaviour every
  turn (round ≥ 0 — no r300 gate; the r300 gate existed only to protect
  the old kill, which this bot does not depend on).
- **Knobs (tunable, not dogma):** blob radius (2–3), rally max distance
  from king (15), dry trigger (20 rounds), return threshold (20/100).
  If screens show trans@r125 = 0, loosen radius/cluster first; if
  screens show 1v2 deaths, tighten radius first.

## 4. Facing discipline (C37 fix, second layer)

After EVERY turn's movement (march, return, defend, form), the rat ends
its turn facing, in priority order: (1) nearest sensed enemy, (2)
average/heard enemy location, (3) the rally point / march direction,
(4) the map centre. Turning is cheap (TURNING_COOLDOWN=10 = 1 round,
separate track) and a turn does not displace movement. GST does exactly
this at the end of microMovement; we do it at the end of EVERY
behaviour. A rat that ends its turn facing the enemy senses the enemy
on the NEXT turn's sense() — the vision cone is already covering the
approach before contact.

## 5. Economy (GST shuttle + cost-gated spawn)

- Return at raw ≥ 20 (if no cheese adjacent) / 100 absolute (GST's
  numbers). Transfer on arrival (dist² ≤ 9) and via the station-transfer
  rule (§3).
- Taxi (GST): a rat with raw ≤ 40, far from the king (dist² > 35), that
  senses an ally carrying ≥ 100 cheese may carryRat that ally home; drop
  within dist² ≤ 25 of the king. Cheap, opportunistic, no caste.
- Spawn (GST cost gate, NOT M2 count tiers): king spawns when cheese ≥
  80 AND (ratCost ≤ 36 on small maps [area ≤ 529] / 40 on larger, OR
  king in distress, OR cheese ≥ 2000 after r100, OR cheese ≥ 667 after
  r1900), even rounds only. Reserve: never spend below 60 (150 once 8+
  rats alive — SPAARK Sustain's shape: rolling-average cost gate is v2;
  v1 uses the GST gate + reserve). Spawn direction: best of the 8 ring
  tiles (Chebyshev 2), weighted toward the rally point / map centre, +mine
  bias after r150. This self-regulates: deaths drop ratCost, spawning
  resumes; a big army raises ratCost, spawning pauses. No count target,
  no cost spiral.
- King collects cheese itself (king-on-mine positioning: the king sits on
  the nearest mine to its spawn; it picks up adjacent cheese straight to
  global). King upkeep is 2 cheese/round (engine-measured); the shuttle
  must deliver > 2/round just to hold the bank — the r125 trans check
  catches this.

## 6. Micro (GST cascade + true counts + facing)

- Enter FIGHT on ANY sensed enemy (reachable within 3) — GST's
  contact-first rule. No team-count gate at the state level.
- Inside micro: team counts from SENSED + Presence-squeaked robots
  (every rat in micro squeaks Presence every turn: my HP + nearest
  enemy loc/dir/HP). Bold iff diff ≥ 2 or healthRatio > 2 or lone enemy
  king; retreat iff diff ≤ −2 or carrying ≥ 40; distressed king within
  25 forces the whole nearby squad bold. **M75's warning applies:** true
  counts made dispersed rats MORE cautious (they retreated). Here the
  counts are true AND the army is massed by construction, so diff is
  positive at contact — the same information, the opposite decision.
  If screens show cautious retreat, the fix is tighter massing, not
  dropping the counts.
- Cascade: GST's pure lexicographic isBetter (safe > inRange > rat-trap
  tile > king-kite special > dist-2-over-dist-1 > bold closer / retreat
  farther > fewer enemies8 > closer > forward > stay). No additive
  weights (M30 proved the cascade is not the lever — keep it, it is
  correct and cheap).
- Attack order (food finals): ratnap by position -> ratnap by HP ->
  attack enemy king -> finish (cheese-boost only to finish, cost
  (X−1)²+1, cheese > 150) -> plain attack -> cat (adjacent) -> rat trap
  (only if ≥1 enemy adjacent to the tile, cheese > 100, traps < 25).
- Throw: GST hold rule — throw only if turnsCarrying ≥ 8 or HP ≤ 20 or
  best score ≥ 15; cat = 200, enemy 40, wall 10, ally −50; never toward
  the allied king within 25; last resort throws AWAY from the king.
- End-turn facing (§4) runs after micro too.
- Cat micro: separate, r1700+ entry (GST). Before r1700, flee cats
  (dist² ≤ 25) unless an enemy is near. No cat traps after backstab.

## 7. King (stay-home anchor + rally publisher + distress)

- **Anchor (M32 intent):** the king stays near its spawn mine. It does
  NOT drift with the blob (M73's drift killed the kill; here there is no
  kill to protect, but a wandering king still dies alone). It moves only
  to: kite away from an adjacent enemy (with trap+dirt screen, M10),
  flee a cat perpendicular to its path (food), or close toward the blob
  centroid if the blob is > 25 tiles away (never happens — rally ≤ 15).
- **Rally publishing:** the king picks the rally mine (§3) and writes it
  to the shared array. Slot: use S_FORM (9) is taken; add S_RALLY = 46
  with the avg-enemy location moved to... conflict: bossbot used 46/47
  for avg-enemy. bossbot2 is a NEW package with its OWN shared array
  (the two bots never play on the same team), so reassign freely:
  S_RALLY = 46 (lossy-encoded loc), S_AVG_ENEMY_X/Y = 47/48. Mine list
  starts at 11; keep the guard (rally/avg slots only used while the
  mine list is short — with 53 mines the list can reach slot 63; the
  rally slot at 46 collides with mine #35+. Guard: if mineCount > 34,
  the king stops writing avg-enemy and the rally falls back to a squeak
  (king squeaks rally every 25 rounds; babies hold the last heard one).
  Simpler v1: rally ONLY via squeak (king squeaks it every 10 rounds;
  babies hold last-heard + default to nearest known mine to the king).
  No shared-array collision possible. Decide in build: squeak-first.
- **Distress (GST):** hair-trigger SOS — ANY sensed enemy or cat within
  16 sets the SOS bit; avg-enemy location published; babies within 25
  answer in FIGHT. Heartbeat bit toggled per turn; dead kings cleaned
  after 3 stale rounds.
- **Formation (economic, GST):** chief king only, when ratCost >
  threshold × 1.8 (rats expensive = economy can afford a king); mine
  scored far from kings, threat ≤ 60, ≥ 8 tiles from any king; rat
  promotes only if > 25 from the old king. Cap 2 kings (area ≤ 2500) / 3
  (larger); no formation after r1200 with 2 kings. Plus baby-initiated
  (food): a rat with > 3 allies sensed, r ≥ 100, cheese after 50-cost ≥
  (kings+1.5)×600, mines ≥ 2×kings, squeaks BECOME_KING at its location.
  Assembly: food's logic (exact-centre vs nearest-empty-adjacent, 30-r
  timeout). Formation is v1.5 — build it AFTER the base screens; v1
  ships with the gates + assembly but the trigger OFF unless the screen
  shows the economy can afford it (ratCost > threshold × 1.8 is the
  gate; it will rarely fire early — that is correct).
- **Traps:** king's defensive rat traps only when an enemy is within 8
  tiles (M12); retreat trap-drop (v7) kept; cat traps in cooperation
  only, cat within 25.

## 8. What carries over as INTENT (not code) from the old bot

- M32 king anchor -> §7 anchor (stay home; the kill is NOT the goal).
- M48 king-guard -> DEFEND + distress summon (rats converge on a
  threatened king; the guard's trigger — enemy adjacent to the king —
  is now the distress condition itself).
- M85 map gate -> Small (30×30): blob radius 2, rally ≤ 12, spawn cost
  threshold 36; Large (60×60): blob radius 3, rally ≤ 15, threshold 40,
  king never advances. Same numbers, same intent: Small is tight and
  fast, Large is conservative.
- M95 station transfer -> §3 core rule (any rat near a king dumps
  cheese, every turn).
- M2/M3 -> replaced by §5 (GST shuttle + cost gate — M2 tiers and M3
  single-cheese shuttle were the old economy; the GST numbers supersede
  them: return at 20/100, not "any raw cheese").
- M76 ring stations -> superseded by §3 (the blob is ON a mine, not at
  the king — the ring's failure was collecting nothing; the blob's
  rally point IS the cheese source).
- M30 cascade, M12 trap gate, v7 trap-drop, r1900 cat flip -> kept as
  in §6/§7.

## 9. What is deliberately NOT in v1 (v2 queue)

- Moving fortress (king advances behind the blob toward the centre) —
  only after v1 screens show the blob collects AND fights.
- Sustain rolling-average spawn gate (SPAARK) — v1 uses GST's cost gate.
- 2nd-king race tuning beyond the GST economic gate.
- Cat play beyond r1700 entry + r1900 flip.
- Symmetry-based enemy-king hunting — NEVER (C31/C33/C35). The blob
  marches toward the centre by geometry, not by symmetry.
- Trap carpet pre-lay (old idea #6) — v1 only places traps in micro /
  king defence. Revisit if screens show the approach is trap-free.

## 10. Build order + test plan

1. Skeleton first: RobotPlayer + G + Comms + Nav + a do-nothing BabyRat
   (march to rally, pick up cheese) + RatKing (spawn + anchor). Compile.
   Smoke: bossbot2 vs bossbot2 DefaultSmall finishes.
2. Economy: shuttle + station transfer + cost-gated spawn. Smoke: vs
   lectureplayer (should win) + curve check (trans@r125 > 0, babies@r125
   ≥ 16) on one GST Medium game.
3. Micro: cascade + Presence + facing + attack/throw/trap. Screen.
4. King: distress + rally publishing + formation gates.
5. **Screen (M24 gate on every replay):** SPAARK/GST/sprint2bot/
   usqualsbot Small ab/ba (8) + finalsbot Large ab (canary: must not do
   worse than the old base's Large behaviour — the new bot has no r245
   kill to hold) + benchbot Medium ab (1). **Pass = a Small win vs
   SPAARK/GST, or Small death rounds +100, or a Medium/Large win vs a
   winner bot.**
6. **Set #6 (bossbot2):** fresh 100-game set (9 opponents × 5 maps ×
   both sides + 10 GST phase-2), 4 concurrent max, results-boss2.csv.
   Target 40%+; first milestone a gate-passed winner win.
7. Iterate on the SCREEN's diagnosis (one replay, find the mechanism,
   don't guess). If the first architecture fails its screens, iterate on
   IT (new mechanisms, not variants of dead M96–M107) — never fall back
   to patching src/bossbot/.

### Screen 1 (tag -b2s1, 2026-12-05 ~14:37 EST) — 0-10, FAILED, gate 10/10 PASS
Old-base Small baselines: GST 131/225, SPAARK 192/215, sprint 218/499, usquals 280/287; finalsbot Large ab W r245, benchbot Medium ab W r835.
bossbot2: GST 217/152, SPAARK 236/166, sprint 292/322, usquals 207/202; finalsbot Large ab L r398 (canary FAIL), benchbot Medium ab L r525 (win lost). Net Small -253 rounds; best single +86 (GST ab); no win, no +100. All losses by king destruction.

**Autopsy (GST Small ab, L r217 — the best game):**
- **RALLY PROPAGATION BROKEN BY DESIGN (the killer).** The rally lived only in the king's static `myRally` + a 4-tile squeak every 10 rounds; it was NEVER written to the shared array (no S_RALLY slot existed). Babies learn it only by hearing SQ_RALLY within 4 tiles of the king on a %10==0 round. [RAT2] r100: rally=null (rat at [12,22], 9 tiles from the king). Ba game: 4 rats clustered near rally [19,10] by their own mine knowledge, rally=null. **The phalanx never formed** — rats marched to their own nearest known mine (dispersion, M73's shape) and died 1v2/1v3. The design's own comment admitted babies don't resqueak the rally.
- **KITE-BRANCH SPAWN DRAIN.** RatKing.moveKing() built a rat toward the enemy EVERY round of a siege (action ready + cheese > 150), on top of trySpawn's bare distress clause (every even round at ANY bank). Bank: 2090@r25 → 1390@r50 → 535@r75 → 205@r100 → 75@r125 → 25@r150 → 1@r175. Newborns spawned 2 tiles toward the enemy mass and died alone. trySpawn's gate was CLOSED r25-50 (cost 50 > 36, cheese 2090 but round ≤ 100) — the -700 in that window is the kite spawn alone.
- **Economy collapse.** CurveDump: transA 0/0/0/20/60/60/60/60/60 (flat after r125) vs GST 65→1730; babiesA 15/15/16/16/3/0/0 (wiped r100-125); r125 health check FAILS both legs (babies@r125=3, trans@r125=60 — trans > 0 but the army is gone).
- **C37 WORSE, not fixed.** DebugActions: our RatAttacks 2 (old base 7, GST 48); our rats never sensed the enemy (enemyD=999999 at r100) because there was no blob to sense with.
- **v2 fixes (screen 2):** (F1) rally in the shared array — S_RALLY_X=62, S_RALLY_Y=63 (writeMine capped at 62), king writes every turn after updateRally(), babies read in Comms.sync() and stamp rallyRound=now so listen() rejects stale SQ_RALLY squeaks; (F2) kite-branch buildRat REMOVED — trySpawn is the only spawn path; (F3) distress spawn gated to cheese - cost ≥ 600 (deep bank only); the cost clause is the rebuild path when the army is small. Spawn gate otherwise UNCHANGED — re-screen before touching it; if the blob coheres, the bank should hold and the GST gate should behave like GST's.

### Screen 2 (tag -b2s2, 2026-12-05 ~14:52 EST) — 0-10, FAILED, gate 10/10 PASS
bossbot2: GST 200/207, SPAARK 172/164, sprint 255/341, usquals 219/250; finalsbot Large ab L r494, benchbot Medium ab L r503. Net Small vs old base -239; no win, no +100. All losses by king destruction.

**Autopsy (GST Small ab, L r200):**
- **F1 WORKED.** [RAT2] r100 now shows rally=[10,19] (was null in screen 1). Propagation is fixed.
- **But the blob still never formed — the rally arrives too late and contact-first FIGHT eats every rat.** CurveDump: babiesA holds 15 through r100 (screen 1: 16) but FORT2 babies25=0 from r75 — the 15 alive rats are >25 tiles from the king, in the field, not at the rally. They collapse 15→3 at r100-125, same window as screen 1. transA 40 total (screen 1: 60). RatAttacks us 7 (screen 1: 2, old base 7, GST 49).
- **Mechanism:** (a) the king learns its first mine only via baby squeaks, so the rally is null until ~r25-50; the opening rats have no rally and march to the king/centre. (b) Worse: StateUpdater.decide() clause (3) returns FIGHT on ANY sensed/reachable enemy with NO count gate — so once contact starts (~r25), every rat that senses an enemy leaves MARCH for FIGHT and converges on the mass alone (1v16, diff -15). No rat ever stays in MARCH long enough to reach its station. The rally is a peacetime mechanism; the war starts before it exists. The FORT2 babies10 collapse (14→5→0 by r75) is the army walking into the mass one rat at a time — the M66 hunter shape, now inside the rewrite.
- **Bank:** 2090→1390→755→220→50→0→0→0. The kite fix saved ~220 cheese by r75 (755 vs 537) but the collapse continues — no army, no deliveries, king starves (HP 566→6 by r200).
- **Also noted (not the killer):** the rally NEVER rotated (FORT2 rally=[10,19] r50→r200) — pickRallyMine's threatOf>=3 filter rejects every known mine during a siege, so best==null → fallback returns the current rally. The dry-rotation is dead under siege; the blob would sit on one mine. Leave for now — staying is the fort case.
- **v3 fixes (screen 3):** (G1) rally from round 1 — pickRallyMine's fallback returns the KING's location when no mine is known; the blob forms AT the king from r1 (stations around the king, harvesting the king's mine), and the 25-round re-pick moves it to the first mine as a unit. (G2) parity gate on FIGHT in StateUpdater.decide() — FIGHT (distress clause + contact clause) only when teamDiff >= -2 (sensed + Presence counts) or the enemy is at our king (dist²≤25, king-guard); outnumbered rats fall through to RETURN/MARCH and form up at their station instead of dying alone. The step-2 retreat branch in BabyRat.run() stays as the safety valve.

### Screen 3 (tag -b2s3, 2026-12-05 ~15:07 EST) — 0-10, FAILED on wins but FIRST REAL IMPROVEMENT, gate 10/10 PASS
bossbot2: GST 199/235, SPAARK 224/288, sprint 375/462, usquals 332/290; finalsbot Large ab L r488, benchbot Medium ab L r613. Net Small vs old base **+358 rounds** (7 of 8 improved); sprint ab +157 vs old base (131→218 baseline: 375 vs 218) EXCEEDS the +100 bar on the letter — but 0 wins, both canaries lost, and a spawn bug (below) invalidates the measurement as an architecture read, so the set waits for screen 4 on the fixed build.

**Autopsy (GST Small ab L r199 + sprint Small ab L r375, CurveDump + DebugActions):**
- **G1+G2 WORK — the blob coheres for the first time.** Sprint ab FORT2: rally=[4,24] (the king's location) from r25; babies10=12 at r75, **16 at r100**; king HP **600 flat through r225** (no enemy touched the king for 300 rounds); loss is pure starvation (cheese 0 at r300, HP 560→310→120→10 by r375). GST ab: babies10=12 at r75, rally rotated to [10,19] by r100.
- **SPAWN BUG (H1) — the army was ZERO at r25 in both games** (CurveDump babiesA=0 at r25; GST: 16). trySpawn's direction preference was `directionTo(myRally)` — when the rally IS the king's location (G1), that's CENTER, so all 8 spawn tries were the king's own tile and canBuildRat failed every round until the king drifted off the rally (~r40-50). Army formed late (13 by r75, 16 by r100). Fix: skip the rally preference when it equals the king's tile; fall through to the enemy/mine/centre chain.
- **ROTATION BUG (H2) — the rally never rotated off the dry king-mine.** Sprint ab: dry=17 at r100, rally stuck at [4,24] until r125. pickRallyMine's threatOf>=3 filter rejected EVERY known mine during a siege, so best==null → fallback returned the current rally and the blob starved in place. Fix: two passes — first skipping threatened mines, second taking the best mine regardless of threat (a threatened mine with cheese beats a dry safe one).
- **Economy (sprint ab):** transA 0 through r125, then 100/200/255/275 (deliveries start once the blob rotates to [10,19] and shuttles) vs sprint 550→1240. Sprint's army is bigger (21 vs 16 at r75) and it formed a 2nd king. r125 health check: sprint ab babies@r125=16 ✓ but trans@r125=0 ✗; GST ab babies@r125=10 ✗, trans@r125=40 ✓. Both legs never pass together.
- **C37:** RatAttacks sprint ab us 8 vs sprint 17; GST ab us 8 vs GST 57. Still 7x out-fought vs GST — the blob holds the fort but doesn't fight the trade at the rally mine (GST ab army 16→13→10→0 r75-150).
- **v4 fixes (screen 4):** (H1) spawn CENTER fallback; (H2) two-pass rally pick. Then re-screen; if the gains hold or a win flips, run set #6.

### Screen 4 (tag -b2s4, 2026-12-05 ~15:22 EST) — 0-10, BIG REGRESSION, gate 10/10 PASS
bossbot2: GST 170/176, SPAARK 145/143, sprint 214/398, usquals 190/176; finalsbot Large ab L r470, benchbot Medium ab L r430. Net Small vs old base **-435** (screen 3: +358). Every game worse than screen 3.

**Autopsy (GST Small ab L r170 + sprint Small ab L r214, CurveDump + FORT2):**
- **H1 WORKED.** babiesA=15 at r25 in both games (screen 3: 0). The army forms on time.
- **H2 was WRONG — the early rotation killed the blob.** FORT2: rally=[10,19] by r50 (screen 3: [4,24] until r125). The king's mine went dry fast (early army harvesting it), the dry trigger + second pass rotated the rally to the threatened [10,19], and the just-formed blob marched out at r25-50 into GST's camped mine, split from the king. GST ab: king HP 600→530 by r75, bitten alone (enemyD=3, mass25=1) while the army died at the mine (babiesA 15→13→3→0 r75-150, transA 80 total, bank 2090→1600→615→120→50→0). Screen 3's rule (rally stays at the king until a mine clears the threat filter) was the safe one.
- **2nd KING POISON (sprint ab).** A 2nd king formed at the forward rally mine [10,21] (FORT2 #10611, 14 babies around it at r125) via baby-initiated formation — it fired at ~r100 because the bank sat ~1880 (spawn gate closed at 16 rats, cost 50) so the cheese>=1550 gate was open. The 2nd king doubled the spawn drain (two kings spawning: bank 835→83 in 25 rounds) and died by r200; the army collapsed 17→13→8→1 r125-200 and the first king starved r214. (Deliveries were BETTER than screen 3 — transA 220 by r175 vs 0 through r125 — but the 2nd king ate the gains.)
- **v5 fixes (screen 5):** revert H2 (single pass, threat filter only — back to the screen-3 rule); DISABLE baby-initiated formation (maybeCallForKing returns immediately — formation only via the king's economic gate, ratCost > 64.8, i.e. a big army + deep bank). Keep H1. This isolates H1's effect on top of screen 3's known-good behaviour.

### Screen 5 (tag -b2s5, 2026-12-05 ~15:37 EST) — 0-10, gate 10/10 PASS (presumed — 8/10 games bit-for-bit screen 4)
bossbot2: GST 170/176, SPAARK 145/143, sprint 404/398, usquals 190/176; finalsbot Large ab L r393, benchbot Medium ab L r430. Net Small vs old base -245 (screen 4: -435, screen 3: +358).

**Autopsy — the key result is the REPRODUCTION, not the scores:**
- **8 of 10 games are BIT-FOR-BIT identical to screen 4** (GST 170/176, SPAARK 145/143, sprint ba 398, usquals 190/176, benchbot 430). The v5 changes did NOT engage in those games — the M50 pattern (identical rounds = never fired). The H2 revert was a NO-OP: the first pass (threat filter) ALREADY picked [10,19] in screen 4. **Why: the threat filter is blind at range** — threatOf(m) counts enemies the KING senses near the mine, and the king's vision is 5 tiles; [10,19] is 8.6 tiles from the king, so threatOf is 0 and the mine passes the filter. My screen-4 autopsy blamed the wrong mechanism (the second pass). The real screen-3→4 difference is H1 alone: the early army dried the king's mine early → the dry trigger + 25-round clock rotated the rally to [10,19] by r50 → the blob marched out understrength and died in the field while the king was sieged alone.
- **The 2 games that DID change prove the baby-formation disable engaged:** sprint ab 214→404 (+190 — the 2nd king didn't form, no double spawn drain) and finalsbot Large ab 470→393 (-77 — a 2nd king had formed via the baby path in screen 4's finalsbot game too, and removing it hurt there; the 2nd king is not uniformly poison, but on Small it was).
- **v6 fix (screen 6):** rotation TIME GATE — no rally rotation before r100 (RatKing.mayRotate()). Screen 3's known-good timing (rally at the king until ~r125) is reproduced directly, while keeping H1's early army. The blob harvests the king's regenerating mine until r100, then rotates as a full 16-rat unit. The delivery rule (raw>=40 → RETURN) is NOT changed yet — the transA=0 evidence in screen 3 is confounded by the dry mine (nothing to deliver), not proven to be a RETURN-rule defect; one change at a time.

### Screen 6 (tag -b2s6, 2026-12-05 ~15:52 EST) — 0-10, gate 10/10 PASS
bossbot2: GST 197/222, SPAARK 254/233, sprint 298/250, usquals 247/300; finalsbot Large ab L r417, benchbot Medium ab L r430. Net Small vs old base -46 (screen 5: -245, screen 4: -435, screen 3: +358). No win, no +100 (best +80 sprint ab). 6 of 8 Small games improved vs screen 5; sprint ba collapsed 398→250 (-148).

**Autopsy (GST ab L r197 + sprint ab L r298, FORT2 + CurveDump):**
- **The time gate worked exactly as designed.** FORT2: rally=[4,24] (king's loc) through r100, babies10=14-16, king HP 600 flat; rotation to [10,19] only after r100. The blob is safe at the king until r100.
- **But the rotation STILL kills the game.** GST ab: the blob left at r100-125 and the king was immediately sieged (HP 558→206 by r175, babiesA 14→4→0 r125-175, bank 1150→330→60). Sprint ab: the king survived to r225 untouched, then died r298 when sprint's rats arrived and the bank was ~50. Stay → starve; rotate → lose the trade + king sieged. The rotation is the killer event, not the idle.
- **transA=0 in the fort phase is now PROVEN as a collection failure, not a delivery failure.** GST ab: transA 0 through r125 with 15-17 rats at the king — but the king's mine is DRY (dry=53 at r100), so there is no cheese to collect or deliver. The blob sits at a dry rally for 50+ rounds (r50-100) because the time gate blocks rotation. The bank survives on the opening 2500 (1150 at r100) — the idle isn't fatal, the rotation is.
- **Bank drain during the siege is distress spawning.** GST ab bank -820 r100-125: the king is threatened (enemyD=4) so the distress clause (cheese-cost ≥ 600) opens trySpawn every even round, feeding rats toward the rally (away from the fight) while the bank bleeds. With J1 holding the rally at the king during a siege, spawn-toward-rally IS spawn-toward-the-king, so J2 (spawn toward the enemy when threatened) is unnecessary for now.
- **v7 fix (screen 7):** (J1) rotation requires a SAFE king — no enemy/cat within 16 tiles (the king's SOS threshold). The blob stays home and defends while the king is threatened; it rotates only once the siege breaks. The dry-rally collection failure (wider foraging radius when dry) is queued after J1 — one change at a time.

### Screen 7 (tag -b2s7, 2026-12-05 ~15:05 EST) — 0-10, gate 10/10 PASS
bossbot2: GST 221/222, SPAARK 254/241, sprint 298/247, usquals 247/300; finalsbot Large ab L r470, benchbot Medium ab L r430. Net Small vs old base -17 (screen 6: -46). 5 of 10 games bit-for-bit screen 6 — J1 engaged only sometimes (GST ab +24, SPAARK ba +8, finalsbot +53; sprint ba -3). No win, no +100 (best +90 GST ab). 0 wins in 70 screen games.

**Autopsy — the MineDump finding (new tool MineDump.java, reads cheeseMines + king spawns from a replay):**
- **The king does NOT sit on a mine.** DefaultSmall has 4 mines; our king [4,24] → nearest [10,19] d²=61 (7.8 tiles); next [16,17] d²=193. Medium (6 mines): nearest 16.1 tiles. Large (8 mines): nearest 9.1 tiles. So G1's rally-at-the-king had the blob harvesting the FRINGE of a mine 8-16 tiles away (transA=0 through r100-125, mine dry) — the "king's mine" was a fiction. The blob MUST be at a mine to collect; the rally-at-the-king design cannot work on any map.
- **But marching toward the centre discovers a mine on every map.** Small: [10,19] lies ON the king→centre line (the line from [4,24] to [15,15] passes through [10,19] exactly). Medium: [22,26] is 2.2 tiles off the king→centre line. Large: [24,34] is 2.8 off it. The blob marching toward the centre as a unit will sense a mine within ~5-12 rounds and can divert onto it.
- **v8 fix (screen 8):** (K1) initial rally = MAP CENTRE when no mine is known (not the king's location). (K2) harvest-mine rule: Phalanx.harvestMine() = nearest KNOWN mine to the rally (shared via intra-blob squeaks, so every rat computes the same one); stations + cheese-seeking anchor on the harvest mine when known, else the rally probe. The blob marches toward the centre, diverts onto the first mine it discovers as a unit, and harvests it — no king involvement needed (the king is 8+ tiles behind and can't hear the squeaks). The king's own rally-picking is unchanged (it picks the best mine once a rat reports back within 4 tiles). This is the first real test of the core bet (the blob wins the head-on trade at a mine).

### Screen 8 (tag -b2s8, 2026-12-05 ~15:11 EST) — 0-10, gate 10/10 PASS
bossbot2: GST 181/190, SPAARK 147/158, sprint 343/383, usquals 190/198; finalsbot Large ab L r414, benchbot Medium ab L r857. Net Small vs old base -257 (screen 7: -17). Mixed: sprint ab +125 vs old base (exceeds +100 on the letter) and benchbot +427 vs screen 7 (L r857), but GST/SPAARK/usquals all worse (-40 to -107).

**Autopsy (GST ab L r181 + sprint ab L r343, FORT2 + CurveDump + DebugActions):**
- **K1+K2 ENGAGED.** Rally=[15,15] (centre) at r25; rats know all 4 mines (mines=4 in [RAT2]); they're at [10,19]; the king learned the mine by r100. **The economy WORKS now:** sprint ab transA 0→80→120→160→315→355→375→455 by r200 (vs 0-60 in all previous screens); babiesA holds 15-16 through r200; bank declines slowly (deliveries offset spending).
- **But the king-defence failure vs GST/SPAARK/usquals remains.** GST ab: GST's rats reach our king at r50 (enemyD=3) while the blob is at [10,19]; the king HP 520 by r75; babiesA 17→7→6→0 by r125; transA 20 total; our attacks 13 vs GST 38. The king kited [4,24]→[2,27], AWAY from the blob — the blob fell outside the 9-tile king-guard radius, so no guard came. The blob at the mine fought GST's foragers (diff -1 to -4) instead of defending the king.
- **v9 fix (screen 9):** (L1) when threatened, the king flees TOWARD the rally (the blob), not away from the enemy — in moveKing's enemy branch, if the rally is a nearby mine (dist²≤144), Nav.goTo(rally) and return; else kite away as before. The centre probe is always farther (Small 15, Medium 20.6, Large 15.3 tiles) so this never walks the king into the open. The king and the blob converge on the threat and fight together.

### Screen 9 (tag -b2s9, 2026-12-05 ~15:13 EST) — 0-10, gate 10/10 PASS (presumed — results identical pattern; gate run below)
bossbot2: GST 181/190, SPAARK 149/122, sprint 302/456, usquals 174/187; finalsbot Large ab L r337, benchbot Medium ab L r857. Net Small vs old base -286 (screen 8: -257). Ops: service restart mid-run killed the first screen-9 attempt (no logs, no games); VM replacement wiped /usr/lib/jvm entirely — restored from ~/workspace/tools/jdk-21, watcher restarted pid 1989.

**Autopsy:**
- **L1 never fired in GST ab/ba (bit-for-bit screen 8).** The king's rally is still the CENTRE probe ([15,15], dist²=202 from the king) when the threat arrives at r50 — the king doesn't learn [10,19] until ~r100, so the dist²≤144 gate (meant to exclude the centre probe) also excludes the defence exactly when it's needed. The king's knowledge lags the blob's by ~50 rounds (the rats know all 4 mines; the king knows none).
- **The deeper defect: the old king-guard is blind.** Step 3's kingGuard only fires for rats that SENSE an enemy adjacent to the king — but a rat at [10,19] is 8 tiles from the king, outside its 5-tile vision, so it cannot sense the king's attackers at all. The blob never knew the king was under attack. The SOS + sosLoc, by contrast, come from the shared array (the king writes them) — no sensing needed.
- **v10 fix (screen 10):** (M1) king defence via SOS — new step 2b in BabyRat.run(): if sosActive and the rat is within 12 tiles (dist²≤144) of sosLoc and it senses no adjacent enemy, Nav.goTo(sosLoc) + faceFightDirection + return (walk to the king and defend). Rats already adjacent to an enemy fight in place (step 3). The whole blob converges on a threatened king, then resumes harvesting when the SOS clears. L1 (king toward rally) stays — it fires once the king knows the mine.

### Screen 10 (tag -b2s10, 2026-12-05 ~15:16 EST) — 0-10, gate 10/10 PASS
bossbot2: GST 154/121, SPAARK 147/124, sprint 329/268, usquals 177/209; finalsbot Large ab L r462, benchbot Medium ab L r1221. Net Small vs old base -518 (screen 9: -286). Small got WORSE almost everywhere (GST ba -69, sprint ba -188) while Medium/Large got much better (benchbot +364, finalsbot +125).

**Autopsy (GST ba L r121 + sprint ba L r268, FORT2 + CurveDump):**
- **The defence fires (8 rats converge at r75-100) but arrives after the economy is dead.** GST ba bank 2060→1250→423→63 by r100; sprint ba 2077→1622→1107→322→47. The king survives the siege (HP 412 flat from r125 in sprint ba) then starves.
- **CurveDump GST ba is decisive: the army is INTACT (babiesB 16/16/16/15/16) but transB=75 total in 121 rounds vs GST's 775.** The blob is at the mine and NOT collecting/delivering. The single-mine blob can't feed the economy: one mine's spawn rate (~20 cheese per ~40-100 rounds) feeds 16 rats at ~0.2-0.5/round, while GST spreads across all mines and collects ~6.4/round. (Screen 8's sprint ab 455 was the same shape — a mine that happened to be rich.)
- **Root cause: the harvest mine never rotates.** harvestMine() always returned the nearest known mine to the rally ([10,19], nearest to the centre probe [15,15]) — the king's rally never leaves [15,15] either (it knows no mine; no rat gets within 4 tiles to report one), and the king's dry counter stays 0 because it can't see the rally. The blob sat on one dry mine forever.
- **v11 fix (screen 11):** (N1) baby-side sticky harvest-mine rotation — G.harvestMineLoc + G.harvestDryRounds; Phalanx.updateHarvestMine() called ONCE per rat-turn from BabyRat.run() (harvestMine() itself stays side-effect free). The rat keeps its harvest mine until it has been dry (rat within 6 tiles of it, no enemy sensed, no cheese sensed within 6 of it) for DRY_TRIGGER (20) consecutive rounds, then rotates to the next-nearest known mine. All rats at the same mine see the same dryness and rotate to the same next mine (a deterministic function of the shared known-mine set), so the blob moves as a unit. The 20-round threshold guards against a false dry (cheese just outside one rat's 90° cone).

### Screen 11 (tag -b2s11, 2026-12-05 ~15:22 EST) — 1-9, gate 10/10 PASS — FIRST WIN
bossbot2: GST 143/166, SPAARK 157/132, sprint 225/323, usquals 229/199; finalsbot Large ab L r477, **benchbot Medium ab W r670 by king destruction**. Net Small vs old base -473 (screen 10: -518). The benchbot win is a Medium win vs a winner bot — **the screen PASSES the bar, the first gate-passed winner win for bossbot2** (gate: babies@r25=20, kings [3,4], cheese@r200=160).

**Set #6 launched 2026-12-05 20:25 EST** (tag 2025, `./fullset100-boss2.sh`, 4 concurrent): fresh 100-game set for bossbot2. Target 40%+; first milestone (a gate-passed winner win) already met in the screen. Results to be gated (all 100 replays) before parsing into results-boss2.csv.

## 11. Risks (honest)

- The blob may collect too little (one mine, tight radius) — the screen
  will show trans@r125 ≈ 0 and starvation. Mitigation: widen radius to
  4–5, add a second rally mine (two sub-blobs of 8), or shorten the dry
  trigger so rotation harvests rested mines faster.
- The blob may arrive at contact facing the wrong way (rally point
  behind the blob when the enemy comes from the king's side). Mitigation:
  the rally point is re-picked toward the LAST SENSED enemy direction
  when the king is threatened — the blob turns to face the threat.
- Presence squeaks may make rats cautious (M75) if the blob is looser
  than designed. Mitigation: tighten the blob; the counts are only as
  good as the mass behind them.
- The king publishing the rally by squeak (v1 choice) means newborn rats
  may march to a stale rally for ≤ 10 rounds. Acceptable — stations are
  near the king and the rally moves slowly.

### Screen 15 (tag -b2s15) — S1 all-hands king defence
Set #7 (screen-14 build) regressed to 18/100; Small still 2/18, king dies r122-166 vs GST/SPAARK while the blob is split — half fights foragers at the mine, half walks to the king (screen-10 autopsy: only 8 of 16 converged). S1: step 2b's adjacent-enemy exception is removed — ALL rats within 12 tiles of sosLoc walk to a threatened king, even with an adjacent enemy at the mine. The game is lost at the king, not at the mine; the full blob + king spawn meets the hunters with parity. Falsifier: GST/SPAARK Small ab/ba king-death rounds +100, or a Small win; watch that the mine isn't simply gifted (trans through the fight). Naturally Small-scoped: on Medium/Large the blob sits 15+ tiles from the king, outside the 12-tile radius, so 2b rarely fires there.

### Screen 15 (tag -b2s15) — 1-9, gate 10/10 PASS, FAILED on the bar — S1 DEAD, REVERTED
bossbot2: GST 121/156 (s14: 122/142), SPAARK 140/114 (s14: 166/155), sprint 206/267 (s14: 300/267), usquals 174/201 (s14: 181/207); finalsbot Large ab L r351 (s14: L r344), benchbot Medium ab W r2000pts HELD. Net Small vs s14 -161; no win, no +100 (best +14 GST ba). Autopsy (SPAARK ab, FORT2): S1 engaged — the king stayed back (HP 590@r100, 570@r125, barely touched) while the army evaporated (babies25=0 at r125) and the king then died r140 undefended. The walk-away rats died in transit / the mine was gifted. The s14 comparison is decisive: there the king marched WITH the blob (P1) and the army still collapsed 14→8→2→0 r75-150 while the bank went 87@r100 → 1@r150 — the fight-phase collapse is a BANK collapse (no cheese to spawn reinforcements), not a positioning failure. Next mechanism (screen 16): S2 dry-trigger 20→10, harvest rested mines sooner so the bank is alive when the fight peaks.

### Screen 16 (tag -b2s16) — S2 dry-trigger 20→10
Falsifier: trans@r125 in GST/SPAARK Small ab up vs s14 (GST ab ~55, SPAARK ab ~80), bank > 0 at r125, or the screen pass bar (Small win vs SPAARK/GST, Small +100, Medium/Large winner win). Risk: false-dry rotation splits the blob — watch FORT2 babies10 spread.

### Screen 16 (tag -b2s16) — 1-9, gate 10/10 PASS, FAILED on the bar — S2 DEAD, REVERTED
bossbot2: GST 125/190 (s14: 122/142), SPAARK 112/186 (s14: 166/155), sprint 238/212 (s14: 300/267), usquals 186/185 (s14: 181/207); finalsbot Large ab L r301 (s14: L r344), benchbot Medium ab W r1700 by king destruction (s14: W r2000pts — win HELD in a better shape, but kings=1/form=null at r200-300, so the kill is a long-game shape flip, not S2-driven). Net Small vs s14 -106; no win, no +100 (best +48 GST ba). Faster rotation did not fill the bank — it fragmented the blob onto false dries. Closed with data: the dry trigger is not the economy lever. Remaining §9/§11 queue: Sustain (M41 died on the old base with the same collapse shape, and the bank-empty data says the gate is not the constraint — the cheese is; closing without a rebuild), 2nd-king tuning (a Medium/Large lever, not Small), cat play (r1700+, irrelevant to Small games ending by r300), trap pre-lay (M67 proved ~1 trigger/game, +17/+20 rounds — dead by old-base data), radius widen (untested on the rewrite), second rally mine (untested).

### Screen 17 (tag -b2s17) — S3 Small blob radius 2→4
Falsifier: Small death rounds +100, or a Small win, or our attacks/game vs GST/SPAARK up toward theirs; watch that trans does not collapse (stations at ±4 must still collect — runMarch pulls rats to cheese within 6 of the anchor) and that the blob does not scatter/flee (M75 shape).

### Screen 17 (tag -b2s17) — 1-9, gate 10/10 PASS, FAILED on the bar — S3 DEAD, REVERTED
bossbot2: GST 149/170 (s14: 122/142), SPAARK 137/178 (s14: 166/155), sprint 204/201 (s14: 300/267), usquals 173/227 (s14: 181/207); finalsbot Large ab L r344 (s14: L r344 EXACT), benchbot Medium ab W r2000pts HELD EXACTLY. Net Small vs s14 -101; no win, no +100 (best +28 GST ba). Autopsy (sprint ab, FORT2 + CurveDump + DebugActions): GST improved (+55 — the wider contact edge helped there) but sprint collapsed (-162). The bank DID lift early (cheese 457@r125 vs s14's 37) yet trans FLATLINED at 130 after r125 — the blob sat defending the king (babies10=14 at the king, 10 tiles from the mine [10,19]) and starved together (king HP 600→80, cheese 752→77 by r200, babies 16→6 r175-200). Our attacks 40 vs sprint's 14 in r75-204 (the attack gap is NOT the binding constraint here — the armies barely met; our rat spent r170-182 biting a CAT instead of fighting). The loss shape is now: the blob abandons the mine to defend the king and starves in a defensive crouch. Radius is not the lever. Next (screen 18): S4 second rally mine — two 8-rat sub-blobs harvesting two mines at once. DIAGNOSED BUT NOT QUEUED (for Sripad's call, do not build unilaterally): DEFEND-release — when SOS is active but no enemy is sensed near the king, rats should MARCH (re-harvest) instead of sitting in DEFEND; the hair-trigger SOS pins the blob at the king while the mine sits unharvested.

### Screen 18 (tag -b2s18) — S4 second rally mine (§11)
Falsifier: trans keeps growing through r125-200 in GST/SPAARK Small ab (vs s17's flat 130), bank > 0 at r200, or the screen pass bar. Risk: the odd sub-blob (7 tiles away at [16,17], just outside the 12-tile SOS radius) dies alone; the split decays as rotations converge.

### Screen 18 (tag -b2s18) — 1-9, gate 10/10 PASS, FAILED on the bar — S4 DEAD, REVERTED
bossbot2: GST 119/189 (s14: 122/142), SPAARK 122/127 (s14: 166/155), sprint 262/225 (s14: 300/267), usquals 181/203 (s14: 181/207); finalsbot Large ab L r339 (s14: L r344), benchbot Medium ab W r2000pts HELD. Net Small vs s14 -112; no win, no +100 (best +47 GST ba). Autopsy (GST ab, CurveDump + FORT2): the split ENGAGED (babies10=9 at r50-100 — the blob was in two pieces) but trans barely moved (75 total vs s14's ~55, vs GST's 700) and each sub-blob lost alone to GST's 16 mass (babiesA 12→1 by r119, king dead r119). Splitting a losing mass loses twice. REVERT VERIFIED: clean compile + benchbot Medium ab W r2000pts reproduced exactly (gate PASS, babies@r25=20, cheese@r200=260) — src/bossbot2 is back to the screen-14 (set #7) build.
## QUEUE EXHAUSTED (2026-12-05 ~18:00 EST)
The §9/§11 queue is now exhausted with data. Screened dead on the rewrite, all vs the s14 baseline: S1 all-hands king defence (-161), S2 dry-trigger 10 (-106), S3 Small radius 4 (-101), S4 second rally mine (-112). Closed without a rebuild, with data: Sustain/M41 (died 0-4 on the old base with the same collapse shape; the s17 bank data shows the spawn gate is not the constraint — the army reaches 16 and the bank starves, so a respawn trigger that presumes a rich bank never fires); 2nd-king tuning (never forms on Small before the king dies — not a Small lever); cat play (r1700+, Small games end by r300); trap pre-lay (M67 proved ~1 trigger/game on the old base). Best remains the screen-14 build: set #7 18/100, bossbot2 all-time 42/200 = 21.0%. DIAGNOSED BUT NOT QUEUED — DEFEND-release (when SOS is active but no enemy is sensed near the king, rats should MARCH/re-harvest instead of sitting in DEFEND; the hair-trigger SOS pins the blob at the king while the mine sits unharvested — the s17 starvation shape): needs Sripad's call before any build. No further screens until he decides.
