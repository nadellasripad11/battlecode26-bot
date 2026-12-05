# Miner round 25b (builder round 25, 2026-12-05 ~15:30–17:00 EST) — M104 throw asymmetry RESOLVED; C37 vision/facing finding

## M104 — RESOLVED (the throw is not the bottleneck; the GRAB never happens)

### The correction chain (three readings, only the last is right)
1. **Round 19 reading (WRONG):** "Feeds are rare because ratnap CARRIES are rare." (No data — assumed.)
2. **Round 25 reading (WRONG):** ThrowDump + DebugActions join on the set-#5 GST Medium ba replay: "we ratnap 81× but throw 0×; GST throws 83×." Counted RatNap actions by ACTOR team. (Misread — see C37.)
3. **Correct reading (this note):** DebugActions' RatNap lines include VICTIM-turn self-naps (actor==target). Only actor!=target lines are grabs. True grabs in the probe replay (GST Medium ba, bit-for-bit set-#5 baseline, L r327): **GST 83, us 0.** The 81 T2 "ratnaps" were all self-naps — our rats being carried by GST, logging a RatNap on their own turn.

### Evidence (probe game `matches/Version41-vs-bossbot-on-DefaultMedium-ba-m104probe.bc26`, GST Medium ba)
- RatNap events parsed: 148. Self-naps (actor==target): 65, ALL T2 (us). True grabs (actor!=target): 83, ALL T1 (GST). **Our true grabs: 0.**
- Every self-nap rat was grabbed by GST 2–7 rounds earlier (e.g. r21 GST 11336 grabs our 13684 → r23 self-nap by 13684 → r25 re-grab by 11336). Self-nap = victim-side RatNap record (carried-state/release marker; exact trigger unproven — the counting rule is what matters).
- ThrowDump on the same replay: throwsA (GST) = 83, throwsB (us) = 0, feeds 0/0. **GST's grab→throw ratio is 1:1 (83 grabs → 83 throws).** The throw branch (tryThrow + forced throw at carryingTurns≥8) is NOT broken — it works fine when a grab lands. There is just never anything for us to throw.
- TEMP-print probe ([M104-CARRY]/[M104-THROW-FAIL]/[M104-DROP] in doMicroInner + tryThrow): **ZERO lines in the probe simlog** — the carrying branch never runs. Consistent with 0 grabs (not print loss: [RAT]/[FORT]/[KING] prints appear normally in the same simlog). TEMP prints reverted (0 refs in src/), clean base re-verified (kill W r245, GST Small ab L r131 exactly).

### Cross-game confirmation (true grabs + RatAttack counts, DebugActions)
| Game | Our attacks | Opp attacks | Our grabs | Opp grabs |
|---|---|---|---|---|
| GST Medium ba (probe) | 12 | 214 (GST) | 0 | 83 |
| GST Medium ab (-m75) | 14 | 131 (GST) | 4 | 68 |
| GST Small ab (-m75) | 15 | 77 (GST) | 1 | 55 |
| finalsbot Large ab (kill, -m104clean) | 6 | 204 (finalsbot) | 1 | 181 |

**Our rats attack 6–15× and grab 0–4× per game; winners attack 77–214× and grab 55–181×.** Our rats essentially DO NOT FIGHT. (In the kill game our 6 attacks / 1 grab are consistent with the kill shape: the kill is king bites + traps + cat scratches (C28: 29 scratches, 580 dmg), not our rats fighting.)

### C37 — the binding constraint is FACING / VISION, not micro choice (NEW)
- **Baby-rat vision is a 90° cone, radius √20 (~4.5 tiles)** (spec / quick reference). `senseNearbyRobots` respects the cone: a rat senses only what is in front of it. Our rats forage/retreat facing AWAY from the fight, so they do not sense GST's rats even when adjacent. Evidence: probe simlog `[RAT r200]` lines show `enemyD=999999` (nothing sensed) for our rats at r200 while GST's mass is killing our king nearby. [RAT] micro counters: our rats accumulate **0–3 micro turns by r100–200** (GST Medium ab), 11 in the kill game — doMicro almost never runs.
- **The micro gate is downstream of sensing.** `BabyRat.run()` line 89 requires `enemyInMicro || heardInMicro || catInMicro || kingGuard` — all need a SENSED enemy (or a heard one). With nearestEnemy null, the gate is closed (heardInMicro excepted — see below) → doMicro never runs → doAttack never runs → 12 attacks, 0 grabs. `isReserveForager()` returns false (reverted) — NOT the cause. Every rat can fight; none can see.
- **The grab condition compounds it.** `canCarryRat` requires adjacent + visible + (victim facing away OR victim less HP OR victim is an ally) (spec ratnapping rules). GST's rats are full-HP facing TOWARD us → not grabbable (we grab 0–4×). Our rats face away (foraging/retreating) + get wounded → grabbable (GST grabs 55–181×). The asymmetry is victim state, not grabber skill — and our doAttack's ratnap branches are dead code in practice.
- **heardInMicro does not convert.** The rally wire (SQ_ENEMY → heardEnemyLoc) works, and the gate admits heard-only micro — but doMicroInner's cascade scores only SENSED robots. With nothing sensed, diff=0, healthRatio=99 (→ bold), and the cascade has no heard-enemy steering: the rat does not close on the heard location, doAttack finds nothing, the turn is wasted. The rally tells rats WHERE the enemy is; nothing makes them FACE or WALK there.
- **Turning is cheap.** `TURNING_COOLDOWN = 10` (= 1 round on the turning track, separate from the action track); `THROW_RAT_COOLDOWN = 20` (= 2 rounds); `CARRY_COOLDOWN_MULTIPLIER = 1.5`; `SAME_ROBOT_CARRY_COOLDOWN_TURNS = 2`; auto-drop after 10 rounds (spec). A rat can turn to face a heard enemy without blocking its action. Movement re-faces the rat toward its destination, so a bare turn is undone by the next move — the fix must STEER MOVEMENT toward the heard enemy, not just turn.
- **What this corrects:** M79's "trigger geometry unreachable" (wrong — the trigger is SENSING, not geometry); M68 round-19 "carries are rare" (wrong) and round-25 "carries are common, throw is the bottleneck" (wrong — true grabs are 0–4/game; the throw works 1:1 when a grab lands); M102/M102b's "attack-choice overrides can't fix a positioning problem" (refined — the positioning problem is FACING, and the overrides never run because sensing never fires). M104 the diagnostic is CLOSED; the mechanism it points to is M105.

## M105 (NEW) — heard-enemy convergence (face + walk to the heard fight)
- **Idea:** when doMicroInner runs with zero sensed enemies but a fresh heardEnemyLoc (≤2 rounds, dist²≤64), take one step toward heardEnemyLoc (Nav.goTo — the rat walks facing the enemy) and return. Next turn the rat senses the enemy (within 4.5 tiles, in cone) → real micro engages → attack/grab. This is the missing link between the rally wire (which works) and the cascade (which only scores sensed robots).
- **Scope guard:** fires only inside doMicroInner (micro already admitted via heardInMicro) with nothing sensed — it cannot displace foraging (the rat is already in micro) and cannot break the kill's stay-home shape for rats not in micro. No ally gate in v1 (measure first).
- **Falsifier (GST Medium ab/ba):** our RatAttack count rises (from ~12–14 toward GST's ~130–214 scale, or at least 3×) AND death rounds +100 or a win; kill must hold W r245; benchbot win must hold. If it just feeds single rats into the mass (death rounds worse, attacks flat), kill it. If it converts, it is the first mechanism that attacks the actual binding constraint (C37) rather than a downstream branch.
- **Status:** designed, NOT yet built (next in round 25).
