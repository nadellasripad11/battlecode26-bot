# M35 — Deliberate king-bait trap

## Observed win (accident to make deliberate)
- finalsbot Large ab r245 (M32 set): our king anchored at (14,32), never moved.
  finalsbot's king advanced (44,26)->(28,24), died r238 (300 HP r200 -> 140
  r225 -> dead) while our army was 8v30 at r200. We won while LOSING the
  army/economy war because the enemy king walked into the anchored cluster
  + traps. Points were losing (11-89 at the end) — the win came from the
  king kill, not the economy.

## Rule
In `RatKing.moveKing()`, the M10 kite branch fires when the nearest sensed
enemy is within dist^2 <= 18. M35: if that nearest enemy is the enemy RAT
KING, it is ALONE (<= 2 enemy babies within 10 of it), and we have a cluster
(>= 4 allied babies within 10 of our king), HOLD instead of kiting: drop a
rat trap toward it (fleeScreen), do NOT move. The cluster + traps focus it
(Micro.doAttack already prioritises the enemy king 2nd after ratnap).

If the enemy king is escorted (> 2 babies near it), kite as before (M10).
If the nearest enemy is a baby rat, kite as before.

## Why this shape
- The bait only works when the enemy king overextends ALONE. An escorted
  enemy king + its army kills our anchored king (the SPAARK Small shape).
- The approach (25 -> 18 tiles) is already handled by the M32 anchor: our
  king stays put, the army rallies to it, the trap carpet is pre-laid.
- The only anti-bait behaviour is the kite at <= 18; M35 removes exactly
  that, only for a lone enemy king with our cluster present.

## Test
Fast screen: finalsbot Large both sides + SPAARK Medium both sides.
Baselines (M32 set): finalsbot Large ab WON r245 (the accident), ba lost;
SPAARK Medium 0/10 (death rounds ~300-430). Success = a 2nd finalsbot
Large win (ba) or a SPAARK Medium win, or clearly longer survival with the
enemy king dying first. Gate every replay; record in results-boss.csv.
