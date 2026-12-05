# M93 — Post-trade delivery (round ≥ 300 only) — NEW delivery variant (a)

## Why this one can work where M91 could not

M91 proved the r245 kill is a knife's-edge accident of the exact M32
economy: +20 cheese at r120 broke it (finalsbot Large ab L r353).
M91's station-transfer clause fired BEFORE the kill (r118–120). M93
fires ONLY after round 300. The kill game ends at r245 — the gate
cannot touch it by construction, not by tuning. The finalsbot screen
game must reproduce W r245 EXACTLY (bit-for-bit); if it does not, the
implementation is wrong, not the idea.

What M93 targets: the long games. Set #4's wins are benchbot 4/10
(Medium ab r842, Medium ba r665, Large ab r2000pts, ZeroDay ab
r2000pts) and 3Mice 3/10 (Meow ab r602, ZeroDay ab/ba r2000pts) plus
starters 20/20. In those games the freeze persists past r300 (lecture
Small ba: 17 holders, 540 raw at r375, trans flat 770 from r125) and
delivered cheese is points (backstab: 0.2 cheese leg) plus spawns.
GST/SPAARK games end r286–r360, so M93 barely fires there (GST ba has
27 rounds of r≥300) — it is NOT a GST fix. It is a benchbot/3Mice/
starters fix, worth +2–4 wins on a set if it converts losses.

## Design (one block in StateUpdater.decide, after SOS/DEFEND, before BUILD_KING)

```java
// M93 post-trade delivery (round >= 300 only). A rat carrying >= 40 raw
// that is NOT in a fight (no sensed enemy, no fresh heard enemy) and NOT
// assembling (not within dist^2 18 of the form point) delivers first.
// The finalsbot kill game ends at r245, so this gate cannot touch it by
// construction. Targets the long points games (benchbot / 3Mice r2000),
// where delivered cheese is points and spawns.
if (G.roundNum >= 300 && raw >= 40 && G.nearestEnemy == null &&
    (Micro.heardEnemyLoc == null || G.roundNum - Micro.heardEnemyRound > 2) &&
    !(G.formLoc != null && G.myLoc.distanceSquaredTo(G.formLoc) <= 18)) {
    return G.RETURN;
}
```

Notes on what it does NOT do:
- No unconditional trip: the no-enemy + not-assembling conditions keep
  rats out of active fights and out of a filling form. The only rats it
  moves are carriers walking to a distant form (4–30 tiles away) or
  carriers standing on cheese with 40–99 raw (the (e) block would keep
  them collecting; M93 sends them home).
- No change before r300: the gate is a round-number check; pre-r300
  behaviour is identical code-path. Bytecode cost is one comparison
  per rat-turn (negligible; M50's bytecode-tip hypothesis was never
  proven, and the GST-ab exact-reproduction canary below tests it).
- Threshold 40 matches the existing (e)-block return threshold; a
  lower threshold would send rats home with tiny loads.
- It does NOT hoist RETURN above SOS/DEFEND (M36/M49, both
  kill-breakers) and does NOT touch the r125–250 trade window at all.

## Falsifier / screen bar (tag -m93)

- finalsbot Large ab: **W r245 EXACTLY** (hard fail — gate means zero
  effect; expect bit-for-bit reproduction).
- GST Medium ab: **L r286 EXACTLY** (gate never fires — game ends
  r286 < 300; bit-for-bit canary for the bytecode question).
- GST Medium ba: death round within ±15 of r327 (gate fires r300–327;
  a small shift is acceptable, a big regression is not).
- benchbot Medium ab: win holds (any win — destruction or r2000pts).
- M24 gate 4/4 PASS on every replay.
- Mechanism check: CurveDump trans curves on benchbot Medium ab +
  GST ba — transferred must rise after r300 vs the M85 baseline
  (benchbot screen: transA r200 ≈ 250; GST ba transB r200 ≈ 90).

## Verdict (builder round 21) — SAFE BUT NET-NEGATIVE, REVERTED. No set.

Screen (tag -m93, gate 4/4 PASS): finalsbot Large ab **W r245
EXACTLY** (kill holds, bit-for-bit — the r300 gate cannot touch it, as
designed); GST Medium ab **L r286 EXACTLY** (bit-for-bit canary passes);
GST Medium ba **L r327 EXACTLY** (no shift); benchbot Medium ab **W
r1234** (win held by king destruction, but **392 rounds SLOWER** than
the M85 baseline W r842). No win appears, GST death rounds unchanged —
fails the brief's set bar (kill holds AND a win appears or GST death
rounds improve).

Mechanism check (CurveDump --step 100, benchbot Medium ab): curves
IDENTICAL through r300 (r100/200/300 trans 90/580/1305 both), then
M93's transferred is LOWER than baseline at every sample (r400 2388 vs
2445, r600 5318 vs 5545, r700 6338 vs 7040, r800 7348 vs 8280) and
babiesA is lower too (r700 24 vs 32). The clause fires (the game
diverges post-r300) but the net effect is NEGATIVE: pulling rats out of
the form/fight to deliver thins the army, benchbot's king survives
longer (kingsB r800 5771 vs 1), and total collection drops more than
the delivery adds. Delivery-by-conversion loses to the collection it
displaces — the same opposition M92 found (coherence vs collection).
Reverted (0 refs); clean base re-verified tag -m93clean.
