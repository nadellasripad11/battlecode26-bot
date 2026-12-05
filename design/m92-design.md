# M92 — Points-max architecture (ABANDONS the r245 kill)

## Why a different architecture (builder round 20)

M91 proved the r245 kill is a knife's-edge accident: it breaks on a
+20-cheese economy perturbation (CurveDump transA +20 at r120). Every
delivery fix (M36/M46/M49/M91) breaks it, because the kill IS the exact
M32 economy. The kill is worth 1 win per 100-game set. Protecting it
blocks every economy fix — so M92 stops protecting it and plays for
POINTS instead: survive to r2000, bank cheese, keep kings alive, farm
cat damage late. The pools it targets: benchbot (+6) and 3Mice (+7),
which we already sometimes win on points (3Mice ZeroDay ab/ba r2000pts)
or by late king destruction — plus starvation races vs the starters.

Backstab points (C26, engine-verified): 0.3·cat share + 0.5·kings-count
share + 0.2·cheese-transferred share. Kings count is the biggest leg —
GST forms its 2nd king ~r175–200 while ours never forms. A 2nd king
that survives to r2000 is worth more than the finalsbot kill.

## Components (stack of three proven pieces, each reverted alone)

(a) **M76 ring stations** (replaces M85's subset ring in runExplore):
default target is a ring station ~2–3 tiles around the nearest allied
king (offset by myID % 8); nearest-cheese priority unchanged; fall back
to mine-spread when no king is known. All IDs, round ≥ 25, all maps, no
end round — the kill is abandoned, so M85's map gate / even-ID subset /
r125 end are gone. M76's screen proved the survival gain (GST Medium
r777/r880 vs r278/r285); its set #3 failure was starvation (transA=0),
which (b)+(c) address: ring rats are EMPTY (carriers deliver), and they
dart out for visible cheese and return.

(b) **M36 delivery** (the RETURN hoist, kill-breaker — now allowed):
(i) the whole RETURN block (e) in `decide()` is hoisted above
SOS/DEFEND/BUILD_KING/ATTACK — a carrier delivers first, fights
second. The delivery point IS the king, so a carrier runs toward the
fight; adjacent enemies still trigger micro (step 3 runs regardless of
state). Includes the M91 sweep inside the hoisted block (raw≥20 after
r500 returns when local cheese is exhausted). (ii)-collect: idle
DEFEND rats (no enemy sensed by THIS rat) pick up adjacent cheese and
go to the nearest visible cheese instead of standing still. The release
timer is dropped (M36's own note: (ii)/(iii) likely never fired).
(c) **M38 form discipline:** (ii) form timeout 120→40 rounds in
`manageFormation()` (a form that cannot fill in 40 rounds is dead);
(iii) no NEW form while SOS/fortress is active. (i) (carriers never
assemble) is SUBSUMED by (b)(i) — not implemented twice.

Kept from the base: M32 anchor, M48 king-guard, trap carpet, M2 tiers,
M3 shuttle (inside the hoisted block), M39/late-cat behaviour as-is.
Untouched: micro, comms wires, spawn, SOS/fortress triggering.

## Screen bar (tag -m92) — goes to set #5 only if ALL pass

- GST Medium ab/ba: king alive past r400 AND babies@r200 ≥ 10 (M76's
  falsifier) AND trans@r200 ≥ 600 (delivery working; M85 baseline
  trans@r200 ≈ 250).
- benchbot Medium ab: win holds (any win — points or destruction).
- 3Mice ZeroDay ab: win holds on points (M32/M85 won it r2000pts) or
  improves.
- finalsbot Large ab: kill EXPECTED LOST (informational only — record
  the round, do NOT fail on it). If the kill somehow holds, note it.
- M24 gate 5/5 PASS on every replay.

## Verdict (builder round 20) — DEAD, REVERTED. The ring starves; the delivery clauses never fire.

Screen (tag -m92, gate 5/5 PASS — replays valid, results real):
- GST Medium ab **L r802** (baseline r286, +516 — king alive past r400 ✓), ba **L r947** (r327, +620 ✓). Survival legs PASS big.
- GST trans@r200: **75 (ab) / 55 (ba) — FLAT from r100 on, WORSE than the M85 baseline (~250). FAIL.** babies@r200 = 16/16 — flat, no spawns, no deaths. GST transB 2330/2400, babies 30/31.
- benchbot Medium ab: **LOST r430 (was W r842). FAIL** — the win is gone.
- 3Mice ZeroDay ab: **W r2000pts — win held.** ✓
- finalsbot Large ab: L r549 — kill lost, as expected (informational).
- **NO SET.** Reverted (0 refs); clean base re-verified tag -m92clean: kill W r245 EXACTLY + GST ab L r286, gate 2/2 PASS, results-boss.csv untouched at 1574 rows.

**Why it died:** the ring rats never collect, so there is nothing to deliver — the M36/M38 clauses are dead code without carriers. From the ring station nothing is visible (M76 set #3 autopsy, same shape: transA=0 there, 75/55 here — the opening shuttle only). The core loop (ring → dart out for cheese → deliver → return) never runs because step 2 never triggers. Coherence and collection are fundamentally opposed in this framework: the ring starves, the spread disperses, and M85's half-and-half split (28/100) is the best compromise found. A pack-at-one-mine variant (M73 + hoist) is dead on existing data — M73b's bank curve (755@r125 → 0@r325) proves single-mine throughput can't feed the army; a hoist doesn't raise the mine's spawn rate. **The framework is exhausted: M91 + M92 both dead with data, combat dead, cats dead, 2nd king closed.** The sole remaining untested item is M75 squeak-mesh (info layer; its own falsifier doesn't imply wins — M71 proved knowing the king's location changes nothing measurable). Not built; needs the parent's call. A 40%+ set would need a full rewrite from scratch, not another mechanism in this framework.
