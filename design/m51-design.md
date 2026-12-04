# M51 — Guard radius 12 (wider M48 guard) — design

## The gap (measured, miner round 10)
- M48's guard radius is 9 (dist² ≤ 81): only rats within 9 of the king
  join the guard. On big maps the form spreads wider; rats 10–12 tiles
  out never join. The Meow ab win was held by the inner ring (allies25
  13–19 through the siege), so the marginal value of a wider radius is
  unproven — this ranks below M50/M53/M58.

## What M51 builds (one constant)
- In `BabyRat.java`, the M48 block: guard radius 9 → 12 (dist² ≤ 144).
  Trigger stays dist² ≤ 2 (enemy adjacent to the king).

## Cluster-safety argument
- Rats converge ON the king/form; no chase, no collect. The risk is
  pulling form rats from the far side who arrive late — the inner ring
  does the work (Meow evidence), so a wider radius may add nothing.
  It cannot disperse the cluster: the destination is always the king.

## Screen (tag -m51)
- Meow ab (hold the r728 win), SPAARK Small ab (siege: more defenders
  at the king during the siege — look for +50 rounds or a bank that
  survives past r200), finalsbot Large ab (kill MUST hold).
  Baselines: Meow ab W r728; SPAARK Small ab L r129/r140; finalsbot
  W r245.
- Pass bar: hold Meow + finalsbot, or +50 rounds on SPAARK Small. Else
  revert.
- Expected +0–1. Weakest evidence in the queue — try only after
  M53/M50/M58.
