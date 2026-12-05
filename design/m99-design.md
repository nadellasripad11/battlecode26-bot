# M99 — Small king-hunt v4: publish symmetry to the shared array directly

## Scope (Sripad 22:42 EST): SMALL ONLY

No Medium/Large games at all from now on. No finalsbot Large /
benchbot Medium canaries — the r245 kill and benchbot win are protected
by the Small gate itself (Small-only code paths leave Medium/Large
bit-for-bit). No 100-game set #6; if a Small screen passes, validate
with a SMALL-ONLY set (all 9 opponents, both sides, 18 games).

## Why M98 died (screen 0–10, gate 10/10 PASS)

- Kill held W r245 EXACTLY, benchbot W r835 (both restored by the
  Small-gated symmetry fix). Small: SPAARK 182/224, GST 228/265
  (identical to M97), sprint 337/302, usquals 209/236. No wins, no +100
  on target. Their king HP 600 flat in GST ab — zero bites.

## Diagnostic (the decisive finding)

One debug game (GST Small ab, tag -m98dbg, reproduces L r228 exactly)
with TEMP-DBG prints:

- **ONE [SYM] line: `[SYM r31] id=14046 sym=1 ekl=[25, 5]`.**
  Symmetry WAS determined — rotate (1), CORRECT — at r31, by robot
  14046, a NON-hunter (14046 % 8 = 6). The M98 wall-only fix works.
- **ZERO [M98-HUNT] lines.** No hunter ever entered the hunt branch
  at any multiple-of-10 round r20–100. The hunt NEVER ran.

## Root cause: the symmetry propagation chain is broken

Symmetry is per-robot. For a hunter to learn it, the chain must be:

1. Some rat determines symmetry (`G.updateSymmetry()`).
2. That rat SQUEAKS it — but only from `BabyRat.run`'s tail, and only
   when allies are nearby AND no enemies/cats are sensed. On Small
   during a siege, enemies are everywhere, so this rarely fires.
3. The KING must HEAR the squeak (range dist²≤16 = 4 tiles) and write
   it to the shared array (`Comms.kingListen()` → `writeSymmetry`).
   The king sits at home; the determiner is out foraging. It usually
   never hears it.
4. Other rats read `S_SYMMETRY` in `Comms.sync()` and set their
   symmetry + `enemyKingLoc`.

The chain breaks at steps 2–3: the determiner (r31) never got its
symmetry to the king, the shared array stayed 0, and the hunters never
learned symmetry — so `isM96Hunter()` (which requires `enemyKingLoc !=
null`) was false for every hunter for the whole game. M96/M97/M98's
hunt, sweep, no-retreat, and hunter-bold changes were all dead code in
practice: they never fired. (M96's hunter went to flipX because in
M96 the hunter ITSELF determined the wrong symmetry early; in M97/M98
the wall-only fix stopped the wrong determination but the hunters never
determined the right one either.)

## M99 — one change: publish symmetry directly (Small-gated)

In `G.updateSymmetry()`, the moment a rat determines symmetry, it
writes it DIRECTLY to the shared array (`S_SYMMETRY`) — bypassing the
squeak→king chain entirely. Every other rat reads it in `Comms.sync()`
on its next turn and sets symmetry + `enemyKingLoc` (its `startKingLoc`
is already set — it read `S_START_KING` at spawn, and symmetry is
determined ~r31, after all 16 hunters have spawned).

- Safe: with wall-only voting (M98, Small-gated), a determined
  symmetry is always the TRUE one (the true symmetry is never
  eliminated), so concurrent writes by several rats agree.
- Small-gated (`mapW < 40`): on Medium/Large the write never happens,
  so the old squeak→king chain runs exactly as before — bit-for-bit.
- Bytecode: one write per robot, once (when determined).

## Latent issue noted, NOT fixed in M99 (C32)

`Comms.sync()` reads `S_SYMMETRY` BEFORE it reads `S_START_KING`. A
rat born AFTER symmetry is written gets symmetry but NOT `enemyKingLoc`
(`startKingLoc` is still null at that moment), and nothing later fixes
it (the symmetry block is skipped once `symmetry != 0`). This does not
affect M99's hunters (all spawned r1–25, symmetry determined ~r31),
but it means late-spawned rats can have symmetry without a king loc.
If a future mechanism needs it, fix by setting `enemyKingLoc` in
`sync()` whenever `symmetry != 0 && enemyKingLoc == null &&
startKingLoc != null` (Small-gated).

## What M99 keeps

- M96 hunt (6 hunters, `myID % 8 ∈ {1,3,5}`, r15–100, `decide()` top
  branch → ATTACK) + M97 diagonal sweep (phases 0/1/2) + M96 seed +
  M98 no-retreat-while-hunting + M98 hunter-bold override + M98
  Small-gated wall-only symmetry.
- M32+M48+M85+M95 base.

## Screen (tag -m99, M24 gate on every replay) — SMALL ONLY

SPAARK/GST/sprint/usquals Small ab/ba (8 games, 2 batches of 4).
NO canaries (scope correction 22:42 EST).
Baselines (set #5): SPAARK 192/215, GST 131/225, sprint 218/499,
usquals 280/287.
- **Pass bar:** a Small win vs SPAARK or GST, OR Small death rounds
  +100 vs baseline. Then a SMALL-ONLY validation set (all 9 opponents,
  both sides, 18 games).
- **Mine if it fails:** BabyProbe hunter trajectories — did hunters go
  to the ROTATE point (25,5) now? KingProbe their-king HP — any bites?
  If hunters reach the king but die one-by-one (trickle), the next fix
  is a staging rally (wait for 3 hunters at 8 tiles out, then advance
  together). If the hunt STILL never fires (zero engagement), the
  Small hunt family is exhausted — revert and hand off plainly.
