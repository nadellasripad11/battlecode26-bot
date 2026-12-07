# Item 1 — Persistent stable rally (bossbot3 round 3, tag -b3s11)

## Baseline
Step-(b) close-out build (-b3s5): flee-early + threat-gated guard +
spawn-first every 4th round + return threshold 20. Backed up at
`~/workspace/battlecode26-scaffold-backups/bossbot3-b/`.
Screen -b3s5: 0–10, gate 10/10. Fight numbers (GST Small ab, to r331):
our bites 6 (all baby), GST 30; grabs us 5, GST 50.

## Why (C47, both halves now)
Round 2 closed the fight problem on both shapes tried:
- (i) rally-then-fight (-b3s7, 0–10): GST ab baby bites **1**.
  The rally FIRED but rallyFight almost never fired (0–1): the mass
  never reached 4 rats within 3 tiles.
- (ii) pair fight (-b3s8, 1–9): GST ab baby bites **2** (but the
  first bossbot3 win ever — benchbot Medium ab W r2000pts points).
- (c) local parity gate (-b3s6): baby bites **0** vs GST ab.
C47 (from -b3s7): the rally point must be a STABLE point, not a
moving average, for a mass to accumulate — AND the massing behaviour
must PERSIST across turns in which the rat loses the enemy sense, or
it never accumulates. The centroid moves every turn (each rat senses
a different subset) and the rally is EPISODIC (only while in
combat), so rats walk in circles and fight LESS than the baseline.
C47's second half (persistence) was still untested after round 2 —
this item tests BOTH halves at once, as briefed. Do NOT re-try a
parity threshold or a moving-average centroid — C47 closed those.

## Design — latched rally point + persistent RALLY behaviour
Two per-rat fields in G (no shared-array rally — C33, only kings
can write it; no S_RALLY, that would be the blob again):
- `rallyLoc` (null = not rallying), `rallySinceRound`,
  `rallyEnemyLoc` (last enemy loc seen while rallying, for the
  fight step), diagnostics `diagRallyTurns / diagRallyFightTurns /
  diagRallyLatch` in the [RAT3] print.

Hook: BabyRat.run(), new section 2.5 — after the state decision and
facing, BEFORE the combat check (section 3). The rally therefore
runs every turn once latched, whether or not the rat senses an
enemy this turn (C47 second half). The turn ends inside the rally
branch (no micro, no state behaviour) until the cluster forms.

LATCH (only when not rallying): sensedEnemies.length > 0 AND
teamDiff < 0 (outnumbered on the sensed + Presence + heard count
from updateTeamCounts, section 1) AND localMass < 4, where
localMass = 1 + sensed ally BABY_RATs within dist² <= 9 of me.
- rallyLoc = nearest ally king loc (G.nearestKingLoc() — the
  SHARED-array king position, so every rat that latches in the same
  window agrees on approximately the same tile) at latch time; if no
  king is known, the map centre. The tile is LATCHED: it does not
  move when the king moves or when the rat's sensed subset changes.
  Print [RALLY-INIT] (round, id, rallyLoc, localMass, teamDiff).
- Why the king loc and not a mine: the only SHARED stable anchor
  all rats can agree on is the king position (shared array); a
  "deepest mine" cannot be determined from shared data (no cheese
  amounts in the array) and the nearest-mine-to-me differs per rat,
  so no convergence. The guard cluster (3 rats) is already at the
  king — the rally point has a seed mass. The enemy comes to the
  king anyway (GST reaches it r43–50).

WHILE RALLYING (rallyLoc != null), every turn in order:
1. Cats override: if a cat is sensed within dist² <= 25, fall
   through to normal behaviour this turn (the cat flee at section
   4); rallyLoc stays latched — persistence is about losing the
   ENEMY sense, not about cats.
2. Re-latch on anchor drift: if the cluster has not formed and the
   nearest king is now > 12 tiles (dist² > 144) from rallyLoc,
   re-latch rallyLoc = the king's current loc and reset
   rallySinceRound (print [RALLY-RELATCH]). The king moves at most
   1/4 rounds (C42), so this fires rarely and only on big moves —
   the point stays stable between re-latches.
3. Cluster formed? localMass >= 4 (sensed ally babies within
   dist² <= 9 of me — the rats are all AT the rally point, so the
   self-centred count is the point-centred count): clear rallyLoc,
   diagRallyFightTurns++, and FIGHT — if an enemy is sensed or a
   fresh (<= 3 rounds) heard enemy loc exists, Micro.doMicro() and
   return; else hold (tryPickUp + faceFightDirection + return).
4. Timeout: roundNum - rallySinceRound >= 50: clear rallyLoc and
   resume normal behaviour this turn (fall through). Do NOT
   re-latch the same turn — the rat must re-trigger by sensing an
   enemy while outnumbered and unmassed.
5. Otherwise: Nav.goTo(rallyLoc); station transfer (the M95 block,
   refactored into a stationTransfer() helper called from both
   section 5 and here — a RETURN rat must not lose its cheese to
   the rally); tryPickUp (collect while massing, R1); opportunistic
   Micro.doAttack() if the action is ready; faceFightDirection;
   return. diagRallyTurns++.

Notes:
- The rally does NOT gate on parity and does NOT retreat: an
  outnumbered rat walks to the rally point instead of fighting
  alone (C46) and instead of retreating forever (the parity gate's
  failure). The fight starts only when the mass exists.
- Guard rats: a guard that latches rallies to the king loc, where
  it already is — the cluster forms immediately and the guard
  function is preserved. While rallying the guard branch (section
  6) is skipped, but the rat is AT the king, which is where a
  guard belongs.
- Bytecode: the rally branch is O(sensedAllies) distance checks
  plus one goTo — no worse than the old rally hook.

## Falsifier (§5(c), same as (c)/(i)/(ii)) — judge this FIRST, wins second
- Baby bites per game >= 20 vs GST Small (baseline 6), grabs >= 15
  (baseline 5). Measured with DebugActions on the GST Small ab
  replay (C37 counting rule: only actor!=target RatNap lines are
  true grabs); spot-check SPAARK Small ab the same way.
- Secondary (record, do not judge on): [RALLY-INIT] firings per
  game (did the latch open?), rallyFight firings (did clusters
  form?), wins per screen game, king HP @r150 (expect >= 500 to
  hold), trans@r100, babies@r100, net Small vs -b3s5 (2158).
- If the falsifier fails: revert bit-for-bit to the bossbot3-b
  backup and close item 1 with data. If baby bites stay < 12, the
  fight problem is still open — report it and move to item 2; do
  NOT burn the round re-trying gate/threshold/centroid variants.

## Screen
10 games, tag -b3s11: GST/SPAARK/sprint/usquals Small ab+ba,
finalsbot Large ab, benchbot Medium ab. M24 gate on every replay.
If the falsifier passes with a real screen win profile -> Small
validation set (18), then a full 100-game set. If it fails ->
revert to the bossbot3-b backup.

## Deliberate non-goals
- No parity threshold anywhere in the item (C46 closed the shape).
- No centroid, no moving average (C47 closed it).
- No formation (item 2) and no points leg.

## Verdict — item 1 FAILS, REVERTED bit-for-bit
Screen -b3s11: 0–10, gate 10/10 PASS. GST 323/295, SPAARK 229/245,
sprint 293/327, usquals 254/314; finalsbot Large ab L r435,
benchbot Medium ab L r1620. Net Small 2280 (+122 vs -b3s5 2158 —
survival up, fight output DOWN, same shape as (i)/(ii)).
- Falsifier FAILS DECISIVELY: GST Small ab baby bites **4** (bar
  >= 20, baseline 6), true grabs **4** (bar >= 15, baseline 5);
  GST bites 38, grabs 45. SPAARK Small ab spot-check: baby bites
  14, grabs 14 — also below the bar (king bites 13 there).
- Mechanism: BOTH halves of C47 fired. The latch OPENED (240
  [RALLY-INIT] lines across 10 games; 17 in GST ab alone, from
  r15, rally=[1,28] the king loc, mass=1, diff=-1) and the rally
  PERSISTED (a sampled rat shows rally=50 turns — the timeout
  bound; rallyFight fired in 6 sampled [RAT3] lines). The cluster
  DID form at the rally point. But bites went DOWN (4 vs 6): the
  massing behaviour withholds fights that would have landed, same
  failure mode as (i) and (ii).
- Why: the rally point is the KING's latched location [1,28] — the
  corner. Rats walk to the corner and sit there; the cluster forms
  but the ENEMY does not come to the corner until r250+ (king HP
  600 @r150 AND @r200 in GST ab — never even touched). On cluster
  formation with no enemy sensed/heard, the rat HOLDS
  (tryPickUp + face) — the stored rallyEnemyLoc is never used to
  advance. The mass never engages because engagement requires the
  enemy to come to the rally point, and the field fight is lost
  meanwhile by the rats that left it.
- New finding C48: **a rally point at the king accumulates a mass
  that never engages.** The enemy comes to the king only at r250+,
  so the mass sits idle while the field fight is lost. A mass that
  forms must ADVANCE toward the last known enemy location
  (rallyEnemyLoc was stored and never used), or the rally point
  must be AT the fight, not at the king. This also explains why
  the blob's S_RALLY at the mine worked better as a fight locus —
  the mine IS where the fight is. The advance-on-formation shape
  is NOT built here (it is a new item, not a tweak of this one).
- Secondary: king HP @r150 holds 600/600 in GST ab, SPAARK ab,
  GST ba (the step-(b) pass holds). Only 1 [RALLY-RELATCH] in 10
  games (finalsbot) — the anchor-drift rule is nearly dormant, as
  designed (C42).
- REVERTED bit-for-bit to the bossbot3-b backup (-b3s5 build);
  revert verified by exact reproduction (GST Small ab ends r331,
  king HP 600 @r150, cheese 717, loc [1,28], heard [5,20] —
  identical to the -b3s5 screen game). Item 2 proceeds on the
  clean baseline.
