# M45 — BUILD_KING rats fight when the enemy is at the form — design

## The gap (measured, M38 failure shape, miner round 7)
- Lecture Small ab (M38 build): our king was BITTEN to death (HP 600 →
  550 r150 → 500 r200 → 220 r275 → dead r424) by just 2 lecture rats
  while 10–17 babies stood nearby (babies25 = 10–17) but never engaged.
  The king was NOT starving (bank 1307–1922 throughout).
- Root cause found in code (`BabyRat.run`, step 3):
  ```java
  boolean assembling = G.state == G.BUILD_KING && G.formLoc != null &&
      G.myLoc.distanceSquaredTo(G.formLoc) <= 18;
  int microRange = assembling ? 2 : (foraging ? 20 : 9);
  ```
  Assembling rats enter micro ONLY when an enemy is within dist² ≤ 2
  (ADJACENT to the rat). An enemy 2–3 tiles away — biting the king,
  standing next to the form — does not trigger micro, so the rat walks
  past the fight to its form slot while the king dies. `runBuildKing()`
  compounds it: a rat within dist² ≤ 2 of the formLoc just `return`s
  (stands still) instead of fighting.
- The comment's intent ("only fight when an enemy is adjacent... or the
  ring never fills") is real: rats that stop to fight may never reach
  the form. But the M38 evidence says the ring doesn't fill anyway
  (form churns, ~55% re-pin) AND the king dies while rats stand by.
  The trade is backwards: a live king with a slow form beats a dead
  king with a full ring.

## What M45 builds (one condition, no state change)
- In `BabyRat.run`, step 3: keep microRange 2 for assembling rats
  EXCEPT when the enemy is already AT the assembly — i.e. the nearest
  enemy is within dist² ≤ 81 (9 tiles) of the formLoc (or of the
  nearest allied king if formLoc is null). In that case microRange = 9
  (same as a normal rat):
  ```java
  boolean enemyAtForm = G.nearestEnemy != null && G.formLoc != null &&
      G.nearestEnemy.location.distanceSquaredTo(G.formLoc) <= 81;
  int microRange = assembling ? (enemyAtForm ? 9 : 2) : (foraging ? 20 : 9);
  ```
- Nothing else changes: when no enemy is at the form, assembling rats
  still walk straight to their slots (ring-filling preserved); when the
  enemy IS at the form, the rats already there fight instead of watching.
- Also consider (same test, only if the first change is inert):
  `runBuildKing()`'s `distanceSquaredTo(formLoc) <= 2 → return` should
  fall through to micro when an enemy is within 9 of the form — the
  step-3 change may already cover it (micro runs before the state
  switch), so test step-3 alone first.

## Test (tag -m45)
- Screen: lectureplayer Small ab (the exact M38 failure game — the king
  must NOT die to 2 rats while 10+ babies watch) + GST Medium ab+ba
  (does the trade window change?) + SPAARK Small ab.
  Baselines (M32): lecture Small ab r754 WIN; GST Medium r278/r285;
  SPAARK Small r129.
- Metrics: king HP trajectory in the lecture game (must stay 600 — the
  2 lecture rats must die to the babies), babies@r150 + death round
  on the GST/SPAARK games.
- Pass bar: lecture Small ab king survives with HP ≥ 500 at r200 AND
  no GST/SPAARK regression beyond −25 rounds on any game. Else revert.
- Expected value: +1–2 (the lecture-Small shape generalizes: every
  game where the king dies with babies nearby is a candidate flip).
  Ranked #2 — it fixes a PROVEN kill shape with a 3-line change.
