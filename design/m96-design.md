# M96 — Small king-hunt (close combat, Small only)

## Autopsy (round 22, `mining/r22/`)

On Small the king dies on BANK, not HP, while their king camps mid-map at
full HP with a recovering bank:

- SPAARK Small ab L r192: our bank 2488→10 by r192; their king
  (24,5)→(18,11), HP 600 flat, bank ~1410–1624. Their king ~14–17 tiles
  from ours through the mid-game.
- SPAARK Small ba L r215: same shape; their king (4,23)→(9,19), HP 600
  flat.
- GST Small ab L r131: our king HP 600→10 by r131; army 16→0 by r125;
  their king (24,5)→(19,10), HP 600 flat, bank 923–2079. transA FLAT 40
  all game vs transB 65→905.
- GST Small ba L r225: we OUT-delivered GST (transA 1716 vs transB 100)
  and still lost — the army died in the field (babiesB 16→0 by r175).

No close-combat window is visible in these four games: their king never
comes within bite range of our mass (nearestEnemy for their king stays
~10–25 tiles). BUT the geometry favours a hunt, not a defence:

- Their king ADVANCES toward mid-map (to ~(19,10)/(10,19)) and then
  camps there, nearly stationary (king move CD 40 = 1 tile per 4 rounds).
- Their army is at OUR king (13–16 of 16 rats within 25 of our king at
  r25) — so ~0–3 guards stay at their king.
- The straight line from our king (4,24) to the symmetry-predicted enemy
  king (25,5) passes through ~(20,9.5) — essentially THROUGH their
  king's camp at (20,10). Hunters walking to the prediction will sense
  the king (rat vision √20, 90° cone) a few rounds before arriving.

## Why the hunt can work on Small but never did on Medium

- Medium: the screen forms by r25 and travel takes ~30 rounds (M74).
  Small: travel is ~20–28 rounds, and the king camps ON the approach line.
- The bite already exists: `Micro.doAttack()` attacks the enemy king
  BEFORE plain baby rats (after ratnap), and the cascade's inRange level 4
  (`canAttackRatKing`, king within dist²≤8) pulls rats to bite range.
  The gap was REACH, not bite: `decide()` only returns ATTACK on a
  sensed/fresh-heard enemy, and the retreat check (`shouldRetreat`) sends
  a lone hunter home the moment it senses guards.

## Damage math (the hunt's bet)

- 6 hunters × 10 dmg/round = 60/round → king (600 HP) dead in 10 rounds
  of adjacency.
- Hunters take 10×(guards+1)/round spread over N hunters. They survive
  iff N² > 6×(guards+1): N=6 handles up to 4 guards; N=4 fails at 3
  guards (king left at ~200 HP). Hence 6 hunters, not 4.
- Hunters leave at r15 (all 6 spawned by ~r13–20), arrive ~r35–40,
  king dead ~r50–60 — before our king dies (baseline r131–225) and
  before the fortress recall would matter (r50+).

## Mechanism (all Small-gated, mapW < 40 — Meow 50, ZeroDay 40 excluded)

1. **Hunters:** `Math.abs(myID) % 8 ∈ {1,3,5}` — 6 of 16 rats. Even IDs
   keep the M85 ring (disjoint sets); `%8==7` rats (2) keep foraging.
2. **`StateUpdater.decide()` top branch (before SOS):** if Small and
   r15–100 and hunter and `G.enemyKingLoc != null` → return ATTACK.
   Bypasses SOS/DEFEND (fortress recall), BUILD_KING (form pin),
   RETURN (cheese pull-back) and CAT/COLLECT while hunting. The hunter
   never picks up cheese (pickup lives in runExplore/runCollect/runReturn,
   which hunters never enter), so nothing pulls it home.
3. **Retreat exemption (`BabyRat.run` step 2):** a hunter within
   dist²≤144 (12 tiles) of `enemyKingLoc` does NOT retreat. The micro
   cascade still keeps a lone hunter at a safe distance (inRetreat prefers
   farther tiles); the exemption only stops the 20-tile run home, so the
   group can close together.
4. **Seed (`BabyRat.run`, after decide):** ANY rat on Small that senses
   the enemy king updates `G.enemyKingLoc` to the sensed loc and squeaks
   it (if the loc moved > 4 dist²). The resqueak chain already exists
   (`RobotPlayer` → `Comms.listen()`); M71 proved the seed alone changes
   nothing on Medium — here it feeds the hunters the TRUE king loc
   (symmetry prediction is ~7 tiles stale; the king camps, so the seed
   stays fresh).
5. **Movement:** `runAttack()` → `attackTarget()` → sensed enemy, else
   heard, else `enemyKingLoc`. Hunters navigate by BugNav to the king
   loc; micro closes the last tiles and bites.

## What it must NOT touch

- Large (60 wide): hunt never runs → finalsbot Large ab kill must hold
  W r245 EXACTLY (bit-for-bit base).
- Medium (45 wide): hunt never runs → benchbot Medium ab win must hold.
- M85 ring (even IDs), M48 guard, M95 transfer: disjoint or out of
  window (M95 is r≥300; Small games end by ~r225).

## Screen (tag -m96, M24 gate on every replay)

- SPAARK Small ab/ba, GST Small ab/ba, sprint2bot Small ab/ba,
  usqualsbot Small ab/ba.
- Canaries: finalsbot Large ab (kill W r245 EXACTLY), benchbot Medium ab
  (win must hold).
- Set #5 Small baselines (death rounds): SPAARK 192/215, GST 131/225,
  sprint 218/499, usquals 280/287, finalsbot 206/262, benchbot 218/313,
  3Mice 270/325.
- **Pass bar:** a Small win vs SPAARK or GST, OR Small death rounds +100
  vs baseline with the kill held. Then set #6 (100 games).
- **Fail bar:** kill lost, benchbot win lost, or no Small win and no
  +100-round gain → revert, mine the screen replays (KingProbe on their
  king: HP curve, guard count within 5 tiles, hunter arrival rounds).

## Ruled out while designing (do NOT rebuild)

- 4 hunters: fails at 3 guards by the DPS math above (king left ~200 HP).
- Hunt start r5: trickle — not all hunters spawned yet; the first hunter
  arrives alone and dies piecemeal (M74's failure).
- Hunters also ringing (M85): the ring and the hunt are opposite postures;
  keep the sets disjoint.
