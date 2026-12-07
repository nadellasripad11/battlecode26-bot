# Item 2 — Guard-override assembly (bossbot3 round 3, tag -b3s12)

## Baseline
Step-(b) close-out build (-b3s5), restored bit-for-bit after item 1
is reverted (or kept, if item 1 passes — item 2 builds on the
-b3s5 baseline either way; if item 1 PASSES, item 2 is built on
top of it and the doc is amended). Backed up at
`~/workspace/battlecode26-scaffold-backups/bossbot3-b/`.

## Why (the concrete formation blocker from round 2)
Item 3 of round 2 (-b3s10, design/b3g-formation-design.md):
falsifier FAILS — ZERO 2nd kings in 10 games. The trigger fired
EXACTLY ONCE (SPAARK Small ab r68, mine [10,19], bank 1339,
alliesNear 6) and the relay WORKED (form=[10,19] in [KING3]
r100/r150/r200 — published globally). But the assembly did not
converge: the army died 16→0 r75→r200, and the only sampled
assembler (id=13995, state=4, dest=[10,19]) never moved (moved=0,
goTo=0) — it is a GUARD rat, and the guard branch (BabyRat.run()
section 6) runs BEFORE the state switch, so guards never assemble
during a siege. No [BECOME-FAIL] lines: the centre rat never
attempted the upgrade.
The formation family is closed on BOTH triggers (J3's 1500 gate and
the lowered 800 / r50–75 trigger) — but the lowered trigger DID
fire once, and the failure was in the ASSEMBLY, not the trigger.
This item fixes exactly that one blocker and re-runs the same
trigger: it does NOT re-try a new trigger.

## Design — two changes, both small
1. **Guard override (the fix).** In BabyRat.run() section 6, a
   rat whose decided state is BUILD_KING runs the state switch
   instead of guard duty:
   `if (isGuard() && G.state != G.BUILD_KING) runGuard() else switch (G.state)`.
   A rat assigned to assemble LEAVES guard duty. The guard set
   (3 nearest to the king) rotates as the king moves, so the
   remaining guards are the next-nearest rats — the king is not
   left bare unless the whole army is assembling, which is what
   food's shape does (the whole army walks to the forward mine
   while the form is set).
   Risk (recorded, not mitigated): the form window (r50–75) is
   exactly when sieges start (~r43–50), so the override can pull
   the king's guards off during a siege. The screen judges whether
   the assembly converts before the king dies.
2. **Re-enable the b3g formation pieces (all reverted with -b3s10;
   re-implement from design/b3g-formation-design.md, no new
   trigger numbers).**
   - Initiator: BabyRat.maybeCallForKing() (currently a no-op).
     Fires when ALL hold: formLoc == null; round 50–75; global
     cheese >= 800; no cats sensed; known mines >= 2; I am AT a
     known mine M (dist² <= 2) that is FORWARD (dist² >= 100 from
     the nearest ally king); >3 sensed ally babies within dist²
     <= 25 of me; the 3x3 ring around M is clear (no sensed robot
     on any of the 8 ring tiles). On fire: my formLoc = M, squeak
     SQ_BECOME_KING(M), print [FORM-INIT]. The initiator stands ON
     the mine, so it is the centre rat: it upgrades via the
     existing runBuildKing() path.
   - Relay: Comms.listen() SQ_BECOME_KING branch (currently adopts
     formLoc but does NOT relay). Any baby hearing the call
     resqueaks it identically if it is strictly closer to the
     nearest king than the sender was (same hop rule as the
     step-(b) warning relay, minus the enemy-threat condition —
     there is no enemy loc in this message). The call walks to
     the king in a few rounds; the king publishes it globally via
     S_FORM (existing kingListen code).
   - Clear: RatKing.manageFormation() (currently a no-op). If I am
     a king standing on formLoc (dist² <= 2 — I AM the formed
     king), write S_FORM = 0; if the form is older than 150 rounds
     with no king formed, clear it as stale. formSetRound tracks
     first sight.
- No change to Micro, the flee/spawn, or the king's flee. No change
  to the trigger numbers (bank 800, r50–75, forward mine) — the
  trigger is NOT the thing being tested.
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
  but no king forms by r250: report whether the assembly moved
  this time (sampled assemblers' moved/goTo counts) vs -b3s10's
  moved=0 — the override's firing is itself a measurable.
  Either way: revert bit-for-bit to the baseline.
- If it passes with a real screen win profile -> Small validation
  set (18), then a full 100-game set. A 2nd king that forms but
  dies immediately still passes the falsifier (formation happened)
  — the set then judges whether it converts.

## Screen
10 games, tag -b3s12: GST/SPAARK/sprint/usquals Small ab+ba,
finalsbot Large ab, benchbot Medium ab. M24 gate on every replay.

## Deliberate non-goals
- No king-side formation backup (manageFormation only CLEARS; the
  king never initiates) — baby-initiated only, as in b3g.
- No change to the becomeRatKing cost or conditions (engine).
- No new trigger numbers — the trigger is held fixed so the
  override is the only variable vs -b3s10.
- No points leg (still precondition-blocked: king dies r227–447).

## Verdict — item 2 FAILS the falsifier, REVERTED bit-for-bit
Screen -b3s12: 0–10, gate 10/10 PASS. GST 331/258, SPAARK 202/249,
sprint 292/319, usquals 227/279; finalsbot Large ab L r395,
benchbot Medium ab L r783. Net Small 2157 (−1 vs -b3s5 2158 —
dead flat; GST ab and benchbot reproduce the baseline EXACTLY).
- Falsifier FAILS: ZERO 2nd kings formed in 10 games (kingsSeen
  [3,4] everywhere on Small; the finalsbot Large [5,6,10708,10836]
  ids are finalsbot's own 2nd kings, not ours).
- The trigger fired EXACTLY ONCE, the same deterministic firing as
  -b3s10: SPAARK Small ab r68, id=13486, mine=[10,19], bank=1339,
  alliesNear=6. The relay WORKED again (form=[10,19] in [KING3]
  r100/r150/r200 — published globally).
- The guard override FIRED — the blocker it was built to fix is
  fixed: the sampled assembler (id=11300, state=4, dest=[10,19])
  shows moved=6, goTo=6, loc=[10,21] at r100 — it WALKED to within
  2 tiles of the form point, vs -b3s10's sampled assembler with
  moved=0. The failure moved DOWNSTREAM: the centre tile is
  CONTESTED. The assembler sits 2 tiles short with an enemy at
  dist²=5, and the combat check (section 3) runs before the state
  behaviour (section 6) — a rat with a reachable enemy enters
  Micro.doMicro() and never walks onto the form point. No
  [BECOME-FAIL] lines: no rat ever stood on [10,19] and attempted
  the upgrade. Meanwhile the army dies en route (cheese 1477 @r50
  → 87 @r100 → 1 @r150; king HP 600 → 530 @r150 → 30 @r200).
- Cost of the override: SPAARK ab ended r202 (was r233 in -b3s10)
  — pulling the guards off during the siege hastened the king's
  death. The override trades king defence for assembly that still
  cannot occupy a contested centre.
- New finding: assembly now CONVERGES (moved=6 vs 0) but cannot
  OCCUPY a contested centre — the combat-first turn order
  pre-empts BUILD_KING movement at the mine. A future item could
  test BUILD_KING movement before the combat check (or a centre
  rat that ignores combat), but that is a new item, not a tweak of
  this one. The formation family stays closed on both triggers
  AND on the guard override: the binding constraint is now
  occupation of a contested centre, not the trigger, the relay, or
  the guard branch.
- REVERTED bit-for-bit to the bossbot3-b backup (-b3s5 build);
  revert verified by exact reproduction (GST Small ab ends r331,
  king HP 600 @r150, cheese 717, loc [1,28], heard [5,20]).
  Item 3 proceeds on the clean baseline.
