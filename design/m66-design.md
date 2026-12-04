# M66 — King-hunt (SPAARK-style) — design

## The gap (measured, miner round 13)
- Our attack has no hunt: `StateUpdater.attackTarget()` returns the
  nearest sensed enemy BABY; the enemy king is only the fallback when
  nothing is sensed or heard. Our rats NEVER move toward their king.
  Bite order already favors the king when adjacent (Micro:377) — but
  adjacency never happens because movement never aims at it.
- The ONLY king kill (finalsbot Large ab, W r245, reproduced 10×)
  works because their king walks INTO our form. GST/SPAARK kings never
  do: KingProbe shows their king HP 600 untouched in all 4 kill games,
  nearest enemy ≥4.1 (GST) / ≥14.2 (SPAARK) after r50.
- Proof our rats CAN touch their king: GST Medium ba, their king took
  38 damage between r100–125 (~2 cheese-boosted bites), then contact
  was lost. Brief contact is useless; the kill needs SUSTAINED focus
  (finalsbot: 600→0 over ~95 rounds at ~6 dmg/round = ~0.6 rats
  biting on average). 5 hunters × 10 dmg = 50/round → dead in ~12
  rounds of contact.
- SPAARK does exactly this (verified in their code): target weight =
  −dist², +100 if the target is a RAT KING; dedicated
  attemptTurnToRatKing movement. A visible king within ~10 tiles
  outranks any adjacent baby.

## What M66 builds
- In the ATTACK movement destination (Micro:131, the
  `G.teamEnemyLoc != null ? teamEnemyLoc : attackTarget()` line):
  if a SENSED enemy king exists, destination = the king's location
  when (king dist² ≤ 100) OR (king dist² ≤ 400 AND local allies ≥ 8).
  Weight rule (SPAARK's): king weight = −dist² + 100; baby weight =
  −dist²; pick the max. Only ATTACK-state rats hunt.
- Gating (the M43/M45 lesson — do NOT send the form out):
  (a) SENSED king only — never chase the symmetry-predicted location
  (G.enemyKingLoc) across the map; (b) ATTACK rats only —
  BUILD_KING/DEFEND stay pinned as the ring; (c) hunt releases the
  moment no king is sensed (falls back to teamEnemyLoc).
- No new squeak, no comms change, no micro-score change. One
  destination override + one comparison. Bytecode-cheap.
- Optional finisher (do NOT build first): cheese-boosted king bites
  (M70). Plain bites at 5 hunters already kill in ~12 rounds; the
  +5 boost was tried and removed (bought nothing), and boosting drains
  the bank that keeps our king alive. Only revisit if the hunt works
  but the kill is slow.

## Cluster-safety argument
- The ring is untouched (BUILD_KING/DEFEND never hunt), so the
  finalsbot kill shape cannot break the way M43/M45/M46 broke it.
  The risk is the ATTACK rats (4–5) walking into the enemy army and
  dying — bounded by the sensed-only gate (they only hunt a king
  they can already see, i.e. one already near the fight) and the
  release (they fall back the moment the king leaves vision).

## Screen (tag -m66)
- GST Medium ab+ba (king HP @r150/r200, death round; baselines M32
  r278/r285), finalsbot Large ab (kill MUST hold — hard fail if lost),
  SPAARK Small ab (does the hunt relieve the siege at all?).
- Pass bar: GST king HP < 400 by r200 in 1+ game, or +50 death rounds
  on 1+, or a win — AND the finalsbot kill held. Else revert.
- Expected +1–3 if the hunt reaches the king; +0 if contact stays brief.
