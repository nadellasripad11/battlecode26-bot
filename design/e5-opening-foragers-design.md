# E5 — Opening foragers (screen 23, tag -b2s23)

## Diagnosis (why this, why now)

The ONE number no screen has moved: trans@r100 is 80–135 for us
vs 170–500 for the opponents (usquals ab s20: us 80, usquals 500;
sprint ab: us 135, sprint 170; GST ab ~55 vs GST ~900 by r125).
Every screen has attacked the fight phase, the spawn gates, or
the bank — but the gap opens in the OPENING (r25–100), before
any of those mechanisms matter. The blob marches to the centre
probe (r1–25), finds ONE mine, and harvests it — while dispersed
opponents collect from r1 across all mines. One mine's spawn
rate caps our throughput (screen-10 autopsy: one mine feeds 16
rats at ~0.2–0.5/round); the opponents harvest 4 mines at once.

## The change (time-boxed dispersion, r1–50 only)

In `BabyRat.runMarch()`, when `G.roundNum < 50` AND the rat
senses no enemy: instead of the blob station, the rat marches
to its ASSIGNED mine — `G.mines[G.myID % G.mineCount]` (known
mines only; falls back to the blob station when no mine is known
yet). 4 rats per mine on Small (16 rats / 4 mines). At r50 the
window closes and every rat resumes normal blob MARCH (stations
around the rally mine). The existing safety valves still apply
throughout: step-2 retreat (outnumbered rat rallies to the king),
step-3 micro (enemy in range → fight), G2 parity gate in
decide(). The king, spawn, rally, and station-transfer rules
are unchanged.

## Why this is not M73 again

M73 (old base) spread 16 rats PERMANENTLY, 1 per mine across 6
mines, and they were eaten 1v2/1v3 in the field all game. E5 is
different in three ways: (1) TIME-BOXED to r1–50 — the enemy
mass arrives ~r50–75, and by then the rats are back in the blob;
(2) 4 PER MINE, not 1 — a group that can win a forager skirmish,
which is GST's own opening shape (their foragers also spread);
(3) the convergence is by the clock, not by a squeak chain, so
it cannot fail to propagate (the M73/C31 failure mode).

## Falsifier / pass bar (vs s14 baseline)

- trans@r100 ≥ 200 in GST/SPAARK Small ab (s14: GST ~55,
  SPAARK ~80) AND babies@r100 ≥ 14, or the screen pass bar
  (benchbot Medium ab win HOLDS, net Small improves, no s14 win
  lost).
- If babies@r50 < 12 (early wipe — dispersed rats eaten before
  convergence, M73's shape), E5 is dead immediately.
- If trans@r100 rises but the blob fails to re-form at r50
  (rats strung out, babies10 < 8 at r75), the convergence is
  broken — dead.

## Risks

- First contact is r25–30: dispersed rats WILL meet GST/SPAARK
  foragers r25–50, before convergence. The 4-per-mine grouping
  and the retreat/micro valves are the mitigation; the screen
  measures babies@r50 directly.
- Newborns (spawned at the king) know few mines early — their
  `mineCount` is small, so `myID % mineCount` may assign the
  same mine to many rats until knowledge spreads. Acceptable
  for a 50-round window; the spread improves as squeaks
  propagate.
- The rally mine may be left unharvested r1–50 (only ~4 rats
  there) — the blob's economy starts at r50 instead of r25.
  The falsifier's trans@r100 number is net of this.
