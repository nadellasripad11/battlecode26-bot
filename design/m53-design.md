# M53 — Form-anchored focus fire (cluster-safe M43) — design

## The gap (measured, miner rounds 7–11)
- Every loss vs GST/SPAARK/sprint/usquals has the same shape: army parity
  through r100–125, then a collapse in the r125–250 window. The trade IS
  the game. `Micro.doAttack()` already attacks the LOWEST-HP sensed baby —
  but PER-RAT, not shared: 14 rats' damage spreads across 3–5 enemies
  instead of concentrating. Killing one rat/round instead of wounding five
  is the whole margin in a 25–100 round grind (IDEAS.md M5/M19).
- M43 proved the shared target works in principle but dispersed the cluster:
  rats chased the squeaked target, the finalsbot ring thinned 18→2, kill
  lost (L r362). The chase — not the focus — was the poison.

## What M53 builds (M43's wire, M48's leash)
Re-apply M43's two edits, then add the form anchor as a third:
1. Squeaker (`Micro.doMicro()`, existing `squeakEnemies` call): send the
   LOWEST-HP sensed baby rat as e1 (focus target), second-lowest as e2.
   Currently e1/e2 are `sensedEnemies[0]`/`[1]` — arbitrary order.
2. Listener (`Comms.listen()`): drop the gate on `G.nearestEnemy == null`
   so the heard focus target refreshes every round (M43's required third
   edit — without it the receiver almost never fires mid-fight).
3. Receiver (`Micro.doAttack()`, priority chain ratnap → enemy king →
   finish → focus → own-lowest-HP): the focus step fires ONLY if the rat
   is within 9 (dist² ≤ 81) of our nearest king AND the heard target is
   within 12 (dist² ≤ 144) of that king AND a sensed baby sits within
   dist² ≤ 2 of the heard location AND `G.rc.canAttack()` it. Finish
   (guaranteed kill) still outranks focus.

## What it is NOT
- Not a movement change: do NOT touch `StateUpdater.attackTarget()` — the
  heard location must never become a movement destination. The rat only
  changes WHICH sensed enemy it bites, and only inside the form.
- Not M43: M43's receiver had no leash, so rats left the form to chase.
  M53's chase is bounded to the 9-tile king radius by construction — the
  rule switches off the moment a rat steps outside it, and the target must
  sit inside the form's 12-tile zone. If the target walks out, focus
  drops and the rat falls back to own-lowest-HP.

## Cluster-safety argument (why this cannot repeat M43/M49)
- Trigger is proximity to OUR king, not to the enemy or a squeak. No rat
  outside the form ever uses focus. No rat leaves the form to collect or
  deliver. The kill squad never peels off at the r125–150 trade (M49's
  failure mode) because focus only redirects bites, never movement.

## Screen (tag -m53)
- GST Medium ab+ba (the trade shape; metrics babies@r150/r200, death
  round), finalsbot Large ab (kill MUST hold — hard fail if lost),
  benchbot Medium ab. Baselines (M32): GST Medium r278/r285; finalsbot
  W r245; benchbot Medium ab W r1314.
- Pass bar: army holds ≥12 at r150 in 2+ of the GST games, or +50 death
  rounds on 2+, or a win — AND the finalsbot kill held. Else revert.
- Expected +1–2. This is the only queued idea that attacks the r125–250
  trade directly with the cluster intact.
