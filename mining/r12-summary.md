# Miner round 12 — set #1 (M32+M48+M50+M51) mined: 26/100

## Verified baseline (all 100 replays match CSV rounds+winner; curves in `mining/r12/curves/`)
- Set #1: 26/100. lecture 10/10, example 10/10, benchbot 2/10, finalsbot 1/10
  (Large ab W r245 kill held, exact round), 3Mice 3/10 (Meow ab W r728 exact,
  ZeroDay ab/ba r2000pts held), GST 0/20 (phase-2 x10 repeats), sprint/
  usquals/SPAARK 0/10. Gate 80 PASS / 10 FAIL (example by design).
- PointsDump: benchbot Large ab 72-28 (comfortable); 3Mice ZeroDay ab
  54-46 (NARROW — cat 54-46, kings 54-46, cheese 48-52; one bad flip from
  a loss); ZeroDay ba 66-34 (comfortable).
- Death-round means: GST 349 (M32: 372.6 — slightly worse), SPAARK 372,
  sprint 459, usquals 450, finalsbot 433, benchbot 807, 3Mice 946.
- Small vs winners: 0/12 in set #1 (SPAARK Small ab/ba r132/r136 the
  worst) — M34's target is real and still open.

## Q1 — benchbot 4→3→2: CORRECTED. Not "noise", not the r100-250 freeze.
## The M50 trigger fired at r625 — and the r100-250 freeze predates ANY firing.
- Reproduction table, M48 set (ts 1345) -> set #1 (ts 1125): Small ab
  r335=r335, Small ba r237=r237, Medium ab r1066=r1066, Medium ba W
  r882=r882, Large ab W r2000pts=r2000pts, Large ba r329=r329, Meow ab
  r421->r423 (+2), Meow ba r847->r907 (+60), ZeroDay ab W r2000pts->L r1297
  (the ONLY flip), ZeroDay ba r595=r595. 8/10 exact, 2 near-exact.
  (Medium ab curves are BYTE-IDENTICAL across the two sets - determinism
  holds when the changed code doesn't execute.)
- The flip (ZeroDay ab, L r1297): our mid-game DOMINATED - babies 16->25
  @r425, transA 3350 vs 540, bank 2550 - then the r525-600 trade collapsed
  the army 24->16->14 and the bank 1950->1042, followed by a 700-round
  starvation bleed (king HP 600 until r725, died r1297 with 3 babies).
- **Step-5 KingProbe on set #1's ZeroDay ab kills the freeze theory:**
  minimum nearestEnemy in r1-250 is 4.2; NO round <=2.0 before r625; the
  only rounds <=2.0 in the whole game are r625 (exactly 2.0) and r1297
  (death). The M50 trigger (enemy dist2<=4, i.e. <=2.0 from our king)
  NEVER fired before r625. M51's radius only matters when the trigger
  fires. The delivery freeze (transA flat 355, r100-250) was already in
  effect at r100 while the nearest enemy was 8+ tiles away - it CANNOT
  be the guard's doing. The IDEAS.md round-12 "M51 pulls rats 10-12
  tiles out, freezing deliveries" mechanism is wrong on timing.
- **What the trigger DID do: it fired at r625.** At r625 (bank 552,
  babies 14, king HP 552, nearestEnemy exactly 2.0) M50 fires and M48
  (<=1.41) does not. M48->set #1 builds are bytecode-identical (same loop,
  different constants), so the two games MUST be identical until the
  first firing - i.e. the M48 ZeroDay ab game was also at bank 552 /
  babies 14 / king HP 552 at r625, then recovered to a r2000pts win,
  while set #1's guard firing pulled radius-12 rats into king micro
  during the collapse and the game never recovered (L r1297). So
  M50/M51 are -1 measured via a LATE firing at the trigger boundary,
  not via an early freeze. M51's radius AMPLIFIED the r625 firing (more
  rats pulled); M50's trigger is what fired. Dropping M51 (radius 12->9)
  keeps the r625 firing with a smaller ring - it may or may not restore
  the win; the screen arbitrates. Dropping BOTH (pure M48) restores
  27/100 EXACTLY by determinism (byte-identical code).
- **The M32->M48 divergence is a separate phenomenon.** M32's ZeroDay ab
  (L r718) vs set #1's differ from r50 (transA 120 vs 155) - before ANY
  guard could fire in either build. The only code difference is the
  guard loop itself, which runs EVERY rat-turn: leading hypothesis is
  BYTECODE - the added loop tips rats over the per-turn cap on some
  turns, truncating their actions (a missed delivery = ~40-55 cheese).
  Unproven; needs a 1-game bytecode probe (SYSOUT remaining bytecode at
  end of turn). Consequence: every future per-turn addition must be
  bytecode-cheap and rarely-executing, or it perturbs knife's-edge games
  for free. Also explains M32's 2nd king at r110 vs set #1's NEVER in
  1297 rounds (formation gates evaluated on already-diverged state).
- Meow ba +60 (r847->r907): same starvation shape - army stuck at 8 from
  r300, bank drains to 0, king HP bleeds 376->0 over r700-907. The +2/+60
  round shifts PROVE the M50 trigger fired in the Meow games (no bytecode
  delta M48->set #1, so a shift proves a firing). It bought survival, no
  win. M50 net: -1 (ZeroDay ab) / +0 wins.
- Benchbot-specific idea? Still NO. The flip is a boundary-trigger
  firing in a knife's-edge game, not a benchbot mechanism. The lever
  remains the GST/SPAARK/sprint/usquals 0/40.

## Q2 — M53 died at the exact M43 round: the poison is the RALLY WIRE, not the bite
- M53 screen: finalsbot Large ab L r362 (EXACT round as M43's screen loss,
  WORKLOG:708), GST Medium ab L r268 (EXACT as M43's screen r268),
  ba L r310 (M43 r305, +5), benchbot Medium ab L r532 (M32 W r1314 — M53
  also broke a benchbot win M43 never screened). 0/4, reverted.
- The leash (receiver fires only if rat within 9 of king AND target within
  12 of king) changed NOTHING about the outcome — so the loss mechanism
  cannot be the receiver's bite choice or a receiver chase. The only
  changes M53 shares with M43 are the SQUEAKER (e1 = lowest-HP baby
  instead of sensedEnemies[0]) and the LISTENER-DROP (heardEnemyLoc
  refreshes every round instead of only when the listener senses nothing).
- Code path (verified in src/bossbot, current M32 code): the SQ_ENEMY
  squeak IS the rally squeak — `BabyRat:375-378` sets
  `dest = StateUpdater.attackTarget()` and squeaks it; listeners set
  `Micro.heardEnemyLoc = e1` (`Comms:344-354`); when a rat senses nothing,
  `G:376-381` folds the heard location into `teamEnemyLoc`, and
  `Micro:131` / `StateUpdater:106-109` make it the ATTACK movement
  destination. The builder's M53-design claim ("heard never becomes a
  movement destination") is wrong in exactly the unsensed case: rats that
  sense nothing walk toward the heard location.
- So M43/M53 move the rally point itself: instead of rallying on the
  first-sensed contact (stable), the form rallies on the current
  lowest-HP enemy — usually a wounded, retreating rat. The rally
  destination jitters every round; distant rats walk toward a moving
  target; the cluster arrives at the r125–250 trade strung out instead
  of consolidated; the kill dies at the identical round (deterministic,
  same wire, same outcome). The leash only constrained bite choice, which
  was never the poison.
- Corollary (M44, same family): the Presence swap displaces the rally
  squeak in the sustained fight (0/3, kill lost L r315). Third
  confirmation that anything touching the comms/micro wires in the fight
  window breaks the kill. Only additive, non-displacing guards (M48
  template) are safe — and M59 below is the INVERSE play: freeze the
  rally instead of moving it.

## Q3 — M48 verdict UNCHANGED; r125 predictor HOLDS on a fresh 100
- M48: Meow ab W r728 held EXACT, finalsbot W r245 held EXACT, lecture
  Small ba W r558 held EXACT in set #1. M48 is still +1 at 0 cost.
  M50/M51 add 0 (9/10 benchbot near-exact reproductions, all three M48
  wins held at exact rounds). The set's 26 vs 27 is the ZeroDay ab noise
  flip, not a guard cost.
- r125 predictor on set #1 (babies@r125 from the 100 curves): ≤15 → 0/32
  wins; =16 → 18/59; ≥17 → 8/9. Same structure as rounds 6/9. Every win
  in the set had babies@r125 ≥16; every ≤15 game lost. The =16 bucket
  (59 games) is where all 26 wins and 41 losses live — the contested
  bucket is stable at ~30%.
- Caution: ≥17→8/9 is correlational — games that REACH 17 @r125 are games
  whose early fight went well. M29 proved spawning to 20 @r25 does NOT
  help (collapsed identically). Do NOT re-propose spawn-rate ideas.

## Screens mined (round 9, all reverted except M50/M51 neutral-kept)
- M46 DEAD (0/5): finalsbot L r335 kill lost; lecture Small ba W r741 but
  M48's r558 speedup GONE; GST Meow ab L r403, ZeroDay ab L r384, ba
  L r729. The 11–12 BUILD_KING rats ARE the ring — pulling them to deliver
  peels the ring exactly like M49 (different state, same failure mode).
  M38's poison was NOT isolated. M46+M47 dead too.
- M44 DEAD (0/3): finalsbot L r315 kill lost; GST Medium r275/r305.
  Presence swap displaces the rally squeak (same as Phase 2).
- M50 neutral-kept (3/3 held, all EXACT rounds — wider trigger never
  fired in screens). M51 neutral-kept (2/3 held, SPAARK Small ab L r132,
  no +50). M58 neutral-reverted (3/3 held exact; king traps 8–15 thru
  r225, never near cap; enemy king never adjacent to ours before dying
  r238 — the trigger condition doesn't occur in the kill game).

## Next queue (REVISED — parent/builder queue already recorded in IDEAS.md
## round 12; this is the miner's addendum, not a replacement)
- NUMBERING COLLISION — flag: IDEAS.md queue item 1 is "M59 — Drop M51,
  keep M50", but design/m59-design.md (builder round 10) is "M59 —
  Poverty-trap release" (trySpawn target 16 + reserve 60 when army<12 &
  bank<600 & round>250 — a real, different idea mined from the Meow-ba
  curve). One of them needs a new number. Proposal: keep M59 = drop-M51
  (parent's queue), renumber poverty-trap -> M63, frozen rally -> M64.
- **M64 frozen rally** (design/m64-design.md) — pin attackTarget at first
  contact, hold it ~100 rounds. The inverse of the M53 lesson: a MOVING
  rally kills us, so a FROZEN rally should consolidate the form. Only new
  idea attacking the trade with a mechanism the data supports. NOTE: adds
  a per-turn latch check - implement bytecode-cheap (one cached value,
  no loops) given the bytecode hypothesis above.
- **M60 early second king** (design/m60-design.md) — diagnose first: in
  ZeroDay ab NO second king formed in 1297 rounds despite bank 2550
  @r425 (M32's formed at r110). Formation needs cheese >=1550 (passes)
  AND ratCost >=40 AND a clear mine >=6 tiles from any king, and a set
  form expires after 120 rounds + 100 cooldown if rats never assemble.
  Log which gate binds, then lower only that one. Attacks the rebuild
  gap (GST 16->44 by r225).
- **M62 backstab engine read** (design/m62-design.md) — investigation
  only: read the engine to learn exactly what flips coop->backstab and
  what it changes. Lottery ticket, no measured gap; run while screens run.
- **M61 map-gated cat mass** (design/m61-design.md) — LOW priority: the
  parent's round-7 finding stands (no points loss with our pts >=40);
  widening 54-46 flips nothing we don't already win, and benchbot
  ZeroDay ab dies by king destruction at r1297, never reaching points.
  Keep the design on file; build only if a points loss appears.
- **M31 piggyback counts on the rally squeak** (parent queue #2) —
  ENDORSED with a caveat: it appends the sender's ally count to the
  EXISTING SQ_ENEMY squeak (no new type, no displacement - M44's failure
  avoided by construction) and targets force ratios, the trade's actual
  currency (we fight 16v16 locally while GST is 16v44 globally).
  Caveat: the squeak is 32 bits (4 type + 13 e1 + 13 e2 = 30 used, 2
  spare) - the builder must verify the bit budget before building (a
  count needs more than 2 bits unless capped/coarse).
- DO NOT re-propose: comms/micro wire ideas (M43/M44/M53 family, dead
  three times), carrier/delivery releases (M46/M38/M49 family), spawn-rate
  or economy ideas (M29/M33/M41/M42), tier/micro ports (M25/M27/M30).
  M34 is DEAD (builder round 10 verified: screened 04:55-05:15 EST,
  identical replays to M32) - do not rebuild.
