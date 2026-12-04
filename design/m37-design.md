# M37 — Small-map picket + escort subset

## Problem (miner round 7)
Small is the worst map vs every winner (mean death ~225). M34 proved king
movement is not the fix; the failure is about RAT positioning: the enemy
mass is invisible until 4 tiles from the king (enemyD=999 until r100),
and only 2 babies are near the king when it arrives (babies25=2 at r100,
0 by r125). No scouts, no pickets; EXPLORE stations rats at mines spread
by id — off-axis, while the rush comes straight down the king->king line.
Presence squeaks are dead code; SQ_ENEMY/heardEnemyLoc only fire after
contact; the king never reads heardEnemyLoc.

## Rule (Small only, r<150)
- Pickets: rats with `myID % 5 == 0` (~3) station at the midpoint
  king<->`enemyKingLoc` (from symmetry once resolved; else the map centre,
  the same point on a symmetric map) — the rush-axis tripwire. On station
  they forage locally; on sensing the mass they retreat toward the king
  (existing step-2 rally/retreat: lone picket vs a mass is diff <= -2)
  while squeaking the enemy location EVERY turn (`Comms.squeakEnemies`
  in the retreat path, pickets only), so the warning walks home even if
  squeak range is short. In micro range, `doMicro`'s end-of-turn squeak
  fires as usual.
- Escorts: rats with `myID % 5 == 1` (~3) stay within 10 tiles of the king
  until r150 (the untested v3-subset variant — whole-army leash failed, a
  2-3 rat subset was explicitly queued and never built). They collect
  cheese within 10 of the king; otherwise they hold position.
- The rest forage normally, so map control is kept. After r150 all roles
  dissolve (normal explore). Small-only (area <= 900) so the other maps
  pay no economy tax.

## Test
Fast screen: SPAARK Small both sides (M32 baselines r129/r140) + GST
Small both sides (r192/r199). Success: survive past r200 on either
SPAARK side, or past r250 vs GST; babies25 >= 6 at r100. Falsify:
byte-identical rounds to baseline (determinism — M34 reproduced r129/r140
exactly) -> the picket never fired or its squeak never arrived; dead, do
not iterate.
