# E3 — Early 2nd king on Small (screen 21, tag -b2s21)

## Diagnosis (why this, why now)

The numbers gap is now the binding constraint. GST grows 16→25
via a 2nd king (~r190) while our army caps at 16–19 and bleeds
18→13→9 r100-200 (s19 sprint ab) with no re-spawns. Our formation
gates NEVER open on Small — in every screen game kings=1:
- Cheese gate: `globalCheese - 50 >= (kings+1.5)*600` = 1550 for
  1 king. Our bank peaks ~790 (sprint ab s19) and falls. Never
  reached on Small.
- Cost gate: `ratCost >= costThreshold * 1.8` = 64.8 on Small.
  ratCost ≈ 50 at 16 rats (cost = 10 + 10*(rats/4)). Never
  reached — the army can't grow past 16 BECAUSE the spawn gate
  closes at cost > 36, so the cost that would open formation is
  unreachable. The two gates deadlock each other.

GST forms its 2nd king with the same gate shapes because its bank
is deep (trans ~6/round vs ours ~3.2) and its army reaches 21+
(cost 60-70). We cannot copy their numbers — we have to open the
gates at OUR economy's level.

## The change (Small-only, first 2nd king only)

In `RatKing.manageFormation()`, when `area <= 529` (Small) and
`kings == 1`:
- Cheese floor: 1550 → **650** (bank level actually reached ~r100
  in sprint-like games; thin games never open it — safe no-op).
- Cost floor: 64.8 → **45** (14 rats: cost = 10+10*(14/4) = 45;
  at 16 rats cost = 50 ≥ 45).
- Mine scoring: **+500 for the current harvest mine**
  (`G.harvestMineLoc`) — the blob is THERE, so assembly (7+ allies
  in the 3x3, engine gate via `canBecomeRatKing()`) completes
  fast instead of the blob walking to a far mine and timing out
  (the M70 failure mode on the old base).

Everything else unchanged: r ≥ 100, mines ≥ 2×kings, mine ≥ 6
tiles from any king (the harvest mine is 7.8 tiles out, dist²=61
≥ 36 ✓), threat ≤ 60 (the king's threatOf is blind at range —
s5 — so it passes), clear3x3, caps. Medium/Large keep the GST
gates exactly (benchbot canary untouched).

## Why this is not screen 4 again

Screen 4's 2nd-king poison was BABY-initiated formation at a
FORWARD mine ([10,21]) away from the blob: it formed ~r100,
doubled the spawn drain (bank 835→83 in 25 rounds), and died by
r200. E3 is KING-gated (not baby-initiated), AT the rally mine
with the blob present (defended, assembling fast), and the spawn
reserve (150 at 8+ rats) still applies. The drain risk is real
and is exactly what the falsifier measures — but the formation
path, the location, and the army around it are all different
from s4.

## Falsifier / pass bar (vs s14 baseline)

- A 2nd king FORMS in a Small screen game (gate output
  `kingsSeen` shows a 2nd king id, or FORT2 kings=2) AND
  (Small death rounds +100 OR a Small win OR trans@r125 up with
  bank alive at r200), or the screen pass bar (benchbot Medium ab
  win HOLDS, net Small improves, no s14 win lost).
- If it forms and dies by r200 with the bank drained (s4 shape:
  bank → 0 in ~25 rounds, army collapses), E3 is dead.
- If it NEVER forms (gates still don't overlap — e.g. the bank
  never reaches 650 while cost ≥ 45, or clear3x3 fails on the
  harvest mine), E3 is dead as a no-op: the deadlock is elsewhere.

## Verdict — DEAD (no-op), REVERTED (screen 21, 2026-12-05 ~22:00 EST)

Screen 21: 1-9, gate 10/10 PASS. GST 122/142 EXACT, SPAARK 166/155
EXACT, sprint 300/267 EXACT, usquals 181/199 (s14: 181/207, +18);
finalsbot L r344 EXACT, benchbot Medium ab W r870 by king
destruction (s14: W r2000pts — win HELD in a better shape; the
ungated +500 harvest-mine bonus changed the Medium formation-mine
choice). Net Small vs s14 +18 — one game wobbling, the rest
bit-for-bit. The gates NEVER opened on Small: TEMP-print probe
([E3-PROBE], usquals ab) printed ZERO times, formLoc never set;
gate output kingsSeen=[3,4] in every Small game. The bank never
reaches 650 while cost ≥ 45 at r≥100 (usquals ab bank 1025@r75 →
425@r100 — the round gate blocks while the bank is deep, the
cheese gate blocks once it opens). The +18 is C38 cross-build
noise, not a mechanism effect. Revert verified bit-for-bit
(benchbot W r2000pts reproduced exactly); src/bossbot2 back to
the screen-14 build. The formation path stays closed on Small
until the bank is deep AT r100 — see E4 (bank conservation).

## Risks

- Double spawn drain (two kings spawning every even round at
  ~50-70 each ≈ 60/round vs trans ~3-6/round). The bet: the extra
  rats raise trans (more harvesters) AND win the fight (mass
  16→24 at the mine → parity vs GST's 16-21 → fewer deaths), so
  the drain pays for itself. The screen measures the bank curve
  directly.
- The 2nd king at the rally mine splits the defence (two kings
  to guard). Mitigated: it forms AT the blob, which is the
  defence.
- Assembly timeout (60 rounds in StateUpdater, then 100-round
  cooldown) if the blob is not at the harvest mine when formLoc
  is set. The +500 scoring bonus is the mitigation.
