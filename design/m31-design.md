# M31 — Piggyback ally counts on the existing rally squeak — design

## The gap (IDEAS.md round 5, endorsed by miner rounds 12/13)
- Our group fight decides on LOCAL counts only (Phase 2 Presence network
  reverted — it displaced the SQ_ENEMY rally squeak). GST's bold/retreat
  uses squeak-augmented counts (sensed + squeaked, deduped, cap 45). Our
  rats undercount allies just out of vision → wrong bold/retreat calls
  in the sustained r125-200 fight.
- The fix appends the sender's local ally count to the EXISTING SQ_ENEMY
  rally squeak. No new squeak type, no displacement — the Phase 2
  failure mode is avoided by construction.

## Bit budget — VERIFIED from Comms.java
- `encodeSqueakRaw(type, data)` = `(type << 28) | (data & 0x0FFFFFFF)`:
  4 bits type + 28 bits data.
- `squeakEnemies(l1, l2)` packs `encodeFullNone(l1) << 13 | encodeFullNone(l2)`
  = 13 + 13 = 26 of the 28 data bits. **2 spare bits** (payload bits 26-27).
- A 4-bucket coarse count fits: 0 = 0-1 allies, 1 = 2-4, 2 = 5-8, 3 = 9+.
- The receiver masks `(payload >> 13) & 0x1FFF` / `payload & 0x1FFF`, so the
  top 2 bits are currently ignored — old code decodes the locations
  identically with the count present. The change is additive.

## What M31 builds
1. **Sender** (`Comms.squeakEnemies`): bucket `G.allyRatCount` (sensed
   allied baby rats, already computed in the sense loop, no new cost)
   into 2 bits and pack it at payload bits 26-27:
   `d = (bucket << 26) | (encodeFullNone(l1) << 13) | encodeFullNone(l2)`.
2. **Receiver** (`Comms.listen()`, SQ_ENEMY branch): decode the bucket,
   map to a representative count (bucket midpoints: 0->1, 1->3, 2->6,
   3->10), store the MAX heard this round in `Micro.heardAllyCount`
   (+ `Micro.heardAllyRound`). MAX is the dedup-safe aggregate — sums
   would double-count the same allies heard from two senders.
3. **Consumer** (`G.updateTeamCounts`): after the Presence/sensed
   counts, if a fresh heard count exists (`roundNum - heardAllyRound <= 2`,
   same freshness window as heardEnemyLoc), `teamAllies = max(teamAllies,
   heardAllyCount)`. This feeds `teamDiff` and `isBold()`/`shouldFlee()`
   directly — no other decision code changes.
- No new squeak, no comms change beyond the 2 bits, no micro-score
  change. Bytecode-cheap: one shift + one max per turn, no loops.

## Why MAX, not SUM
- Two senders near each other count the same allies; summing inflates
  the count and makes rats charge into real 1v3s. MAX never double-counts
  and never undercounts below the best single observation. Squeaks are
  heard only within a short range, so the sender's allies are local to
  the receiver too (same locality as the rally the squeak carries).

## Screen (tag -m31)
- GST Medium ab+ba (babies@r125/r200, death round; baselines M32 r278/r285),
  finalsbot Large ab (kill MUST hold — hard fail if lost),
  benchbot Medium ab (baseline M32+M48 L r1066).
- Pass bar: +50 death rounds on 1+ GST game, or babies@r125 >= 17 in 1+
  GST game, or a win — AND the finalsbot kill held. Else revert.
- Expected +0-1 if the count correction fixes wrong retreats; +0 if the
  heard counts are too stale/distant to change decisions.
