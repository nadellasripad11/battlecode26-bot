# M74 — r0 rush (genuinely different architecture: NO opening economy)

## The break

Every build so far opens the same way: forage first, fight later. M69
flipped to all-ATTACK at first contact (~r31) — after foraging — and died
in the formed GST mass (our rats near their king 7 @r100 → 0 @r125). M74
deletes the opening economy entirely: from round 1, every baby rat ATTACKs
the symmetry-predicted enemy king. The snipe window is BEFORE their screen
forms — but the M73b probe shows their king already has 16 allies at r25,
and travel takes ~30 rounds, so the honest prior is LOW. This is a
falsification run, not a hope: if the rush can't kill a king that is
screened by r25, the "attack first" family is closed with data.

## Implementation (one override, nothing else)

`StateUpdater.decide()` top, before SOS/form/attack/return: if
`G.roundNum <= 75`, return `G.ATTACK`. `runAttack()` already converges on
the shared target (`attackTarget()` falls through to `G.enemyKingLoc`,
symmetry-predicted from r1), and the king keeps spawning from the opening
bank (~2500) while the stream runs. After r75 normal `decide()` resumes
(forage/return/defend as usual). No micro/commm/spawn/anchor change. The
king never rushes (RatKing.run is separate); the fort is empty during the
window except for the king + traps — the finalsbot screen arbitrates
whether the stay-home kill survives an empty fort.

## Screen

GST Medium ab/ba, finalsbot Large ab (kill MUST hold — hard fail),
benchbot Medium ab. Pass bar: a WIN on any leg, or GST king HP < 400 by
r150, or +100 death rounds on a GST leg — AND the finalsbot kill held.
Else revert. Baselines (M32): GST Medium r278/r285; finalsbot W r245;
benchbot Medium ab W r1314. Tag: -m74.
