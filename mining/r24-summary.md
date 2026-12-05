# Miner round 24 — M101 / M102 / M102b / M101c autopsy (Small only)

Scope: Sripad 23:05 EST — "try anything u want just make us the best at
close range for now nothing else." SMALL ONLY. Base clean
M32+M48+M85+M95, 28/100, all-time 382/1670 = 22.9%.

## Screens (all M24 gate 8/8 PASS — all real games)

| Idea | Small results (baselines SPAARK 192/215, GST 131/225, sprint 218/499, usquals 280/287) | Verdict |
|---|---|---|
| M101 hold-the-station (6 holders) | GST 122/236, SPAARK 173/188, sprint 275/411, usquals 258/268 | DEAD. Engaged (19 STATION / 9 KING lines) but 0 bites. |
| M102 fort focus fire (after ratnap) | GST 131/225, SPAARK 192/215, sprint 218/492, usquals 257/287 — 6/8 bit-for-bit baseline | DEAD. Never fired (0 FOCUS in 2 GST games). |
| M102b focus fire FIRST | GST 153/225, SPAARK 192/189, sprint 224/492, usquals 257/278 | DEAD. Fired twice in 8 games, both late/trivial. |
| M101c paired holders (12, 2/station) | GST 198/186, SPAARK 216/188, sprint 181/214, usquals 173/248 | DEAD. Engaged most (16 STATION / 21 KING), king still 600 flat vs GST. |

**0 Small wins in 4 screens. No +100 anywhere (best single game:
M101c GST ab +67; worst: M101c sprint ba −285, usquals ab −107).**

## M101 autopsy — C36: the closing problem is PROVEN

- Holders reached near stations (t=0.55/0.62) r20–27 and sensed the
  king (GST ab r61–66, king at (19,10)/(20,10), HP 600). Then died:
  BabyProbe GST ab — all holders dead by r75; king HP 600 flat at
  every KingProbe sample.
- A holder sensing the king at ~4 tiles needs 3–4 convergence steps
  to adjacency while the mass (16–20 rats around the camp) bites it
  10–30/round; 100 HP lasts 3–10 rounds. Far stations (t=0.69–0.90,
  incl. the camp station t=0.76) were never reached.
- SPAARK ab: their king did NOT camp at (19,10) — it retreated to
  the east edge (28,5)/(25,1)/(25,6)/(28,3). The camp is not
  universal for SPAARK; the mass, not the camp, is the reliable
  target.

## M102 / M102b autopsy — focus fire never engages

- M102 placed after ratnap: diagnostic (TEMP prints, 2 GST games,
  both bit-for-bit baseline r131/r225): **0 [M102-FOCUS], 11
  [M102-NOFOCUS]**. The branch is only reached on turns with no
  adjacent carriable baby — i.e. no attackable king-biter either.
  Ratnap shadows it completely.
- M102b placed FIRST: **2 [M102-FOCUS] in 8 games**, both late and
  trivial (r177 focus (26,1) hp=10; r201 focus (0,22) hp=20).
  KingProbe M102b GST ab: allies25 18→16→16→9→0 while GST holds
  16–17 at our king; our king HP 600→578→506→210→0. The fort brawl
  does not produce focus opportunities: the M30 cascade holds our
  rats at dist-2 standoff, so our rats are almost never adjacent to
  the king-biters that matter. Attack-choice overrides cannot fix a
  positioning problem.

## M103 / M103b — dead on existing data / reasoned out, NOT built

- M103 trap-dense fort: TrapScan on the clean-base GST Small ab
  replay — our traps placed **58**, triggered **32** (1600 damage).
  The trap layer is already saturated (king's defensive traps,
  12–20 target + carpet + doAttack branch); the 25-alive cap binds.
  Idle-DEFEND rats adding traps would displace the king's, not add
  throughput.
- M103b king spawn-first (traps OFF on Small): reasoned out — during
  a siege the king's action is consumed by BITING adjacent enemies,
  not trapping, so traps are laid pre-siege/in lulls and gating them
  off buys ~2–5 spawns, not the ~20 needed to flip 20→1 attrition.

## M101c autopsy — pairs buy survival, not bites

- 16 STATION / 21 KING lines (most engagement yet). GST ab lasted
  r198 (+67, best single game in the Small family) — pairs survive
  longer. But their king HP **600 flat** through r198; SPAARK ab
  king 600→582 (~2 bites max, far below the <500 bar).
- The 12-holder economy cost shows on the other side: sprint ba
  499→214 (−285), usquals ab 280→173 (−107) — with 4 foragers the
  king starves faster once holders die early.

## Close-out

Small close-combat family EXHAUSTED with data: M96–M102b + M101c,
9 screens, 0 Small wins, ~0 bites on the enemy king in ~4000+
Small rounds (the only king damage in the whole family is ~18 HP
vs SPAARK in M101c). Every mechanism either never engaged
(M96–M100), engaged but died closing (M101/M101c, C36), never
engaged (M102/M102b), or is dead on existing data (M103/M103b).
The mass screens the king, holders die closing, the fort fight
cannot be won on focus fire or traps. The only remaining path to
40%+ / Small wins is the full rewrite — NOT authorized (Sripad:
"close range for now nothing else"). Revert verified: 0 refs to
m101/m102 in src/, compile OK, GST Small ab **L r131 — EXACTLY the
set #5 baseline**, gate PASS. Base is bit-for-bit M32+M48+M85+M95.
results-boss.csv untouched at 1674 rows; all-time 382/1670 = 22.9%.

Ops note: `bc.sh build` does NOT refresh `build/classes-bossbot` —
the first "clean" check after the M101c revert ran STALE M101c
classes and reproduced r198 exactly. Always recompile with
`./sim.sh compile src bossbot build/classes-bossbot` (as the screen
scripts do) before any verification game.
