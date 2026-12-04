# Miner round 13 — ATTACK intel (Sripad redirect 12:30 EST: focus on attacking)

## Q1 — How GST and SPAARK attack us (curves + KingProbe + CatProbe, firsthand)

### GST Medium ba (L r305, set #1) — trade, then starvation siege
- Curve: 16v16 @r25 → our ring 17→6 @r100–125 (the trade), bank 660→0 by r250,
  king HP 600 until r250 then 550→300→50→0 (starvation bleed). GST army
  16 flat → 22@r200 → 25@r225; 2nd king forms ~r200–250 (id 10938, HP 600).
- KingProbe: GST king ROAMS (32,39)→(21,28)→(36,17), never closer than 4.1
  to an enemy, takes only 56 damage ALL GAME (600→544). Our king anchored
  (12,4) the whole game, never directly attacked (nearestEnemy ≥12.6 until
  r225) — it dies with 21 GST rats camped within 25 tiles and 1 ally left.
- Our rats DID touch their king once: HP 600→562 between r100–125 (38 dmg,
  ~2 cheese-boosted bites), then lost contact. Brief contact is useless;
  the kill needs SUSTAINED focus (~95 rounds in the finalsbot game).
- GST cat: 1000 damage TO cats (their rats bite cats); ours 90.

### SPAARK Small ba (L r136) — 12-rat king siege from r25
- Curve: SPAARK holds 11–12 rats the whole game; ours 16→11→7→1→0.
  Bank 1860→125 by r100. King HP 600 until r125 (580), then −139 @r136 —
  dies by DAMAGE with 12 enemies adjacent (nearestEnemy 2.0).
- KingProbe: SPAARK king advances (4,23)→(10,19) by r75 and sits mid-map,
  HP 600 untouched, nearest enemy never <14.2. Our king drifts (25,5)→(28,3).
  12 SPAARK rats camp our king from r25 to the end.
- SPAARK cat: 100 damage to cats; ours 0.

### GST Small ba (L r199) — same siege, 16 rats
- GST king (5,24)→(10,19) by r75, sits mid-map, HP 600 untouched.
  15–17 GST rats camp our king from r25; our ring 14→12→5→0 by r150;
  king starves r199 (bank 1 @r150). Cat: GST 200, ours 0.

### What their attack does that ours doesn't
- SPAARK babies: ANY sensed enemy → ATTACK; target weight = −dist²,
  **+100 if the target is a RAT KING** (BabyRat.java attack()); a visible
  king within ~10 tiles outranks any adjacent baby; dedicated
  attemptTurnToRatKing movement. Their rats HUNT the king.
- GST babies: BRMicro bites the enemy king when adjacent (priority 4,
  canAttackRatKing, dist²≤8); king roams to mines/center, pulling the
  fight; rats explore outward so contact is early and everywhere.
- OUR attack: movement destination = nearest sensed enemy BABY
  (teamEnemyLoc); the king is only the fallback when nothing is sensed
  or heard (StateUpdater.attackTarget()). Our rats NEVER move toward
  their king. Bite order DOES favor the king when adjacent (Micro:377)
  — but adjacency never happens because movement never aims at it.
- The trade loss is NOT the micro rule: M30 ported GST's full cascade
  (design/m30-cascade.java — GST microInfo Tile + safe()/inRange(),
  zero additive weights) and the collapse was IDENTICAL. M30 changed HOW
  our few fighters fight, not HOW MANY fight or WHERE: 11–12 of our 16
  rats are BUILD_KING-pinned at the form (M46 note) while GST's 16 all
  maneuver. The trade is fought ~5v16 locally. The lever is force
  allocation + destination, not the micro scoring.

## Q2 — How our attack works when it works

### finalsbot Large ab W r245 (the ONLY king kill, reproduced 10×)
- KingProbe: their king ADVANCES (44,26)→(28,24), into ~16 tiles of our
  king; HP 600→480→300→140→0 over r150–245 (~6 dmg/round — ~0.6 rats
  biting on average). Our king HP 550 (only 50 damage taken) on bank 115.
- BOTH kings are sieged simultaneously (24–29 finalsbot rats camp our
  king from r150; our 8–13 rats camp theirs). We win the race because
  their king walks INTO our form and our rats bite it while their rats
  fight our form rats instead of biting our king.
- Their cats deal 1590 damage TO cats (points); ours 50 — irrelevant to
  a king-destruction win. Points 11–89 against us; we win by the kill.
- Why it doesn't generalize: it requires the enemy king to walk into
  our fort. GST/SPAARK kings never do (nearest enemy ≥4.1 / ≥14.2 after
  r50; HP 600 untouched in all 4 kill games). Our rats must GO to their
  king — a hunt we do not have.

### 3Mice points wins (ZeroDay ab/ba, Meow ab)
- PointsDump (r7 replays): ZeroDay ab 74–26 (cat 1330v100 = 93% share);
  ba 72–28 (cat 650v100). The wins are CAT damage + kings + cheese on a
  2000-round marathon — our cats out-damage theirs 6–13× because our
  rats are spread out and bite cats (M11 branch) while 3Mice's clump.
- Points only decide games that REACH r2000 (3Mice/benchbot). GST/SPAARK
  kill us at r130–300, so cat damage is NOT a kill lever against them.

### CatProbe (new tool, CatProbe.java) — cats are a NON-factor in our losses
- SPAARK Small ba: 0 of our rats within 5 tiles of either cat at EVERY
  sample; cats never within 9.5 tiles of our king. GST Medium ba: cats
  near GST's rats (nearA up to 7), nearB ≤4 at 4 samples, mostly 0;
  never within 9.5 of our king. finalsbot Large ab: a cat sat 3.2 tiles
  from finalsbot's king for 100+ rounds with 6–15 of their rats within
  5 — their army still grew 28→31; the cat killed nobody observable.
- Verdict: cats do NOT kill our rats in the trade. M65's premise (herd
  the cat onto the enemy king) is dead on spec + data: cats CANNOT
  pounce on a king (no landing on a king tile) and scratch a king only
  when blocked (20 dmg, slow); attack-mode targets are rats, and 0 cat
  kills were observed in 3 games. M65 → DEMOTED to diagnostic-only.
- What cats CAN do (spec-verified): pounce/move-over kills ANY baby rat
  instantly; feeding (throw a ratnapped enemy rat into the cat's tile)
  kills it instantly AND sleeps the cat 2 turns. That's M68.

## Q3 — Ranked attack upgrades (attack only; defense/economy deprioritized)

1. **M64 frozen rally** (design exists) — pin attackTarget at first
   contact; the inverse of the M53 lesson (a moving rally kills us).
   Attacks the trade: the form arrives consolidated. Bytecode-cheap
   (one cached value). Screen per design; kill must hold.
2. **M66 king-hunt** (NEW, design/m66-design.md) — ATTACK-state rats
   move toward a SENSED enemy king (+100 weight, SPAARK-style) instead
   of the nearest baby; bite order already favors the king when
   adjacent. Generalizes the r245 kill: the 38-dmg brief contact at
   r125 proves our rats CAN touch their king — the hunt sustains it.
   5 hunters × 10 dmg = 50/round → a 600-HP king dies in ~12 rounds
   of contact (vs 95 rounds at 0.6 rats in the finalsbot game).
   Gated: sensed king only (no symmetry chase — that repeats M43/M45);
   ATTACK rats only, BUILD_KING/DEFEND stay as the ring.
3. **M31 piggyback counts** (IDEAS.md round 5) — append the sender's
   ally count to the EXISTING SQ_ENEMY rally squeak; receivers add
   squeaked counts to local counts (dedup by sender + round). No new
   type, no displacement. BIT BUDGET VERIFIED firsthand (Comms.java):
   squeak = 32 bits (4 type + 28 data); SQ_ENEMY uses 13+13=26 bits
   (encodeFullNone ×2); **2 spare bits (26–27) — a 4-bucket coarse
   count (0=0–1, 1=2–4, 2=5–8, 3=9+) FITS**. Targets the trade's
   force-ratio calls (we fight 5v16 locally while undercounting allies
   out of vision).
4. **M67 trap-carpet** (NEW, design/m67-design.md) — rat trap = 50 dmg
   + 3-turn stun (spec). ATTACK rats drop traps on the enemy king's
   path / adjacent to the king when close. 2–3 triggers (100–150 dmg)
   + bites is the margin a 600-HP king needs. Reuses the trap branch.
5. **M68 ratnap-feed** (NEW, design/m68-design.md) — when carrying an
   enemy rat and a cat is within throw range, throw INTO the cat's tile:
   the cat kills the rat instantly and sleeps 2 turns (spec-verified).
   Kill-confirm for ratnaps + neutralizes the cat. Reuses ratnap.
6. **M69 synchronized all-in** (NEW, wild, design/m69-design.md) — at
   first contact, ALL 16 rats flip to ATTACK for a bounded window and
   converge on the symmetry-predicted enemy king; then return to the
   ring. Fights the trade 16v16 at THEIR king instead of 5v16 at ours.
   Highest variance: could flip GST or abandon our king to the siege.
   Map-gate: NOT Small (siege starts r25 there). Screen GST Medium ab
   first; kill must hold.
7. **M65 cat-bomb** — DEMOTED (CatProbe + spec, see above). Keep as
   diagnostic-only; do not build the herding rule.

Deprioritized (not attack): M60 early second king (economy/rebuild),
M62 backstab read (investigation), M61 cat mass (no points loss with
our pts ≥40 — points ideas flip nothing vs GST/SPAARK), M70
cheese-boosted king bites (tried at +5, removed: bought nothing; only
as an M66 finisher if the hunt works and needs it — plain bites at 5
hunters already kill in ~12 rounds, no bank drain).

## Tools / files
- CatProbe.java (new) + build/mining/CatProbe.class; outputs in
  mining/r13/*-cats.txt. KingProbe outputs mining/r13/*-kings.txt.
- Curves used: mining/r12/curves (set #1), mining/r7-final100/curves
  (M32 baseline). PointsDump runs in this round's notes above.
- Builder state at handoff: set #2 (M37, defensive) ~70% done, 3 game
  processes running; results-boss.csv still 1274 rows. Per Sripad's
  12:30 redirect: finish set #2, then pivot to this ranking (M64 first).
