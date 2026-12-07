# Item 1 — Advance-on-formation (bossbot3 round 4, tag -b3s14)

## Baseline
Step-(b) close-out build (-b3s5): flee-early + threat-gated guard +
spawn-first every 4th round + return threshold 20. Backed up at
`~/workspace/battlecode26-scaffold-backups/bossbot3-b/`.
Screen -b3s5: 0–10, gate 10/10. Fight numbers (GST Small ab, to r331):
our bites 6 (all baby), GST 30; grabs us 5, GST 50.

## Why (C48's missing piece)
Round 3 item 1 (-b3s11, design/b3h) tested BOTH halves of C47 and
both fired: the latch OPENED (240 [RALLY-INIT] lines in 10 games)
and the rally PERSISTED (a sampled rat shows rally=50 turns, the
timeout bound; rallyFight fired in 6 sampled [RAT3] lines). The
cluster DID form at the rally point. But baby bites went DOWN (4 vs
6 baseline). New finding C48: **a rally point at the king
accumulates a mass that never engages** — the enemy comes to the
king only at r250+, so the mass sits idle in the corner while the
field fight is lost. On cluster formation with no enemy sensed/heard
the rat HOLDS (tryPickUp + face) — the stored rallyEnemyLoc is
never used to advance. This item is exactly that missing piece: a
formed cluster ADVANCES toward rallyEnemyLoc instead of holding.
This is the base for the item (NOT -b3s7's moving centroid — the
rally point stays stable and persistent, per C47).

## Design — b3h rally hook + advance step
Re-implement the b3h rally hook (BabyRat.run() section 2.5, after
the state decision and facing, BEFORE the combat check), with ONE
change: the cluster-formed branch advances instead of holding.

New G fields (no shared-array rally — C33, only kings can write
it; no S_RALLY, that would be the blob again): `rallyLoc` (null =
not rallying), `rallySinceRound`, `rallyEnemyLoc` (last enemy loc
seen while rallying), `rallyFormed` (the cluster has formed at least
once this rally — the unit must stay a unit), diagnostics
`diagRallyTurns / diagRallyFightTurns / diagRallyLatch /
diagRallyAdvanceTurns` in the [RAT3] print.

LATCH (only when not rallying): sensedEnemies.length > 0 AND
teamDiff < 0 (outnumbered on the sensed + Presence + heard count
from updateTeamCounts, section 1) AND localMass < 4, where
localMass = 1 + sensed ally BABY_RATs within dist² <= 9 of me.
- rallyLoc = nearest ally king loc (G.nearestKingLoc() — the
  SHARED-array king position, so every rat that latches in the same
  window agrees on approximately the same tile) at latch time; if no
  king is known, the map centre. LATCHED: it does not move when the
  king moves or when the rat's sensed subset changes.
  rallyEnemyLoc = nearest sensed enemy loc at latch time, else the
  fresh heard enemy loc. Print [RALLY-INIT] (round, id, rallyLoc,
  localMass, teamDiff).

WHILE RALLYING (rallyLoc != null), every turn in order:
1. Update rallyEnemyLoc: nearest sensed enemy loc if any enemy is
   sensed, else the fresh (<= 3 rounds) heard enemy loc.
2. Cats override: if a cat is sensed within dist² <= 25, fall
   through to normal behaviour this turn (the cat flee at section
   4); rallyLoc stays latched — persistence is about losing the
   ENEMY sense, not about cats.
3. Re-latch on anchor drift: if the cluster has not formed
   (rallyFormed == false) and the nearest king is now > 12 tiles
   (dist² > 144) from rallyLoc, re-latch rallyLoc = the king's
   current loc and reset rallySinceRound (print [RALLY-RELATCH]).
   The king moves at most 1/4 rounds (C42), so this fires rarely.
4. Cluster formed? localMass >= 4: set rallyFormed = true.
   - Enemy sensed, or a fresh (<= 3 rounds) heard enemy loc:
     clear rallyLoc (rallyFormed = false, rallyEnemyLoc = null),
     diagRallyFightTurns++, and FIGHT — Micro.doMicro() and return.
   - No enemy: ADVANCE (the new step) — if rallyEnemyLoc != null
     and I am more than 3 tiles (dist² > 9) from it: Nav.goTo
     (rallyEnemyLoc), tryPickUp, opportunistic Micro.doAttack() if
     the action is ready, faceFightDirection, return (stay
     latched). diagRallyAdvanceTurns++.
   - No enemy and rallyEnemyLoc reached (dist² <= 9) or null: the
     last known enemy location is stale — clear the whole rally
     (rallyLoc = null, rallyFormed = false, rallyEnemyLoc = null)
     and resume normal behaviour this turn (fall through). The
     cluster is in the field now; the next latch re-forms it if an
     enemy is sensed while outnumbered.
5. Timeout: roundNum - rallySinceRound >= 50: clear rallyLoc (and
   rallyFormed / rallyEnemyLoc) and resume normal behaviour this
   turn (fall through). Do NOT re-latch the same turn.
6. Otherwise (not formed yet): walk to the rally point — if
   rallyFormed && rallyEnemyLoc != null, the unit has already
   formed once and a straggler must rejoin the ADVANCE, not walk
   back to the king: Nav.goTo(rallyEnemyLoc). Else Nav.goTo
   (rallyLoc). Station transfer (the M95 block, refactored into a
   stationTransfer() helper called from both section 5 and here —
   a RETURN rat must not lose its cheese to the rally); tryPickUp
   (collect while massing, R1); opportunistic Micro.doAttack() if
   the action is ready; faceFightDirection; return.
   diagRallyTurns++.

Notes:
- The advance target is SHARED (one rallyEnemyLoc per rat, updated
  from the same sensed/heard enemy info), so the cluster advances
  as a unit — every member walks to the same tile. The rally point
  itself never moves (C47); only the ADVANCE target updates, and
  only from enemy observations.
- The rally does NOT gate on parity and does NOT retreat: an
  outnumbered rat walks to the rally point instead of fighting
  alone (C46) and instead of retreating forever (the parity gate's
  failure). The fight starts only when the mass exists AND the
  enemy is reachable.
- Guard rats: a guard that latches rallies to the king loc, where
  it already is — the cluster forms immediately and the guard
  function is preserved. While rallying the guard branch (section
  6) is skipped, but the rat is AT the king, which is where a
  guard belongs.
- Bytecode: the rally branch is O(sensedAllies) distance checks
  plus one goTo — no worse than the old rally hook.

## Falsifier (§5(c), same as (c)/(i)/(ii)/b3h) — judge this FIRST, wins second
- Baby bites per game >= 20 vs GST Small (baseline 6, b3h 4), grabs
  >= 15 (baseline 5, b3h 4). Measured with DebugActions on the GST
  Small ab replay (C37 counting rule: only actor!=target RatNap
  lines are true grabs); spot-check SPAARK Small ab the same way.
- Secondary (record, do not judge on): [RALLY-INIT] firings per
  game, rallyFight firings (did clusters form AND fight?),
  [RALLY-ADVANCE] turns (did the advance step run?), wins per
  screen game, king HP @r150 (expect >= 500 to hold), trans@r100,
  babies@r100, net Small vs -b3s5 (2158).
- If the falsifier fails: revert bit-for-bit to the bossbot3-b
  backup and close item 1 with data. If baby bites stay < 12, the
  fight problem's massing family is CLOSED — report it as closed
  and move to item 2; do NOT burn the round re-trying rally
  variants.

## Screen
10 games, tag -b3s14: GST/SPAARK/sprint/usquals Small ab+ba,
finalsbot Large ab, benchbot Medium ab. M24 gate on every replay.
If the falsifier passes with a real screen win profile -> Small
validation set (18), then a full 100-game set. If it fails ->
revert to the bossbot3-b backup.

## Deliberate non-goals
- No parity threshold anywhere in the item (C46 closed the shape).
- No centroid, no moving average rally point (C47 closed it).
- No formation (item 2) and no points leg.

## Verdict — item 1 FAILS, REVERTED bit-for-bit
Screen -b3s14: 1–9, gate 10/10 PASS. GST 323/295, SPAARK 215/245,
sprint 289/327, usquals 213/379; finalsbot Large ab L r453,
benchbot Medium ab W r2000pts (66–34 coop points — the SECOND
bossbot3 win ever, same weak-bot-endgame shape as the pair-fight
win: the game lasts to r2000 and the points leg wins). Net Small
2286 (+128 vs -b3s5 2158 — survival up, fight output flat/down,
the same shape as every rally variant).
- Falsifier FAILS DECISIVELY: GST Small ab baby bites **5** (bar
  >= 20, baseline 6, b3h 4), true grabs **4** (bar >= 15, baseline
  5); GST bites 39, grabs 50. SPAARK Small ab spot-check: baby
  bites 11, grabs 10 — also below the bar (king bites 13 there).
  Measured with DebugActions + Python recount (C37 counting rule:
  only actor!=target RatNap lines are true grabs).
- Mechanism: the latch OPENED (212 [RALLY-INIT] lines across 10
  games; 13 in GST ab alone, from r15, rally=[3,25]/[1,27]/[1,28]
  the king loc, mass=1, diff=-1) and the advance FIRED (one
  sampled [RAT3] line in the finalsbot game: rally=43,
  rallyAdv=4, latch=1; rallyFight fired in 12 sampled lines
  across the screen). But bites did not move (5 vs 6). King HP
  @r150 holds 600/600 in GST ab (and 600 @r200 — the enemy still
  never reaches the king until late; enemyD=999999 @r150/r200).
- Why: the advance target is STALE on arrival. rallyEnemyLoc is
  the last known enemy location — a sensed/heard fix from minutes
  ago in game time. The cluster forms at the king in the corner,
  then must walk 10+ tiles to a point the enemy has long since
  left (the enemy moves ~1 tile/turn; the cluster moves ~1
  tile/turn but starts 20+ tiles from the fight). It arrives at
  an empty tile, the rally clears, and the rats disperse — the
  same non-engagement as b3h, one step later. A formed mass needs
  a LIVE enemy fix (sensed this turn) or a fight locus that does
  not move (a mine), not a stale point.
- New finding C49: **advance-to-last-known-enemy-loc does not
  engage.** The target is stale by the time a 4-rat cluster walks
  10+ tiles to it. The fight problem's MASSING family is now
  CLOSED: parity gate (C46 — babies always retreat), moving
  centroid (C47 — never accumulates), stable rally at the king
  (C48 — mass never engages), advance to a stale loc (C49 —
  arrives at an empty tile). Do NOT re-try another rally/massing
  variant — the next fight lever, if any, is not massing.
- REVERTED bit-for-bit to the bossbot3-b backup (-b3s5 build);
  revert verified by exact reproduction (GST Small ab ends r331,
  king HP 600 @r150, cheese 717, loc [1,28], heard [5,20] —
  identical to the -b3s5 screen game). Item 2 proceeds on the
  clean baseline.
