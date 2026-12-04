# M69 — Synchronized all-in at first contact (WILD) — design

## The gap (measured, miner round 13)
- The trade is fought ~5v16 locally: 11–12 of our 16 rats are
  BUILD_KING-pinned at the form (M46 note) while GST's 16 all maneuver.
  M30 proved the micro rule isn't the lever — the lever is HOW MANY
  fight and WHERE. Sripad's idea #7 was a synchronized all-in at r1500;
  this moves it to FIRST CONTACT (r~31), when both armies are 16v16
  and the enemy king's symmetry-predicted location is known.
- The pin is load-bearing the other way: M46/M38/M49 proved releasing
  BUILD_KING rats breaks the kill cluster (they ARE the ring). So the
  all-in must be BOUNDED: a window, then the ring re-forms. The bet is
  that 16v16 at THEIR king for ~50 rounds does more damage than 5v16
  at OUR king for the whole game.

## What M69 builds
- At first enemy contact (first round any rat senses an enemy, ~r31):
  ALL rats flip to ATTACK for a bounded window (r_contact → r_contact+50)
  and converge on the enemy king's location — sensed if available,
  else symmetry-predicted (G.enemyKingLoc from symLoc of our start
  king). After the window, normal StateUpdater resumes (ring re-forms).
- One-shot per game (no re-trigger). Window ends early if our king
  takes damage (siege override — fall back to DEFEND immediately).
- Map-gate: NOT Small (30×30) — SPAARK/GST siege our king from r25
  there and an abandoned king dies before the window pays. Medium /
  Large / ZeroDay / Meow only.
- No new squeak, no micro change. One state override + one timer.
  Bytecode-cheap.

## Cluster-safety argument (honest: this is the riskiest idea in the queue)
- It directly violates the M46/M38/M49 lesson for 50 rounds — the
  ring leaves the king. The mitigations are the bound (50 rounds),
  the king-damage early exit, and the Small exclusion. If the window
  doesn't produce a kill or a decisive trade, the game is likely worse
  than baseline — the screen will show it in one game.

## Screen (tag -m69)
- GST Medium ab ONLY first (one game; baselines M32 r278; king HP
  @r100/r150, babies @r100, death round). If the king is <400 HP by
  r150 or the trade flips (babiesB ≥ babiesA @r100), expand to ba +
  finalsbot Large ab (kill MUST hold — hard fail if lost).
- Pass bar: GST king HP < 400 by r150, or a win, or +100 death rounds
  — AND the finalsbot kill held. Else revert, do not expand.
- Expected: +0–3 with high variance; the widest swing in the queue.
  Build AFTER M64/M66/M31 have been screened (it needs the frozen
  rally's consolidation to arrive as one mass, not strung out).
