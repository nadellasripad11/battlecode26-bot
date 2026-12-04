# M40 — King-on-mine bank feed

## Why
The king already collects adjacent cheese twice a turn
(`RatKing.collectCheese()`), but M32's anchor parks it at its spawn
tile, which may be nowhere near a mine. When no threat is sensed and
bank < 1500, the king moves onto the nearest known mine and sits —
cheese spawning adjacent goes straight to global with no shuttle, no
carrying slowdown. A second income stream independent of the rats,
aimed at the starvation deaths (king dies at 110 HP with bank 0 in
the GST diag).

## Rule
In `RatKing.moveKing()`, after the M7 fortress cluster and before the
M32 anchor block: if `massNearKing == 0` AND no enemy within 25
(`nearestEnemy == null || nearestEnemyDist > 625`) AND bank < 1500 AND
a mine is known AND the map is not Small (area > 900), go to the
nearest mine (if more than ~1 tile away) and sit (collectCheese runs
in run() anyway). Yields to the anchor on any threat (the gate is
re-checked every turn — an appearing enemy hands control back to the
anchor). Small exclusion: a lone king wandering there is the M34
failure shape (the rush is invisible until 4 tiles out).

## Test
Fast screen: GST ZeroDay both sides + GST Medium ab. Mechanism check:
bank@r100 up vs M32 baselines (ZeroDay ba ~1750, Medium ab ~555 —
note: bank@r100 is the KING's cheese from the [KING r100] diag line;
the gate's cheese@r200 is the opponent's, not ours). Success:
bank@r100 +300 or death round +50. Falsify: bank@r100 unchanged ->
the king's tile spawns nothing collectible (cheese spawn rate/distance
doesn't cooperate); revert. Honest caveat: the cheese-spawn rate per
mine is unverified — this could be a zero.
