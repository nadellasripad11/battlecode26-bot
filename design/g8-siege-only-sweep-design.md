# G8 — siege-only sweep: F6's facing sweep, gated to the siege (screen 37, tag -b2s37)

## The idea (held from round 4; F6 variant)

F6's facing sweep (rotate the no-information facing 45°/turn,
per-rat phase) DOUBLED siege bite opportunities (7→14) but broke
other games: SPAARK ba L r62 (thin blob, march scatter) and
finalsbot Large ab L r100 — and baby bites FELL 6→2 despite the
opportunities. The sweep fired EVERYWHERE, including the march,
where rats sensed GST's mass while dispersed/in transit and
RETREATED on negative parity (C37 refined — the M105 shape).
This screen keeps F6's sweep but fires it ONLY during a siege
(enemy mass within range of our king), never during the march.

## Why the siege gate is the untested half

- The opportunity gain (7→14) is real and was measured on a
  TEMP probe (F6+TEMP, GST Small ab, siege window r≥100).
- The bite failure (6→2) is confounded: in the F6 probe, 6/11
  opportunities had the action already spent before doAttack —
  but the C39 s14 siege probe found only 1/7 spent-action on the
  clean baseline. F6's sweep itself likely caused the spending
  (scattered rats into trap/throw actions). Confining the sweep
  to the siege should keep the opportunity gain while restoring
  the s14 spending rate — IF the action-spent blocker was
  F6-build-specific. That is the bet.
- The march-scatter mechanism is removed by construction: at
  r25 the king is not threatened (GST arrives r43–50), so
  sosActive is false and the sweep cannot fire during the opening
  march. The blob marches with the s14 default (rally/centre).

## The change (one function, Micro.faceFightDirection)

The no-information fallback legs (rally, then centre) become the
rotating sweep ONLY when the rat is in a siege: `G.sosActive &&
G.sosLoc != null && myLoc within 12 tiles (dist² ≤ 144) of
sosLoc` — the SOS defence radius (BabyRat step 2b). Real
information keeps priority (nearest sensed enemy, fresh heard
enemy, avgEnemyLoc) — the sweep is only the no-information
default, exactly as F6. Sweep direction:
`G.DIRS[(G.turnCount + G.myID) % 8]` — one 45° step per turn,
per-rat phase so the blob's cones cover all 8 directions at any
turn. Everywhere else → the s14 default (rally, then centre).
The king never calls faceFightDirection (unchanged).

## Falsifier / pass bar (vs s14 baseline: GST 122/142, SPAARK
## 166/155, sprint 300/267, usquals 181/207; finalsbot Large ab
## L r344; benchbot Medium ab W r2000pts)

- Mechanism (TEMP probe, G8+TEMP, one GST Small ab game, window
  r≥100, DIAGNOSTIC ONLY): adjacent-sensed opportunities in the
  siege ≥ 14 (F6's doubling; s14 has 7).
- Combat (python-counted, king separated): baby-rat bites in
  GST ab ≥ 10 (s14: 6; F6: 2).
- Screen pass bar (standing): benchbot Medium ab win HOLDS
  (W r2000pts) AND net Small improves AND no s14 win is lost.
- GUARD — F6's catastrophic shapes must not recur: SPAARK ba
  ≥ r100 and finalsbot Large ab ≥ r200. If either collapses
  early → DEAD even if the net is positive (the sweep is
  scattering the siege defence, not the march).
- If opportunities rise but bites don't (F6's shape) → DEAD
  (the sweep creates sensing that doesn't convert; the
  bite-blocker is elsewhere, not the march).

## Verdict — DEAD, NO-OP, REVERTED (screen 37, 2026-12-06 ~13:00 EST)
Screen 37: 1-9, gate 10/10 PASS. **ALL 10 games BIT-FOR-BIT
IDENTICAL to s14** (GST 122/142, SPAARK 166/155, sprint 300/267,
usquals 181/207, finalsbot Large ab L r344, benchbot Medium ab
W r2000pts — every round EXACT). Net Small 0. The sweep never
fired (or fired with zero effect). Most likely mechanism
(inferred from the bit-identical result + F6's probe, not directly
TEMP-probed — a probe would change the build per C38 and the
verdict is already decisive): the sweep leg and the siege gate are
mutually exclusive in practice — rats near the distressed king
always carry heard/avg/sensed enemy info (legs 1–3 take priority),
so the no-information branch where the sweep lives never executes
for them; F6's opportunities came from no-information rats AWAY
from the king (transit/shuttle), which the siege gate excludes.
The facing-sweep family is CLOSED (F5 centre-facing, F6 ungated
sweep, G8 siege-gated sweep — all dead). Do NOT re-run sweep
variants. Revert verified bit-for-bit (benchbot W r2000pts
reproduced exactly). OPS: a service restart during the first
screen-37 attempt wiped /usr/lib/jvm (restored from
~/workspace/tools/jdk-21, Temurin 21.0.13.1) and killed wave 1
mid-run (4 empty logs, no replays); wakatime watcher pid 9300 was
dead, restarted (new pid 1922). Clean re-run completed.
