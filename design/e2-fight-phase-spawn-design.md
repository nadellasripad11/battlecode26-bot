# E2 — Fight-phase spawn (screen 20, tag -b2s20)

## Diagnosis (why this, why now)

Screen 19 sprint ab CurveDump is decisive: the army bleeds
18→13→9 r100-200 while the bank sits at 135–790 and the distress
spawn clause is CLOSED. The spawn gate (`trySpawn`): cheese ≥ 80
AND (ratCost ≤ 36 OR distress + cheese-cost ≥ 600 OR cheese ≥ 2000
after r100 OR cheese ≥ 667 after r1900). At 16 rats ratCost ≈ 50,
so the cost clause is closed; cheese ≥ 2000 never happens on Small;
the distress clause needs bank ≥ 650 — which holds only briefly
~r100 (bank 790@r100 → 135@r150). So spawning stops exactly when
replacements are needed most, while sprint's army recovers 15→8→11
on its own spawns. The circle: bank too shallow → can't spawn →
army stays 16 → trans stays ~3.2/round → bank stays shallow.
GST's bank holds because their trans is ~6/round; ours can't reach
the 600 threshold after r100, so the distress clause is dead when
it matters.

## The change (one clause, Small-only)

In `RatKing.trySpawn()`, the distress clause becomes:
- Small maps (area ≤ 529): `inDistress && cheese - cost >= 150`
- Medium/Large: unchanged (`>= 600`), so the benchbot Medium
  canary is bit-for-bit untouched.

The reserve still applies (150 once 8+ rats alive), so the
effective bank floor is ~150 + cost — the bank is spent down to
the reserve to buy rats, not held as a starvation reserve. The
king's upkeep is 2/round, so a 150 bank still buys ~75 rounds of
life after spawning stops.

## Why this is not screen 1 again

Screen 1's distress bleed (bank 2090 → 1 by r175) had TWO causes:
the bare distress clause at ANY bank AND the kite-branch spawn
building a rat toward the enemy EVERY round of a siege — newborns
spawned 2 tiles from the king toward the enemy mass and died alone.
Both are gone: the kite branch was removed in screen 1, and
newborns now spawn toward the rally (P1 — AT the blob at the mine),
so they join the mass immediately instead of dying alone. E2 keeps
a floor (150), where screen 1 had none.

## Falsifier / pass bar (vs s14 baseline)

- babies@r150 holds ≥ 13 in sprint ab (s19: 13) with bank > 0 at
  r200, or the screen pass bar (benchbot Medium ab win HOLDS,
  net Small improves, no s14 win lost).
- If the bank bleeds to 0 by r150 with newborns dying alone
  (screen-1 shape: babies flat while bank → 0, king starves
  early), E2 is dead: the distress threshold was load-bearing.

## Verdict — DEAD (neutral no-op), REVERTED (screen 20, 2026-12-05 ~21:54 EST)

Screen 20: 1-9, gate 10/10 PASS. GST 122/142 EXACT, SPAARK 166/155
EXACT, sprint 300/267 EXACT, usquals 181/199 (s14: 181/207, +18);
finalsbot L r346 (s14: L r344, +2), benchbot W r2000pts HELD
EXACTLY. Net Small vs s14 +18 — one game wobbling, the rest
bit-for-bit. The bank falls through the 150–650 window in ~25
rounds, so the lowered floor buys ~1–2 rats (sprint ab babies@r150
15 vs s19's 13, death round unchanged). The window is too narrow
to matter. Revert verified bit-for-bit (benchbot W r2000pts
reproduced exactly); src/bossbot2 back to the screen-14 build.
Revisit only if the bank ever holds 200–650 through the fight
phase — then the floor would actually bind.

## Risks

- The bank drains in ~30 rounds of continuous spawning
  (~25/round at bank 790) and the king starves if the extra rats
  don't turn the fight first. That is the bet: mass now beats
  reserve later, because a 16-rat army with a 790 bank loses
  anyway (s19 proves it).
- Spawn direction toward the rally when the rally is the centre
  probe (early game) — unchanged from s14; E2 only changes WHEN
  spawning is allowed, not where.
