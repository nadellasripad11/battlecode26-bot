# M77 — Time-boxed ring (combat only)

## What it answers

M76's screen passed its falsifier (GST Medium ab L r777 +499, ba L r880
+595; king alive past r400, babies@r200 ≥ 10) — the ring stations
cohering the army near the king are the ONLY mechanism since M48 to
move GST death rounds by hundreds. But set #3 (M76) landed 11/100, a
16-win regression: the all-game ring starved the economy. Rats sat near
the king instead of collecting; kings starved vs examplefuncsplayer, a
bot that never spawns babies; lecture fell 10→7, benchbot 3→0, 3Mice
3→0. Survival without conversion is worthless.

M77 keeps M76's one proven effect and removes its diagnosed failure:
the ring runs ONLY r25–r125 — the window that coheres the army for
the decisive r125 trade — then releases to M32 foraging. The opener
(r<25) and the post-trade economy (r>125) are untouched M32.

## The implementation (one edit, nothing else)

**BabyRat.runExplore(): time-gated ring station.** After the
nearest-cheese priority (unchanged: rats dart out to visible cheese
and return), if `25 <= G.roundNum <= 125` AND a king is known
(`G.nearestKingLoc() != null`), the rat goes to a ring station
instead of a mine: king loc + 2 steps in one of the 8 compass
directions by `Math.abs(G.myID) % 8`, clamped inside the map. The
station is computed fresh each turn (no G.target caching — the king
moves, the ring follows). Outside the window, or with no king known,
the existing M32 mine-stationing runs exactly as before.

Untouched: `decide()` order, M48 guard, M32 king anchor/drift
(the M76 king-advance is NOT ported — round 14 proved the advance
gate never engaged; the survival gain was the ring, not nomadism),
traps, spawn, micro, comms, SOS/fortress bits. No comms/micro wire
is touched (M48 template).

## Why the window is r25–r125

- r<25: the opener. Rats must spread to mines and start income; the
  opening bank (~1900) and the first spawns decide the r125 army.
  Ringing here would repeat M73b's single-mine starvation.
- r25–r125: first contact mean r31.3; the trade that decides the game
  is r125–250. The army must be coherent WITH the king when the enemy
  mass arrives, so the king's 5-tile vision sees the fight and
  SOS/fortress fire (C21).
- r>125: release. M76's starvation set in after the trade, when rats
  kept sitting instead of collecting (bank collapsed, kings starved
  vs a bot that never attacks). M32 foraging resumes and feeds the
  bank for the spawn tiers.

## Screen (tag -m77, 4 concurrent, M24 gate on every replay)

- GST Medium ab/ba — pass bar: death rounds ≥ M32+M48 baseline
  (ab r275, ba r305) AND bank@r200 not collapsed (KingProbe/CurveDump:
  bank@r200 must be well above M76's starved shape and in M32's
  range, ~500+; a collapse toward 0 is a fail).
- finalsbot Large ab — r245 kill MUST hold (the ring releases at
  r125; the kill happens r245, so a loss here means the ring broke
  the stay-home kill — hard fail).
- benchbot Medium ab — win must hold (M32 W r1314).

If any hard bar fails, M77 is DEAD: revert fully (0 refs, kill
re-verified W r245) and move to the next combat idea. If the screen
passes, run set #4 (100 games, tag m77).
