# Battlecode version scoreboard

One row per version. Every change gets its own version, branched from the
best version so far. Each version's results live in its own file
`results-v<N>.csv` (winner value `v<N>bot`). Full set = 9 opponents x 5 maps
x both sides = 90 games. Target: **60-75%+ overall**.

**Measurement rule (2026-12-03 ~19:35 EST, from Sripad): a version's win rate
is its 200-GAME rate.** The 10-game benchbot batch is only a gateway screen
(kill a clearly broken change early); it is never the reported rate. A version
gets its verdict ONLY at 200 games (2 full 90-game cycles + the gateway games
already logged). v3 stays closed (reverted on real 10-game data before the
rule). Order: v4 -> v5 -> v6 -> v7. The 45% watch waits for a full 200-game
version at 45%+ before alerting.

| Version | Single change (branched from) | Games | W-L | Win % | Verdict |
|---|---|---|---|---|---|
| v1 | Phase-1 bot (frozen for the 1000-game backtest) | 657* | 187-470 | 28.5% | baseline (backtest in progress) |
| v2 | Food micro + SOS aggression/intercept + delayed formation + anti-ratnap facing + fixed 2-step king traps gated on spawn target (branched from v1) | 90 (full set) | 25-65 | 27.8% | CLOSED — best config so far (benchbot 6-4 vs v1's 3-7); still 0-10 vs all six strong bots |
| v3 | Early guard radius: all exploring rats station at a mine within 18 tiles of the nearest king for rounds <150 (SPAARK counter #1, branched from v2) | 10 (benchbot) | 4-6 | 40.0% | REVERTED — real result (first 1-9 was the invalid missing-dir artifact). Down from v2's 6-4, and the r68 Medium-B king death is back. The whole-army leash doesn't screen the rush; it clusters rats and/or starves the field. Lesson stands: escorts must be a SUBSET, not the whole army |
| v4 | Dynamic role switching: foraging rats trigger micro at vision edge + food's x15 attack pull toward nearest enemy (SPAARK counter #2, branched from v2) | 20/200 (benchbot 5-5, SPAARK 0-10) | 5-15 | 25.0% | MEASURING — cycle 1 of 2 running now. Verdict ONLY at 200 games |
| v5 | King collects cheese itself, twice a turn (SPAARK counter #3 — king-side economy, branched from v2) | 20/200 (benchbot 3-7, sprint2bot 0-10) | 3-17 | 15.0% | QUEUED behind v4 for its 200 |
| v6 | Surplus-scaled spawn target: 22 rats above 2000 cheese, 32 above 2500 (food's shape), on top of v5's king-collect (branched from v5) | 20/200 (benchbot 5-5, sprint2bot 0-10) | 5-15 | 25.0% | QUEUED behind v4/v5 for its 200 |
| v7 | Retreat trap-drop: while kiting, the king drops a rat trap on the pursuit path (2-out toward the enemy from its new position) when the action is free (SPAARK counter #1, branched from v2) | 10/200 (benchbot gateway 5-5) | 5-5 | 50.0% | GATEWAY PASSED (not clearly broken — no load failure, no instant deaths; 8/10 games identical to v2's batch 10, 2 changed: Meow A r581 vs r362, ZeroDay B flipped to a points loss). QUEUED behind v4/v5/v6 for its 200 |

\* v1 games = backtest rows in results.csv at v2 close-out (2026-12-03 ~17:06 EST);
backtest still running toward 1000. v2's full-set split: lectureplayer 9-1,
examplefuncsplayer 10-0, benchbot 6-4, sprint2bot 0-10, usqualsbot 0-10,
finalsbot 0-10, SPAARK 0-10, v_1_18 (3Mice) 0-10, Version41 (GST) 0-10.

## How to add a version
1. `cp -r src/v<best>bot src/v<N>bot`, rename the package `v<best>bot` -> `v<N>bot`.
2. Verify: `./bc.sh build` + `./bc.sh run v<N>bot v<N>bot DefaultSmall`.
3. Make ONLY the one change in `src/v<N>bot`.
4. Gateway: 10-game batch vs benchbot, then 10-game batch vs SPAARK.
   Parse with `python3 parse-batch.py "<timestamp>" v<N>bot <logfile>`.
5. Full 90-game set if the gateway holds/improves: `./fullset.sh v<N>bot`,
   then parse `fullset-logs-v<N>/*.log` into `results-v<N>.csv`.
6. Add the row above + a WORKLOG entry. Keep = new best; revert = branch
   the next version from the previous best instead.
