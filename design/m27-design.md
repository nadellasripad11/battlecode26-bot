# M27 design (BRCatMicro seek-and-attack port) — to build after the M32 100-game set lands
# Source: opponents/gst/.../BRCatMicro.java (read 22:15 EST) + IDEAS.md task 4 + M27 section.
# Own code only; no verbatim pasting. Target: +100 cat damage flips 3Mice ZeroDay ba (48-52 -> 53-47).
# Test: 3Mice ZeroDay both sides (points via points.sh) + SPAARK Medium. Measure our cat damage + points.

## Why cat damage is 0 today (diagnosis)
- BabyRat.run step 3: catInMicro (cat within 17) pulls the rat into Micro.doMicro (RAT micro,
  M30 cascade) which AVOIDS cats (safe tier 1 cat-path, tier 4 within-3). The rat positions AWAY.
- Step 4: cats within 25 are FLED from (r<1900) when no enemy within 25.
- G.CAT state exists but only at r>=1700 (StateUpdater), and runCat() is unreachable before that
  because step 3 hijacks CAT rats into rat-micro once the cat is within 17.
- So a rat approaches a cat via runCat, then at dist 17 rat-micro takes over and moves it away.
  Net cat damage ~0 in long Meow/ZeroDay games.

## Changes
1. StateUpdater.decide() CAT branch — replace the r1700-only entry:
   if (G.nearestCat != null && G.roundNum >= 300 && raw == 0 &&
       (G.nearestEnemy == null || G.nearestEnemyDist > 625)) return G.CAT;
   - r>=300 gate protects the early economy/clash (cat-hunting is a mid/late points play;
     1700 rounds r300-2000 is plenty for +100). raw==0: carriers deliver, don't hunt.
     Enemy >25 away: the fight is not decisive. SOS/DEFEND, BUILD_KING, ATTACK, RETURN all
     outrank CAT (they return earlier), so guards are already enforced by priority order.
2. BabyRat.run step 3 — CAT rats must NOT enter rat micro on catInMicro:
   boolean catInMicro = ... && G.state != G.CAT;
   (An enemy in micro still routes a CAT rat to rat micro — the fight outranks the hunt.)
3. BabyRat.run step 4 (cat flee) — exclude CAT rats:
   if (!assembling && G.state != G.CAT && G.nearestCat != null && ...) { flee }
4. BabyRat.run M7 recall (r1500+) — add G.nearestCat == null so cat-hunting rats aren't recalled.
5. runCat() rewrite (the BRCatMicro port, own code):
   - If no cat sensed -> EXPLORE.
   - Action: attack any adjacent cat FIRST (canAttack). Then, if coop and cheese>150 and cat
     within 8 and catTraps<10, place a cat trap toward the cat (verify canPlaceCatTrap API).
   - Movement: if nearestCatDist > 16 -> Nav.goTo(catLoc) (approach, GST's attemptMove).
     Else -> Micro.doCatMicroMove() (the betterCatMicro cascade below). After moving, if action
     still ready, attack an adjacent cat again.
6. Micro.doCatMicroMove() + CatTile (new, in Micro.java):
   Per-tile fields from sensed cats/enemies/allies: passable, inCatVision (tile within 17 of cat
   in 180-degree cone of cat dir — use MapLocation.isWithinDistanceSquared(loc,17,dir,180,true)),
   inCatPath (Micro.inCatPath), canAttackCat (tile adjacent to a sensed cat), canRatnap (adj
   enemy HP<ours or not facing), canTrapCat (tile within 8 of a cat), canBeRatnapped (facing
   enemy HP>ours), enemyDPS (count of facing enemies), isCatTrap (senseMapInfo == CAT_TRAP),
   minCatDist2 (min dist^2 to any sensed cat).
   Cascade betterCatMicro(contender vs incumbent), contender replaces only on STRICT win
   (stay-put on ties — deterministic, unlike GST's random tiebreak):
     (1) not in cat vision; (2) not in cat path;
     (3) if actionReady: canAttackCat > canRatnap > canTrapCat;
         else (action NOT ready): prefer tiles that CANNOT attack the cat (adjacent with no
         action = free cat bite on us, no payoff);
     (4) not ratnappable; (5) lower enemyDPS; (6) on a cat trap; (7) closer to cat;
     (8) tie -> stay.
   Execute like doMicroInner's move (turn if needed, then move). Reuse Micro.facesLoc,
   facingAway, inCatPath helpers.
   NOTE: rescue mode (distressed king + cats: dirt on cat actionable tiles, ratnap-to-feed)
   is NOT in v1 — measure the basic seek-and-attack first.

## APIs to verify when building
- rc.canPlaceCatTrap(loc) / placeCatTrap(loc) — check RobotController (RatKing places cat
  traps; confirm the baby-rat call exists).
- MapLocation.isWithinDistanceSquared(MapLocation, int, Direction, int, boolean) — for
  inCatVision (180-degree cone). Verify signature via javap.
- G.rc.isCooperation() / getNumberCatTraps() — already used by RatKing; confirm on baby rats.

## Risks
- Income cost: CAT rats stop foraging (r300+). Bounded by the entry condition (no enemy
  within 25, not carrying) + the r300 gate. The 100-game set after M27 measures the net.
- Rats dying to cats: the cascade avoids cat vision/path and only sits adjacent when it can
  attack; a rat that mispositions still risks a cat bite. Acceptable — points math favors it.
