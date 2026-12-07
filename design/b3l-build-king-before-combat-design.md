# Item 2 — BUILD_KING-before-combat (bossbot3 round 4, tag -b3s15)

## Baseline
Step-(b) close-out build (-b3s5), restored bit-for-bit after item 1
is reverted. Backed up at
`~/workspace/battlecode26-scaffold-backups/bossbot3-b/`.

## Why (formation's last untested shape)
Round 2 item 3 (-b3s10, design/b3g): the lowered/earlier trigger
(bank >= 800, r50–75, forward mine) fired EXACTLY ONCE (SPAARK
Small ab r68, mine [10,19], bank 1339, alliesNear 6); the relay
WORKED (form published globally); but the assembly did not
converge — the only sampled assembler never moved (moved=0): it
was a GUARD rat, and the guard branch runs before the state
switch.
Round 3 item 2 (-b3s12, design/b3i): the guard override FIRED —
the sampled assembler WALKED to within 2 tiles of the form point
(moved=6, goTo=6, loc=[10,21] @r100 vs [10,19]). But the centre
tile is CONTESTED: the combat check (section 3) runs before the
state behaviour (section 6), so a rat with a reachable enemy enters
Micro.doMicro() and never walks onto the form point. No
[BECOME-FAIL] lines: no rat ever stood on [10,19] and attempted
the upgrade. Formation is now closed on both triggers AND on the
guard override — the binding constraint is OCCUPATION of a
contested centre, not the trigger, the relay, or the guard branch.
This item tests the one remaining ordering: the state behaviour
runs BEFORE the combat check, so an assembler steps onto the
contested centre instead of fighting in micro. If this fails, the
formation family is closed outright — the constraint is the
contested centre itself, not any ordering of the code around it.

## Design — b3g + b3i pieces re-enabled, plus the new ordering
Re-implement the b3g formation pieces and the b3i guard override
(all reverted with -b3s10/-b3s12; re-implement from those design
docs, no new trigger numbers), plus ONE new change:
1. **Initiator (BabyRat.maybeCallForKing(), currently a no-op).**
   Fires when ALL hold: formLoc == null; round 50–75; global
   cheese >= 800; no cats sensed; known mines >= 2; I am AT a
   known mine M (dist² <= 2) that is FORWARD (dist² >= 100 from
   the nearest ally king); >3 sensed ally babies within dist²
   <= 25 of me; the 3x3 ring around M is clear (no sensed robot
   on any of the 8 ring tiles). On fire: my formLoc = M, squeak
   SQ_BECOME_KING(M), print [FORM-INIT]. The initiator stands ON
   the mine, so it is the centre rat: it upgrades via the existing
   runBuildKing() path.
2. **Relay (Comms.listen(), SQ_BECOME_KING branch).** The king
   only hears squeaks within 4 tiles; the initiator is at a
   forward mine 10+ tiles away, so the call would never reach it.
   Any baby hearing the call resqueaks it identically if it is
   strictly closer to the nearest king than the sender was (same
   hop rule as the step-(b) warning relay, minus the enemy-threat
   condition — there is no enemy loc in this message). The call
   walks to the king in a few rounds; the king publishes it
   globally via S_FORM (existing kingListen code). Babies that
   hear it adopt formLoc directly (existing listen code).
3. **Clear (RatKing.manageFormation(), currently a no-op).** If I
   am a king standing on formLoc (dist² <= 2 — I AM the formed
   king), write S_FORM = 0; if the form is older than 150 rounds
   with no king formed, clear it as stale. formSetRound tracks
   first sight (RatKing.formSetRound; update it in
   manageFormation when formLoc first appears non-null).
4. **Guard override (BabyRat.run() section 6).** A rat whose
   decided state is BUILD_KING runs the state switch instead of
   guard duty: `if (isGuard() && G.state != G.BUILD_KING)
   runGuard() else switch (G.state)`.
5. **NEW — BUILD_KING before combat.** In BabyRat.run(), the
   combat check (section 3) is SKIPPED for a rat whose decided
   state is BUILD_KING while formLoc != null: shouldEnterCombat
   stays false and the rat falls through to section 6 (assembly)
   instead of entering Micro.doMicro(). The end-of-turn attack
   (section 7) still runs after the assembly movement, so an
   assembler that steps onto the centre can still bite after
   moving. The cat-flee (section 4) is unchanged: it fires only
   when no enemy rats are near, so it cannot divert an assembler
   at a contested mine. Note the scope: decide() returns
   BUILD_KING for EVERY baby while formLoc != null, so the skip
   applies to the whole army during the form window — that is
   food's shape (the whole army walks to the forward mine while
   the form is set), and it is the only way the centre rat can
   reach the tile at all.
- No change to Micro, the flee/spawn, or the king's flee. No
  change to the trigger numbers (bank 800, r50–75, forward mine)
  — the trigger is NOT the thing being tested.
- Diagnostics: [FORM-INIT] prints (round, id, mine, bank,
  alliesNear); [KING3] prints show form= and kings=; the gate
  shows kingsSeen (a 2nd king adds an id).

## Falsifier (§5, formation) — judge this FIRST, wins second
- A 2nd king formed by r250 in >= 1 Small game vs a winner
  (GST/SPAARK/sprint/usquals). Measured via kingsSeen in the gate
  output (a new king id) and [KING3] kings=2.
- Secondary (record, do not judge on): [FORM-INIT] firings per
  game (did the trigger open at all?), wins per screen game, king
  HP @r150, trans@r100, net Small vs -b3s5 (2158).
- If the trigger never fires: the positional conditions are the
  binding constraint, not the bank — report which condition blocks
  (mine/crew/ring/cats) from the [FORM-INIT] absence + a probe of
  the closest approach, and close item 2 with data. If it fires
  but no king forms by r250: report whether an assembler reached
  the form tile this time (sampled assemblers' loc vs formLoc,
  moved/goTo counts) vs -b3s12's 2-tiles-short — the ordering's
  firing is itself a measurable. Either way: revert bit-for-bit
  to the baseline.
- If it passes with a real screen win profile -> Small validation
  set (18), then a full 100-game set. A 2nd king that forms but
  dies immediately still passes the falsifier (formation happened)
  — the set then judges whether it converts.

## Screen
10 games, tag -b3s15: GST/SPAARK/sprint/usquals Small ab+ba,
finalsbot Large ab, benchbot Medium ab. M24 gate on every replay.

## Deliberate non-goals
- No king-side formation backup (manageFormation only CLEARS; the
  king never initiates) — baby-initiated only, as in b3g.
- No change to the becomeRatKing cost or conditions (engine).
- No new trigger numbers — the trigger is held fixed so the
  ordering is the only variable vs -b3s12.
- No points leg (still precondition-blocked: king dies r227–447).

## Verdict — item 2 FAILS, REVERTED bit-for-bit
Screen -b3s15: 0–10, gate 10/10 PASS. GST 331/258, SPAARK 204/249,
sprint 287/309, usquals 227/246; finalsbot Large ab L r395,
benchbot Medium ab L r783 (the -b3s8/-b3s14 benchbot points win
does NOT reproduce here — it was the pair-fight/advance screen
shape, not the baseline). Net Small 2111 (−47 vs -b3s5 2158 —
dead flat; GST ab and benchbot reproduce the baseline EXACTLY).
- Falsifier FAILS: ZERO 2nd kings formed in 10 games (kingsSeen
  [3,4] everywhere on Small; the finalsbot Large [5,6,10708,10836]
  ids are finalsbot's own 2nd kings, not ours).
- The trigger fired EXACTLY ONCE, the same deterministic firing as
  -b3s10/-b3s12: SPAARK Small ab r68, id=13486, mine=[10,19],
  bank 1339, alliesNear 6. The relay WORKED again (form=[10,19]
  in [KING3] r100/r150/r200 — published globally).
- The ordering FIRED — the blocker it was built to fix is fixed:
  the sampled assembler (id=13010, state=4, dest=[10,19]) shows
  micro=0 — it NEVER entered Micro.doMicro() while assembling, so
  the combat check no longer pre-empts BUILD_KING movement. But
  it still never reached the form tile: loc=[8,22] @r100 (dist²=13,
  3.6 tiles short), moved=6, goTo=6. DebugActions on the SPAARK ab
  replay shows why: the assembler was bitten to 39 HP at r118,
  GRABBED at r119, and dead by r128 (hp=-21). It was killed en
  route to a contested forward mine under siege — not diverted,
  not blocked by the guard branch, not pre-empted by micro. No
  [BECOME-FAIL] lines: no rat ever stood on [10,19] and attempted
  the upgrade. Meanwhile the army dies en route (king cheese
  117 @r100 → 1 @r150, HP 600 → 580 → 80 by r200; game over r204).
- The formation family is now CLOSED OUTRIGHT: both triggers
  (J3's 1500 gate and the lowered 800 / r50–75 trigger), the guard
  override, AND the combat ordering. Every link in the chain has
  been fixed and measured firing — trigger, relay, guard override,
  combat skip — and still no king forms, because the binding
  constraint is OCCUPATION of a contested centre: the assembly
  walks to a forward mine while the enemy mass is already there,
  and the rats are grabbed and killed on the walk. A 2nd king
  cannot form at a mine the enemy already owns. Do NOT re-try
  formation in any ordering, trigger, or relay variant.
- REVERTED bit-for-bit to the bossbot3-b backup (-b3s5 build);
  revert verified by exact reproduction (GST Small ab ends r331,
  king HP 600 @r150, cheese 717, loc [1,28], heard [5,20]).
  Item 3 proceeds on the clean baseline.
