# F8 — Stand and bite in contact (screen 32, tag -b2s32)

## Diagnosis (C39 + siege probes on s14, F5, F6)

- Baby-rat bites in GST Small ab (python, king separated):
  s14 = 6, F5 = 2, F6 = 2. Grabs: s14 = 7, F5 = 4, F6 = 4. The
  king does 13-16 of our 18-19 attacks. GST bites ~62-92 and
  grabs 41-43.
- s14 siege probe (GST Small ab, L r122 reproduced exactly, 7
  opportunities in r100-122): 2 could bite (both did); 1 had a
  spent action (raw=0, state=2 — NOT the transfer or a pickup,
  so the spender is a cooldown carryover, likely a trap/throw
  the previous turn — a minor 1/7 effect); **2 did nothing
  (NONE) with the action ready — the rat faced 90° / 180°
  away from an adjacent enemy it sensed** (r112: dir SOUTH,
  enemy EAST; r114: dir SOUTHWEST, enemy NORTH). F5's probe had
  the same shape; F6's siege probe had 3 NONEs.
- Why the rat faces away: the micro cascade's RETREAT. When the
  rat senses GST's mass without parity (C37 refined: sensing
  without parity triggers RETREAT), the cascade moves it away
  from the enemy — and movement re-faces the rat to the move
  direction, i.e. AWAY. Then doAttack runs with the enemy
  behind the rat: canAttack=false, canCarryRat=false, and the
  rat does nothing (NONE) while being bitten. Retreating 1
  tile/turn does not escape — GST follows at the same speed and
  stays adjacent — it just forfeits the bite.
- F7 died as a no-op (9/10 games bit-identical to s14) because
  its gates addressed spenders (transfer / ungated pickups)
  that don't fire in s14's game, and MARCH/RETURN rats are
  never adjacent to a sensed enemy at step-6 time. The F6
  probe's 6 actReady=false cases were F6-build-specific and do
  not transfer to s14 (C38).

## The change — don't retreat in contact

In `Micro.doMicroInner()`, after the carrying branch and after
bold/inRetreat are computed, add a stand-and-bite override:
if an enemy BABY rat is ADJACENT (sensed) AND the cascade
would RETREAT (inRetreat) AND no cat is within 9 (dist²) AND
the rat is not carrying AND the rat is not standing on a
rat-trap tile — then SKIP the cascade movement: turn to face
the nearest adjacent enemy (if turning ready), run doAttack(),
tryPickUp(), and the Presence squeak, and return. The rat
stays in place and bites instead of retreating 1 tile and
forfeiting the bite.

This preserves GST's cascade everywhere else: bold rats still
advance (the override is gated on inRetreat), cat safety and
trap avoidance still apply (the guards), carrying rats still
throw (the carrying branch runs first), and the distressed-king
bold override still wins (it clears inRetreat before the
override is evaluated). It changes exactly one case: retreat
while already in contact.

Why this is not M105/M107: those were old-base, trigger-based
(walk/turn toward a HEARD enemy) and fed lone rats to the mass.
F8 fires only on ADJACENT, SENSED enemies — contact already
forced — and only suppresses a retreat that cannot escape
anyway. It sends no rat toward any enemy.

## Falsifier / pass bar (vs s14 baseline: GST 122/142, SPAARK
## 166/155, sprint 300/267, usquals 181/207; finalsbot Large ab
## L r344; benchbot Medium ab W r2000pts)

- Mechanism (TEMP probe, F8+TEMP, one GST Small ab game,
  window r≥100, DIAGNOSTIC ONLY — a probe game is not a screen
  result, C38): NONE lines drop from 2-3 to 0; the override
  fires (TEMP count of stand-and-bite turns) ≥5 times in the
  siege.
- Combat (python-counted, king separated): baby-rat bites in
  GST ab rise from 6 toward ≥12; grabs rise from 7 toward ≥12.
- Blob survival: babies@r125 in GST ab (CurveDump) improves
  from ~2 toward ≥6.
- Screen pass bar: benchbot Medium ab win HOLDS (W r2000pts)
  AND net Small improves AND no s14 win is lost.
- If NONE lines persist → the override never fires (the rats
  in contact are bold, not retreating — dead, and the facing
  problem is elsewhere).
- If bites rise but games still lose → the fight is lost on
  numbers even with biting (dead — the gap is army size, not
  bite rate; the cascade's retreat is vindicated).

## Risks

- Standing in contact means the rat takes the bite it would
  have fled from — but GST follows at the same speed, so the
  retreat doesn't avoid the bite anyway; it only forfeits ours.
  Watch babies@r125: if the army collapses FASTER (rats dying
  in place instead of living to regroup), the override is
  wrong and F8 dies.
- The override skips the cascade's king-kite priority when an
  adjacent baby is present and the rat would retreat — the
  bite is the immediate threat; accept the risk, the screen
  will show it.
- C38 noise: judge by the pass bar + the probe counts, never by
  single games.

## Verdict — DEAD, REVERTED (screen 32, 2026-12-05 ~23:55 EST)

Screen 32: 1-9, gate 10/10 PASS. **ALL 10 GAMES BIT-FOR-BIT
IDENTICAL TO s14** (GST 122/142, SPAARK 166/155, sprint
300/267, usquals 181/207, finalsbot Large ab L r344, benchbot
Medium ab W r2000pts — every round EXACT). Net Small 0. F8
DEAD as a no-op: the stand-and-bite override never fired (or
fired with zero effect) in any screen game. The rats that don't
bite are not in retreat-in-contact — when a rat is adjacent to
an enemy it either has parity (bold, cascade advances toward
the enemy) or never reaches doMicroInner via a path where the
override applies (unreachable enemy → state behaviour; the
NONE cases' rats were likely in FIGHT/DEFEND with the cascade
picking CENTER/stay, keeping a stale facing — the override's
inRetreat gate doesn't cover a staying rat).

RECOVERY NOTE: the revert deleted src/bossbot2 and the /tmp
s14 backup was gone (a VM replacement wiped /tmp — /tmp is
ephemeral; never keep the only backup there). Recovered all 9
s14 files from GitHub @4457768 via get_file_contents (0 F3-F8
markers; P1/R1 present), compiled clean, benchbot W r2000pts
reproduced exactly. A PERSISTENT backup now lives at
~/workspace/battlecode26-scaffold-backups/bossbot2-s14/ — use
that path for all future reverts, never /tmp. Also during this
screen a VM replacement wiped /usr/lib/jvm again (javac not
found at the F8 compile); restored from ~/workspace/tools/jdk-21
(Temurin 21.0.13.1) and restarted the wakatime watcher (new pid
2197).
