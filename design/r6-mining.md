# Round 6 mining pass (2026-12-06 ~16:30 EST) — GST Version41, SPAARK, food

Read firsthand from the clones on disk (opponents/). Own code throughout;
mechanisms/numbers cited are re-implemented, never pasted.

## GST Version41 (opponents/gst/src/Version41/) — the opponent we play

### Already ported (do NOT re-test)
- Spawn cost gate: cheese >= 80 AND (ratCost <= 36/40 OR distress OR
  cheese >= 2000 after r100 OR cheese >= 667 after r1900), even rounds
  (RKHeadquarter.java). Reserve 60/150 is ours.
- Return 20/100 + taxi (BRScavengeRatPickup.java). Facing discipline,
  Presence squeaks, lexicographic micro cascade, distress/SOS + avg
  enemy, economic formation gate (ratCost > 36*1.8), king attacks every
  turn + picks up cheese every turn (RatKing.java runRatKing).
- BRRush/BRLure are DEAD CODE in GST itself (commented out / empty
  execute) — never ported because there is nothing to port.
- BRHunt uses SymmetryManager.getTarget (symmetry-based king hunting) —
  C31/C33 closed, never.

### NEVER ported — the round-6 queue
1. **H-A spawn load-balancing (RKHeadquarter.getBestDir + doDirs +
   addCenterBias + getMineBias).** Direction score =
   (distance-to-edge in that direction + centre bias) /
   (spawnCount[dir]+1); after r150, mine bias +10 toward each known
   mine's direction, +5 to its neighbours. Newborns spread around the
   king in ALL directions, load-balanced — GST's king is never boxed in
   by its own spawns. Ours: a single preference cone (rally -> enemy ->
   mine -> centre) tried in fixed rotation order, so newborns cluster
   toward the rally/enemy — between the king and the fight. SCREEN 39.
2. **H-B king mobility (RKHeadquarter movement + SimpleRKStateUpdater).**
   GST's king moves toward closestCheeseMine EVERY turn (else the
   centre) unless inDistress — and inDistress is the king's OWN vision
   (enemy/cat sensed, ~5 tiles). Ours: P1 advances to the rally only
   when "safe" (no enemy/cat within 16 tiles, dist²<=256) and anchors
   within 3 tiles once there; when threatened-but-not-adjacent it holds
   still. GST's king keeps harvesting with enemies 6-15 tiles away
   while its army defends; ours freezes. SCREEN 40.
3. **H-D gated flee-spawn (RKFlee).** While fleeing, GST builds toward
   the distress direction when allies-enemies < 4 OR (cat AND allies <
   2) OR (cost <= threshold AND cheese >= 80). Our screen-1 killed the
   UNCONDITIONAL kite spawn (bank bled, newborns died alone); the
   gated version (outnumbered + deep bank) is untested. SCREEN 42.
4. **Cat play (BRCatMicro.java, 596 lines; ATTACK_CAT_ROUND=1700).**
   GST attacks cats after r1700 for the points leg. Small games end by
   r300 — not a Small lever. DEFERRED (points-max endgame only).
5. **Explore-away dispersion (BRExplore.java).** Rats explore AWAY from
   the father king, outward-biased; after r75 with symmetry, 70% pick
   a mine in the explore direction. This is GST's dispersed economy.
   S23 (opening foragers) and S4 (split blob) died on nearby shapes.
   NOT queued — the blob is the architecture; dispersion is its
   opposite, already falsified twice in adjacent forms.
6. **unsafeMines (RatKing.java updateInfo).** A mine becomes unsafe if
   the king is distressed within 25 of it, or another king sits on it;
   reset every 75 rounds; closestCheeseMine excludes unsafe mines.
   Our rally pick has a threat filter but no unsafe-mine memory. Small
   mechanism, no queue slot yet — candidate if H-A/H-B/H-D all die.

### GST constants (BabyRat.java)
RETURN_CHEESE_THRESHOLD=20, ABSOLUTE_RETURN_CHEESE_THRESHOLD=100,
RAT_KING_FORMATION_THRESHOLD=150, ANSWER_DISTRESS_DIST_THRESHOLD=25,
ATTACK_CAT_ROUND=1700. RatKing.java: RAT_BUILD_THRESHOLD =
0.002*area+6.2, RAT_COST_THRESHOLD 36/40, CONTINUE_BUILD_CHEESE 2000,
BUILD_ANYTHING 80, LEAVE_CORNER_ROUND 0.016*area+23.6 (~38 Small),
SPAM_BOTS_FRENZY_ROUND 1900, maxRatKings 2 (area<=2500) / 3.

## SPAARK (opponents/spaark/src/SPAARK/)
- Sustain.java: rolling 100-round average rat cost, init 30,
  average = total/50. Respawn trigger is the cost DROP (M18). Closed
  without rebuild (M18/M41: bank-empty data — the gate is not the
  constraint, the cheese is). Role switching (scout->attacker on
  contact, defender when king threatened) is already our decide()
  shape (contact -> FIGHT, SOS -> DEFEND/FIGHT). No new lead.

## food (opponents/food/)
- Bot source is NOT in the clone on disk (src/ holds only
  benchbot/examplefuncsplayer/finalsbot/rushbot/sprint1bot/sprint2bot/
  usqualsbot + the postmortem PDF). Spawn tiers 16/22/32/42 were M2
  on the old base; the rewrite uses GST's cost gate instead. No new
  lead from food source on disk.

## C41 root-cause note (from the code, not a probe)
Station offsets (G.java init): {{0,0},{2,0},{-2,0},{0,2},{0,-2},
{2,2},{-2,-2},{2,-2}} — a radius-2 disc around the anchor (the mine).
P1 anchors the king ON the mine (within 3 tiles). The king therefore
sits INSIDE its own station disc: its 8 adjacent tiles are station
tiles. Spawn direction (H-A) does not fix that — the stations do.
The geometry fix is H-C (screen 41): king anchors 3 tiles BEHIND the
rally mine toward its start corner, so the blob sits between the king
and the enemy and the king's adjacent tiles are free to kite through.
Station transfer still fires (dist²<=9 at 3 tiles).

## Round-6 queue
- Screen 39 (H-A): GST spawn load-balancing. design/h-a-spawn-spread-design.md
- Screen 40 (H-B): GST king mobility (distress-only move gate). design/h-b-king-mobility-design.md
- Screen 41 (H-C): king-behind-blob geometry. design/h-c-king-behind-blob-design.md
- Screen 42 (H-D): gated flee-spawn. design/h-d-flee-spawn-design.md
- Deferred: points-max endgame (cat leg r1700+; needs a Medium/Large
  bar — the current pass bar requires Small improvement, which
  points-max cannot give on games ending by r300).
