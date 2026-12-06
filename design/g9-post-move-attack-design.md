# G9 — post-move attack: MARCH/RETURN rats bite what they walk into (screen 38, tag -b2s38)

## The idea (genuinely new placement, not a re-run of F7)

F7's autopsy names the exact hole: MARCH/RETURN rats "are never
adjacent to a sensed enemy at step-6 time", so F7's decide-time
gate never fired. The hole is TIMING, not intent. BabyRat.run's
turn order is: (3) micro gate on the TURN-START sense — a rat
that senses no enemy skips micro; (6) behaviour movement — the
rat MARCHES to its station / RETURNS to the king and can ARRIVE
adjacent to an enemy it did not sense at decide time; (7)
end-turn facing — no attack anywhere after the movement.
doAttack only runs inside doMicroInner (step 3, before the move).
So a rat that walks head-on into a GST rat does nothing that
turn, and next turn it bites only if the enemy happens to be in
its (rally-facing) cone.

G9 closes the hole AFTER the movement: after the step-6
behaviour, sense adjacent enemies FRESH (radius² 2, enemy team —
sensing is cone-limited, so this catches exactly the "walked
into" case: the enemy in front, in the movement direction) and
run doAttack's selection over the fresh list. No turn-then-bite
(the turn is a separate variant if this shows promise but
underperforms); no trap fallback change; the attack only fires
when the action is still ready (runMarch/runReturn/runFight/
runDefend already called tryPickUp during the behaviour, so a
pickup displaces nothing — the attack is strictly additive on a
free action).

## Why this is not F7 (stated plainly, so it is not re-run blind)

F7 gated the PRE-move decide on adjacency to a STALE-sensed
enemy ("never adjacent at step-6 time" — the rat is not adjacent
YET, it becomes adjacent BY moving). G9 senses FRESH, AFTER the
move, when the rat IS adjacent. Same intent (non-fight-state rats
should fight), different time and different sense. If G9 also
comes back bit-identical, the post-move attack family is closed
too — the rats either never arrive adjacent in-cone, or the
action is always spent on pickups.

## Related: "last stand" is ALREADY in the code — do NOT build it

Reading the cascade while designing this: `doMicroInner` already
has `if (G.distressedKingNear()) { bold = true; inRetreat =
false; }` — rats within 25 tiles of a distressed king are
already bold and non-retreating (GST's own rule, ported). A
"no-retreat near the king" mechanism would be a no-op. The
retreat problem (C37 refined) is rats sensing the mass while
DISPERSED, away from the king — not the siege rats.

## The change (two small edits)

1. `Micro.doAttack()` → `doAttack(RobotInfo[] enemies)` (same
   body, parameter replaces `G.sensedEnemies`; the cat leg keeps
   `G.sensedCats` — canAttack guards stale entries). doMicroInner
   calls `doAttack(G.sensedEnemies)` (unchanged behaviour).
2. New `Micro.doAttackFresh()`: `G.rc.senseNearbyRobots(2,
   G.myTeam.opponent())`, then `doAttack(fresh)` if the action is
   ready. `BabyRat.run` calls it after the step-6 switch, before
   step 7 (faceFightDirection). It runs for MARCH/RETURN/CAT/FORM
   rats that reach step 6 (FIGHT/DEFEND rats that micro'd at step
   3 return early and never reach it; FIGHT rats that did NOT
   micro at step 3 DO reach it — that is the FIGHT-state version
   of the same gap).

## Falsifier / pass bar (vs s14 baseline: GST 122/142, SPAARK
## 166/155, sprint 300/267, usquals 181/207; finalsbot Large ab
## L r344; benchbot Medium ab W r2000pts)

- Mechanism (post-hoc DebugActions on the screen replay, king
  separated): baby-rat bites in GST ab ≥ 12 (s14: 6; F6: 2).
  If bites stay ~6, the post-move attack never fired (no
  adjacent in-cone enemy after movement, or the action is always
  spent on pickups) → DEAD.
- Screen pass bar (standing): benchbot Medium ab win HOLDS
  (W r2000pts) AND net Small improves AND no s14 win is lost.
- GUARD — trans must not fall: trans@r100 in GST ab ≥ 55
  (s14's level). If the attack eats pickups, trans falls and
  the economy (R1's lesson) breaks — DEAD even if bites rise.

## Verdict — DEAD, REVERTED (screen 38, 2026-12-06 ~13:15 EST)
1–9, gate 10/10 PASS. GST 128/151 (s14: 122/142, net +15),
SPAARK 159/171 (s14: 166/155, net +9), sprint 274/237 (s14:
300/267, net −56), usquals 181/206 (s14: 181/207, net −1);
finalsbot Large ab L r344 EXACT; benchbot Medium ab W r1620 by
king destruction (was W r2000pts — held, better). Net Small −33
(noise-level, driven by sprint −56). Falsifier FAILED: baby bites
in GST ab 5 (s14: 6; bar ≥12) — the post-move attack did NOT add
bites. It DID fire on the ratnap leg: true grabs 11 (s14: 5–7),
and ThrowDump shows throwsA=4 (the rewrite DOES throw, unlike
the old base's 0/81 — M104 was old-base; GST throws 36/41).
Trans guard PASSED (transA@r100 = 55, s14's level — the attack
did not eat pickups). The bite gap is explained in part by
phantoms (C40: ~55% of adjacent sensed enemies are off-grid, so
doAttack finds no valid target and the opportunity dies) and in
part by the ratnap-first ordering (walked-into taxi rats are
carriable, so they get grabbed, not bitten). Net −33 fails the
pass bar's "net Small improves" leg. No validation set. Revert
verified bit-for-bit (0 doAttackFresh/post-move matches;
benchbot W r2000pts reproduced exactly).
