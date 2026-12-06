# D1 — DEFEND-release (screen 19, tag -b2s19)

## Diagnosis (why this, why now)

Screen 17 autopsy (sprint ab, FORT2 + CurveDump): the loss shape is now
**the blob abandons the mine to defend the king and starves in a
defensive crouch** — trans FLATLINED at 130 after r125, babies10=14 at
the king, 10 tiles from the mine [10,19], king HP 600→80, cheese
752→77 by r200, babies 16→6 r175-200. The defence did not save the
king AND it cost the economy. The bank was alive at r125 (752) and
died because nothing was harvested after it.

## The pin, precisely (read firsthand, not inferred)

The DEFEND state itself is nearly dead code: `StateUpdater.decide()`
returns DEFEND only when `roundNum <= defendForcedUntil`, and
`defendForcedUntil` is NEVER assigned anywhere (stays -1) — so
`runDefend()` is unreachable. The real pin is **step 2b in
BabyRat.run()** (the screen-9 M1 SOS defence): whenever `sosActive`
and the rat is within 12 tiles (dist²≤144) of `sosLoc` and has no
enemy within dist²≤2, it walks to the king and RETURNS — before the
micro check and before its decided behaviour. The king's SOS is
hair-trigger (RatKing: ANY sensed enemy or cat within 16 sets it, and
the king re-sets it every turn while threatened). On Small, once GST's
rats arrive (~r50), SOS is active for the rest of the game — so every
rat at the mine [10,19] (7.8 tiles from the king, inside the 12-tile
radius) spends every turn walking to the king instead of harvesting.
The mine sits unharvested while the blob commutes. That is the pin:
not a state, a walk-intercept that fires on an uncorroborated signal.

## Why it was held (old-base history — the gates answer it)

On the old base, releasing DEFEND broke the early game (M36/M37:
the BUILD_KING pin released before the trade; M92: coherence vs
collection — a released ring disperses and dies 1v2/1v3). The D1
gates are built to answer exactly that history:

1. **Round ≥ 100 (trade phase).** The blob has formed by r100
   (babies@r100 ~16 in s14). Before r100 the opening guard stays
   exactly as in s14 — no early release, no M36 repeat.
2. **King not under DIRECT threat.** Release only when no enemy is
   within 5 tiles (dist²≤25) of the king, corroborated TWO ways: the
   king's own published threat (`G.avgEnemyLoc`, written fresh every
   turn while threatened = the king's nearest enemy/cat) AND this
   rat's own sensed enemies. A forager at 6–15 tiles does not block
   the release; the mass at the king's doorstep does. The SOS alone
   (16-tile radius, cats included) is NOT enough — that is the
   hair-trigger being fixed.
3. **King not critical.** Nearest allied king HP > 200. If the king
   is nearly dead, every rat defends — no release, no debate.
4. **Blob massed.** This rat senses ≥ 8 allied baby rats. It is part
   of a formed mass, so releasing it to MARCH keeps it with the mass
   at the mine rather than stranding it alone (the M92 failure mode).
   When the army is shattered (< 8 visible), behaviour degrades
   gracefully to s14 (defend).

When any gate fails, step 2b behaves EXACTLY as in s14.

## What happens on release

The rat skips the 2b walk and falls through to step 3 (micro — a
mine rat with an enemy in range fights in place) and step 6 (its
decided state, normally MARCH → station at the mine + tryPickUp).
Rats that SEE the king under attack still defend (kingGuard in step
3: enemy adjacent to the king + rat within 9 → micro). The split is
by information, not by fiat: rats with evidence of a fight at the
king defend it; rats with no such evidence harvest.

## Falsifier / pass bar (vs s14 baseline)

- benchbot Medium ab win HOLDS (W r2000pts) AND net Small improves
  AND no screen-14 win is lost.
- Diagnostic (the mechanism must show in the numbers, not just the
  score): trans@r125 in GST/SPAARK Small ab keeps growing through
  the fight phase (vs s17's flat 130), bank > 0 at r200; the
  `rel=` counter in [RAT2] prints must be > 0 (the release fired).
- If the king dies FASTER (Small death rounds fall vs s14: GST
  122/142, SPAARK 166/155) with no trans gain, D1 is dead: the
  defence was load-bearing after all.

## Verdict — DEAD, REVERTED (screen 19, 2026-12-05 ~21:47 EST)

Screen 19: 1-9, gate 10/10 PASS. GST 122/142 EXACT, SPAARK 166/155
EXACT, sprint 288/267 (s14: 300/267, -12), usquals 181/185 (s14:
181/207, -22); finalsbot L r344 EXACT, benchbot Medium ab W r967 by
king destruction (s14: W r2000pts — win HELD in a much better shape).
Net Small vs s14 -34; no win, no +100. The mechanism ENGAGED where
it fired (sprint ab trans grew through the fight, benchbot game
transformed) but on Small the extra trans does not convert: the army
still collapses 18→13→9→4 while the opponent re-spawns, and the
king dies 12–22 rounds earlier in 2 of 8 Small games. The fight is
lost on numbers + bank, and D1's harvest gain (~3.2/round vs GST
~6/round) is too small to close it. Revert verified bit-for-bit
(benchbot W r2000pts reproduced exactly); src/bossbot2 back to the
screen-14 build. The `rel=` diag understates firing (per-rat sampled)
— 3 games changed, so it fired for non-printing rats there.

## Risks

- The king dies alone while the blob harvests (the S1 mirror image).
  Mitigated by gates 2–3 (direct-threat + HP checks re-arm the
  defence every turn) — but the walk back from the mine takes
  ~4–8 rounds, so a fast collapse can still kill the king. The
  screen measures king-death rounds directly.
- avgEnemyLoc staleness: it is written only while threatened, but
  sosActive (the 2b precondition) implies the king is currently
  threatened, so the value is fresh whenever the release is
  evaluated.
- Release thrash: rats flip between walk/harvest as the threat
  crosses the 5-tile line. Acceptable — the blob stays near the
  mine either way, and the per-turn re-evaluation is the point.
