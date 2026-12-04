# M42 — flee-spawn blocker rat (GST RKFlee) — design

## What GST actually does (verified in opponents/gst/src/Version41/RatKingBehaviors/RKFlee.java)
- `inDistress` = ANY enemy baby rat sensed OR any cat within cat vision —
  extremely aggressive: a single enemy rat flips the king to flee mode.
- `RKFlee.execute()` order: (1) cat seen this round: move away, squeak
  NearbyCat, if action ready and NO enemy: place DIRT toward the cat.
  (2) enemy: if action ready: dist ≤ 8 → attack lowest-HP enemy in range 8;
  else trap 1–2 tiles AHEAD of the enemy's facing dir (cheese ≥ 100).
  Presence squeak. Move away. (3) `attemptMoveAway`: if action ready and
  cheese > 100, MINE dirt in the escape direction first, then move opposite.
- Spawn-while-fleeing (fires after either branch): if
  `numAllies − numEnemies < 4` OR (`nearestCat != null` AND `numAllies < 2`)
  OR (`ratCost ≤ 36/40` AND `cheese ≥ 80`): build a rat at the ADJACENT
  tile whose direction is CLOSEST to the distress direction
  (`directionalDistance`: 0 same, 1 ±45°, 2 ±90°, 3 ±135°, 4 opposite).
  Only if `canBuildRat` (cheese ≥ ratCost is the real floor).
  Constants: `RAT_COST_THRESHOLD` = 36 (map ≤ 23×23) / 40;
  `BUILD_ANYTHING_THRESHOLD` = 80.

## What our king does now (the gap)
- Kite branch fires only when an enemy is within dist² ≤ 18 (~4 tiles) —
  by then the king has ~150 HP and dies in ~3 rounds. No spawn in the
  cat-flee branch at all. Normal `trySpawn()` is gated by the M2 tier
  target (army ≥ 16 → return) and the reserve (cheese − cost < 150 →
  return), so under distress with a full army the king spawns NOTHING.
- The M42 delta is therefore NOT the tile (we already spawn 2-out toward
  the enemy) — it is the BYPASS: under distress + outnumbered, spawn an
  adjacent blocker rat EVEN WHEN the M2 target / reserve would block a
  normal spawn. One spawn per turn still (same action as trySpawn).

## What M42 builds (one spawn site, tile + bypass only)
- New `RatKing.fleeSpawn()`, called at the TOP of `trySpawn()`; if it
  spawns, `trySpawn()` returns (blocker replaces the normal spawn).
- Threat = nearest enemy if sensed, else nearest cat; fires only when the
  threat is within dist² ≤ 225 (15 tiles).
- Fire condition (GST verbatim, sensed counts): `allies − enemies < 4`
  OR (`catNear` AND `allies < 2`) OR (`cost ≤ 36/40` AND `cheese ≥ 80`).
- Tile: among the 8 ADJACENT tiles, the buildable one whose direction is
  closest to the distress direction (directionalDistance 0–4).
- NOT ported in this test: dirt-mining while fleeing (our king rarely
  holds dirt; uncertain payoff — follow-up if the spawn shows signal).
- NOT changed: the M32 anchor (mass ≥ 2 → centroid) and the kite branch —
  fleeSpawn only changes WHICH rat spawns, not where the king moves.
- **v1 placement BUG (found by the screen):** v1 called fleeSpawn() inside
  trySpawn(), which only runs when `!acted` — the king had always bitten
  or trapped by then, so the branch was INERT (all 4 screen games
  reproduced M32's rounds EXACTLY: GST 278/285, SPAARK Small 129/140).
  **v2** calls fleeSpawn() FIRST in run(), before the bite/trap logic, so
  the blocker spends the action instead of the bite.

## Verdict (2026-12-04 ~07:15 EST) — NOT THE LEVER, REVERTED
- v1 (inside trySpawn, gated by !acted): INERT — all 4 screen games
  reproduced M32 exactly (GST 278/285, SPAARK Small 129/140).
- v2 (fires FIRST in run(), before bite/trap): fires 33× in the SPAARK
  Small debug game (r96–r128, fire=true every time) — and the game STILL
  ends r129, exactly like M32. The debug shows why: the threat is invisible
  until r96 (enemyD 999→4), the army is already dead by then (cost 20→10,
  allies 7→0 by r110), and by r110 the king is surrounded (allies=0,
  enemies 3–4 adjacent — no buildable tile at all). One blocker rat/turn
  cannot save a lone king against a mass, and on Medium it doesn't move
  the r125 clash (16→8) either. The mechanism is real but too little, too
  late: it fires only when the king is already doomed. The Small failure
  is warning + army position, not a missing blocker. All M42 code reverted
  (0 refs); the VM also wiped /usr/lib/jvm a 3rd time mid-debug (restored
  from ~/workspace/tools/jdk-21, watcher alive).
