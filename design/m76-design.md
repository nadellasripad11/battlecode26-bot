# M76 — Nomadic mobile mass (renumbered; the miner called it M74, which
# collides with round 13's dead r0 rush)

## What it answers (miner round 15, Q4)

Every mechanism in this framework died with data, and the kill is a
stay-home mechanism — but the losing shape is the army dying in the
FIELD while the king sits blind in an empty fort (C21: the king's vision
is 5 tiles; only ~3 babies are within 10 of it; the battle happens at
10–25 tiles). M73/M73b/M73c tried to bring the army to a stationary
king and all died (drift, starvation, churn). M76 inverts it: abandon
the fort. The king + army move TOGETHER as a mobile mass toward the
enemy, so the fight happens around the king wherever it is — the king's
5-tile vision then sees the fight, SOS/fortress fire, and the army
defends as one.

## The implementation (two edits, nothing else)

**1. Nomadic ring stations.** `BabyRat.runExplore()`: the default target
is no longer a mine — it is a ring station near the nearest allied king:
king loc + 2 steps in one of the 8 directions by `myID % 8`, so the 16
rats spread in a ring of radius ~2–3 around the king and the king senses
them (5-tile vision). Nearest-visible-cheese priority
(`nearestCheese()` first) is unchanged: rats dart out to visible cheese
and return to the ring — the mass forages en route. When no king is
known, fall back to the old per-rat mine / random target.

**2. King advances with its escort.** `RatKing.moveKing()`: replace the
mine/centre drift block with an advance: move toward `G.enemyKingLoc`
(the symmetry-predicted enemy king location; centre fallback while
symmetry is unknown) while escorted (sensed allies within 10 ≥ 3) —
never alone. If the escort thins, the king holds. Cat flee, enemy kite,
M7 cluster and centroid-closing are all kept. The pack follows the king
because the ring stations track it.

Untouched: `decide()` order, M48 guard, traps, spawn, micro, comms,
SOS/fortress bits. No comms/micro wire is touched (M48 template).

## Mechanism (why this could survive GST)

Coherence is what the field trade decides (miner r15: at even local
odds the pack still loses 5v1 by r125 — because the mass arrives
piecemeal). A moving ring keeps 16 rats + the king in one 5-tile bubble:
the trade is 16v16 with the king's SOS/fortress firing, the bank is fed
by en-route foraging (cheese spawns at mines the mass passes), and the
king is never left blind and alone. The finalsbot kill is expected to
break (it is a stay-home mechanism) — this screen does not require it.

## Screen

GST Medium ab/ba (the falsifier), finalsbot Large ab (record whether
the kill holds — informational, not a hard fail for this architecture).
Falsifier (miner): on GST, king alive past r400 AND babies@r200 ≥ 10
(ratCost at r200 from [KING] lines; death round from the log line).
Baselines (M32): GST Medium r278/r285, babies@r200 ~8, king dead
~r278–305; finalsbot W r245. Tag: -m76.
