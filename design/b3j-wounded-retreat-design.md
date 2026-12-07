# Item 3 — Wounded retreat / army survival r100–200 (bossbot3 round 3, tag -b3s13)

## Baseline
Step-(b) close-out build (-b3s5), restored bit-for-bit after items
1/2 are reverted (or kept, if either passes — item 3 builds on the
-b3s5 baseline either way). Backed up at
`~/workspace/battlecode26-scaffold-backups/bossbot3-b/`.

## Why (the real bank problem)
Round-2 item 2 proved the bank is NOT drained by spawning (the
floor fired and the bank did not move, +8 mean): the bank is
drained by the army dying and the transfers stopping (transA 0 in
GST ab). The army dies r75–200 — GST ab -b3s5: babies 16→0 by
r200 in the -b3s10 autopsy — and the collapse happens AFTER r100
(bank@r100 mean 1053, then 1205 @r100 → 695 @r150 in GST ab).
A baby at half HP (10 of 20) dies to one more bite, and a lone
wounded rat in the field is the easiest target in the game: GST's
mass focuses it and it dies before it can bite, grab, or carry
cheese home. This item tests whether wounded rats that retreat to
the mass instead of standing and dying survive to r150 — and
whether survival time itself converts (the pair-fight lesson:
games that last to r2000 flip the weak-bot endgame to points wins).

## Engine fact — C48: there is NO healing in 1.2.6
Checked firsthand in the engine jar (javap on
battlecode26-java-1.2.6.jar): GameConstants has no heal/regen
constant, and InternalRobot.addHealth is only ever called with
NEGATIVE values (trap damage, attacks, cat damage). No passive
regen, no heal-on-cheese, nothing. A wounded rat NEVER regains HP.
Consequence for this item: the brief's "re-engages only when healed
by proximity to the cluster" clause is VACUOUS — it can never
happen. The re-engage condition is therefore PARITY ONLY: a
wounded rat that reaches the cluster re-engages when the local
cluster is at parity (teamDiff >= 0), still wounded, fighting with
the mass behind it instead of alone. If a future brief assumes
healing, it is wrong — cite C48.

## Design — wounded retreat
Baby max HP is 20 (UnitType.BABY_RAT health; G.java's fallback
allyHP += 20). Wounded = health <= 10 (half — one more bite
kills). Hook: BabyRat.run(), new section 2.6 — after the rally
hook (2.5, item 1 — absent when reverted) and BEFORE the combat
check (section 3), so a wounded rat never enters micro alone.
- Trigger: health <= 10 AND an enemy is sensed
  (sensedEnemies.length > 0) or freshly heard (Micro.heardEnemyLoc
  <= 3 rounds). AND local parity is negative (teamDiff < 0 from
  updateTeamCounts, section 1) — a wounded rat WITH parity fights
  normally (it has the mass behind it already).
- Behaviour: Nav.goTo(retreat target) + tryPickUp (collect while
  retreating, R1) + station transfer (M95 — a wounded rat carrying
  cheese hands it over on the way) + faceFightDirection; return
  (turn ends — no micro, no state behaviour this turn).
- Retreat target: the nearest sensed ally baby if any (a discrete
  rat, a stable direction — not the moving centroid); else the
  nearest ally king loc (shared array); else the map centre.
  Walking toward the nearest ally is a direction, not an
  accumulation point, so C47's convergence problem does not apply.
- Persistence (C47 second half): the retreat is checked every turn
  — a wounded rat that loses the enemy sense keeps walking toward
  the ally/king it already picked (the target is re-picked each
  turn from the current nearest ally, which is fine: the DIRECTION
  is stable even if the target rat changes). It stops retreating
  only when local parity turns non-negative (teamDiff >= 0) — then
  it falls through to the combat check and fights with the mass.
  It NEVER "heals" (C48) — parity is the only exit.
- What it does NOT do: no change to Micro's scoring, no change to
  the bite order, no change to guard/flee/spawn. A wounded GUARD
  rat still guards (section 6 runs after the retreat hook only if
  the hook falls through — the hook returns true while retreating,
  so a wounded guard leaves guard duty for the cluster; the guard
  set rotates, as in step (b)).
- Diagnostics: G.diagWoundedTurns in the [RAT3] print;
  [WOUNDED] print on first retreat turn per rat (round, id, hp,
  target). Babies@r150 and trans@r150 measured with CurveDump on
  the GST/SPAARK Small ab replays.

## Falsifier (§5, army survival) — judge this FIRST, wins second
- babies@r150 >= 10 in GST/SPAARK Small ab (vs ~0 now) AND
  trans@r150 >= 100 (vs ~0–20 now). Measured with CurveDump
  (babies = teamAliveRatKings is kings+cheese — use the gate's
  babies@r25 shape: count alive baby ids in Turn data at r150,
  or the [RAT3] sampled counts; trans from PointsDump
  teamCheeseTransferred at the final round is NOT r150 — use
  CurveDump's per-round transfer series).
- Secondary (record, do not judge on): wins per screen game, king
  HP @r150 (expect >= 500 to hold), net Small vs -b3s5 (2158),
  benchbot game length (does survival time stretch toward r2000?).
- If the falsifier fails: revert bit-for-bit to the baseline and
  close item 3 with data. If babies@r150 rises but trans@r150
  does not (rats survive by hiding, not working), report that
  shape — survival without conversion is worthless (the M76
  lesson).
- If it passes with a real screen win profile -> Small validation
  set (18), then a full 100-game set.

## Screen
10 games, tag -b3s13: GST/SPAARK/sprint/usquals Small ab+ba,
finalsbot Large ab, benchbot Medium ab. M24 gate on every replay.

## Deliberate non-goals
- No heal mechanic (none exists — C48).
- No change to the spawn or the bank (item 2 of round 2 proved
  the bank is not spawn-drained).
- No formation (item 2) and no points leg.

## Verdict — item 3 FAILS, REVERTED bit-for-bit
Screen -b3s13: 0–10, gate 10/10 PASS. GST 329/268, SPAARK 277/270,
sprint 278/294, usquals 262/259; finalsbot Large ab L r395,
benchbot Medium ab L r727. Net Small 2237 (+79 vs -b3s5 2158 —
noise-level survival gain).
- Falsifier FAILS: babies@r150 GST **11**, SPAARK **12** (bar
  >= 10 — passes); trans@r150 GST **0**, SPAARK **20** (bar >= 100
  — FAILS decisively). CurveDump --step 25 on both replays.
- CALIBRATION CORRECTION: the brief's premise ("babies@r150 ~0
  now") is WRONG for the -b3s5 baseline — measured baseline
  babies@r150 is 11 (GST ab) / 9 (SPAARK ab), not ~0. The "army
  dies 16→0" figure was the -b3s10 SPAARK ab autopsy at r200
  (baseline babies@r200 = 1 there). The babies leg of the
  falsifier was already half-met by the baseline. The trans leg
  is the real gap — and it is unmet by BOTH baseline and item:
  transA is 0 (GST ab) / 20 (SPAARK ab) at EVERY sample r50–r200.
  Transfers do not taper — they STOP. The surviving rats sit near
  the king with raw=0 (the -b3s4 shape); the economy dies because
  the mines are contested/lost, not because rats die mid-carry.
- Mechanism barely engages: 37 [WOUNDED] latches in 10 games (1
  in GST ab — and GST ab's r100/r150 CurveDump rows are
  BYTE-IDENTICAL to baseline, so the item was a literal no-op
  there). Latches fire at hp 8–9, diff -2/-3. A rat at 8 HP dies
  to the next bite: the retreat window is one turn wide and
  usually already closed — most wounded rats die the same round
  they are wounded, or never sense their attacker at all (blind
  bites; the 90° cone misses the attacker, same as the king's
  blind-bite finding in step (b)). Where it does fire (SPAARK ab,
  6 latches), babies@r150 rises 9→12 but trans stays flat at 20
  — survival WITHOUT conversion (the M76 shape, again).
- Secondary: king HP @r150 holds 600/600 in GST+SPAARK ab (the
  step-(b) pass holds). Benchbot L r727 (was r783 — shorter).
- REVERTED bit-for-bit to the bossbot3-b backup (-b3s5 build);
  revert verified by exact reproduction (GST Small ab ends r331,
  king HP 600 @r150, cheese 717, loc [1,28], heard [5,20]).
  QUEUE EXHAUSTED — round 3 closes with no set.
