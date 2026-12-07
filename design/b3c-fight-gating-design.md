# Step (c) — Fight gating: local parity

## Baseline
Step (b) close-out build (-b3s5): flee-early + threat-gated guard +
spawn-first every 4th round. Backed up at
`~/workspace/battlecode26-scaffold-backups/bossbot3-b/`.
Screen -b3s5: 0–10, gate 10/10. Falsifier PASSED (king HP 600/600
@r150 GST+SPAARK Small ab). Costs: ab-side trans still 0 @r100,
net Small 2158 (−340 vs the always-on guard).

## Baseline fight numbers (-b3s5 build, GST Small ab, game to r331)
DebugActions + Python recount (C37 counting rule: only
actor!=target RatNap lines are true grabs):
- Our RatAttacks: 6 (ALL baby — the king lands 0; it flees and never
  fights). GST: 30 (all baby).
- True grabs: us 5, GST 50.
So the gap is unchanged from the blob: baby bites 6 vs ~30–62, grabs
5 vs ~41–50. Our rats die 1v2/1v3 in the field (M73) because they
fight whenever they sense an enemy, regardless of local numbers —
and C37 says sensing without parity triggers retreat, which in the
blob meant the rats fled and never fought. The difference here: the
retreat goes TOWARD the ally cluster (regroup and re-engage with
parity), not away from the fight.

## Design
Local parity gate in BabyRat.run(), in the combat check (section 3),
before Micro.doMicro():
- Count in micro radius (dist² <= 25, 5 tiles): localEnemies =
  sensed enemies in radius + 1 if a fresh (<=3 rounds) heard enemy
  loc is in radius; localAllies = sensed ally babies in radius.
  Parity = localAllies + 1 (self) >= localEnemies.
- If parity: Micro.doMicro() as before (fight).
- If NOT parity: retreat toward the nearest ally cluster — the
  centroid of sensed ally babies (G.armyCentroid), falling back to
  the king — via Nav.goTo, then tryPickUp, then faceFightDirection.
  The turn ends there (same as the micro branch).
- Cats do NOT gate the fight: shouldEnterCombat on cats alone has
  localEnemies = 0, so parity is trivially true and micro runs
  (cat handling inside Micro).
- Guards are NOT exempt: a guard outnumbered at the king retreats
  toward the cluster, which is the king's neighbourhood itself —
  it shuffles, it does not abandon the king.
- No change to Micro's scoring, no change to the bite order, no
  change to the guard/flee/spawn. One gate, one behaviour.

## Falsifier (§5(c)) — judge this FIRST, wins second
- Baby bites per game >= 20 vs GST Small (baseline 6), grabs >= 15
  (baseline 5). Measured with DebugActions on the GST Small ab
  replay (RatAttack by actor team, baby only; RatNap actor!=target).
  Also spot-check SPAARK Small ab the same way.
- Secondary (record, do not judge on): wins per screen game, king
  HP @r150 (expect >= 500 to hold), trans@r100 (expect the ab-side
  0 to lift as the army survives), babies@r100.
- If the falsifier fails: revert bit-for-bit to the bossbot3-b
  backup (the -b3s5 build) and close step (c) with data. In
  particular: if bites FALL (rats retreat and never re-engage), the
  gate is the wrong shape and the step dies — do not "tune" the
  threshold in the same step; a parity threshold is the design.

## Screen
10 games, tag -b3s6: GST/SPAARK/sprint/usquals Small ab+ba,
finalsbot Large ab, benchbot Medium ab. M24 gate on every replay.
If the falsifier passes with a real screen win profile -> Small
validation set (18), then a full 100-game set. If it fails ->
revert to the bossbot3-b backup.

## Deliberate non-goals
- No micro rescoring (food's heuristic stays as-is).
- No bite-before-ratnap flip (a grab is worth more than a bite;
  closed in round 5 with data).
- No formation (step (d)) and no points leg (step (e)).

## Verdict — step (c) FAILS, REVERTED bit-for-bit
Screen -b3s6: 0–10, gate 10/10 PASS.
- GST Small ab (game to r78 — king dead r78, before r150): our
  RatAttacks 9, ALL by the KING (baby 0); true grabs us 0 (GST 27).
  Baby bites 0 vs bar >= 20, grabs 0 vs bar >= 15. DECISIVE FAIL.
- SPAARK Small ab (to r223): our RatAttacks 18 total, true grabs 14
  — near the bar on totals, but the GST leg (the falsifier's primary
  game) is 0/0.
- Net Small 2051 (−107 vs -b3s5). GST ab r78 is the catastrophe:
  the king at full HP @r50 (fled to [1,28], heard=[3,24]) dies r78
  — GST's mass walks straight to it while our babies retreat.
- Mechanism (C46): the parity gate is the WRONG SHAPE. GST's mass
  always outnumbers a dispersed baby locally, so babies ALWAYS
  retreat — they never fight, never bite, never grab. The "regroup
  and re-engage with parity" never happens because the cluster never
  reaches parity against a 16–20 mass when every rat that would join
  the fight retreats instead. This is C37 in a new form: sensing
  without parity triggers retreat, and the retreat PREVENTS parity
  from ever forming. The king fights alone (9 bites) and dies.
  Per this doc's own failure clause, the step dies — no threshold
  tuning in the same step. REVERTED bit-for-bit to the bossbot3-b
  backup (-b3s5 build); revert verified by exact reproduction
  (GST Small ab ends r331, king HP 600 @r150, cheese 717, loc
  [1,28], heard [5,20] — identical to the -b3s5 screen game).
- Side effects (recorded, not judged on): benchbot Medium ab went
  to r1524 (longest bossbot3 game yet — the gate makes rats avoid
  losing fights, so games last longer vs weak bots); finalsbot
  Large ab r472 (best yet); sprint ab r338 (best yet). Survival
  time is up, fight output is zero — the gate trades the fight for
  the clock.

## Steps (d) and (e) — NOT BUILT (queue exhausted)
- (d) formation is precondition-blocked: the brief requires (a)–(c)
  to hold, and (c) just failed. Independently, C43 applies to
  bossbot3 too: food's bank trigger is 1500 @r100 and our bank peaks
  ~1300–2000 @r50 then collapses to 47–337 @r100 — the gate never
  overlaps, so a baby-initiated formation would be a no-op in the
  E6/E7/S25 class. Not built.
- (e) points leg is precondition-blocked: it gates on survival to
  r1000 with bank > 1000, and vs winners our king dies r227–447
  (J2's premise holds for bossbot3). Not built.
- The step queue (a)–(e) is therefore EXHAUSTED: (a) partial pass,
  (b) pass, (c) fail + reverted, (d)/(e) closed by their
  preconditions. No set exists for bossbot3 (0 wins in 60 screen
  games). Current build = -b3s5 (bossbot3-b backup).
