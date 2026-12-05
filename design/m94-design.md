# M94 — Dedicated carrier caste (2–3 rats by ID) — NEW delivery variant (b)

## Why this one differs from M93 (and from M91/M49/M92)

M93 failed because it CONVERTED fighters into deliverers post-r300:
transfers went DOWN (r800 7348 vs 8280) — the thinner army collected
less than the delivery added. M94 does not convert anyone. It dedicates
~1 in 8 rats (myID % 8 == 0, ~2 of 16) to collect-and-deliver from
spawn, while the other ~14 rats run the untouched M32+M48+M85 base.
The carriers ADD collection (they work the mines all game, including
r100–300 when the freeze starves the bank) instead of subtracting
fighters mid-fight. The cost is 2 fewer rats in every trade — the
screen judges whether the bank they build buys it back in spawns.

## Design (one branch in BabyRat.run, before decide(); one new function)

Carrier selection: `Math.abs(G.myID) % 8 == 0`. IDs are fixed per rat,
so the same ~2 rats are carriers for life; new spawns with ID%8==0
become carriers. With ~16 rats alive, ~2 carriers.

Branch (after the getCarrying check, before decide() — carriers never
enter decide(), micro, SOS/DEFEND, BUILD_KING, or ATTACK):
```java
// M94 dedicated carrier caste: ~1 in 8 rats collect and deliver only.
if (Math.abs(G.myID) % 8 == 0) { runCarrier(); return; }
```

```java
/** M94 dedicated carrier: collect and deliver only. */
static void runCarrier() throws GameActionException {
    int raw = G.rc.getRawCheese();
    if (raw >= 40) { runReturn(); return; }   // deliver a real load
    MapLocation cheese = nearestCheese();
    if (cheese != null) { runCollect(); return; }
    tryPickUp();
    // No M85 ring (fort duty, not carrier duty), no form: mine spread.
    if (G.target == null || G.myLoc.distanceSquaredTo(G.target) <= 4 ||
        G.roundNum - lastExplorePick > 50) {
        G.target = (G.mineCount > 0)
            ? G.mines[Math.abs(G.myID) % G.mineCount]
            : pickExploreTarget();
        lastExplorePick = G.roundNum;
    }
    Nav.goTo(G.target);
}
```

Notes:
- Return threshold 40 (same as the (e)-block) so carriers do not walk
  home with 5-cheese loads.
- Carriers skip cat-flee and micro (branch is before both) — a carrier
  next to a cat can be eaten (miner r17: ~1 rat per 200 rounds per cat;
  small, accepted for the screen). Carriers carrying an enemy still
  throw (the getCarrying check above the branch).
- Carriers skip maybeCallForKing, the trap carpet, and the mine/symmetry
  squeaks (all after the state switch) — the other ~14 rats still do
  those jobs.
- Carriers never DEFEND: if the enemy rushes our king, carriers keep
  collecting while it dies. That is the design; the screen measures it.

## Falsifier / screen bar (tag -m94)

- finalsbot Large ab: win by king destruction (exact r245 is
  unachievable in principle — carriers diverge behaviour from spawn,
  so the game cannot reproduce bit-for-bit; the bar is the WIN, round
  recorded; ≤ r400 is a hold with cost, a loss is a hard fail).
- GST Medium ab/ba: death rounds ≥ M85 baseline (r286/r327), or a win.
- benchbot Medium ab: win holds (any win).
- M24 gate 4/4 PASS on every replay.
- Mechanism check: CurveDump trans curves on benchbot Medium ab + GST
  ab — transferred must be HIGHER than the M85 baseline through the
  game (carriers collect+deliver continuously), and babiesA ≥ baseline
  (the bank they build buys spawns).

## Verdict (builder round 21) — DEAD, REVERTED. No set.

Screen (tag -m94, gate 4/4 PASS): finalsbot Large ab **LOST r446 —
KILL LOST (hard fail)**; GST Medium ab L r312 (baseline r286, +26),
ba **L r290 (baseline r327, −37 — worse)**; benchbot Medium ab **W
r1266** (win held, but 424 rounds slower than W r842). No win appears,
GST worse on one side, kill lost.

Mechanism check (CurveDump --step 100, benchbot Medium ab): carriers
DID deliver more early (transA r100 145 vs 90, r200 675 vs 580, r300
1365 vs 1305 — the caste works as designed) but after r300 transfers
fall behind baseline (r500 3145 vs 4005, r700 6400 vs 7040) and babiesA
is far lower mid-game (r500 16 vs 24) with a lower bank (kingsA r500
17401 vs 22402). Two fewer fighters in every trade costs more
collection than the carriers add — the same opposition M92/M93 found.
Reverted (0 refs); clean base re-verified tag -m94clean.
