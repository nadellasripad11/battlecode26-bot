# M100 — Centre ambush (Small only, no symmetry needed)

## Scope (Sripad 22:42 EST): SMALL ONLY

No Medium/Large games at all. No finalsbot Large / benchbot Medium
canaries — the r245 kill and benchbot win are protected by the Small
gate itself (mapW < 40 = DefaultSmall only; Meow 50, ZeroDay 40 are
excluded). No 100-game set #6; if a Small screen passes, validate with
a SMALL-ONLY set (all 9 opponents, both sides, 18 games).

## Why the hunt family died (M96–M99, round 22)

The hunt never engaged once in ~2000+ Small rounds: symmetry knowledge
cannot reach the hunters (per-robot determination ~r31 + broken
propagation: 4-tile squeak, no resqueak for SQ_SYMMETRY, king-write
path needs the determiner near the king; determiners are far/dying),
and C33 forbids baby rats from writing the shared array directly.
Closing is unproven — hunters never got within rat vision (4.47 tiles)
of the king, let alone bite range (2.8).

## Ground truth the ambush uses (round-22 autopsy, mining/r22/)

On Small the enemy king ADVANCES toward mid-map and camps
near-stationary (king move CD 40 = 1 tile/4 rounds):

- SPAARK Small ab: king (24,5) → (21,1)@r25 → (20,7)@r50 →
  (19,11)@r75 → (20,10)@r100 → (20,11)@r125 → (18,10)@r150 →
  (18,11)@r175 → (20,11)@r192. HP 600 flat, bank ~1410–1624.
- SPAARK Small ba: king (4,23) → (1,26)@r25 → (5,28)@r50 →
  (9,27)@r75 → (9,27)@r100 → (11,20)@r125 → (11,21)@r150 →
  (9,19)@r175 → (9,19)@r200. HP 600 flat.
- GST Small: king (24,5) → (19,10), HP 600 flat; ~0–3 guards (their
  army is at OUR king, 13–16 of 16 rats within 25 of our king at r25).

The camp sits essentially ON the rotate diagonal from our king through
the map centre: ab camp (20,10) is t≈0.76 along the line (4,24)→(25,5);
ba camp (9,19) is t≈0.76 along (25,5)→(4,24). The king also PASSES
through the diagonal's far end on its way in (ab (21,1)@r25 is near
t≈0.85). The diagonal needs NO symmetry determination: it is the line
from our START king loc through the map centre to its rotate
counterpart (mapW-1-x, mapH-1-y) — pure geometry from two locally
known points (G.startKingLoc + map size).

## Mechanism (all Small-gated, mapW < 40)

1. **Hunters:** `myID % 8 ∈ {1,3,5}` — 6 of 16 rats (same set as M96;
   even IDs keep the M85 ring — disjoint sets; `%8==7` rats keep
   foraging). Window r15–150 (the king camps by ~r75; our king dies
   r131–225, so the ambush must kill by ~r130; after r150 hunters
   rejoin normal play).
2. **Stations:** 6 points along the rotate diagonal at
   t = 0.55, 0.62, 0.69, 0.76, 0.83, 0.90 from our start king to its
   rotate counterpart. Hunter index from residue + one more ID bit:
   idx = ((res==1)?0:(res==3)?1:2)*2 + ((|myID|/8)%2).
   The t=0.76 station is ~0.3 tiles from the SPAARK camp; t=0.69 is
   ~2.9 tiles away — both inside rat vision (4.47); t=0.55 is ~5.7
   tiles out, pulled in by the heard-enemy squeak (8-tile micro
   trigger) once a nearer hunter engages.
3. **`StateUpdater.decide()` top branch (before SOS):** if Small and
   hunter and r15–150 → return ATTACK. Bypasses SOS/DEFEND (fortress
   recall), BUILD_KING (form pin), RETURN (cheese pull-back) and
   CAT/COLLECT while ambushing. Hunters never pick up cheese (pickup
   lives in runExplore/runCollect/runReturn, which hunters never
   enter), so nothing pulls them home.
4. **No retreat while ambushing** (`BabyRat.run` step 2): the M96
   12-tile exemption / M98 no-retreat, applied to the ambush window.
   The micro cascade still keeps a lone hunter at a safe distance
   inside micro; it just never runs 20 tiles home.
5. **Station movement (`BabyRat.runAttack()`):** if an ambush hunter
   senses no enemy, it walks to its station (Nav.goTo) and does NOT
   squeak the station (the rally squeak fires only on a real sensed
   enemy loc — a station squeak would drag the army to an empty
   point). If it senses an enemy, normal attack: micro within 8,
   else goTo the shared target (teamEnemyLoc / heard loc), squeaking
   the sensed loc so the other hunters converge (heardInMicro pulls
   hunters within 8 tiles of the heard loc into micro).
6. **Hunter-bold override in Micro** (M98's): a hunter that senses
   the enemy king within dist²≤64 gets bold=true AND inRetreat=false
   (same style as the SOS override). The cascade then closes instead
   of backing off — the DPS math needs adjacency, not proximity.
   `doAttack()` already bites the enemy king before plain baby rats
   (after ratnap), so the bite is free once a hunter closes.

## DPS math (unchanged from M96)

6 hunters × 10 dmg/round = 60/round → king dead in 10 rounds of
adjacency. Hunters survive iff N² > 6×(guards+1): N=6 handles up to
4 guards. The king camps with ~0–3 guards.

## What it must NOT touch

- Large (60 wide) / Medium (45 wide): ambush never runs → the r245
  kill and benchbot win are bit-for-bit by construction (all new
  code is Small-gated; no shared-code changes except additive
  branches guarded on the Small predicate).
- M85 ring (even IDs), M48 guard, M95 transfer (r≥300; Small games
  end by ~r225): disjoint or out of window.

## Diagnostics (TEMP, in code, removed before any set)

- `[M100-STATION]` once per hunter on first arrival within dist²≤4
  of its station (proves hunters reach the line).
- `[M100-KING]` once per hunter on first sensing the enemy king
  (proves engagement; the M96–M99 lesson is to verify engagement,
  never assume it).
- Mine with KingProbe (their-king HP curve — any bites?) and
  BabyProbe (hunter trajectories — did they hold stations?).

## Screen (tag -m100, M24 gate on every replay)

Same 8 games as M99: SPAARK/GST/sprint/usquals Small ab/ba,
2 batches of 4, max 4 concurrent (C17). Baselines (set #5):
SPAARK 192/215, GST 131/225, sprint 218/499, usquals 280/287.
- **Pass bar:** a Small win vs SPAARK or GST, OR Small death rounds
  +100 vs baseline on the target pair. Then a SMALL-ONLY validation
  set (all 9 opponents, both sides, 18 games).
- **Fail bar:** no Small win and no +100-round gain → revert, mine
  the screen replays (KingProbe their-king HP; BabyProbe hunter
  stations). If hunters reach stations and sense the king but the
  cascade still holds them at 7–8 tiles, the next fix is a
  hunter-bold widening, NOT another destination tweak. If hunters
  never sense the king, the camp is not on the diagonal for that
  opponent — check its KingProbe camp first.

## Ruled out while designing (do NOT rebuild)

- Symmetry-based destinations (M96–M99): the propagation chain is
  broken and C33 blocks the direct write.
- Centre-only cluster (all 6 at t=0.5): the king camps at t≈0.76,
  6+ tiles from centre — outside vision; the spread is the point.
- Hunt start r5: trickle (M74's failure) — not all hunters spawned;
  the first arrives alone and dies piecemeal.
- Ambush window past r150: the game is decided by then on Small
  (GST ab r131); holding 6 rats out of the economy longer only
  starves the king faster.
