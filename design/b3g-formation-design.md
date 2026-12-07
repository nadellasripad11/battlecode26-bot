# Item 3 — Formation with lowered/earlier trigger (bossbot3 round 2, tag -b3s10)

## Baseline
Step-(b) close-out build (-b3s5), restored bit-for-bit after items
1(i)/1(ii)/2 were reverted (all three reverts verified by exact
reproduction: GST Small ab ends r331, king HP 600 @r150, cheese 717,
loc [1,28], heard [5,20]). Backed up at
`~/workspace/battlecode26-scaffold-backups/bossbot3-b/`.

## Why now
Item 2 did NOT pass (no-op: 8/10 games bit-identical, bank mean
+8), but the brief's second condition holds: the bank@r50 window IS
usable. Baseline bank@r50 is 1238–2224 in all 10 games (all above
the 800 trigger), and bank@r100 is 595–1915 (mean 1053, 7/10 >=
800). C43's lesson is that the r100 trigger fires AFTER the
collapse — so this item moves the window EARLIER (r50–75, while the
bank is still deep) and lowers the trigger (800, from food's 1500).
The bank condition is non-binding inside the window (bank is always
>= 1200 at r50); the binding conditions are the POSITIONAL ones
(at a forward mine, >3 allies nearby, clear 3x3, no cats).

## Design — baby-initiated formation at a FORWARD mine
Food's trigger (J3 doc), with the numbers lowered and the window
moved earlier. Three pieces:
1. **Initiator (BabyRat.maybeCallForKing(), was a no-op).** Fires
   when ALL hold: formLoc == null; round 50–75; global cheese >=
   800; no cats sensed; known mines >= 2; I am AT a known mine M
   (dist² <= 2) that is FORWARD (dist² >= 100, i.e. >= 10 tiles,
   from the nearest ally king); >3 sensed ally babies within
   dist² <= 25 of me (the assembly crew); the 3x3 ring around M is
   clear (no sensed robot on any of the 8 ring tiles). On fire: set
   my formLoc = M, squeak SQ_BECOME_KING(M), print [FORM-INIT].
   The initiator stands ON the mine, so it is the centre rat: it
   upgrades via the existing runBuildKing() path
   (canBecomeRatKing() at formLoc).
2. **Relay (Comms.listen(), SQ_BECOME_KING branch).** The king only
   hears squeaks within 4 tiles; the initiator is at a forward
   mine 10+ tiles away, so the call would never reach it. Any baby
   hearing the call resqueaks it identically if it is strictly
   closer to the nearest king than the sender was (same hop rule as
   the step-(b) warning relay) — the call walks to the king in a
   few rounds. Babies that hear it adopt formLoc directly (existing
   listen code); the king publishes it globally via S_FORM when it
   hears it (existing kingListen code). The whole army then
   assembles (decide() returns BUILD_KING whenever formLoc !=
   null — existing StateUpdater code; runBuildKing() is already
   implemented).
3. **Clear (RatKing.manageFormation(), was a no-op).** The form
   point must clear or every baby stays BUILD_KING forever: if I am
   a king standing on formLoc (dist² <= 2 — I AM the formed king),
   write S_FORM = 0; if the form is older than 150 rounds with no
   king formed, clear it as stale. formSetRound tracks first sight.
- No change to Micro, the guard/flee/spawn, or the king's flee.
  The assembly is food's shape: the whole army walks to the
  forward mine while the form is set.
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
  the closest approach, and close item 3 with data. If it fires
  but no king forms by r250 (assembly killed en route, or the
  centre rat cannot afford becomeRatKing): report that shape and
  close with data. Either way: revert bit-for-bit to bossbot3-b.
- If it passes with a real screen win profile -> Small validation
  set (18), then a full 100-game set. A 2nd king that forms but
  dies immediately still passes the falsifier (formation happened)
  — the set then judges whether it converts.

## Screen
10 games, tag -b3s10: GST/SPAARK/sprint/usquals Small ab+ba,
finalsbot Large ab, benchbot Medium ab. M24 gate on every replay.

## Deliberate non-goals
- No king-side formation backup (manageFormation only CLEARS;
  the king never initiates) — baby-initiated only, as briefed.
- No change to the becomeRatKing cost or conditions (engine).
- No points leg (still precondition-blocked: king dies r227–447).

## Verdict — item 3 FAILS, REVERTED bit-for-bit
Screen -b3s10: 0–10, gate 10/10 PASS. GST 331/258, SPAARK 233/249,
sprint 258/316, usquals 227/279; finalsbot Large ab L r395,
benchbot Medium ab L r783. Net Small 2151 (−7 vs -b3s5 2158 —
noise; GST ab and benchbot reproduce the baseline EXACTLY).
- Falsifier FAILS: ZERO 2nd kings formed in 10 games (kingsSeen
  [3,4] everywhere; no kings=2 in any [KING3] print).
- The trigger fired EXACTLY ONCE in 10 games: SPAARK Small ab,
  r68, id=13486, mine=[10,19], bank=1339, alliesNear=6. The
  POSITIONAL conditions are the binding constraint now, not the
  bank (bank is deep in the window in every game: 1238–2224 @r50)
  — at a forward mine + >3 allies nearby + clear 3x3 + no cats,
  r50–75, almost never co-occurs.
- That one firing: the relay WORKED (form=[10,19] in [KING3] at
  r100/r150/r200 — the king heard it and published S_FORM
  globally). But the assembly did not converge: the army died
  16→0 from r75 to r200 (transA flat at 20, bank 1045→1); the only
  sampled assembler (id=13995, state=4, dest=[10,19]) never moved
  (moved=0, goTo=0) — it is a GUARD rat, and the guard branch runs
  before the state switch, so guards never assemble during a siege.
  No [BECOME-FAIL] lines: the centre rat never attempted the
  upgrade (killed at the contested mine, or canBecomeRatKing()
  false throughout — unobserved). The form stayed set through r200
  (stale clear at 150 rounds would fire ~r219; the game ended r233).
- The formation family is now closed on the lowered trigger too:
  the bank is not the binding constraint in the r50–75 window, the
  positional conditions are, and even when they open the assembly
  is killed en route (guard blocks assemblers; the army dies
  walking to a contested forward mine). Same shape as E3/E6/E7/J3,
  new binding constraint.
- REVERTED bit-for-bit to the bossbot3-b backup (-b3s5 build).
