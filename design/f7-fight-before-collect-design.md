# F7 — Fight before collect/transfer (screen 31, tag -b2s31)

## Diagnosis (C39 + F6 siege probe)

F6's siege probe (GST Small ab, L r150 reproduced exactly):
opportunities rose 7 → 14 (sweep doubled sensing, bar ≥20 not
met), but baby bites FELL 6 → 2 and grabs 7 → 4. Of the 14
opportunities: 2 could bite (they acted); 3 did nothing (NONE,
facing mismatch); **6 had the action already spent before
doAttack (actReady=false — the dominant bite-blocker, 6/11
opportunities)**. The sweep created sensing; the rats still
don't bite because the action is gone before doAttack runs.

Read in the code, there are two spenders before doAttack, and
a structural hole:
1. **runMarch() calls tryPickUp() UNCONDITIONALLY** (top of
   the function AND the at-station branch) — no adjacent-enemy
   gate. runReturn() likewise (`if raw < 100 tryPickUp()`).
   DEFEND and FIGHT already have the R1 gate
   (`nearestEnemy == null || nearestEnemyDist > 2`); MARCH and
   RETURN don't. A rat in MARCH/RETURN adjacent to an enemy
   spends its action on cheese before any fighting.
2. **Step 5 (M95 station transfer) is ungated** — a rat near
   the king carrying cheese transfers before its state
   behaviour. If transferCheese consumes the action (unknown
   from the probe — the spender is unidentified between the
   transfer and the ungated pickups), the rat's bite action is
   gone before doMicro runs.
3. **runMarch and runReturn NEVER call doMicro.** A rat in
   MARCH/RETURN adjacent to an enemy does not fight at all —
   it collects and walks past. Decide() returns MARCH when the
   rat senses no enemy OR fails the G2 parity gate (a lone rat
   sensing GST's mass gets MARCH, not FIGHT — C37 refined:
   sensing without parity triggers RETREAT). So a rat that is
   already IN contact (adjacent enemy) but parity-failed still
   walks away collecting instead of biting back — and biting
   back is pure upside in contact (the rat is being bitten
   anyway; a bite is 10 free damage).

## The change — fight before collect/transfer

Three small edits in `BabyRat.java`, all gated on the same
adjacent-enemy test DEFEND/FIGHT already use
(`nearestEnemy == null || nearestEnemyDist > 2`):
- (a) Gate runMarch's top tryPickUp, the at-station tryPickUp,
  and runReturn's tryPickUp on no-adjacent-enemy. Cheese waits
  one turn; the rat fights instead.
- (b) Gate step-5 M95 transfer on no-adjacent-enemy. The
  transfer waits one turn when an enemy is adjacent (the rat is
  next to the king; it transfers next turn). If transfer is
  free (no action cost), this is a harmless no-op; if it costs
  the action, it is load-bearing.
- (c) In runMarch and runReturn, BEFORE the collect/walk, if an
  enemy is adjacent (nearestEnemy != null && nearestEnemyDist
  <= 2), call Micro.doMicro() and return — fight in place
  instead of walking past the enemy. Narrow blast radius: it
  fires only in contact, which is rare for MARCH/RETURN rats.

Why this is not M105/M107: those were old-base, trigger-based
(walk/turn toward a HEARD enemy) and fed lone rats to the mass.
F7 fires only on ADJACENT, SENSED enemies — contact already
forced — and only reorders what the rat does with an action it
already has. It does not send any rat toward any enemy.

## Falsifier / pass bar (vs s14 baseline: GST 122/142, SPAARK
## 166/155, sprint 300/267, usquals 181/207; finalsbot Large ab
## L r344; benchbot Medium ab W r2000pts)

- Mechanism (TEMP probe, F7+TEMP, one GST Small ab game,
  window r≥100, DIAGNOSTIC ONLY — a probe game is not a screen
  result, C38): actReady=false opportunities drop from 6 to
  ≤2; NONE lines drop from 3.
- Combat (python-counted, king separated): baby-rat bites in
  GST ab rise from 2-6 to ≥10; grabs rise from 4-7 toward ≥15.
- Screen pass bar: benchbot Medium ab win HOLDS (W r2000pts)
  AND net Small improves AND no s14 win is lost.
- If actReady=false stays ~6 → the spender is neither the
  transfer nor the ungated pickups (dead — the action is spent
  elsewhere, likely the carrying/throw branch or an earlier
  doMicro call; needs a finer probe logging the action state
  after each step).
- If bites rise but games still lose → the fight is lost on
  numbers even with biting (dead — the gap is army size, not
  bite rate).

## Risks

- (c) could feed lone MARCH rats to the mass (M105 shape) —
  but it fires only in contact (adjacent enemy), where the rat
  is being bitten anyway; biting back cannot make contact
  worse. Watch babies@r25 / babies10 in the screen logs for a
  march collapse (F6's SPAARK ba babies10=6@r25 shape).
- (b) could delay transfers in a running fight and starve the
  bank — but it only delays by one turn per rat (the rat
  transfers the next turn it isn't adjacent to an enemy), and
  only for rats actually adjacent to an enemy (few).
- C38 noise: judge by the pass bar + the probe counts, never by
  single games.

## Verdict — (screen 31, to fill in)
