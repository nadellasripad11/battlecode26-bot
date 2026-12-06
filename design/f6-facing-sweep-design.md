# F6 — Facing sweep (screen 30, tag -b2s30)

## Diagnosis (C39, corrected + siege probe)

Python-counted combat (king separated — totals lump the king
in): GST Small ab (s14): baby bites 6, king 13, total 19; GST
62; grabs (actor!=target) baby 7, GST 41. F4 GST ab: baby bites
4, king 13; grabs baby 5, GST 43. The king does 13 of our 19
attacks — the king sits still, GST comes to it, and it bites
every other turn in the siege. Our baby rats bite 4-6× per game
vs GST's ~62 (10x) and grab 5-7× vs 41-43 (6-8x).

TEMP probes (GST Small ab, s14 and F5 builds, both reproduced
L r122 / L r137 exactly):
- Opening (r<30): 1 opportunity (s14) → 2 (F5) — the centre
  default did not create sensing (bar was ≥10). F5 DEAD.
- Siege (r≥100, F5 build): only 7 opportunities in 37 rounds
  (~300 rat-turns) while GST landed 40 bites. Of the 7: 1 could
  bite (canAtk=true — it bit); 2 failed on facing (SW vs SE);
  2 failed with EXACT facing on diagonal-adjacent enemies
  (canAtk=false AND canCarry=false — but a third diagonal case
  had canAtk=true, so diagonal-ness is NOT the rule; something
  else gates it, unknown); 2 had the action already spent
  before doAttack (actReady=false, spender unidentified).

Why the sensing gap persists: a 90° cone covers 1/4 of the
surroundings. F5's centre default covers only the approach
direction — but in the siege GST surrounds the king from ALL
sides, so a centre-facing rat senses only the ~1/4 of adjacent
enemies in its cone. The end-turn facing is the only thing that
sets next-turn sensing (sensing happens at turn start), and a
fixed default can never cover more than one direction. GST's
rats don't have this problem: their micro moves them TOWARD our
rats (bold-closer), so they face their movement direction =
toward us, and sense us. Our rats' movement is toward
stations/cheese, so they face away — and micro (which would
turn them toward the enemy) only engages if they already sensed
one. The circle breaks only by making the DEFAULT facing cover
all directions over time.

## The change — rotate the no-information facing

In `Micro.faceFightDirection()`, replace the no-information
fallbacks (centre, then rally) with a ROTATING direction:
when the rat has no sensed enemy, no fresh heard enemy, and no
avgEnemyLoc, face `G.DIRS[(G.turnCount + G.myID) % 8]` — one
45° step per turn, per-rat phase via turnCount+myID so the
blob's cones cover all 8 directions across different rats at
any turn (not lockstep). Over 8 turns a rat's cone sweeps all
360°; an adjacent enemy from any side is sensed within ~4
turns on average, and within 1-2 turns by SOME rat of the blob.
Real information still wins: nearestEnemy / heardEnemy (fresh)
 / avgEnemyLoc keep their priority — the sweep is only the
no-information default. Same call sites, same cost (turning is
its own cooldown, never displaces movement or the action).

Why this is not M107: M107 was the OLD base, TURN + RETURN
toward a stale heard direction, displacing the rat's behaviour.
F6 is the rewrite, end-of-turn only, displaces nothing, and the
direction is a deterministic sweep, not a stale squeak.

## Falsifier / pass bar (vs s14 baseline: GST 122/142, SPAARK
## 166/155, sprint 300/267, usquals 181/207; finalsbot Large ab
## L r344; benchbot Medium ab W r2000pts)

- Mechanism (TEMP probe, F6+TEMP, one GST Small ab game,
  window r≥100, DIAGNOSTIC ONLY — a probe game is not a screen
  result, C38): adjacent-sensed opportunities in the siege rise
  from 7 to ≥20.
- Combat (python-counted, king separated): baby-rat bites in
  GST ab rise from 4-6 to ≥10; grabs rise from 5-7 toward ≥15.
- Screen pass bar: benchbot Medium ab win HOLDS (W r2000pts)
  AND net Small improves AND no s14 win is lost.
- If opportunities stay ~7 → the sweep does not fix sensing
  (dead — the cone problem is elsewhere, e.g. newborns dominate
  the siege army and never live long enough to sweep, or the
  march movement re-faces rats before doAttack).
- If opportunities rise but bites don't → rats sense but can't
  bite (the canAtk=false-with-exact-facing cases dominate — the
  next screen would turn toward the adjacent enemy inside
  doAttack before biting, and/or find what gates canAttack).

## Risks

- In the OPENING the enemy comes only from the centre side,
  where the sweep covers 1/8 of turns vs F5's 8/8 — but the
  opening has almost no contact (4-5 GST attacks in r0-24),
  so the opening cost is nil; the siege is where the gap is
  (40-51 GST attacks), and there the enemy is all around.
- A sweeping rat faces away from the centre half the time — but
  it currently senses ~nothing anyway (7/300 rat-turns), so the
  downside is nil.
- The sweep could make rats sense GST's mass while dispersed
  (in transit) and RETREAT on negative parity (C37 refined —
  the M105 shape). Watch babies10 at r50 in the screen logs:
  if the blob thins vs s14 (11@r50 GST ab), the sweep is
  scattering the march.
- C38 noise: judge by the pass bar + the probe counts, never by
  single games.

## Verdict — DEAD, REVERTED (screen 30, 2026-12-05 ~23:50 EST)

Screen 30: 1-9, gate 10/10 PASS. GST 150/166 (s14: 122/142 —
ab +28, ba +24, net +52), SPAARK 152/62 (s14: 166/155, net
-107), sprint 180/237 (s14: 300/267, net -150), usquals
191/203 (s14: 181/207, net +6); finalsbot Large ab L r100
(s14: L r344, -244); **benchbot Medium ab W r1080 by king
destruction — canary win HELD in a better shape** (kill
instead of points; gate: kingsSeen=[3,4,10938] — a 2nd king
FORMED in that game). Net Small ≈ -199. F6 DEAD on the bar
(net Small much worse; two catastrophic early losses: SPAARK
ba L r62 with babies10=6@r25 — thin blob — and finalsbot Large
ab L r100 with the king at 18 HP despite 12 babies within 10
and a healthy bank 1522@r100 — a pure combat loss, fast).
RatKing.java does NOT call faceFightDirection, so the king's
facing is untouched — the early collapses are not the king
sweeping.

Falsifier MIXED (siege probe, F6+TEMP, one GST Small ab game,
L r150 reproduced exactly): opportunities in the siege rose
7 → 14 (bar ≥20 — NOT met, but doubled). Of the 14: 2 could
bite (canAtk=true — they acted); 3 did nothing (NONE, facing
mismatch, action ready); **6 had the action already spent
before doAttack (actReady=false — now the DOMINANT
bite-blocker, 6/11 opportunities)**. Baby bites in GST ab
(python, king separated): s14 = 6 → s30 = 2 (bar ≥10 — FAILED);
grabs 7 → 4. The sweep created sensing but the rats still don't
bite — because the action is gone before doAttack runs, and
because runMarch/runReturn never call doMicro at all (a
MARCH/RETURN rat adjacent to an enemy collects/walks past it
instead of fighting). Next (screen 31): F7 — fight before
collect/transfer: gate every pre-micro tryPickUp and the M95
transfer on no-adjacent-enemy, and let MARCH/RETURN rats micro
when an enemy is adjacent.
