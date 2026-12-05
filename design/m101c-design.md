# M101c — Paired holders (Small only): 12 holders, 2 per station

## Scope (Sripad 23:05 EST): SMALL ONLY, close range, nothing else

No Medium/Large games at all. No canaries. No 100-game set #6; if a
Small screen passes, validate with a SMALL-ONLY set (all 9 opponents,
both sides, 18 games).

## Why this is the next build (round 24, after M101/M102/M102b)

- **M101 hold-the-station — DEAD, but the ONLY Small mechanism that
  ever ENGAGED** (19 [M101-STATION], 9 [M101-KING]; holders sensed
  the GST king at (19,10) r61–66). It died on C36: holders die
  closing the last 3–4 tiles (all dead by r75, king HP 600 flat).
  The M101 design's own fail-bar prescribes the next fix for exactly
  this shape: "holder SURVIVAL (more holders, or station spacing),
  not another destination tweak."
- **M102 focus fire — DEAD (shadowed by ratnap). M102b focus-first
  — DEAD (fired twice in 8 games, both late/trivial).** The fort
  brawl does not produce focus opportunities: the M30 cascade holds
  our rats at dist-2 standoff, so our rats are almost never adjacent
  to the king-biters that matter. Attack-choice overrides cannot fix
  a positioning problem. Gate 8/8 PASS both screens; GST ab 131→153
  (+22, the only +), everything else flat or worse.
- **M103 trap-dense fort — DEAD ON EXISTING DATA, do NOT build.**
  TrapScan on the clean-base GST Small ab replay: our traps placed
  58, triggered 32 (1600 damage) — the trap layer is already
  saturated. The king already places defensive traps (RatKing: 12–20
  target, 2-out toward the nearest enemy) and the 25-alive cap binds;
  idle-DEFEND rats adding traps would displace the king's, not add
  throughput. M103b (king spawn-first, traps OFF) also reasoned out:
  during a siege the king's action is consumed by BITING adjacent
  enemies, not trapping — traps are laid pre-siege/in lulls, so
  gating them off buys ~2–5 spawns, not the ~20 needed to flip
  20→1 attrition.

## Mechanism (all Small-gated, mapW < 40; BabyRat.java ONLY — M101 code restored)

Same hold branch as M101 (walk to station, stay, bite the king when
sensed within dist²≤64, else bite adjacent babies; NO ratnap — carrying
would route the rat into Micro.doMicro() and break the hold; no micro,
no retreat, no chase, no cat flee, no state behaviour), with two
changes:

1. **12 holders, 2 per station.** Holder predicate: `myID % 8 ∈
   {0,1,2,3,4,5}` (12 of 16 rats; residues {6,7} keep base behaviour,
   including the M85 ring for residue 6). Station index: `myID % 6`
   → t = 0.55, 0.62, 0.69, 0.76, 0.83, 0.90 (same diagonal, same
   camp station t=0.76). Two holders share each station: they arrive
   together, absorb the mass's bites together (incoming fire splits
   across 2), and deal 20/round to the king when both are adjacent.
   A pair survives ~2× longer than a single and deals 2× DPS while
   alive — the per-holder survival problem (C36) attacked directly.
2. **Economy cost accepted:** only 4 rats forage. On Small the game
   is decided by r130–280 and the bank is already collapsing by r100
   in the baseline (70–500) — the holders must kill the enemy king
   by ~r130. If the pairs cannot kill by then, the king starves
   faster than baseline and the screen will show it (death rounds
   will fall, not rise).

## What it must NOT touch

- Large/Medium: never runs (mapW < 40 gate). M85 ring: residues 0/2/4
  are holders on Small only — on non-Small maps the hold never runs
  and the ring is untouched. M48 guard, M95 transfer: disjoint.
- The M101 station geometry is reused verbatim (proven camp);
  only the holder count/pairing changes.

## Diagnostics (TEMP, removed before any set)

- `[M101C-STATION]` once per holder on first arrival within dist²≤4
  of its station; `[M101C-KING]` once per holder on first sensing the
  enemy king. C30: prints can be lost — primary verification is
  replay tools (KingProbe their-king HP curve — ANY bites? BabyProbe
  holder trajectories — did pairs hold stations past r75?).

## Screen (tag -m101c, M24 gate on every replay)

Same 8 games: SPAARK/GST/sprint/usquals Small ab/ba, 2 batches of 4,
max 4 concurrent (C17). Baselines (set #5): SPAARK 192/215,
GST 131/225, sprint 218/499, usquals 280/287.
- **Pass bar:** a Small win vs SPAARK or GST, OR Small death rounds
  +100 vs baseline on the target pair, OR their-king HP < 500 by
  r200 (first-ever king damage on Small — proves the close works
  even if the kill does not land yet). Then a SMALL-ONLY validation
  set (all 9 opponents, both sides, 18 games).
- **Fail bar:** no Small win, no +100, king HP 600 flat again →
  revert. Then the close-range queue is EXHAUSTED (M96–M102b + M103
  dead on data + M101c): the mass screens the king, holders die
  closing, the fort fight cannot be won on focus fire or traps, and
  the only remaining path is the full rewrite. Say so plainly.

## Ruled out (do NOT rebuild)

- M96–M99 king-hunt (C31/C33), M100 ambush (C34), courier (C35),
  M101 single holders (C36), M102/M102b focus fire (never engages),
  M103 trap-dense fort (saturated: 58 placed / 32 triggered on the
  Small baseline), M103b spawn-first king (bite consumes the action
  during sieges — traps do not displace spawns there).
