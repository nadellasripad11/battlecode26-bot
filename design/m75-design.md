# M75 — squeak-mesh information layer (builder round 25)

## Status
SCREENING (first build). Prior: WEAK but untested — the only untested item in the
old framework. On hold since 14:28 Dec 4 (combat-only order); Sripad lifted
the hold Dec 5 09:59 ("dont rewrite like start from zero do anything u want").

## Ground truth established before building (round 25)
- **Squeak hearing radius = 4 tiles** (dist² ≤ 16), lasts 5 rounds
  (research report.md: "heard by allied rats + cats within √16 (radius 4)").
  Baby-rat vision is 5 tiles — so a mesh packet is heard only by allies the
  sender could almost already sense. The mesh's ONLY new information is the
  RELAY leg: a sender's sensed/heard enemy up to 4 (squeak) + 5 (sender
  vision) = ~9 tiles from the listener, via one hop.
- **Cats hear squeaks within radius 4 and chase them.** 3Mice SCRAPPED a
  squeak mesh network for this reason (report.md). The mesh must never
  squeak near a cat.
- **One squeak/turn/rat.** Phase 2 Presence network REGRESSED the gateway
  (4–6 → 3–7) because the Presence squeak displaced the SQ_ENEMY rally
  squeak. The mesh must NEVER take the combat slot.
- **Presence table exists but is dead**: `countsFromSqueaks = false`, and
  there are NO `squeakPresence` call sites. `updateTeamCounts()` already
  folds pres entries (dedup vs sensed robots) — the consumption is wired,
  the production is not.
- **M68 (ratnap-feed) verified CLOSED before this build** (ThrowDump, new
  tool): cat-jackpot branch exists in `Micro.scoreThrow()` (200 on CAT
  tile) and carries are common (81 ratnaps by us, r1–300, GST Medium ba),
  but feeds = 0 in 3 games (GST threw 83×, 0 feeds; we threw 0–2×, 0
  feeds). Cats are never on a throw line when a throw happens. Nothing
  to build. **M104 (new flag): we ratnap 81× but throw 0× while GST
  throws 83×** — 51% of our carriers die within 3 turns of the ratnap,
  but 31/81 survive ≥8 turns and STILL never throw. Root cause unknown
  (needs a TEMP-print probe game); queued after M75.

## Design (minimal, counts-only v1)
- **Packet** (new type `SQ_MESH = 6`): payload =
  `(encodeFullNone(heardEnemy) << 7) | (myHP & 0x7F)` — 13 + 7 = 20 bits.
  `heardEnemy` = `Micro.heardEnemyLoc` if fresh (≤2 rounds old), else null
  (relays the rally wire one hop). Sender location comes from
  `msg.getSource()`, not the packet.
- **Send** (slot-safe + cat-safe): ONLY in the existing safe-report block
  at the end of `BabyRat.run()` — no enemies sensed, no cats sensed,
  allies nearby, `!squeakedThisTurn` — as the LOWEST priority (after
  symmetry + mine). Combat rats never reach this block with enemies
  sensed, so the rally wire is never displaced. No squeaking near cats.
- **Listen**: `Comms.listen()` folds `SQ_MESH` via `foldPresence(heard,
  senderHP, 100, sender)` — sender as ally entry, heard loc as enemy
  entry (HP 100 = fresh-rat assumption). Dedup by location, cap 16
  (existing table).
- **Counts**: `G.countsFromSqueaks = true`. `updateTeamCounts()` skips
  pres entries already sensed, so only genuinely new info (relayed
  enemies beyond vision) changes `teamDiff` / `teamHealthRatio` — which
  feed `shouldBold()` / `shouldRetreat()` (Micro cascade + rally-home
  retreat). That is the whole mechanism: true counts → retreat from
  fights the mesh shows as lost, bold when it shows local superiority.
- **Movement: UNCHANGED in v1.** No cluster-aware foraging (M73 pack
  lesson: single-mine convergence starves the bank / breaks the kill).
  If v1 moves the counts but not the outcomes, v2 may add it.
- **Diagnostics**: `G.diagMeshSent` / `G.diagMeshHeard` counters, shown
  in the existing `[RAT r...]` print.

## Falsifier (restated — the IDEAS.md one cannot discriminate)
IDEAS.md falsifier (GST Medium ba: babies@r125 ≥ 12 AND a rat within 5
of GST's king by r200) ALREADY PASSES on the current base, measured
round 25 with BabyProbe on the set-#5 replay: babies@r125 = 16, and a
rat reached exactly 5.0 tiles at r150. So the honest screen is M75 vs
baseline on IDENTICAL games (determinism): babies@r125, min king
distance by r200, death rounds, wins. Bit-for-bit reproduction = the
mesh is dead code.

## Screen (tag -m75, 4 concurrent, M24 gate on every replay)
- GST Medium ab/ba (falsifier games — compare vs baseline r286/r327,
  babies@r125 16, min-dist 5.0 @r150 ba)
- Small: SPAARK/GST/sprint2bot/usqualsbot ab/ba (baselines 192/215,
  131/225, 218/499, 280/287)
- Canaries: finalsbot Large ab (kill must hold W r245 EXACTLY),
  benchbot Medium ab (win must hold W r835)
- Pass bar (task): a Small win vs SPAARK or GST, or Small death rounds
  +100, or a Medium/Large win vs a winner bot. If a screen passes, run
  set #6 (100 games, 4 concurrent max).
- Kill conditions: kill lost, benchbot win lost, or M75 bit-for-bit
  baseline everywhere (mesh never engages) with no outcome delta.
