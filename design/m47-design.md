# M47 — Fortress collect rotation (Small siege income) — design

## The gap (measured, final deadline 100 + M37b, miner round 7)
- Small vs winners is 0/12 across every build. The kill shape is a
  SIEGE, not a rush: the enemy mass arrives at our king by r10–20
  (SPAARK Small ab: 8 enemies within 25 at r10, 12–14 from r20 on),
  the king's HP stays 600 until r100+, and the king dies only when
  the BANK hits ~0 (SPAARK Small ab: bank 2488 → 115 at r100 → 55 at
  r110 → dead r129; M37b: bank 540 at r100 → 0 at r200 → dead r226).
  The M37 picket proved the point in reverse: it kept the king's HP up
  (582 for 150+ rounds) and the bank higher longer (540 vs 115 at
  r100) — but the bank STILL hit 0, because NOBODY COLLECTS during the
  siege. The king doesn't need more protection; it needs income.
- CarryDump (new tool, miner round 7) quantifies it: on Small our rats
  carry 0–20 raw total (0–1 holders) while the enemy carries 55–200
  (2–7 holders). Our army fights at the king and never picks up.
- Root cause in code (`BabyRat.runDefend()`): a DEFEND rat that has
  reached its intercept point (within dist² ≤ 9) and senses NO enemy
  this turn does NOTHING — no else-branch, no collection, no return.
  During a siege the enemy comes in waves; between waves the whole
  army idles at the king while the bank drains ~10–25/round on spawns.
  (M36's DEFEND-release never fired — its conditions were evaluated on
  a state the fortress bypasses. M47 hooks the idle branch itself,
  where the rats actually are.)
- The map helps: Small is 30×30, so every mine is within ~15 tiles of
  the king, and the enemy mass is ALL at our king (all 12 SPAARK rats
  within 25 of it at r100) — the rest of the map is empty. A rat that
  slips 10 tiles out collects UNOPPOSED; it only has to run the
  gauntlet on the way back.

## What M47 builds (one else-branch, tightly gated)
- In `BabyRat.runDefend()`, the idle branch (arrived at intercept, no
  enemy sensed): instead of doing nothing, COLLECT cheese within 12
  tiles of the SOS king — go to the nearest visible cheese (or known
  mine) within that radius, pick it up, and RETURN (the M3 shuttle
  already returns on any raw cheese; `decide()` will flip the rat to
  RETURN next turn once it holds cheese).
- Gates (all three, so the rotation never weakens a live fight):
  1. No enemy sensed this turn (the branch already guarantees this).
  2. King HP ≥ 500 (the king is not currently being bitten down).
  3. Bank (global cheese) < 1500 (the siege regime — above that the
     army can afford to idle; the rotation only matters while the bank
     is draining toward 0).
- Only rats BEYOND the inner ring rotate: a rat within dist² ≤ 9 of
  the king itself stays (the king's bodyguard); the rotation takes rats
  at the intercept point, not the king's adjacent ring. (The intercept
  point is already 2 tiles toward the threat from the SOS loc, so
  rotating rats are the outer ones by construction.)
- NOT changed: DEFEND assignment, fortress rally, SOS, or the picket
  (M37 stays reverted — M47 is the income half of what M37 tried to
  do with bodies).

## Test (tag -m47)
- Screen: SPAARK Small ab+ba, sprint Small ab (the closest Small loss:
  parity 16v16 + income lead at r100, died r326), GST Small ab.
  Baselines (M32): SPAARK Small r129/r140; sprint Small ab r326;
  GST Small ab r192.
- Metrics: bank@r100 and @r150 (must stop draining — target bank ≥ 300
  at r150 where M32 is ~100), carried-raw@r100 (CarryDump — target
  60+ where M32 is 0–20), death round.
- Pass bar: bank@r150 ≥ 300 on 2+ of 4 AND +50 death rounds on 2+ of 4,
  or a win. Else revert.
- Expected value: +1–3 (sprint Small is the flippable one — parity +
  income lead at r100 means a bank that survives to r200 likely
  survives to r2000 on points; SPAARK/GST Small need the bank AND the
  brawl). Ranked #4 — it attacks the Small income drain directly, but
  the brawl may still kill the king first on the rush shapes.
