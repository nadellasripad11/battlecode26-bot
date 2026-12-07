# Item 3 — Mine rotation for foragers (bossbot3 round 4, tag -b3s16)

## Baseline
Step-(b) close-out build (-b3s5), restored bit-for-bit after items
1/2 are reverted. Backed up at
`~/workspace/battlecode26-scaffold-backups/bossbot3-b/`.

## Why (the trans problem, precisely located in round 3)
Round 3 item 3 (-b3s13, design/b3j) split its falsifier: the
babies@r150 leg PASSED (11 GST ab / 12 SPAARK ab — the brief's
"babies@r150 ~0 now" premise was wrong; baseline is 11/9), but
the trans@r150 leg FAILED decisively (0 GST ab / 20 SPAARK ab vs
the 100 bar). CurveDump on both replays: transA is 0 (GST ab) /
20 (SPAARK ab) at EVERY sample r50–r200. Transfers do not taper
— they STOP. The surviving rats sit near the king with raw=0 (the
-b3s4 shape); the economy dies because the mines are
contested/lost, not because rats die mid-carry. The dry-mine half
of this problem is ALREADY handled: the existing mine-cooldown
(20 rounds with no cheese seen at the chosen mine → 100-round
cooldown, BabyRat.run() top) rotates a forager off a dry mine.
What is NOT handled is the CONTESTED mine: a forager keeps walking
to (or holding at) a mine the enemy already owns, and dies there
or sits on it with nothing to collect. This item adds the rotation
the cooldown does not: a forager whose current mine is contested
moves to the next-nearest known mine from the shared mine list.

## Design — contested rotation at the mine-choice points
Two hooks, both in the foraging path (COLLECT only — RETURN and
FIND_KING rats are not foragers):
1. **G.isMineContested(m) + G.nearestUncontestedMineTo(loc).**
   A mine is contested if a sensed ENEMY is within 5 tiles
   (dist² <= 25) of it. (Enemies only, per the brief — cats are
   transient and the cat flee already handles them. Note the
   existing G.mineThreat[] uses dist² <= 41 and counts cats; the
   rotation uses the brief's 5-tile enemy-only rule, not
   mineThreat.) nearestUncontestedMineTo returns the nearest
   known mine to a location that is neither on cooldown nor
   contested, or null if every known mine is contested.
2. **StateUpdater.findMine(): prefer uncontested.** Returns the
   nearest uncontested mine to me; falls back to the nearest mine
   overall (existing G.nearestMineTo) when every known mine is
   contested. findMine() is used by the COLLECT branch (mine
   choice) and by runCollect() (destination == null) — both
   foraging paths get the rotation.
3. **StateUpdater.decideDestination(), COLLECT branch: rotate a
   contested chosenMine.** Before using chosenMine: if it is
   contested, replace it with the next-nearest uncontested known
   mine (arrivedAtChosenMine = false — the rat has not arrived at
   the new mine). If no uncontested mine exists, KEEP the current
   one: nowhere to rotate to is itself the signal (see the
   falsifier note below).
- No change to the mine-cooldown (dry rotation already works), to
  Micro, to the flee/spawn, or to the king. No change to RETURN
  thresholds or the shared mine list.
- Thrash: the rotation runs only at mine-choice decision points
  (decideDestination runs every turn but returns early while a
  destination is set and unsensed/unreached), so a rat does not
  re-rotate every turn — it rotates when it re-chooses a mine.
  A rat actively harvesting a rich mine with visible cheese does
  NOT rotate (nearestCheese() takes the destination first) — it
  abandons a mine only when it must choose a new one.
- Diagnostics: none new (no print). trans@r150 and babies@r150
  measured with CurveDump on the GST/SPAARK Small ab replays, as
  in -b3s13; mineCount/known mines from [KING3]/[RAT3] prints.

## Falsifier (§5, economy/transfers) — judge this FIRST, wins second
- trans@r150 >= 100 in GST/SPAARK Small ab (vs 0/20 now).
  Measured with CurveDump (per-round transfer series) on both
  replays, as in -b3s13.
- Secondary (record, do not judge on): babies@r150 (expect >= 10
  to hold), trans@r100, wins per screen game, king HP @r150
  (expect >= 500 to hold), net Small vs -b3s5 (2158), known
  mines @r100 (the rotation needs >= 2 known mines to have
  anywhere to go — GST ab baseline shows mines=2 @r150).
- If trans stays below 40: the trans problem is a MINE-OWNERSHIP
  problem — we lose the mines, we cannot rotate around the loss.
  Report it as such with the measured mine-ownership curve
  (known mines over time, contested fraction, trans series), and
  close item 3 with data. If trans rises but wins do not follow,
  report survival-without-conversion (the M76 shape) and close
  with data. Either way: revert bit-for-bit to the baseline.
- If it passes with a real screen win profile -> Small validation
  set (18), then a full 100-game set.

## Screen
10 games, tag -b3s16: GST/SPAARK/sprint/usquals Small ab+ba,
finalsbot Large ab, benchbot Medium ab. M24 gate on every replay.

## Deliberate non-goals
- No new mine discovery (SQ_MINE sharing already exists; the
  rotation uses the known list as-is).
- No change to the dry-mine cooldown (already built).
- No formation (item 2) and no points leg.

## Verdict — item 3 FAILS, REVERTED bit-for-bit
Screen -b3s16: 0–10, gate 10/10 PASS. GST 316/258, SPAARK 265/205,
sprint 296/330, usquals 252/306; finalsbot Large ab L r421,
benchbot Medium ab L r597. Net Small 2228 (+70 vs -b3s5 2158 —
noise).
- Falsifier FAILS DECISIVELY: trans@r150 GST **0**, SPAARK **20**
  (bar >= 100) — BYTE-IDENTICAL to the -b3s5 baseline at every
  sample. CurveDump --step 25 on both replays: GST ab transA = 0
  at r25–r250 (20 only at r275+); SPAARK ab transA = 20 flat from
  r25 to r225 (40 at r250). babies@r150 GST 13 (baseline 11),
  SPAARK 8 (baseline 9) — the babies survive, the transfers do
  not. Survival without conversion (the M76 shape, again).
- Why: the trans problem is a MINE-OWNERSHIP problem, as the
  brief's own branch anticipated. The king knows only **2 mines**
  in GST ab (mines=2, sharedMines=2 from r50 to r200 — the list
  never grows), and the one productive mine [10,19] is enemy-held:
  transB grows 0 → 1195 by r150 while transA stays 0. Rotation
  has nowhere to go when the list is 2 mines and the productive
  one is lost — the fallback (keep the current mine) is the whole
  game. In SPAARK ab (4 known mines) trans is still flat at 20:
  the single sampled forager at r100 sits 2 tiles from the king
  with raw=0 and dest=[10,19] — the rats keep walking to the one
  mine they know, through enemy-held ground, and never bring
  cheese home after r25. Whether the rotation fired in SPAARK ab
  is unmeasured (no diagnostic print was added — the trans curve
  is the measurement, and it did not move), but the effect is
  nil either way: rotating among mines the enemy already owns, or
  mines too far/dry to feed a return, does not restart transfers.
  The binding constraint is not WHICH mine a forager picks — it
  is that the enemy owns the productive mine(s) and we know only
  2 of them. Mine discovery (the round-3 bottleneck: mine
  knowledge → trans → bank) is the unbuilt lever, not rotation.
- REVERTED bit-for-bit to the bossbot3-b backup (-b3s5 build);
  revert verified by exact reproduction (GST Small ab ends r331,
  king HP 600 @r150, cheese 717, loc [1,28], heard [5,20] —
  identical to the -b3s5 screen game). QUEUE EXHAUSTED — round 4
  closes with no set.
