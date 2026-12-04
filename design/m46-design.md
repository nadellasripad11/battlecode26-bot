# M46 — Carrier-first BUILD_KING (surgical M38) — design

## The gap (measured, census + CarryDump, miner round 7)
- GST ZeroDay ba (M32): transferred FLAT 440 from r100 to r225 while
  GST's accelerates 1400 → 3464; our bank sits ~1470–1750; our army
  holds at 16. CarryDump (new tool, miner round 7) shows WHY: our rats
  DO pick up cheese (7–13 holders, ~160 raw carried, flat r50–r400)
  but NEVER deliver it — transferred stays flat while carried stays
  ~160. GST's rats hold 400–500 and deliver continuously.
- Root cause in code (`StateUpdater.decide()`): the BUILD_KING branch
  (d) OUTRANKS the RETURN branch (e). A rat holding raw cheese that is
  assigned BUILD_KING walks to the form and sits there holding the
  cheese; the M3 shuttle rule (`raw > 0 && r < 500 → RETURN`) never
  fires for it because (d) is checked first. The census (miner round 6)
  found the same thing from the other side: 11–12 rats in BUILD_KING
  holding 100–140 raw at r125–200, zero in DEFEND, zero in RETURN.
- M38 tried to fix this with a carrier rule PLUS a 40-round form
  timeout PLUS an SOS gate — and the package REGRESSED (23/100: lost 2
  lecture games, 2 benchbot games). The M38 failure shape (lecture
  Small ab: king bitten to death while babies watched) is a BUILD_KING
  problem, not a carrier-rule problem — M45 targets that separately.
  M38 never isolated the carrier rule. M46 isolates it.

## What M46 builds (a reorder, not a new rule)
- In `StateUpdater.decide()`: move the M3 shuttle rule ABOVE the
  BUILD_KING branch for rats actually carrying cheese — i.e. before
  branch (d), insert:
  ```java
  // M46: a rat holding raw cheese delivers BEFORE joining a form.
  // (M38's carrier rule, isolated — no timeout/cooldown change.)
  if (raw > 0) return G.RETURN;
  ```
  (The existing (e) rules — `raw > 0 && r < 500`, `raw >= 100`,
  `raw >= 40` near the king — stay where they are for non-carriers;
  the new line only reorders carriers ahead of the form.)
- NOT changed: form timeout stays 60 rounds, cooldown stays 100,
  formLoc selection stays, BUILD_KING radius stays 900 (30 tiles).
  The form still fills — just with a 2–4 round delay per carrier
  (after delivery raw = 0, the rat re-joins the form next turn).
- Known risk: rats in transit to the form that pick up cheese en route
  detour to deliver, so the form fills slower. Bounded: transit rats
  pick up little cheese (they walk to the form, they don't forage),
  and the carriers are mostly rats that picked up BEFORE the form was
  set. If the 2nd king forms >100 rounds later than M32 on the screen,
  the delay is real and the idea needs a cap (e.g. only carriers with
  raw ≥ 20 detour).

## Test (tag -m46)
- Screen: GST ZeroDay ba (the frozen game — transferred@r200 must rise
  off 440) + GST ZeroDay ab + GST Meow ab + lectureplayer Small ab
  (must NOT regress — the M38 failure game).
  Baselines (M32): ZeroDay ba transferred@r200 440, death r879;
  ZeroDay ab r407; Meow ab r460; lecture Small ab r754 WIN.
- Metrics: transferred@r200, 2nd-king formation round (from
  KingProbe: first round with 2 king ids on our side), death round.
- Pass bar: transferred@r200 ≥ 800 on ZeroDay ba AND no lecture
  regression AND 2nd king forms within +50 rounds of M32. Else revert.
- Expected value: +1–3 (unfreezing ZeroDay/Meow income is the cheapest
  GST-adjacent flip on the board — the army already survives there).
  Ranked #3 — surgical, directly measured, isolated from M38's poison.
