# Miner round 11 — M48-set games mined; cluster-safe designs M50/M51/M53/M58

## Mined: the M48 set's composition change (benchbot −1, 3Mice +1)

Replays verified by PointsDump (rounds match the CSV rows). Curves/kings/carry
in `mining/r11/`; M32 baselines from `mining/r7-final100/curves/` + `kings/`.

### 3Mice Meow ab W r728 — M48's win, mechanism-consistent
- Our king anchored (3,4), HP 600 until r700 (590 at end). Bank 1850–1950
  through r350, drained to 6 @r675, recovered to 200 @r728 — survived by
  ~50 rounds of bank. Second king formed r375 (id 12339, HP 570–478).
- Their king HP 600 until r650, then 540→360→200→40→20, died r728 — killed
  by DAMAGE, not starvation (their bank 4150). Our babies 13 late; theirs
  28→20 late. enemies25 at our king 23–28 from r350–475, then 14–19.
- M32 baseline (L r960): our army collapsed r650–700 (16→8), bank 0 @r825,
  king died r960 with 6–9 allies vs 21–26 enemies, HP 126.
- Read: the guard held the ring (13–14 allies vs 14–17 enemies late) and
  killed their approachers while our surviving rats killed their king.
  M48-correlated and mechanism-consistent — not probe-proven (step-25
  samples show nearest enemy 2.8–5.7, above the dist²≤2 trigger; firing
  between samples is inferred, not observed).

### benchbot Medium ab L r1066 — M48-NEUTRAL flip, not a regression
- Bank never recovered: 1860 @r25 → 680 @r100 → 700 @r125 → 365 @r500 →
  1 @r1000. Army 16 through r350, 16→11 @r375 (the trade), 8 from r475,
  never recovered. No second king formed (bank too low). King HP 512 from
  r50 (early bite), died slowly by starvation + HP drain.
- M32 baseline (W r1314): bank 13901 @r350, army grew 16→20 @r475 →32 @r725
  →41 late, cats 250 damage. The economy compounded; in the M48 game it
  never started (bank gap already huge by r350).
- M48 trigger never fired: nearest enemy ≥2.2 in all samples, mostly 4+,
  and the bank divergence opens before r100 (no enemy adjacent to the king
  that early). Verdict: noise flip, not mechanism. M48 costs nothing here.

### benchbot ZeroDay ba L r595 — M48-NEUTRAL flip
- Army 16v16 through r250, collapsed r425–475 (12→8→4→0 by r595); bank
  1205 @r125 → 85 @r425 → 0 @r575. King HP 600 until r525, died r595.
  Delivery worked (transB to 2690) — the r425 trade killed the army.
- M32 baseline (W r2000pts): army was ALREADY 4–8 babies r300–600 and
  survived; cats did 200 damage by r1750; points win. Survival at 4–8
  babies did not reproduce — same knife's-edge class as the example Meow
  flip. M48 trigger: nearest enemy ≥3.6 in samples. Verdict: noise flip.

### Net M48 value
- M48's true value is +1 (Meow ab) at 0 cost; the set's 27=27 understates
  it slightly (benchbot −1 is a flip, not a mechanism). The finalsbot
  kill is pure M32's (M48 most likely never fired there — round 10).

## M48 code facts (BabyRat.java:67)
- Trigger: enemy dist² ≤ 2 from our NEAREST king; guard: rat within
  dist² ≤ 81 (9 tiles) of that king AND the rat senses the king-biter.
  Assembling rats (BUILD_KING, microRange 2) enter micro via the guard.
- `G.nearestKingLoc()` is PER-RAT nearest (loops kingLocs + nearestAllyKing)
  — both kings are already covered. M54 (second-king guard) is a NO-OP:
  dropped, do not build.

## New designs (in design/)
- M53 form-anchored focus fire (rank 1, +1–2): M43's shared target with
  M48's leash — receiver fires only if rat within 9 of king AND target
  within 12 of king; no movement change; do NOT touch attackTarget.
- M50 guard radius 2 (rank 2, +0–1): trigger dist² ≤ 2 → ≤ 4. One constant.
- M58 guard-triggered king traps (rank 3, +0–1): king drops a rat trap
  toward the enemy when the guard triggers (reuse placeTrap2Out).
- M51 guard radius 12 (rank 4, +0–1): guard radius 9 → 12. Weakest evidence.
- Dropped: M54 (no-op), M55/M56 (~0, no data support), M57 (M41+M42 dead).

## Builder round 9 status at handoff
- M46 (carrier-first BUILD_KING, isolated from M38) screening now — GST
  ZeroDay ba/ab, Meow ab, lecture Small ba, finalsbot Large ab. 4 game
  processes live; no M46 rows in results-boss.csv yet (1174 rows).
- Queue after M46 resolves: M53 → M50 → M58 → M51. Screen each (2–4
  games, finalsbot kill must hold), then a 100-set on the best stack
  before ~14:30 EST (C17: 4 concurrent, not 5).
