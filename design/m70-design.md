# M70 — Forward second king (decoy / second spawn point / second bite threat) — design

## The gap (measured)
- The 2nd king is the only untested lever on rebuild speed (M60 design):
  in set #1's benchbot ZeroDay ab game NO second king formed in 1297
  rounds despite bank 2550 @r425 — the formation path fails silently.
- The chief's form scoring picks the mine NEAREST our kings and FARTHEST
  from the enemy king: a remote back-field king that never meets the
  enemy. The baby-initiated call squeaks the caller's own location (home).
- GST's r125 mass (16→44 by r225) meets only ONE fort. Our trade is
  fought ~5v16 because 11–12 rats are BUILD_KING-pinned at home.

## What M70 builds (one scoring inversion, both form paths)
- `RatKing.forwardFormMine()`: among known mines with a clear 3x3 and
  ≥6 tiles from any of our kings, score = min(600, nearKing) +
  (400 − min(400, dist² to enemy king)). Far from OUR kings, CLOSE to
  THEIR king. The chief's `manageFormation` uses it; the baby-initiated
  `maybeCallForKing` squeaks it too (falls back to own location if no
  forward mine is known). All formation GATES unchanged (cheese, mines,
  ratCost ≥ 40, round ≥ 100, maxKings, 120-round expiry + 100-round
  cooldown). No touch to rally, micro, comms wires, spawn, or the anchor.
- M60 step 1 folded in: a `[FORM rX]` diag line every 25 rounds from the
  king (kings, cheese, ratCost, knownMines, sharedMines, formLoc,
  formSetRound) — run the GST screen game with SYSOUT=true and read
  which gate binds if no king forms.

## Why it could work (and the kill-switch)
- The forward king + its ring sit on GST's approach: their mass must
  split or fight two forts; the forward king is a second spawn point
  (rats spawn behind their line) and a second 600-HP bite threat.
  The M32 anchor + M48 guard cover it via per-rat nearestKingLoc.
- RISK, stated plainly: if losing ANY king ends the game, a forward
  king that dies is instant suicide. No replay in hand proves a 1-of-2
  king death is survivable. The screen itself is the test: a fast loss
  with the forward king dying first = M70 dead on the spot, revert.
- Second risk: the form rat walks 30+ tiles through contested ground
  and dies en route, or the ring never assembles forward (few rats
  within 30 tiles of a remote form) — the [FORM] diag shows it.

## M70b update (2026-12-04 ~13:35 EST) — the form never fires
- Screen 1 (tag -m70): GST Medium ab L r275 (baseline r278, −3), finalsbot
  Large ab W r245 (kill HELD exactly). Gate 2/2 PASS. M70 as designed
  is DEAD — but not because the forward king is bad: KingProbe on the GST
  replay shows NO 2nd king of ours ever forms. Our bank is 2488 at r1 but
  535 by r100, so the old gates (round ≥ 100 AND cheese ≥ 1550) NEVER
  overlap. GST's bank holds ~1900–2000, so THEIR 2nd king forms ~r200 at
  (34,24) — on OUR side, near our fort — while ours never fires.
- M70b fix (this build): 2nd king only — round ≥ 50, cheese ≥ 900.
  Later kings keep the old gates. If the transform deducts ~600 cheese
  the bank will show it in KingProbe (bank step at the transform round);
  the screen arbitrates whether the early 600 spend + forward ring pin
  helps or starves the main king faster.
- Pass bar (unchanged): 2nd king forms FORWARD before r400 AND (GST
  death round +50 or a win) AND the kill held.

## Verdict (builder round 11, ~13:35 EST) — DEAD, REVERTED
- Screen 1 (tag -m70): GST Medium ab L r275 (r278), finalsbot W r245
  (kill HELD). The form never fired — see the M70b update above.
- Screen 2 (tag -m70b, gate fix): GST Medium ab L r254 (−24), finalsbot
  Large ab L r321 — KILL LOST. Our 2nd king STILL never formed (form set
  ~r50, never completed forward); the early form + forward ring pin cost
  the kill. The 2nd-king path is closed: it doesn't form when gates pass,
  and forcing it breaks the kill. Reverted (0 refs); kill verified W r245.
