# M33 design — spawn on flow, not stock (break the tier deadlock)
# Source: miner round 6 (M32 set mining) + RatKing.trySpawn() read 2026-12-04 ~03:58 EST.
# Own code only. Build AFTER the M27 100-game set lands (do NOT edit src/ while a set runs).

## Diagnosis
- trySpawn() target tiers (M2): 16 base, 22 above bank 2000, 32 above 2500, 42 above 3800;
  8 if bank < 600. `if (aliveRats >= target) return;` Reserve 150 (alive>=8) / 60.
- GST big-map games: bank sits ~1470-1750 → target stuck at 16 → NO spawn for 400+
  rounds while GST grows 16->55. Equilibrium trap, not a death spiral: our 16 rats
  survive but can't out-collect GST's growing army, so the bank never crosses 2000,
  so the target never rises, so the army never grows. GST has NO army target — it
  spawns whenever cheese >= 80 AND (cost <= 36/40 OR distress OR cheese >= 2000
  after r100...).
- Coupled second deadlock: 16 rats pinned in DEFEND around the anchored king never
  leave to collect — ZeroDay ba transferred 440 FLAT r100->r225, zero deliveries for
  125 rounds. (DEFEND/SOS + M28 fortress pinning. Measure whether the tier fix alone
  unpins it: if transferred@r200 stays flat, the DEFEND-release fix is next.)

## Change (RatKing.trySpawn only)
- Lower the tier thresholds: 22 above ~1200, 32 above ~1800, 42 above ~2500.
  Keep 16 base, 8 below 600. Keep the reserve (150/60) — it still guards starvation.
- At bank 1470-1750 the target becomes 22, forcing spawns that grow the army ->
  more collection -> bank rises -> target rises. Spawn is self-funding if the extra
  rats collect; the reserve is the backstop if they don't.
- Do NOT adopt GST's full spawn rule in this change (one change, measurable):
  threshold-lowering only. GST rule is the fallback if this regresses.

## Test
- Fast screen: GST ZeroDay + Meow, both sides. Measure babies@r200 (16 -> 25+?),
  transferred@r200, death round. Compare vs M32/M27 baselines on the same matchups.
- Then a 100-game set if the screen moves (babies@r200 up AND death round later).

## Risks
- Spawning down the bank in a losing fight: the reserve caps the downside (bank
  never drops below 150 while >= 8 rats alive). If the set shows faster starvation
  deaths, revert thresholds to M2's and try the GST rule instead.
