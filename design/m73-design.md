# M73 — Pack foraging (full-rewrite attempt: force allocation)

## Firsthand diagnosis (probe game, clean M32+M48, GST Medium ba L r305)

Run 2026-12-04 ~13:35 EST, `SYSOUT=true`, replay
`matches/Version41-vs-bossbot-on-DefaultMedium-ba-m73probe.bc26`, log
`simlogs/Version41-vs-bossbot-on-DefaultMedium-ba-m73probe.log`. [FORT] every
25 rounds, [KING] every 100:

- **No form ever sets** (`form=null` at r100/r200/r300). Bank is 1857 at r25
  but 662 by r100 (spent on the opening 16); the form gate needs cheese
  ≥1550 after r100, so it never fires. **The BUILD_KING pin does not engage
  in the losing games.** The "11–12 rats pinned at the form" story is wrong
  for this loss shape — the rats are not pinned, they are dispersed.
- **The army is dispersed foraging**: babies within 25 of the king = 0–3 all
  game (r100: 1). The king sits alone at [12,4] the whole game.
- **The king never senses the enemy** (`enemyD=999`, `mass25=0` every sample):
  no hair-trigger SOS, no M28 fortress, no DEFEND convergence — ever.
- **The army dies in the FIELD**: ratCost 50 (16 alive) at r100 → 30 (8) at
  r200 → 10 (~0) at r300, while the king is untouched (HP 600) until r250.
  Bank 662 → 0 by r250. King dies r305 by damage + starvation.
- Cause in code: `BabyRat.runExplore()` stations rats by
  `mines[myID % mineCount]` — 16 rats spread across 6 mines, each alone.
  GST's 16 arrive as a mass and eat the foragers 1v2/1v3 in the field
  (the r100–125 trade), then walk to the undefended king.

## The rewrite (ONE function, nothing else)

**Pack foraging**: foraging rats share ONE default destination — the nearest
known mine to the nearest allied king (the pack mine) — instead of each rat
taking its own mine by id. The pack forages together, next to the fort.

- `BabyRat.runExplore()`: default target becomes `packMine()`; the
  nearest-visible-cheese priority (`nearestCheese()` first) is unchanged, so
  rats still spread opportunistically to visible cheese.
- `packMine()`: nearest `G.mines[i]` to `G.nearestKingLoc()`; null if no king
  or no mine known (falls back to the old per-rat mine / random target).
- Untouched: `StateUpdater.decide()` priority order, king anchor (`moveKing`),
  M48 guard, trap carpet, spawn tiers, micro, comms, SOS/fortress bits.

## Mechanism (why this is the rewrite, not a tweak)

The allocation failure is *where the army is when the mass arrives*, not the
pin. With the pack next to the fort, the fight happens near the king: the
king senses enemies → SOS + fortress fire → the whole army DEFENDs as one →
the trade is 16v16 at the fort instead of 5v16 in the field. The finalsbot
kill geometry is preserved — the king + dense sticky ring; the pack IS the
ring. No comms/micro wire is touched (the M43/M44/M53 lesson).

## Risks

- One mine's throughput may feed 16 rats slower than 6 mines (bank stall →
  spawn stall). Screen reads bank@r100/r200 and babies@r125.
- The king may drift to the pack mine earlier (`alliesNear10 ≥ 8` gates the
  mine drift) — the fort moves as a unit; the finalsbot screen arbitrates.
- If the pack mine is dry, rats wait there (cheese spawns at mines) and grab
  visible cheese nearby; no rotation in v1.

## Screen

GST Medium ab/ba, finalsbot Large ab (kill MUST hold — hard fail), benchbot
Medium ab. Pass bar: army ≥12 at r150 in 2+ GST games, or +50 death rounds
on 2+, or a win — AND the finalsbot kill held.
Baselines (M32): GST Medium r278/r285 (probe ba r305); finalsbot W r245;
benchbot Medium ab W r1314. Tag: -m73.
