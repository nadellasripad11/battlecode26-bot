# M84 — Subset ring (combat only)

## What M77's death teaches (KingProbe, finalsbot Large ab L r350)

M77 passed 3/4 screen bars: GST ab L r335 (+60), ba L r337 (+32),
benchbot Medium ab W r2000pts (win held), gate 4/4 PASS. It died on
the hard bar: the finalsbot r245 kill broke (L r350).

KingProbe on the preserved M77 finalsbot replay shows WHY. The ring
worked mechanically — our king held (15,33)→(12,32), allies25 = 16–17
through r125, bank 1940→1470. Their king DID approach: (44,26) →
(26,22) @r125 → (21,16) @r150, took 40 damage (600→560) — then
RETREATED to (24,10) → (25,7) → (26,4) and never walked in. Our bank
then collapsed 956@r150 → 111@r250 and the ring thinned 17→7.

Mechanism: the kill needs the fort to look WEAK enough for the enemy
king to walk in alone, and be strong enough to kill it once it does
(M32's kill game: their king walks in while our army is 8v30). M77's
dense 16-rat ring DETERRED the walk-in — their king's bot saw the
mass and turned away. Coherence bought GST survival but deterred the
bait. A longer ring (r250) would deter more, not less — wrong
direction.

## The implementation (one edit on the M77 block, nothing else)

Same time-boxed ring as M77 (r25–r125, ring station = king + 2 steps
in direction by myID % 8, nearest-cheese priority unchanged, M32
mine foraging outside the window) — but only for HALF the army:
gate the ring on `Math.abs(G.myID) % 2 == 0`. The other half forages
M32-style throughout. The fort's apparent density at the trade drops
toward M32's kill-game shape (~8 coherent rats + the form), while 8
rats are still guaranteed coherent for the r125 trade.

Untouched: everything M77 left untouched (decide() order, M48
guard, M32 king anchor/drift, traps, spawn, micro, comms,
SOS/fortress). No comms/micro wire touched (M48 template).

## Screen (tag -m78, 4 concurrent, M24 gate on every replay)

- GST Medium ab/ba — pass bar: death rounds ≥ M32+M48 baseline
  (ab r275, ba r305). M77 gave r335/r337; the subset may give back
  some of that — the bar is the baseline, not M77's number.
- finalsbot Large ab — r245 kill MUST hold (the bar M77 failed).
- benchbot Medium ab — win must hold (M32 W r1314; M77 W r2000pts).

If any hard bar fails, M84 is DEAD: revert fully (0 refs, kill
re-verified W r245) and move to the next combat idea. If the screen
passes, run set #4 (100 games, tag m78).
