# M63 — Poverty-trap release (benchbot long losses)

## The gap (miner round 12 curves, set #1)
- benchbot Meow ba (L r907): army 16→8 at r300, then stuck at 7–8 for
  600 rounds while the bank oscillates 80–400; king starves r907.
- benchbot Meow ab (L r423): army 16→7 at r250, bank drains to ~65 by
  r350, army stuck at 8, king starves r423.
- Mechanism: the M2 starvation-guard floor (`cheese < 600 → target 8`)
  + reserve 150 (aliveRats ≥ 8) pin the army at exactly 8 whenever the
  bank is < 600. 8 rats can't out-collect 16, so the bank never crosses
  600, so the army never rebuilds — a poverty trap. The fix is NOT M33
  (M33 lowered the TIER thresholds 22/1200, 32/1800, 42/2500; the floor
  below 600 was never touched) and NOT M29 (early opener).
- ZeroDay ab (L r1297) is a DIFFERENT shape (army 25→8 in the r550–700
  trade despite numerical superiority — positioning/micro, not poverty);
  M63 may help its late rebuild (army 8, bank ~420 at r700) but is not
  aimed at it.

## What M63 builds (RatKing.trySpawn, ~6 lines)
- If `round >= 250 && aliveRats < 12 && cheese < 600`: target = 16
  (not 8), reserve = 60 (not 150). Rebuild to 16 on a 60 reserve
  instead of sitting at 8 and dying slowly. Spending the bank down to
  ~60 is a starvation risk (60 = ~6 rounds of buffer at 0 cheese) but
  the status quo loses anyway; 16 rats collect 2× the 8-rat rate, so
  the bank rebuilds if the new rats survive.
- Round gate >= 250 keeps the finalsbot Large ab r245 kill game
  byte-identical (the game ends r245; the rule can never fire in it).
- No change to BabyRat, Micro, Comms, StateUpdater, or the M2 tiers.

## Test (tag -m59)
- Screen: benchbot Meow ba (target: army rebuilds past 12 by r500,
  death later than r907, or a win), benchbot Meow ab (death later than
  r423 or a win), benchbot ZeroDay ab (death later than r1297 or a win),
  finalsbot Large ab (kill MUST reproduce r245 exactly — hard fail if
  not), 3Mice Meow ab (win MUST hold — r728 or a win; a loss is a hard
  fail, it's one of our 3 winner wins in the set).
- Pass bar: 2+ of the 3 benchbot targets improve by +50 rounds or flip
  to a win, AND the kill holds AND the Meow ab win holds. Else revert.
- If it passes: SET #2 on M32+M48+M50+M51+M63, 100 games, 4 concurrent,
  chunked-resume as needed, must finish by ~14:45 EST.

## Expected value
- Uncertain (~+0–2). Ceiling is the 4 long benchbot losses (Meow ab/ba,
  Medium ab r1066, ZeroDay ab r1297); only Meow ba/ab are pure
  poverty-trap shape. The rebuild depends on new rats surviving long
  enough to out-collect — the screen arbitrates.
