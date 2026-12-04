# M73c — Rotating pack (M73b + rotation)

## What M73b got wrong (firsthand, round 13)

M73b (pack foraging + HARD anchor) held the anchor — the king never
drifted — but single-mine throughput starved the bank (1940@r25 → 0@r325)
and the ring thinned 16→0; kill lost. The pack sat at ONE mine for 200+
rounds and drained it faster than it respawns. Miner round 15 corrects
two things: (C21) the king's vision is 5 tiles, so [FORT] proximity
numbers are artifacts — use BabyProbe ground truth; (Q2) the pack DID
cohere on Medium (16/18, 14/15 by r100) — it fragments as the mine
depletes (ba 14→7+3 by r125). Fragmentation on depletion is exactly what
rotation fixes. Benchbot +540 is REAL but not generalizable (GST's edge
is compound: mass + economy + micro; the pack does not fix the delivery
freeze).

## The fix (M73b + one mechanism, nothing else)

**1. Pack foraging, same as M73/M73b.** `BabyRat.runExplore()`: default
target is `packMine()` — the single nearest known mine to the nearest
allied king, same for every rat. Nearest-visible-cheese priority
(`nearestCheese()` first) unchanged.

**2. HARD anchor, same as M73b.** `RatKing.moveKing()`: the mine/centre
drift block is deleted — the king NEVER drifts, no matter how many allies
are near. Cat flee, enemy kite, M7 cluster, centroid-closing all kept.

**3. Rotation (NEW).** When the pack mine is dry, the pack moves to the
next-nearest known mine to the king. Dry = a rat standing at the pack
mine (dist² ≤ 16) senses no cheese within dist² ≤ 25 for 20 consecutive
turns (and round ≥ 100, so the pack has formed). On dryness the rat
retires that mine into a per-rat retired list (mine indices are
append-only and stable, so the list is sound; cap 8, FIFO) and
`packMine()` picks the nearest NON-retired known mine to the king. If
every known mine is retired, the list clears (mines respawn over time)
and the nearest mine is picked again.

Why per-rat, no shared slot: the shared array is full (0–10 control,
11–63 mines, 46/47 avg-enemy) — no slot for a pack-mine index, and the
M43/M44/M53 lesson says don't touch comms. Per-rat works because the
pack is co-located: rats at the mine sense the same dryness and retire
it within a few rounds of each other, and the next-nearest mine to the
king is deterministic given the same mine list (convergence takes
~75–100 rounds, so by the time rotation matters the lists agree).
No comms/micro wire is touched (M48 template: additive only).

## Mechanism (why this fixes M73b's starvation)

The pack cycles through the map's mines instead of draining one: each
fresh mine restores throughput, the bank stays funded, spawns keep the
ring at 16. The pack stays near the fort (every pack mine is the nearest
known mine to the king), so the kill geometry is preserved and the king
never drifts (hard anchor). Rotation only fires on sustained dryness
(20 turns), so a mine that is still producing is never abandoned.

## Screen

GST Medium ab/ba, finalsbot Large ab (kill MUST hold — hard fail),
benchbot Medium ab (M73 won it +540, M73b held it on points — must
still WIN). Pass bar: kill HELD + GST death rounds not worse than M32
baseline + benchbot win held. Baselines (M32): GST Medium r278/r285;
finalsbot W r245; benchbot Medium ab W r1314. M73: GST r285/r285;
benchbot W r774; finalsbot L r446 (kill lost). M73b: GST r285/r285;
benchbot W r2000pts; finalsbot L r369 (kill lost). Tag: -m73c.
