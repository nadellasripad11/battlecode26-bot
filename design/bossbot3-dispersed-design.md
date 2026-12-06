# bossbot3 — dispersed design (DESIGN ONLY, Dec 6 2026)

No code, no new folder, no new results file. A second rewrite needs
Sripad's explicit tap. This doc is the deliverable for that call: a
dispersed GST-shaped architecture built from what rounds 1-7 proved
about why GST's mechanisms work for GST and fail in the blob.

## What GST actually is (read firsthand, not assumed)
- Army DISPERSES from r1: foragers spread across mines, spawn spread
  across directions, explore-away. King FLEES (moves away from threats,
  perpendicular cat escape). Spawn is cost-gated with NO count target and
  NO ratCost multiplier. Distress/SOS pulls defenders. Formation is
  baby-initiated at mines (food's trigger). 2nd king ~r190. Economy:
  deliveries GROW through fights; trans@r100 170-500 vs our 80-135;
  bank 1947 vs 580 at r100 (miner r15). Cat leg farmed after r1700
  (BRCatMicro: bite cats + cat traps, locations shared).
- Food's shape (postmortem + finalsbot source): 5-state machine
  (FIND_KING / COLLECT / EXPLORE / BUILD_RAT_KING / RETURN), no pin
  states. Heuristic micro: score each of 9 moves (ratnap-by-position >
  ratnap-by-HP > attack king > finish > attack; enemy-proximity penalties
  HALVED at 2:1 allies, INVERTED near a distressed king; defensive
  facing at end of turn; turn toward heard enemies before micro).

## Why GST's mechanisms die in the blob (rounds 1-7 evidence)
- Spawn spread (H-A, -294): spread newborns cohere slower; the king,
  contacted ~r25, stops spawning (trySpawn runs only when !acted);
  fastest king death in the rewrite line (r53).
- King mobility (H-B, no-op +36): the 5-16 tile band almost never occurs;
  the king marched ALONE and died anyway.
- King-behind-blob (H-C, -79): immobility is the ANCHOR BEHAVIOUR, not
  its location (C41 refined).
- Flee-spawn (H-D, no-op 0): gate never opened — the king attacks/traps
  every turn during a siege, so no spawn-during-siege mechanism fires.
- Never-anchor (J1, -208): ENGAGED (king at 70-95% of engine max) but
  converts only vs GST; sprint -210. King speed is engine-capped: 1 move
  per 4 rounds (C42) in ANY geometry.
- Facing sweeps (F5/F6/G8, all dead): sensing is structural — 90-degree
  cone, ~7 bite opportunities per siege; sweeps can't fix it.
- Phantom filter (G6, -395): filtering counts is net-negative — taxi
  fares' carriers are real threats at the same tile (C40: ~55% of
  adjacent sensed enemies are carried/thrown, off-grid, unattackable —
  but their CARRIERS are real).
- Formation, king-gated (E3/E6/E7) AND baby-initiated (J3): gates never
  open. Bank max 1497 vs the 1550 gate (J3 probe, missed by 53); ratCost
  gate needs ~26 robots (ratCost ~50 at 17 robots). Formation is
  bank-gated on Small regardless of initiator (C43).
- Points-max (J2, not built): Medium/Large games end r159-344 by king
  destruction; the cat leg (r1500+) never starts. Not a separate lever
  until some build survives to r1500 vs a winner.
- The blob's founding bet — massing BEFORE sensing — fails at the mine:
  the straight fight is lost ~2:1 on attacks, baby bites 4-6 vs GST ~62
  (C39-corrected), grabs 5-7 vs 41-43. Coherence does not convert.

## Load-bearing blob constraints — do NOT inherit these
1. Single rally mine + sticky harvest rotation (S_RALLY, harvestMineLoc).
   The blob sits on one mine; rotation ceiling ~2/round vs GST ~5/round
   dispersed. Mine knowledge is the bottleneck (rats know ~1 mine early).
2. Spawn cone toward the rally. Load-bearing IN the blob (H-A); in a
   dispersed bot spawn direction must be toward threat/centre (GST-style).
3. Stay-home / P1 anchor in ANY form. H-C: immobility is the behaviour,
   not the location. J1: a moving anchor is still an anchor, and the
   king moves at most 1/4 rounds (C42).
4. SOS defence that pulls the army off the mine (step 2b). The blob
   abandons the harvest to walk at a stale heard location, harvesting
   nothing, fighting nothing, while the king dies alone.
5. Formation gates tied to bank AND ratCost. Both gates never open on
   Small (E3/E6/E7/J3). Any formation design must first fix the bank
   trajectory r50-100, not the trigger.
6. Coherence-before-sensing as a GLOBAL invariant. Massing must be
   LOCAL and DYNAMIC (see §4 below), not one global body.
7. DEFEND / BUILD_KING as a pin (old base). The pin is BUILD_KING; the
   delivery freeze was RETURN losing to it; releasing it breaks the
   early game. A dispersed bot has NO pin states; every rat's state is
   local (food's 5-state machine).
8. The screen-14 pass bar as the design target. It was built for the
   blob. A dispersed bot will look WORSE on Small survival at first
   (dispersion eats rats early — M73/E5 proved it); judge it on the
   dispersed falsifiers (§5) first, wins second.

## The dispersed architecture
New package `bossbot3`, own code, steal mechanisms/numbers freely, never
paste a winner's bot. Results file `results-boss3.csv` (headerless, same
conventions). Components:
- **G**: shared state, but per-rat LOCAL knowledge emphasized (nearest
  known mine to THIS rat, nearest ally cluster, local parity).
- **Comms**: shared array holds the FULL known-mine list (not one rally),
  king positions, SOS, formation slot. Squeaks: SQ_MINE, SQ_ENEMY,
  SQ_PRESENCE, SQ_CAT (J2's design, never built), SQ_BECOME_KING — all
  five already exist as designs/protocols.
- **Nav**: bugnav + dirt-wait (food-style: wait after digging if the next
  tile forward is also dirt). Assume dirt passable when rich.
- **Micro**: FOOD's heuristic 9-move scoring (never ported — M30 ported
  GST's lexicographic cascade, not this): ratnap-by-position >
  ratnap-by-HP > attack king > finish > attack; enemy-proximity
  penalties halved at 2:1, inverted near a distressed king; defensive
  facing; turn toward heard enemies before micro. Caveat: M30 proved
  micro is not the lever ALONE — it only matters on top of (1)-(4).
- **BabyRat**: food's 5 states (FIND_KING / COLLECT / EXPLORE /
  BUILD_RAT_KING / RETURN). Spawn split 50/50 COLLECT vs FIND_KING
  early (food's coin flip), shifting to COLLECT/RETURN as mines are
  learned. RETURN at 40 cheese, collect up to 100 on the way back
  (food's numbers), ally-carry taxi at >=100 (already ported).
- **RatKing**: flees TOWARD the largest ally cluster (not a fixed point),
  spawns toward the threat, collects at mines itself, SOS via shared
  array (not squeak — cats hunt squeaks), formation write as BACKUP to
  baby initiation (food's trigger, no ratCost gate).

## The four hard problems (each with its own falsifier)
1. **Early contact survival.** First contact ~r31; GST reaches our king
   r43-50. Dispersed rats must not be eaten 1v2/1v3 (M73's failure).
   Answer: dispersion WITH mutual support — foragers in pairs per mine,
   and a rat that senses an enemy with negative local parity RETREATS
   toward the nearest ally cluster (not the king). Falsifier: babies@r50
   >= 14 in GST/SPAARK Small ab, with trans@r100 >= 200.
2. **King survival without the anchor.** The king must flee EARLY — on
   first enemy sense at range, before contact (GST's king flees; ours
   fights/traps in place and dies). Answer: flee toward the largest ally
   cluster + a STANDING king-guard of 2-4 rats assigned from r1 that
   rotates as the king moves (no sensing needed, no SOS pull). Falsifier:
   king HP >= 500 at r150 in GST/SPAARK Small ab.
3. **Economy without the single mine.** Every rat shares every mine it
   sees (SQ_MINE exists); the king publishes the FULL known-mine list so
   each rat picks the NEAREST KNOWN mine to ITSELF. Falsifier:
   knownMines >= 4 by r50, trans@r100 >= 200 (vs 80-135 now).
4. **The fight: local parity gating.** Rats fight only with local parity
   (sensed + heard allies >= enemies in micro radius), otherwise retreat
   toward the nearest ally cluster. This is the dispersed version of
   "massing before sensing" — massing is local and dynamic. Falsifier:
   baby bites per game >= 20 vs GST Small (vs 4-6 now) with grabs >= 15.
5. **Formation / 2nd king (only after 1-3 hold).** Baby-initiated, no
   ratCost gate, at a FORWARD mine (new collection point). Falsifier: a
   2nd king formed by r250 in >= 1 Small game vs a winner.
6. **Points leg (only after survival holds).** Cat-location sharing
   (SQ_CAT) + baby cat traps from r1000, gated on survival (kings alive
   + bank > 1000 at r1000). NOT a starting module — J2 proved the leg
   never starts without survival.

## What stays closed (do not re-open in bossbot3)
- Symmetry-based king hunting (C31: symmetry determination is WRONG —
  votes with destructible dirt; C33: only kings can write the shared
  array; C35: the courier is DEAD). Find the king by CONTACT: foragers
  that sense it squeak it; the army converges only with local parity.
- Backstab flip / cat herding / cat bomb / dirt-wall / king duel
  (M86-M89, ruled out with data).
- Count-filtering phantoms (G6), facing sweeps (F5/F6/G8), bite-ordering
  tweaks (F7/F8 — bit-identical no-ops), spawn-spread as a blob patch
  (H-A), king-mobility gates (H-B), king-behind-blob (H-C), flee-spawn
  (H-D).

## Testing plan (if Sripad taps it)
Build in small verified steps, NOT a big-bang rewrite: (a) economy
(dispersed harvesting + mine list, falsifier §3) → (b) king survival
(flee + standing guard, falsifier §2) → (c) fight gating (local parity,
falsifier §4) → (d) formation (§5) → (e) points leg (§6). Each step
screened on the 10-game screen (tag -b3s1 onward) with the M24 gate on
every game; a step that fails its falsifier is reverted bit-for-bit from
its backup. Small validation set (18 games), then a full 100-game set,
only if a screen passes. Target: beat set #6's 24/100, toward 40%+.

## Honest caveats
- This is a DESIGN, not a result. The dispersed shape has failed twice
  already in miniature (M73 pack foraging eaten 1v2/1v3; E5 foragers
  wiped ba-side). The design's answer — mutual support + local parity
  gating — is itself untested.
- Biggest risk: dispersion loses the early fight FASTER than the blob
  (the blob at least survives to r122-300; dispersed rats may die by
  r50). If step (a) shows babies@r50 < 10, the dispersed shape is wrong
  for Small and the design closes — the blob's coherence, for all its
  failures, is the only thing that has ever kept 15+ rats alive to r100.
- The r245 kill (old base) and the benchbot Medium ab win (rewrite) are
  the only two wins against non-starters that ever reproduced exactly;
  neither mechanism survives into this design. Expect the first bossbot3
  screens to score BELOW s14 before they score above it.
