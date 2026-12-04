# M34 — Map-dependent anchor: king flees on Small (M32's Small regression)

## The gap
- Small is 0/12 across EVERY build. SPAARK Small ab: our king dies
  r129/r140; GST Small similar. The M32 anchor holds the king still,
  so the enemy king's tight-map rush reaches us at r~100-125 and the
  clash happens while our army is ~12-16 (tier-capped).
- The anchor is what makes the r245 king-bait kill on Large — but on
  Small there is NO kill to lose (0/12). The downside on Small is
  bounded by construction; the risk is only if the flee fires on a
  non-Small map, so the gate MUST be map-size only, verified
  empirically before the set.

## Mechanism (3 links, each uncertain — the screen arbitrates)
- Kiting delays the engagement: the enemy king chases our king across
  the map instead of clashing at r125. Delay -> bank grows via
  collection -> bank crosses the 2000 tier -> army 16 -> 22 -> the
  clash happens later with a bigger army.
- Weak link: while the king kites, BUILD_KING rats rally to the moving
  form instead of collecting, so the bank may NOT grow (the delivery
  freeze could get worse). If SPAARK Small death rounds don't move
  +50, the mechanism is dead and M34 is reverted.

## What M34 builds
- In `RatKing.moveKing()`, AFTER the cat-flee and enemy-kite blocks,
  replace the M32 anchor block with a Small-gated flee block:
  - Gate: `G.mapW <= 32 && G.mapH <= 32` (Small only — VERIFY the
    dimensions first: add a one-round SYSOUT of mapW/mapH in
    StateUpdater, run one Small game and one Medium game, read the
    numbers, set the constant, remove the SYSOUT. Do NOT guess the
    gate from the map name — the name is not visible in code.)
  - On Small, when an enemy king is sensed (or any enemy within
    dist² <= 225, ~15 tiles): kite away from it — same pattern as the
    existing enemy-kite block (move away, rotateLeft/Right fallbacks),
    WITHOUT the fleeScreen trap/dirt spam (bank is precious on Small)
    and WITHOUT the spawn-toward-enemy (spawns go to the safe side).
  - On Small, with no enemy near: drift to the map corner FARTHEST
    from the enemy king's last-known location (or the enemy spawn
    corner) — maximize distance, stay near our mines.
  - On non-Small maps: the M32 anchor block is untouched (exact
    current behavior, determinism preserved).
- No change to BabyRat, Micro, Comms, StateUpdater (beyond the
  temporary map-size print), or the spawn tiers.

## Test (tag -m34)
- Screen: SPAARK Small ab+ba, GST Small ab, finalsbot Large ab.
- Baselines: SPAARK Small ab L r129, ba L r140; GST Small (M32
  ~r130-150); finalsbot Large ab W r245 (kill MUST hold — hard fail
  if lost; this is the gate-misfire check).
- Pass bar: +50 death rounds on 1+ of 3 Small games, or a Small win,
  AND the finalsbot kill held. Else revert — no set.
- If it passes: SET #2 on M32+M48+M50+M51+M34, 100 games, 4 concurrent,
  must finish by ~14:45 EST.

## Expected value
- Uncertain (~+0-3). Small is 18 of 90 set games; flipping 2-3 of
  them is the biggest remaining chunk in the set (GST/SPAARK Small are
  8 of those 18). But the bank-growth link is doubtful, and the idea
  was ranked Phase 1 in IDEAS.md and never built because the trade
  work took priority — the trade is now a proven local optimum, so
  Small is the remaining lever.
