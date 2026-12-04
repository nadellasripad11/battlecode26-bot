# M39 — Late-only cat (M27 mechanics, r1500+ entry)

## Why
M27's full cat-micro port regressed the set 27->23 because its r300 CAT
entry pulled rats off economy/defense in games won by survival. The
design note already named the fix: gate the same CAT entry at r1500+
instead of r300. By r1500 only games already reaching the points phase
are affected (3Mice ZeroDay, benchbot ZeroDay/Meow, finals Meow) — the
-4 games never reach r1500, so the cost should vanish while the +3200
cat damage (M27 screen: 3Mice ZeroDay cat 3380v670 / 3210v740) is kept
where it flips points games.

## Rule (M27's 6 edits, one change: the entry gate r300 -> r1500)
1. `StateUpdater.decide()` CAT branch: `nearestCat != null && round >=
   1500 && raw == 0 && (nearestEnemy == null || nearestEnemyDist > 625)`.
   Carriers deliver, don't hunt; the fight outranks the hunt.
2. `BabyRat.run` step 3: CAT rats skip rat-micro on catInMicro (rat
   micro avoids cats — it would pull hunters away).
3. `BabyRat.run` step 4: CAT rats skip the cat-flee.
4. M7 recall (r1500+): add `nearestCat == null` so hunting rats aren't
   recalled home.
5. `runCat()` rewritten (BRCatMicro port, own code — design/m27-runcat.java):
   bite adjacent cat, cat-trap toward cat (coop, cheese>150, cat within
   8, <10 traps), Nav.goTo far / doCatMicroMove near, bite again.
6. `Micro.doCatMicroMove()` + CatTile cascade (design/m27-catmicro.java):
   vision -> path -> attack/ratnap/trap -> not ratnappable -> lower DPS
   -> cat trap -> closer -> stay on tie.

## Test
Fast screen: 3Mice ZeroDay both sides (M32 already won both r2000 on
points — look for MARGIN via points.sh, not wins) + finalsbot Meow both
sides. Success: our cat damage up vs M32 on the same matchups with no
new king-death losses. Falsify: any game M32 won now loses by king death
before r1500 -> the entry still leaks; revert.
