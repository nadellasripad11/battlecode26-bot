# M72 — Refuse-the-trade turtle (inverse of M69; structural, untested)

## Problem (miner round 14)
The r100–125 field trade is lost 5v16 in EVERY set, against every winner. M69 tried
the opposite (all-in at first contact) and the rats were wiped in the mass by r125.
The one geometry where we demonstrably win is the FORT: the finalsbot king walked into
our anchor + rally + traps and died r245 while our army was 8v30. M72 asks the
unasked question: what if we never fight the field trade at all?

## Rule
- Trigger: first enemy contact (~r31, first sensed enemy baby or SQ_ENEMY heard).
- On trigger, ALL baby rats flip to DEFEND/BUILD_KING (the fort roles) and converge on
  our king; no rat leaves a 25-tile radius of the king until the hold ends. Foraging
  continues only inside the radius (cheese near the king). Traps: the king's existing
  trap carpet keeps building (rat traps to 25, cat traps to 10).
- Hold ends at r150 or when the enemy mass is sensed within 10 tiles of our king
  (whichever comes first) — then normal roles resume (M32+M48 base behavior).
- One-shot per game. Map-gate: all maps (including Small — Small IS a fort map; the
  turtle is the Small answer if it works anywhere).

## Why it might work (and why it might not)
- FOR: it removes the single most reliable loss shape (the r100–125 collapse) by
  refusing the engagement that causes it. Our army stays 16-strong, the king keeps its
  ring, and the enemy must come to the fort — where traps + focus fire + the king's
  600 HP are all on our side. If GST's army walks into the fort the way finalsbot's
  king did, the trade flips.
- AGAINST: GST/SPAARK do not NEED to enter the fort. They can bank the entire free
  field, form a 2nd king, and starve us (r13: GST wins the trade THEN starves the king;
  without the trade they still out-bank us). Our bank during the hold depends only on
  near-king cheese, which is thin. The likely outcome is a slower loss by starvation
  at r400–600 instead of r200–300 — same loss, later round.
- The honest prior is LOW, but the falsification is cheap (2 games) and the question
  ("did we try not fighting?") has never been answered with data.

## Test (tag -m72)
- Screen: GST Medium ab, then ba if ab is not catastrophic. Pass bar: our king alive
  past r400 with bank > 600 (the hold bought a survivable mid-game, not just a slower
  death). Fail (dead, revert): king dead before r300, or bank < 200 at r200 (starvation
  on schedule — the turtle changes nothing but the date).
- Do NOT expand to a set on a pass without a second signal: the turtle must also show
  the enemy king taking damage in the fort (KingProbe: their king HP < 550 by r200) or
  it is just a slower loss. If screen 1 fails: dead, do not iterate — conceding the
  field concedes the bank, and no hold length fixes that.

## Verdict (builder round 11, ~13:21 EST) — DEAD, REVERTED
- Screen (tag -m72): GST Medium ab L r338 (+60), ba L r324 (+39), finalsbot
  Large ab L r310 — KILL LOST (hard fail). Gate 3/3 PASS. Implementation:
  per-rat first-contact trigger (no squeak), DEFEND at the fort until r150,
  DEFEND rats pick up adjacent cheese.
- KingProbe (GST ab): the turtle did what the design hoped mechanically —
  bank 475 at r200 (vs 35 baseline), army 16–18 alive through r200 (vs 4),
  their king bit 600→540 in the fort — but the fort fight doesn't finish the
  king, and the DEFEND convergence breaks the r245 kill coordination. The
  design's predicted failure (slower loss, same loss) is confirmed.
  Reverted (0 refs); kill verified W r245 after revert.
