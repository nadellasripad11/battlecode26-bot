# Screen 44 — J2: points-max endgame (Medium/Large-only variant)

## Engine facts (verified firsthand this round)
- `teamCatDamage` = **damage YOUR team deals TO cats**
  (`TeamInfo.damageToCats` / `addDamageToCats`, javap of
  `battlecode.world.TeamInfo` in lib/battlecode26-java-1.2.6.jar).
  The cat leg is farmed by rats BITING cats and by CAT TRAPS
  damaging cats — not by cats damaging rats. Miner round 17's "cats
  are dead as a combat lever" (0 pounces in 1,313 rounds) does NOT
  apply to the points leg: the M32 set's 3Mice ZeroDay points wins
  were ~95% cat damage (1330v100).
- GST farms it after r1700 (`DefectBRStateUpdater`: rats near cats
  switch to `BRCatMicro` when `rc.isCooperation() || round >
  ATTACK_CAT_ROUND`; `BRCatMicro` bites adjacent cats via
  `attemptAttackCat` and places cat traps in the cat's path via
  `attemptCatTrap`). GST also SHARES cat locations
  (`NearbyCatSqueakInfo`) so rats converge on heard cats.
- Our bot ALREADY has the r1700 CAT entry (`StateUpdater.decide`
  step 6: `nearestCat != null && round >= 1700 -> CAT`), `runCat()`,
  cat attacks in `Micro.doAttack`, and stops fleeing cats after
  r1900. What it LACKS: (a) cat-location sharing (a rat only hunts
  a cat it personally senses — 5-tile vision); (b) cat-trap
  placement by babies (only the king places cat traps, and only in
  cooperation); (c) the entry is r1700 and sits below RETURN, so in
  live games the SOS/FIGHT/RETURN states starve it.

## Mechanism (all in bossbot2, own code)
1. **Cat-location sharing (J2a).** New squeak type SQ_CAT = 7.
   When a rat senses a cat and round >= 1500, it squeaks the cat's
   location (new `Comms.squeakCat` + `Micro.heardCatLoc` /
   `heardCatRound`, mirroring heardEnemyLoc). `Comms.listen()`
   folds SQ_CAT into the heard-cat slot. Cost: cats hear squeaks
   and hunt the source (Micro line 105) — the squeaker becomes
   bait; accepted, because the converging blob bites/traps the cat.
2. **Earlier CAT entry (J2b).** `decide()` step 6 becomes:
   `round >= 1500 && (nearestCat != null || (heardCatLoc fresh
   <= 2 rounds)) -> CAT`. Priority UNCHANGED (below FIGHT/RETURN/
   FORM): a loaded rat still banks its cheese (cheese leg 0.2);
   unloaded rats hunt cats (cat leg 0.3 backstab). `runCat()` targets
   the sensed cat, else the fresh heard-cat location; on arrival
   (dist <= 8) it runs micro (which bites cats). New: when a cat is
   sensed within 9 tiles and cat traps remain (< 10) and cheese >
   150, `runCat()` places a CAT TRAP on the cat's forward tiles
   (forward / forward-left / forward-right, first placeable) — GST's
   `attemptCatTrap` shape, own code.
3. **King cat traps in backstab after r1500 (J2c).** The king's
   cat-trap branch (`RatKing.run`) is cooperation-gated; allow it in
   backstab too when round >= 1500 (cat within 25, cheese > 150,
   max 10 traps). The king is bait cats already hunt; trapping them
   farms the leg at the fort.
4. **Flee rule.** Step-4 cat flee keeps its r1900 stop for
   non-hunters, but does NOT fire when `G.state == G.CAT` (a hunter
   closes with the cat from r1500 instead of fleeing it).
5. UNCHANGED: formation gates (a 2nd king would show up in the
   kings leg, but it is a separate variable — NOT touched in J2);
   the FIGHT/RETURN priority order; the r1700-vs-r1500 entry is the
   only timing change.

## Why it might matter
- Backstab weights (C26, engine-verified — combat games): 0.3 cat
  / 0.5 kings / 0.2 cheese. On Medium/Large our games reach r2000
  on points (benchbot W r2000pts) or die late (r800–1500) — the cat
  leg is 30% of the decision and we currently farm ~0 of it (our
  rats never converge on cats; only the king traps, only in coop).
- GST's endgame IS points farming (BRCatMicro, 596 lines). Our
  only points wins came from cat damage. The leg is there; we just
  don't play it.

## Falsifier — OWN BAR (Medium/Large only, never mixed into
## Small-first numbers; NO full 100-game set)
Baseline: the same 10 games on clean s14 (deterministic re-runs),
gated (M24) + PointsDump --csv. J2: the same 10 games. Compare
BACKSTAB points margins (ours − theirs) per game + wins.
PASS iff: mean backstab margin improves by >= 10 points vs baseline
AND no Medium/Large win is lost vs s14 (s14's wins among these 10:
benchbot Medium ab — it must still win; flipping a loss to a win
is a bonus). Mechanism check: cat-leg share
(catA/(catA+catB)) must rise vs baseline (if margins improve
without the cat leg moving, the improvement is not J2's).
Screen (10 games, tag -b2s44): GST Medium ab+ba, SPAARK Medium
ab+ba, sprint2bot Large ab+ba, usqualsbot Large ab+ba, finalsbot
Large ab, benchbot Medium ab. Baseline tag -j2base, same 10.

## Risks
- Converging on cats may feed rats to the enemy mass (cats roam
  toward the fight; the CAT state runs below FIGHT, but a rat in
  CAT state walks toward a heard cat that may be next to GST's
  army). Watch the kings leg / death rounds in the J2 games: if
  kings die EARLIER than baseline on average, the convergence is
  feeding the enemy and J2 closes.
- Cat traps cost 20 cheese each (king branch) / babies' traps cost
  cheese too — if the bank is thin the traps starve spawns. Watch
  trans/babies at r1000+ via CurveDump if margins move the wrong way.
- The squeak-bait cost: the squeaking rat attracts the cat. If cat
  damage to OUR rats (pounces) spikes, the kings/cheese legs pay
  for the cat leg. Watch babiesA at r2000 vs baseline.

## Verdict
CLOSED WITH DATA — NOT BUILT, baseline falsified the premise (Dec 6 ~23:00 EST).
Baseline screen `screen-j2.sh` (tag -j2base) on clean s14: **1–9, gate 10/10
PASS**. Only benchbot Medium ab W r2000pts (83–17 backstab, held). The other
9 games all end by KING DESTRUCTION at r159–344 (GST Medium 238/251, SPAARK
210/187, sprint Large 334/159, usquals Large 241/324, finalsbot Large 344).
PointsDump margins at death: ours 5–42 vs theirs 58–95 (backstab).
J2's mechanisms ALL gate at r>=1500 (SQ_CAT sharing, CAT entry, king cat
traps) — in 9 of 10 games the game is over 1200+ rounds before the first
J2 gate opens, so J2 would be bit-for-bit s14 there. The bar is
mathematically unpassable: even a perfect 100–0 in the one r2000 game
(benchbot, already 83–17) is +34/10 = +3.4 mean, below the +10 bar.
**The premise "Medium/Large games reach the cat leg" is FALSE for
bossbot2: the king dies ~r250 on Medium/Large vs winners, the same shape
as Small (r122–300).** The points-max variant is not a separate lever —
it requires the survival to r1500 that no screen has achieved. It stays
dead until some future build survives to r1500 vs a winner on
Medium/Large; do NOT re-run it on this build. The existing r1700 CAT
entry stays as-is (it already fires in the benchbot endgame).
