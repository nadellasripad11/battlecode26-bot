# M98 — Small king-hunt v3: Small-gate the symmetry fix + no-retreat + hunter-bold

## Why M97 died (screen 0–10, gate 10/10 PASS)

- **HARD FAIL: finalsbot Large ab LOST r375 — the kill is gone.**
  benchbot Medium ab W r1287 (held, but 445r slower than W r842).
- Small: SPAARK 182/224 (baseline 192/215), GST 228/265 (131/225 —
  +97/+40, no win), sprint 359/416 (218/499), usquals 209/260
  (280/287 — worse). No wins, no +100 on target. Their king HP 600
  FLAT in GST ab — zero bites.

## What M97 proved (and what it broke)

- The global wall-only symmetry fix CHANGED Large/Medium behavior and
  broke the r245 kill. The kill is a knife's-edge accident (M91) — ANY
  change to shared code breaks it. Per the M85 precedent, the symmetry
  fix must be **Small-gated** so Large/Medium stay bit-for-bit.
- On Small the fix DID change the destination: M96's hunter went to
  flipX (25,24) and hovered; M97's hunter 10611 advanced to (23,17) —
  7.6 tiles from the king, 12.2 from the rotate point (25,5) — then
  RETREATED home (22,16)→(21,16)→(19,18)→(17,18)→(9,20). It never
  reached the rotate point. Two blockers, both in the approach:
  1. **Retreat at the boundary.** The M96 exemption covers only
     dist²≤144 (12 tiles) from `enemyKingLoc`. At (23,17) the hunter
     was 12.2 tiles from the prediction — just OUTSIDE the exemption —
     sensed 2–3 enemies with 0–1 allies, `shouldRetreat` fired, and it
     ran 20 tiles home. The exemption radius was too small.
  2. **Cascade standoff.** Even a hunter that reaches 7–8 tiles is held
     there by the cascade: `inRetreat` (diff ≤ −2) prefers farther
     tiles, so it hovers at 7–8 tiles and never closes to bite range
     (2.8). The DPS math needs adjacency, not proximity.

## M98 — three changes, ALL Small-gated (mapW < 40 / hunter-only)

1. **Small-gated wall-only symmetry** (C31 fix, M85 precedent):
   `updateSymmetry()` uses wall-only elimination ONLY on Small; on
   other maps the ORIGINAL voting runs bit-for-bit. Large kill and
   Medium benchbot win are provably untouched by construction.
2. **No retreat while hunting.** A hunter in phase < 2 NEVER takes the
   `BabyRat.run` step-2 retreat (replaces the 12-tile exemption). The
   micro cascade still keeps it at a safe distance inside micro; it
   just never runs 20 tiles home. The group follows via the seed.
3. **Hunter-bold override in Micro.** When a hunter (phase < 2) senses
   the enemy king within dist²≤64 (8 tiles): `bold = true` AND
   `inRetreat = false` (same style as the existing SOS override). The
   cascade then closes (level 9: closer wins) instead of backing off.
   The hunter walks into the king's guards and bites — expendable; the
   other 5 follow via the seed.

## What M98 keeps

- M96 hunt (6 hunters, `myID % 8 ∈ {1,3,5}`, r15–100, `decide()` top
  branch → ATTACK) + M97 diagonal sweep (phases 0/1/2) + M96 seed.
- M32+M48+M85+M95 base. Kill W r245 EXACTLY and benchbot W r842 are
  canaries that MUST hold (they are bit-for-bit by construction now).

## Screen (tag -m98, M24 gate on every replay)

Same 10 games: SPAARK/GST/sprint/usquals Small ab/ba + finalsbot
Large ab (kill W r245 EXACTLY — hard fail) + benchbot Medium ab
(win must hold, W r842). Baselines (set #5): SPAARK 192/215,
GST 131/225, sprint 218/499, usquals 280/287.
- **Pass bar:** a Small win vs SPAARK or GST, OR Small death rounds
  +100 vs baseline with the kill held. Then set #6 (100 games).
- **Mine if it fails:** BabyProbe hunter trajectories — did they reach
  the rotate point AND close to bite range this time? KingProbe
  their-king HP — any bites? If hunters reach the king but die
  one-by-one (trickle), the next fix is a staging rally (wait for 3
  hunters at 8 tiles out, then advance together).
