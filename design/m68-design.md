# M68 — Ratnap-feed: throw carried rats into the cat — design

## The gap (measured, miner round 13 + spec)
- Spec §Cats, Feeding: "Enemy rats can throw other rats into the space
  that the cat is occupying to feed the cat. The cat will immediately
  kill the thrown rat, then sleep for 2 turns." Two effects in one
  action: a GUARANTEED kill of the carried rat (no landing, no recovery,
  no escape) AND the cat sleeps 2 turns (it cannot pounce/scratch our
  rats in that window).
- Our ratnap already exists (Micro:360–385 — carry an adjacent enemy
  rat, prefer facing-away). Today the carried rat is thrown AWAY: it
  lands stunned, loses 10 HP, and recovers. A thrown rat is a rat that
  comes back. A fed rat is a dead rat.
- CatProbe (round 13): cats are near the fight often enough to matter
  (GST Medium ba: 1–7 GST rats within 5 tiles of a cat at most samples;
  finalsbot Large ab: a cat sat 3.2 tiles from their king for 100+
  rounds with 6–15 of their rats within 5). The cat is usually within
  a throw of the fight — the feed is available, we just never use it.

## What M68 builds
- In the throw step (after a successful carryRat): if a sensed cat is
  within throw range (the carried rat travels 2 tiles/turn for 4 turns
  = up to 8 tiles, in the throw direction), throw TOWARD the cat's
  tile instead of away from the fight. If no cat is in range, keep the
  current throw.
- No new state, no new squeak, no movement change. One branch in the
  existing throw code. Bytecode-cheap.
- Safety: never throw an ALLY into the cat (only enemy rats are
  carried by ratnap); never feed when our own king is the cat's
  nearest target (the sleep benefits both sides equally — the kill is
  the value, the sleep is a bonus).

## Screen (tag -m68)
- GST Medium ab+ba (ratnap-feed count via replay review if cheap,
  else death round + babiesB @r150/r200; baselines M32 r278/r285),
  finalsbot Large ab (kill MUST hold — hard fail if lost).
- Pass bar: +50 death rounds on 1+ GST game, or a win, or ≥2 observed
  feeds in a game — AND the finalsbot kill held. Else revert.
- Expected +0–1; the value is concentrated in games where a cat is
  already near the fight (Large/ZeroDay/Meow more than Small).
