# Team AHS — Battlecode 2026 bot

Battlecode 2026 ("Rats!") bot in Java, built by Sripad (Team AHS, Alpharetta HS)
for Battlecode 2027 prep. Every version is a separate package under `src/`,
each measured over local headless games against past winners and strong
competitors before it earns a verdict. Nothing here is submitted anywhere yet.

Based on the official [battlecode26-scaffold](https://github.com/battlecode/battlecode26-scaffold)
(engine 1.2.6, client 1.0.7).

## Status (Dec 3, 2026, ~7:30pm EST — testing still running)

| Version | Change | Games | Win rate | Verdict |
|---|---|---|---|---|
| v1 | First full bot (staggered king assembly, king kiting, cheese discipline) | 850 | 33% | Backtest bot — frozen |
| v2 | v1 + fixes (best so far) | 240 | 29% | Current main — beat v1 head-to-head 7–3 |
| v3 | Whole-army guard leash around the king | 10 | 40% | Reverted (king deaths came back) |
| v4 | Dynamic role switching (rats switch to attacker on contact) | 110 | 26% | Testing — 200-game run in progress |
| v5 | King collects cheese itself (+40% cheese by r200, verified) | 20 | 15% | Reverted standalone (richer bank, same army) |
| v6 | v5 + surplus-scaled spawn target (bigger army when rich) | 20 | 25% | Reverted (pair doesn't move the strong rung) |
| v7 | King drops a rat trap while retreating | 10 | 50% | Gateway only (benchbot so far) |

Target: 60–75%+ overall across the 9 opponents below. The wall right now is
field-fight quality and king survivability under a massed rush — not income
or army size (v5/v6 proved that).

### v1 backtest per-opponent (850 games, frozen v1)

| Opponent | Result |
|---|---|
| examplefuncsplayer (starter) | 100–0 |
| lectureplayer (starter) | 110–0 |
| benchbot (food) | 31–73 |
| sprint2bot (food) | 0–100 |
| usqualsbot (food) | 0–94 |
| finalsbot (food) | 0–90 |
| SPAARK (HS 4th, 2026) | 0–93 |
| GST / Version41 (2nd overall, 2026) | 0–70 |
| 3Mice / v_1_18 | 0–60 |

The 2026 winner ("subscribe to caterpillow") has no public repo, so GST is
the strongest winner bot available. Rates move a bit with which opponents the
loop played most recently — per-opponent splits are the stable truth.

## How testing works

- **Rule: 200 games per version.** A version's win rate is its 200-game rate.
  10-game batches are only a gateway screen, never the reported number.
- **Opponents:** 9 bots × 5 maps (DefaultSmall, DefaultMedium, DefaultLarge,
  Meow, ZeroDay) × both sides = 90 games per cycle.
- **Determinism:** the engine and all bots here are fully deterministic —
  same code, maps and sides replay byte-identical games. A repeat cycle adds
  no new information; varying maps is the way to get fresh games.
- Full log in `WORKLOG.md`, per-version scoreboard in `VERSIONS.md`,
  raw results in `results.csv` (v1 backtest) and `results-v<N>.csv`.

## Build and run

```bash
./bc.sh build            # compile all bots (javac directly; Gradle is broken in some sandboxes)
./bc.sh test             # run the verifier + unit tests
./sim.sh batch <pkg> build/classes-<pkg> <opp-pkg> <opp-dir> <maps...>
./fullset.sh v4bot       # one 90-game cycle vs all 9 opponents
./fullset-parallel.sh v4bot   # same cycle, 3 opponent groups in parallel
./sim-loop.sh            # endless backtest loop over all opponents (status|stop|once)
```

On a normal machine `./gradlew` works fine (Java 21 required).

`lib/` (engine jars) and `client/` (visualizer) are **not** in this repo —
they are binaries. Get them from the official scaffold (engine 1.2.6,
client 1.0.7) and drop the jars in `lib/`. Opponent bots are not in this
repo either (they are other teams' code); `opponents.conf` lists them and
`sim.sh` expects their compiled classes under `build/opp-*`.

## Files

- `src/v<N>bot/` — one package per version (RobotPlayer, G, Comms, Nav,
  Micro, BabyRat, RatKing). `src/examplefuncsplayer/` is the scaffold's
  stock example bot, untouched.
- `bc.sh`, `sim.sh`, `sim-loop.sh`, `fullset.sh`, `fullset-parallel.sh`,
  `parse-batch.py` — build + simulation harness.
- `opponents.conf` — the 9-opponent set.
- `results.csv`, `results-v<N>.csv` — every game played (timestamp,
  opponent, map, side, winner, rounds, reason).
- `WORKLOG.md`, `VERSIONS.md` — iteration log and scoreboard.
