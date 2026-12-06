# J3 — Baby-initiated formation (food's trigger, our code)

## Source (read firsthand, food-fresh clone)
- `opponents/food-fresh/src/finalsbot/RobotPlayer.java:2337-2340` — a baby rat
  with `ratKingCenter == null` AND `becomeKingRequiredConditions()` AND
  `becomeKingMineConditions()` AND `sensedAllies.length > 3` calls
  `squeakBecomeKing()` (squeaks its OWN location as the formation centre).
- `becomeKingRequiredConditions()` (:1936-1943): `getAllCheese() -
  RAT_KING_UPGRADE_CHEESE_COST >= becomeKingThreshold(numRatKings)` AND
  `numRatKings < maxKings` (5 pre-cutoff, 2 after) AND `!isNearAllyRatKing()`
  (dist² > 40, Globals.java:53) AND `sensedCats.length == 0` AND
  `round >= MIN_ROUNDS_TO_BECOME_KING` (100, Globals.java:49).
- `becomeKingMineConditions()` (:1945-1957): shared mine count (×2 if symmetry
  known) >= `numRatKings * 2`, AND the baby is AT its chosen mine, arrived,
  with a clear 3x3 (`becomeKingTileConditions()`, :1961-1977: own tile not on
  the edge, all 8 neighbours clear of wall/dirt).
- `becomeKingThreshold(n)` (:1838-1844): `(n + 1.5) * CHEESE_EMERGENCY_THRESHOLD`,
  threshold = 600 (Globals.java:40) → **1500 for 1 king**.
- `Comms.java:379-383`: `squeakBecomeKing()` squeaks own location; the king
  writes it to the shared array; other babies adopt it.
- Postmortem §4 (Rat King Formation): "Baby rats also have the agency to
  switch to BUILD_RAT_KING mode on their own if they meet the prior
  conditions and sense many other baby rats nearby."

## What is genuinely unported (verified in src/bossbot2)
- Our ONLY formation initiation is `RatKing.manageFormation()` (king-gated):
  bank `globalCheese - 50 >= (kings+1.5)*600` (identical to food's 1500 for
  1 king) AND `knownMines > kings*2` AND **`ratCost >= threshold*1.8`
  (65 on Small, 72 elsewhere)** AND round >= 100 AND a mine from the KING's
  known list with clear 3x3.
- The plumbing for baby initiation EXISTS but has no sender:
  `Comms.kingListen()` (:399-401) writes a heard SQ_BECOME_KING into S_FORM
  when empty; `Comms.listen()` (:351) lets babies adopt a squeaked formLoc;
  `BabyRat.runForm()` (:423) resqueaks an EXISTING formLoc. The only caller
  of `Comms.squeakBecomeKing()` is `runForm` itself — a resqueak, never an
  initiation. No baby ever initiates.
- Engine fact (javap, GameConstants): `RAT_KING_UPGRADE_CHEESE_COST = 50`,
  `MAX_NUMBER_OF_RAT_KINGS = 5` / `AFTER_CUTOFF = 2`, `CUTOFF_ROUND = 1200`,
  `BUILD_ROBOT_BASE_COST = 10`, `COST_INCREASE = 10` per
  `NUM_ROBOTS_FOR_COST_INCREASE = 4` robots. So ratCost ≈ 10 + 10*floor(
  robots/4): with ~17 robots (16 babies + king) ratCost ≈ 50 — the king's
  65 gate needs ~26 robots. **The ratCost gate is why E6/E7/E24/E25 never
  opened on Small: the army would need ~26 rats to qualify, but it is
  15-20 and dying.** Food has NO ratCost gate. That is the whole difference
  that matters; the bank gate (1550) is identical in both.

## Mechanism (own code, food's numbers)
In `BabyRat.run()`, before the state switch, when the rat is in MARCH
posture and NOT in FIGHT/RETURN/FORM, if ALL hold:
- round >= 100; kings < maxKings (5 pre-r1200, 2 after; `RatKing.countKings()`)
- `globalCheese - 50 >= (kings + 1.5) * 600` (food's 1500 for 1 king)
- `G.formLoc == null` and round > `G.formIgnoreUntil` (no formation in
  progress / cooling down)
- nearest ally king dist² > 40 (food's MIN_SQUARED_DIST_FROM_KING_TO_SPAWN)
- `G.nearestCat == null` (no sensed cats)
- `max(G.mineCount, G.sharedMineCount) >= kings * 2`
- own location within dist² <= 4 of a KNOWN mine (the blob sits ON the
  rally mine — food's "arrived at chosen mine", adapted to our posture)
- `RatKing.clear3x3(G.myLoc)` (food's tile conditions)
- sensed ally BABY rats > 3 (food's `sensedAllies.length > 3`)
then `Comms.squeakBecomeKing(G.myLoc)` + TEMP print `[J3-INIT]` (round,
loc, bank, kings, mines, allies). The existing plumbing does the rest:
king writes S_FORM → babies enter FORM via StateUpdater (5) → runForm
assembles → centre rat upgrades when 7+ assemble.
No change to `manageFormation`, no change to the ratCost gate, no change
to FORM/RETURN priority. One rat initiates; the rest adopt.

## Falsifier — PROBE FIRST, screen only if it fires
Probe: 3 Small games on the J3 build (GST ab, GST ba, SPAARK ab, tag
-j3probe), TEMP print on. **PASS iff an initiation squeak is SENT and a
2nd king FORMS in >= 1 of 3 games** (CurveDump kingsA/kingsB > 1, or
[FORT] kings). If NO initiation fires in 3 games, J3 CLOSES with data:
the bank gate (1550) never opens on Small before the king dies — the
binding constraint is the bank, not the initiator — and it is NOT screened.
If it fires, screen 44 (10 games, Small-first bar).

## Screen 44 (only if the probe passes)
10 games, tag -b2s44: GST/SPAARK/sprint/usquals Small ab+ba, finalsbot
Large ab, benchbot Medium ab. PASS BAR (standard): benchbot Medium ab win
HOLDS (W r2000pts on s14) AND net Small survival improves vs s14
(GST 122/142, SPAARK 166/155, sprint 300/267, usquals 181/207) AND no
s14 win lost. Mechanism check: [J3-INIT] lines present in the screen
simlogs AND a 2nd king formed in >= 1 screen game (if the screen wins
without a single formation, the win is not J3's).

## Prior (honest)
Weak. The formation family is closed on Small (E6/E7/E24/E25 never
formed; C38's probe-build 2nd king won ONE probe game, screen build lost
the same matchup r199 — noise, not conversion). A 2nd king costs 7 rats
out of an army of ~15-20 and does not save the first king dying r122-300.
J3 is screened ONLY because its trigger is genuinely unported and the
probe is cheap (3 games): if the bank never reaches 1550, that itself is
the finding (formation is bank-gated on Small regardless of initiator).

## Verdict
CLOSED WITH DATA — PROBE FAILED, NOT SCREENED (Dec 6 ~23:15 EST).
Probe: 3 Small games on the J3 build (tag -j3probe), run sequentially:
GST ab L r122, GST ba L r142, SPAARK ab L r166 — all EXACT s14
reproductions. **ZERO [J3-INIT] lines in any simlog: the initiation
never fired in 3 games.** Falsifier bar (initiation sent AND a 2nd king
formed in >=1 game) FAILED on the first leg. Cause, measured: the bank
gate (globalCheese >= 1550) never opens — max global cheese per probe
game was 1497 (GST ba), 1457 (SPAARK ab), 892 (GST ab), and it collapses
to 72–82 by r100–125 on distress spawning. The ba game missed the gate
by 53 cheese. **The binding constraint is the bank, not the initiator**
— exactly the outcome the design doc named as the finding if the probe
failed. Food's trigger is genuinely unported and stays unported: there
is no point screening a mechanism whose gate cannot open on Small, and
even a gate opening at r~100 would leave ~25–60 rounds to assemble 7
rats under siege. Do NOT re-run baby-initiated formation on this build.
The formation family is now closed on BOTH initiators (king-gated E3/E6/
E7 + baby-initiated J3). Revert verified bit-for-bit (diff clean, 0 J3
refs; benchbot Medium ab W r2000pts reproduced exactly); src/bossbot2
back to pure screen-14 build.
