# F5 — Face the enemy side (screen 29, tag -b2s29)

## Diagnosis (C39, corrected)

Python recount (count_actions.py) of the DebugActions dumps —
the first bucket counts were a broken awk, see the C39
correction in WORKLOG.md; the "44-55 opening bites" never
happened. True numbers, GST Small ab (s14 build): ours 19
attacks total (13 by the KING + 6 baby rats), GST 62; grabs
(actor!=target) ours 7, GST 41. F4 GST ab: ours 17 (13 king +
4 baby), GST 92; grabs 5 vs 43. F4 SPAARK ab: ours 39 (king 5),
SPAARK 56; grabs 29 vs 59. The REAL gap: **baby-rat bites 4-6
vs GST ~62 per game (10x); baby-rat grabs 5-7 vs 41-43 (6-8x);
the king does 13 of our 19 attacks.** There is NO opening bite
gap (r0-24: ours 0, GST 4); the mid-game is quiet on both
sides; the gap concentrates in the siege (r100+: ours 13-15, of
which the king does 13, vs GST 40-51).

The TEMP doAttack probe (one GST Small ab game, s14 build,
reproduced L r122 exactly) is still valid evidence: **ONE
adjacent-sensed enemy in 30 opening rounds** for our baby rats
(r29, rat at [10,16] facing EAST, enemy SE, canAtk=false,
canCarry=false, actReady=true; it placed a trap instead — the
fallback, not the cause). GST's rats are adjacent to ours
constantly (they bite and grab freely), but our rats never
SENSE them — the sensing gap is real, and it is a FACING gap:
baby-rat vision is a 90° cone, and our rats face the wrong way.

Root cause, read in the code: BabyRat.run step 7 ALREADY does
end-turn facing (Micro.faceFightDirection), and doMicro calls it
too — the mechanism exists. But its fallback order is:
nearestEnemy → heardEnemy (fresh) → avgEnemyLoc → **RALLY** →
centre. A rat with no sensed/heard enemy faces the RALLY
([10,19] on Small — our own mine, between the king and the
centre). A rat AT the rally mine gets directionTo(own location)
= CENTER → no turn at all, keeps its march/cheese facing. A rat
marching to the rally faces homeward. GST approaches from the
centre/enemy half — outside the cone — so our rats never sense
them, micro never engages, and doAttack never runs. The rally
fallback points the blob's eyes at its own feet.

## The change — swap the fallbacks (centre before rally)

In `Micro.faceFightDirection()`, reorder the last two
fallbacks: nearestEnemy → heardEnemy (fresh) → avgEnemyLoc →
**MAP CENTRE** → rally. One swap, two lines, same call sites
(doMicro wrapper, BabyRat.run step 7, retreat/2b/flee returns),
same cost (turning is its own cooldown — TURNING_COOLDOWN=10,
1 round — it never displaces movement or the action). The
enemy is always past the centre from our half, so the centre is
the correct no-information default: rats' cones cover the
approach direction, next turn's sensing catches the incoming
mass, decide() returns FIGHT, micro turns the rat toward
bestDir, and doAttack runs with the enemy sensed.

Why this is not M107: M107 was the OLD base (dispersed rats),
trigger = heard enemy (a stale squeak direction), TURN + RETURN
(it displaced the rat's behaviour for the turn). F5 is the
rewrite (coherent blob), default = map centre (never stale —
the enemy is always past the centre), end-of-turn only,
displaces nothing. The facing mechanism itself is already in
the build; only its default target is wrong.

## Falsifier / pass bar (vs s14 baseline: GST 122/142, SPAARK
## 166/155, sprint 300/267, usquals 181/207; finalsbot Large ab
## L r344; benchbot Medium ab W r2000pts)

- Mechanism (TEMP probe, F5+TEMP, one GST Small ab game,
  DIAGNOSTIC ONLY — a probe game is not a screen result, C38):
  adjacent-sensed opportunities in r<30 rise from 1 to ≥10.
- Combat (python-counted from the screen replays, never awk):
  baby-rat bites in GST ab rise from 4-6 to ≥15; grabs rise
  from 5-7 toward ≥15. (Total attacks will still include the
  king's ~13 siege bites — count baby rats separately.)
- Screen pass bar: benchbot Medium ab win HOLDS (W r2000pts)
  AND net Small improves AND no s14 win is lost.
- If opportunities stay ~1 → the centre default does not fix
  sensing (dead — the cone problem is elsewhere, e.g. the
  march movement re-facing rats before sensing).
- If opportunities rise but bites don't → rats sense but can't
  bite (canAtk=false on diagonal/exact-facing — the next screen
  would turn toward the adjacent enemy inside doAttack before
  biting).

## Risks

- Centre-facing could point rats away from a real nearby enemy
  they don't sense — no: nearestEnemy/heard/avg take priority;
  the centre is only the no-information default.
- Rats in RETURN (carrying cheese home) will face the centre at
  end of turn instead of home — but next turn's movement
  re-faces them homeward; sensing the enemy matters more than
  sensing home.
- The `want == CENTER` skip: a rat exactly AT the map centre
  keeps its facing — rare (the blob is on our half).
- C38 noise: judge by the pass bar + the probe counts, never by
  single games.

## Verdict — DEAD, REVERTED (screen 29, 2026-12-05 ~23:45 EST)

Screen 29: 1-9, gate 10/10 PASS. GST 137/172 (s14: 122/142 —
ab +15, ba +30, net +45), SPAARK 119/126 (s14: 166/155, net
-76), sprint 163/227 (s14: 300/267, net -177), usquals 171/199
(s14: 181/207, net -18); finalsbot Large ab L r328 (s14: L
r344, -16); **benchbot Medium ab L r1849 — canary win LOST
again** (s14: W r2000pts). Net Small ≈ -226.

Falsifier FAILED on every leg (python-counted, king separated
— totals lump the king in, so split them): GST ab baby bites
6 → 2 (bar ≥15), baby grabs 7 → 4 (bar ≥15); the king did 16
of our 18 attacks. SPAARK ab baby bites 7 → 9, grabs 29 → 18.
TEMP probe (F5+TEMP, one GST Small ab game, L r137 reproduced
exactly): opportunities in r<30 rose 1 → 2 (bar ≥10) — the
centre default did NOT create sensing. Siege probe (same build,
window r≥100): only 7 opportunities in 37 siege rounds
(~300 rat-turns) while GST landed 40 bites — our rats sense an
adjacent enemy ~1/6 as often as adjacency occurs. Of the 7: 1
could bite (canAtk=true, orthogonal, exact facing — it bit);
2 failed on facing (SW vs SE, no turn before the bite); 2
failed with EXACT facing on diagonal-adjacent enemies
(canAtk=false AND canCarry=false — but a third diagonal case
had canAtk=true, so diagonal-ness is NOT the rule; something
else — target state / tile / obstruction — gates it, unknown);
2 had the action already spent before doAttack (actReady=false
— spent earlier in the turn, exact spender unidentified; M95
cannot spend a micro rat's action since step 3 returns first,
and tryPickUp is gated off when an enemy is adjacent — likely
a rat that failed step-3 micro on reachability, then
tryPickUp'd in its state behaviour before doMicro ran).

Why F5 failed: the centre default covers only the approach
direction, but in the siege GST surrounds the king from ALL
sides — a rat facing the centre senses only the ~1/4 of
adjacent enemies in its 90° cone. And the end-turn facing is
overwritten by next turn's march movement before doAttack runs
— sensing happens at turn start with the end-turn facing, but
the rats that most need to sense (newborns, marchers) face the
march direction. Revert verified bit-for-bit (benchbot W
r2000pts reproduced exactly). Next (screen 30): F6 — facing
sweep: when no enemy is sensed/heard, the end-turn facing
ROTATES 45° per turn (per-rat phase via turnCount+myID) instead
of pointing at a fixed default, so the cone sweeps all 360°
over 8 turns and an adjacent enemy from any side is sensed
within ~4 turns.
