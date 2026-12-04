# M80 — fort-edge trap ring (builder round 18, 2026-12-04 ~16:25 EST)

Miner round 16 rank #3 (last unbuilt miner-ranked combat idea; M78 cage and
M79 ratnap-and-throw both DEAD and reverted; do NOT build M81/M82/M83).
Combat/attack ONLY (Sripad 14:28). SCREEN ONLY — no set (deadline 17:00 EST).

## Spec (IDEAS.md, miner round 16)
Rat traps (5 cheese) dense at 5–10 tiles from our king + rats hold the edge
so the enemy king steps onto traps while caged rats bite. Each trigger is
50 dmg + 20-CD stun (the stun is supposed to stop the retreat — M78's
lesson is that GST's king retreats out of the cage, so the stun is the
whole bet). M67's lesson: the ceiling is placement — the ring must be
where the king actually walks (r75–125 contact zone, measured). Cheap,
can't break the kill. Falsifier: ≥3 trap triggers in the GST screens OR
death rounds +50.

## Mechanism facts (firsthand, from the code + probes)
- Baby-rat trap placement lives in Micro.doAttack()'s LAST branch: it runs
  only when no ratnap / king attack / baby attack / cat attack happened,
  so placing a trap there displaces NO attack (M53/M44 lesson: never touch
  the comms/micro wires in the fight window — this branch is outside them).
- The existing branch is REACTIVE only: a candidate scores by sensed
  enemies within dist²≤2 of the tile, so traps are laid only once the
  enemy is already adjacent to the rat. M67 got exactly ONE trigger this
  way (600→550, r125–150). Pre-laying is the missing half.
- Trap placement is adjacent-tile only (canPlaceRatTrap on the 8 neighbours);
  the king places 2-out (placeTrap2Out) and cannot reach the 5–10 band, so
  the ring must be laid by RATS standing at the fort edge, not the king.
- Rats ARE at the edge in the trade window: M85 screens show babies25
  15–16 at r100–125, spread across the fort area; the M85 ring itself is
  2–3 tiles out, foragers/guard/form rats cover 4–11.
- The king's location is known beyond the 5-tile vision via the shared
  array: G.nearestKingLoc() (Comms S_KINGS). The approach target is the
  SENSED enemy king (G.nearestEnemyKing) when available, else the nearest
  sensed enemy (G.nearestEnemy) — no symmetry prediction, so no M71
  staleness risk. The mass leads; the king follows behind it.
- Trap cap is 25 total (shared with the king's defensive traps + the
  reactive carpet). Pre-lay budget is 20, leaving 5 for reactive/king
  traps. Cost 5 cheese each; max pre-lay spend 100 cheese, against a
  r100 bank of ~600–1900.
- Trap action cost: the rat's action would otherwise be idle this turn
  (no attack was available), so the pre-lay costs no bite. Same cost
  profile as the baseline carpet branch, which is in the 28/100 base.

## Implementation (Micro.doAttack trap branch, ONE addition)
After the reactive scoring loop, if trapScore <= 0 (no enemy adjacent to
any candidate tile), try the M80 pre-lay:
- Gates: G.roundNum >= 25; G.rc.getNumberRatTraps() < 20; G.mapW < 60
  (map gate — see below); kingLoc = G.nearestKingLoc() != null; target =
  sensed enemy king, else nearest sensed enemy, != null.
- For each adjacent placeable candidate: dKing = dist² to kingLoc must be
  25–100 (5–10 tiles); dTarget = dist² to target must be STRICTLY less
  than the rat's own dist² to target (tile lies toward the enemy).
- Pick the candidate with min dTarget (concentrates the ring on the
  approach axis, not spread around the king) and place it.

## Why the map gate (G.mapW < 60)
Round 15 proved a pre-trade ring at the fort is incompatible with the
kill ON THE SAME MAP (M77/M84 both lost the finalsbot Large r245 kill;
M85's map gate is what saved it and made 28/100). Traps are visible on
the map — a dense trap ring at the fort edge could deter the finalsbot
king's walk-in exactly like M77's dense rat ring did. The kill lives on
Large (60 wide); the trap ring is for the GST Medium approach (45 wide).
On Large the bot is bit-for-bit M32+M48+M85. The falsifier is GST
Medium, so the gate costs nothing on the test that matters.

## Screen (tag -m80, standard 4-game gate, max 4 concurrent, M24 gate)
1. GST Medium ab — falsifier leg 1 (trap triggers / death rounds)
2. GST Medium ba — falsifier leg 2
3. finalsbot Large ab — kill MUST hold W r245 (hard fail; protected by
   the map gate, but verify — a gate bug would show here first)
4. benchbot Medium ab — win MUST hold W r842
Pass bar (miner falsifier): ≥3 trap triggers across the two GST screens
(KingProbe --step 1: single-round 50-dmg drops in the approach phase,
where bite damage is ~0–10/round) OR death rounds +50 vs the M85
baseline (GST Medium r286/r327). Baseline king-HP reference: ab 600→540
by r125 (bites only), ba 600 flat to r175, 574 @r200.
If the screen passes, report PASS for a future session — do NOT start a
set (deadline 17:00). If it fails either leg, revert (0 refs) and verify
the kill W r245 on clean M32+M48+M85.

## Risks (named, not hidden)
- The enemy king may path around visible traps (our own cascade avoids
  trap tiles; theirs likely does too) — then triggers stay ~1 and the
  ring is M67 with more spend. The GST legs measure this directly.
- Pre-lay could burn the trap budget before the approach if field fights
  near the fort trigger it early — the candidate-band gate (5–10 from OUR
  king) confines lays to the fort edge; field fights are outside it.
- A trap's action cooldown could cost a bite next turn for the laying rat
  — bounded: only rats with no attack available lay, and they are the
  second line at the edge, not the adjacent biters.
