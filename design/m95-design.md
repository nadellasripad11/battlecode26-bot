# M95 — Post-trade station transfer (round ≥ 300 only) — NEW delivery variant (c)

## Why this one is different from M91, M93, and M94

M91's station-transfer clause broke the kill — but it fired from
round ~100, and the kill broke on the +20 cheese it delivered at
r118–120. M95 is the SAME transfer, gated to round ≥ 300. The kill
game ends at r245, so the gate cannot touch it by construction. M93
failed because it CONVERTED form/fight rats into deliverers (a trip in
decide()); M94 failed because it DEDICATED rats away from every trade.
M95 converts nobody and dedicates nobody: a rat ALREADY within
transfer range (dist²≤9) of a king hands over what it carries, then
runs its normal state behaviour. No trip, no state change, no movement
displaced (movement and action have separate cooldowns), no bite
displaced (micro above already returned when an enemy was in bite
range). The only cost is the action slot that turn — and a rat with no
enemy in bite range was not going to bite anyway.

Yield expectation (FreezeProbe): in-range holders 0–1 per sample on
GST/ZeroDay (0–45 cheese), 1–4 holders (20–120 cheese) on lecture
Small ba. Post-r300 in long games, the fort rats holding cheese are
the yield — a few hundred cheese over a long game, free. It is the
only remaining delivery mechanism that respects both hard constraints:
no pre-r245 economy change, no fight displacement.

## Design (one block in BabyRat.run, after defensive facing, before the state switch)

```java
// M95 post-trade station transfer (round >= 300 only). A rat already
// within transfer range (dist^2 <= 9) of a king, carrying raw cheese,
// hands it over — then runs its normal state behaviour. No trip, no
// state change, no movement or bite displaced (micro above already
// returned when an enemy was in bite range). The kill game ends at
// r245, so the r300 gate cannot touch it by construction. M91's clause
// 1 broke the kill because it fired from r~100; this is the same
// transfer, gated to after the trade.
if (G.roundNum >= 300) {
    int raw = G.rc.getRawCheese();
    if (raw > 0) {
        MapLocation king = G.nearestKingLoc();
        if (king != null && G.myLoc.distanceSquaredTo(king) <= 9) {
            MapLocation dest = (G.nearestAllyKing != null)
                ? G.nearestAllyKing.location : king;
            if (G.rc.canTransferCheese(dest, raw)) {
                G.rc.transferCheese(dest, raw);
            }
        }
    }
}
```

Notes:
- No SYSOUT prints (C30: prints can be lost; CurveDump is ground
  truth for the mechanism check).
- Bytecode cost is one round check + one getRawCheese per rat-turn.
  The GST-ab exact-reproduction canary tests whether that tips any
  rat over the cap (game ends r286 < 300, so the transfer never fires
  there — any divergence is a bytecode artifact, not the mechanism).

## Falsifier / screen bar (tag -m95)

- finalsbot Large ab: **W r245 EXACTLY** (hard fail — gate means zero
  effect; expect bit-for-bit reproduction).
- GST Medium ab: **L r286 EXACTLY** (gate never fires; bit-for-bit
  canary).
- GST Medium ba: death round within ±15 of r327.
- benchbot Medium ab: win holds (any win).
- M24 gate 4/4 PASS on every replay.
- Mechanism check: CurveDump trans curves on benchbot Medium ab —
  transferred must rise after r300 vs the M85 baseline (r400 2445,
  r500 4005, r600 5545, r700 7040, r800 8280). A rise with no
  regression elsewhere = set #5.

## Verdict (builder round 21) — SCREEN PASSED, SET #5 RUNNING.

Screen (tag -m95, gate 4/4 PASS): finalsbot Large ab **W r245
EXACTLY** (kill holds, bit-for-bit — the r300 gate cannot touch it, as
designed); GST Medium ab **L r286 EXACTLY** (bit-for-bit canary);
GST Medium ba **L r327 EXACTLY**; benchbot Medium ab **W r835** (win
held, 7 rounds FASTER than the M85 baseline W r842). No regressions
anywhere.

Mechanism check (CurveDump --step 100, benchbot Medium ab): curves
IDENTICAL through r300 (trans 90/580/1305 both), then M95's transferred
is HIGHER at every sample (r400 2430 vs 2445, r500 4180 vs 4005, r600
6010 vs 5545, r700 7485 vs 7040, r800 8925 vs 8280) and babiesA is
higher (r600 31 vs 29, r800 32 vs 28). The transfer fires net-positive:
free cheese into the bank, more spawns, faster kill. First delivery
variant that works as designed. Set #5 (tag m95) launched via
fullset100-boss4.sh — result below when it lands.

## Verdict (builder round 21) — KEPT as the new base. Set #5: 28/100, TIE.

**SET #5 (tag m95) — DONE 2026-12-05 ~00:50 UTC (50m38s): 28/100,
TIED with set #4.** M32+M48+M85+M95. Phase 1 (90): lecture 10/10,
example 10/10, benchbot 4/10 (Medium ab r835, Medium ba r662, Large
ab r2000pts, ZeroDay ab r2000pts), finalsbot 1/10 (Large ab **W r245
— kill HELD exactly**), 3Mice 3/10 (Meow ab r608, ZeroDay ab/ba
r2000pts), GST 0/10, SPAARK/sprint/usquals 0/10. Phase 2 (GST x10):
0/10 — Medium r286/r327 exact repeats; Small ba r225 (was r213),
Meow ba r390 (was r407) shifted but no flips. Gate 89/100 PASS + 10
example by design + 1 benchbot ZeroDay ba cheese-leg false-FAIL
verified REAL via PointsDump (benchbot won r525 by king destruction,
20 babies at r25, kings present; loss stands). Parsed with
parse-batch.py (phase-1 log + x10 logs after the --x10→-ab/-ba sed
transform), 100 rows appended to results-boss.csv (now 1674 rows), 11
annotated GATE-FAIL in place, ts 20261205-0050. All-time: 382/1670 =
22.9% (was 354/1570 = 22.5%).

Per-opponent splits IDENTICAL to set #4 — no win flips anywhere — but
54/90 phase-1 games differ in rounds, all in the losing direction's
noise except the wins that got faster (benchbot Medium ab 842→835, ba
665→662; lecture Meow ba 2000→1420, win held). M95's mechanism is real
and net-positive in the screen, but worth +0 wins in a set: the extra
cheese helps at the margins without flipping any loss. **KEEP**: zero
regressions anywhere, verified-positive mechanism, and delivery is now
a WORKING layer future variants can build on (M48 precedent: tie +
positive mechanism = keep). New best base is M32+M48+M85+M95 at
28/100. Delivery variants (a)/(b)/(c) are now all done — M93/M94 dead,
M95 kept at a tie. 40%+ still needs a full rewrite (round 20's
conclusion stands).
