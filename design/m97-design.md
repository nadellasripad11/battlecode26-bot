# M97 — Small king-hunt v2: fix the symmetry bug + diagonal sweep

## Why M96 died (screen 0–10, gate 10/10 PASS)

- finalsbot Large ab W r245 EXACTLY (kill held). benchbot Medium ab W r835
  (held, 7r faster). Small: SPAARK 148/169 (baseline 192/215 — WORSE),
  GST 176/253 (baseline 131/225 — +45/+28, not +100), sprint 320/338
  (218/499 — mixed), usquals 269/261 (280/287 — worse). No wins. Pass
  bar NOT met. M96 reverted as a mechanism — but its IDEA is not dead:
  the hunt never actually ran against the true king.

## C31 — the symmetry determination is WRONG (root cause)

Hunter 10611's trajectory (BabyProbe, GST Small ab, `mining/r22/`):

- r5–35: marches east (10,22)→(15,21)→(18,21)→(22,17)→(25,14),
  closing on the king to 6.4 tiles at r35.
- r40–55: turns SOUTH to (27,16)→(27,24)→(27,26), hovered there
  (dist to flipX point (25,24): 2.0–3.6). It ARRIVED at the flipX
  symmetric point of our king and waited.
- r60–70: leaves flipX, comes back toward the true king (6.1 tiles
  at r65), then veers off to (29,29) by r80. Never within bite range
  (2.8 tiles). Their king HP 600 FLAT all game — zero bites.

The enemy king spawns at (24,5); our king at (4,24). Rotate point of
(4,24) is (25,5) — 1 tile from the true king. FlipX point is (25,24)
— 19 tiles away. **The bot determined flipX on a rotate-symmetric map.**

Mechanism: `G.updateSymmetry()` votes with ALL tile types, including
destructible dirt. A true symmetry can never be eliminated by correct
comparisons — but once dirt is destroyed asymmetrically (cats roam and
destroy dirt from r1), a tile pair mismatches and the TRUE symmetry gets
eliminated. The survivor (flipX) is wrong, and every use of
`G.enemyKingLoc` — spawn direction, attackTarget, M66/M71/M74 hunts —
has been navigating to the wrong point whenever this fired. This also
invalidates M71's "seed changes nothing measurable": the seed was
feeding a wrong baseline.

## Fix 1 — wall-only symmetry voting (the root fix)

Walls are permanent; dirt is not. In `updateSymmetry()`, a mismatch
eliminates a candidate ONLY when at least one side of the pair is a
wall (t==2 or counterpart==2). Dirt-vs-passable mismatches (dirt
destroyed) are ignored. The true symmetry is then never eliminated;
wrong symmetries still die on wall mismatches. Small-gated? NO — this
is a correctness fix for the shared symmetry code, and it can only make
`enemyKingLoc` MORE accurate on every map. (The Large kill and Medium
benchbot win are re-verified as canaries in the screen.)

## Fix 2 — diagonal sweep (the king advances off its spawn)

Even with the correct prediction (25,5), the king does not stay there:
it advances to (19,10) — 7.8 tiles off, outside rat vision (4.5). A
hunter that idles at the prediction never senses it. But the king
advances TOWARD our king, i.e. along the diagonal prediction→home, and
sits essentially ON it (at r30–70 it is ~0.4 tiles off the line).

Per-rat phase (`G.m97Phase`, 0/1/2):

- Phase 0 (hunt): destination = `enemyKingLoc` (prediction, then the
  seeded true loc once any rat senses the king).
- Phase 0→1: hunter arrives within dist²≤9 of `enemyKingLoc` WITHOUT
  sensing the king → sweep. Destination = midpoint between
  `enemyKingLoc` and our nearest king (the diagonal's halfway point).
  Walking prediction→midpoint crosses the king's camp.
- Phase 1→2: hunter reaches the midpoint without sensing the king →
  give up, rejoin normal play (prevents prediction↔midpoint oscillation).
- Any phase →0: hunter senses the enemy king → engaging; re-hunt if
  it moves off.
- `decide()` hunt branch and the retreat exemption apply only while
  phase < 2.

## What M97 keeps from M96

- 6 hunters (`myID % 8 ∈ {1,3,5}`), Small-only (mapW < 40), r15–100.
- `decide()` top branch → ATTACK (bypasses SOS/DEFEND/BUILD_KING/RETURN).
- Retreat exemption within 12 tiles of `enemyKingLoc`.
- Seed: any rat on Small that senses the king squeaks the true loc.
- DPS math unchanged: 6 hunters × 10 = 60/round → king dead in 10
  rounds of adjacency; N² > 6×(guards+1) handles up to 4 guards.

## Screen (tag -m97, M24 gate on every replay)

Same 10 games as M96: SPAARK/GST/sprint/usquals Small ab/ba +
finalsbot Large ab (kill W r245 EXACTLY) + benchbot Medium ab (win
must hold). Baselines (set #5): SPAARK 192/215, GST 131/225,
sprint 218/499, usquals 280/287.
- **Pass bar:** a Small win vs SPAARK or GST, OR Small death rounds
  +100 vs baseline with the kill held. Then set #6 (100 games).
- **Mine if it fails:** BabyProbe hunter trajectories — did they go to
  the ROTATE point now? Did any reach bite range? KingProbe their-king
  HP curve — any bites at all? If hunters reach the king but the
  cascade still holds them at 7–8 tiles, the next fix is a hunter-bold
  override in Micro (close regardless of local odds), NOT another
  destination tweak.
