# M91 — Delivery-freeze fix (kill-safe): station transfer + post-r500 sweep

## The problem (miner round 7 + FreezeProbe, builder round 20)

Rats carry raw cheese they never deliver, because BUILD_KING outranks
RETURN in `StateUpdater.decide()` and idle DEFEND rats do literally
nothing. Evidence:

- Lecture Small ba (miner r7): 17 holders carried 540 raw at r375,
  transferred flat 770 from r125 to end (M32 delivered to 1450 and won).
- M38 census (ZeroDay vs GST): 11–12 BUILD_KING rats holding 100–140
  raw at r125–200.
- FreezeProbe (new tool, builder round 20 — per sampled round: holders,
  carried, holders within transfer range dist²≤9 of their own king):
  - GST Medium ab/ba (clean M32+M48+M85, m19verify replays): carried
    ≤90 after r100; in-range holders 0–2 per sample (0–45 cheese).
  - GST ZeroDay census/ba: carried 120–440 from r25 to r275; in-range
    holders 0–1 per sample (0–20 cheese).
  - Lecture Small ba (W r891): carried grows 80 → 575 by r800 (17–20
    holders); in-range 1–4 holders (20–120 cheese).

**Correction to the naive fix:** the frozen cheese is NOT sitting next
to the king — it is spread across the field army, 10+ tiles away, in
ATTACK/DEFEND/BUILD_KING rats. A transfer-at-the-king clause alone can
only reach ~20–60 cheese/game. Delivery requires a TRIP, and every
unconditional trip breaks the kill:

- M49 (DEFEND carriers return): finalsbot Large ab L r322 — kill LOST.
- M46 (isolated RETURN before BUILD_KING): finalsbot L r335 — kill
  LOST. The 11–12 BUILD_KING rats ARE the ring; pulling them off peels
  it exactly like M49.
- M36 (RETURN hoist): trans@r200 440→620 on ZeroDay ba, but the
  M36+M37 set lost the kill.

## Design (two clauses, both kill-safe by construction)

**Clause 1 — station transfer (BabyRat.run, before the state switch).**
A BUILD_KING/DEFEND rat already within transfer range (dist²≤9) of a
king hands over all carried cheese instead of holding it. Fires only
when no enemy was in bite range: micro already ran above and returns
when an enemy is in range (microRange 2 when assembling, 9–20
otherwise; king-guard likewise), so a transfer can never displace a
bite. In the kill game our rats bite the enemy king at dist≤2 → micro
→ never reach this line. Expected yield ~20–60 cheese/game (free, not
the lever). Prints `[M91-TRANSFER r..] id=.. raw=..`.

**Clause 2 — post-r500 sweep (StateUpdater.decide, (e) block).**
After r500, a rat holding ≥20 raw returns when its local cheese is
exhausted (no cheese within dist²≤4) or the king is near (dist²≤100)
— the same top-up logic as the existing ≥40 rule, extended down to 20.
Still BELOW DEFEND/BUILD_KING/ATTACK in decide(), so the fight is
untouched; the r245 kill is decided 250+ rounds before this gate opens.
Targets the late freeze (lecture Small ba: 400–575 raw held by 17–20
rats late). Prints `[M91-SWEEP r..]` once, on transition into RETURN
only (`G.state != G.RETURN` guard — decide() runs every turn).

What M91 deliberately does NOT do: no unconditional RETURN hoist
(M46/M49, both kill-breakers), no BUILD_KING release (M38, 23/100),
no ATTACK-state delivery (chasing rats are the finish). The mid-game
field freeze (160–440 raw, r125–275, ZeroDay) stays frozen — that is
the kill-safe boundary, accepted: the cheese is held by rats in the
fight, and the fight is what wins the kill.

## Falsifier / screen bar (tag -m91)

- finalsbot Large ab: **W r245 EXACTLY** (kill holds — hard fail).
- benchbot Medium ab: win holds (M85 screen W r842).
- GST Medium ab/ba: death rounds ≥ M85 baseline (r286/r327); CurveDump
  trans@r200 up vs baseline is the mechanism check (M85 screen:
  trans@r150 ab=145, ba=90).
- M24 gate 4/4 PASS on every replay.
- Diagnostic: `[M91-TRANSFER]` / `[M91-SWEEP]` counts in SYSOUT logs.

## Verdict (builder round 20) — DEAD, REVERTED. The kill is knife's-edge.

Screen (tag -m91, gate 4/4 PASS — replays valid, so the results are
real): GST Medium ab L r285 (baseline r286, −1), ba L r327 (exact);
finalsbot Large ab **L r353 — KILL LOST (hard fail)**; benchbot Medium
ab **W r2000pts** (win held, but slower — was W r842 by king
destruction). **NO SET.** Reverted (0 refs, clean base re-verified:
kill W r245 EXACTLY + GST ab L r286, gate 2/2 PASS, tag -m91clean).

**The mechanism (bisected): clause 2 is innocent** (games end before
r500 except benchbot; 0 sweeps). **Clause 1 alone reproduces the kill
loss (L r353, tag -m91c1).** CurveDump proves it DID transfer: transA
+20 at r120 (base 260 → 280), bank +40 (465 → 505) — an extra ~20–40
cheese entered the bank around r118, changing the M2 spawn schedule
just enough to break the kill geometry. **The r245 kill breaks on a
+20-cheese economy perturbation.** The kill is not a robust mechanism;
it is a knife's-edge accident of the exact M32 economy. ANY delivery
improvement breaks it — which is why M36/M46/M49 all lost it too.

**C30 — robot SYSOUT prints can be lost.** Zero `[M91-TRANSFER]` /
`[M91-SWEEP]` lines appeared in any simlog despite the proven +20
transfer (and a debug print inside the firing condition also never
appeared, tag -m91dbg). Never use print absence as proof a branch
didn't fire — use replay tools (CurveDump transferred, KingProbe bank)
as ground truth. (The M79/M86 "never fired" verdicts are unaffected:
those games were BIT-FOR-BIT baseline reproductions, which is the real
proof.)

**Consequence:** the delivery freeze cannot be fixed inside the
kill-preserving framework. The next step is a genuinely different
architecture that ABANDONS the kill (M92 points-max) — the kill is
worth 1 win per 100-game set, and protecting it blocks every economy
fix.
