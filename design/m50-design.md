# M50 — Guard radius 2 (wider M48 trigger) — design

## The gap (measured, miner round 10)
- M48's trigger (enemy dist² ≤ 2 from our king, i.e. adjacent) fires
  rarely: it most likely NEVER fired in the finalsbot game (W r245, the
  exact round as M32 twice — the game played identically), and fired late
  in Meow (enemies massed near our king from r350, nearest 2.8–5.7 in
  step-25 samples). M48's value so far is the lecture speedup + the Meow
  flip, both late-game. A wider trigger fires earlier and more often.
- The benchbot losses in the M48 set are M48-NEUTRAL (miner round 11):
  nearest enemy ≥2.2 in all samples, standard starvation shapes — the
  trigger never fired there, so widening it costs nothing on those games.

## What M50 builds (one constant)
- In `BabyRat.java`, the M48 block: enemy trigger dist² ≤ 2 → ≤ 4
  (2 tiles from the king). Guard radius stays 9 (dist² ≤ 81). The rat
  must still SENSE the king-biter (own vision) — unchanged.
- No other change: same convergence on the king, same no-chase / no-collect
  / no-form-exit behavior.

## Cluster-safety argument
- The trigger is proximity to OUR king, so widening it only activates the
  guard sooner — rats still converge on the king/form. The only new risk
  is guards activating on an enemy 2 tiles out that would have walked in
  anyway; the guard's job is to kill it a turn earlier.

## Screen (tag -m50)
- Meow ab (hold the r728 win, ideally faster), finalsbot Large ab (kill
  MUST hold — hard fail if lost), lecture Small ba (hold the r558
  speedup). Baselines: Meow ab W r728 (M48 set) / L r960 (M32); finalsbot
  W r245; lecture W r558.
- Pass bar: hold all three wins with Meow or lecture faster, or a win
  where M48 lost. Else revert.
- Expected +0–1. Cheapest idea in the queue: one constant, directly
  extends the only proven addition.
