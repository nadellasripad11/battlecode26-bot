# M36 — DEFEND release: defenders collect, carriers deliver

## The pin (miner round 7, read in code)
Three cooperating mechanisms pin our rats around the king while the bank
starves (GST ZeroDay ba: transferred FLAT 440 r100-r225, 16 rats alive,
king starves, bank 1750->~0):
- (a) DEFEND outranks RETURN, and `runDefend()` does NOTHING unless an
  enemy is sensed: no `tryPickUp()`, no `transferCheese()`, no collect. A
  DEFEND rat sitting 2 tiles from its own king, carrying 40 cheese, never
  transfers it.
- (b) SOS is hair-trigger and sticky: any enemy OR cat within 16 tiles of
  the king sets SOS; fortress (2+ enemy rats within 25) rallies the whole
  army regardless of distance. After ~r125 SOS is effectively permanent.
- (c) BUILD_KING is a second pin: form at bank > 1500 pulls every rat
  within 30 tiles into assembly that idles; ZeroDay ba never forms a 2nd
  king in 400+ rounds (form churns on its 120-round timeout + 100-round
  cooldown, re-pinning rats ~55% of the time).

## Rule (two changes, one mechanism — DEFEND stops being a roach motel)
(i) `StateUpdater.decide()`: RETURN outranks DEFEND/BUILD_KING/ATTACK
whenever the rat holds raw cheese (the existing RETURN rules hoisted
above SOS/BUILD_KING/ATTACK). A carrier delivers first, fights second.
The delivery point IS the king, so a carrier runs toward the fight.
(ii) `BabyRat.runDefend()`: if THIS rat senses no enemy, don't idle at
the intercept point — transfer carried cheese if the king is in range,
`tryPickUp()` + go to nearest visible cheese, else stay. Plus a release
timer: 30+ rounds in DEFEND without sensing an enemy -> EXPLORE/COLLECT
(`G.defendSince`, per-rat). The release is per-rat, not global, so it
cannot unguard the king the way v3's whole-army leash did. SOS/fortress
triggering is NOT changed.

## Test
Fast screen: GST ZeroDay both sides (M32 baselines ab r407 / ba r879 —
the frozen shape). Mechanism check FIRST (CurveDump): transferred@r200
on ba 440 -> >= 1000. Success: death round later on >= 1 side, or a win.
Falsify: transferred@r200 stays < 600 -> the pin is not DEFEND (go to
the census + M38); revert.
