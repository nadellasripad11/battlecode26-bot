# Miner round 10 — M48/M49 screens + M32+M48 final set

## Screens mined (rows ts 1341-1344, results-boss.csv 1074 rows)

- **M32 restore verify:** finalsbot Large ab W r245 — kill reproduced EXACTLY (row 1341).
- **M48 king-guard:** lecture Small ba W r558 (M32 baseline W r742, −184 rounds), finalsbot Large ab W r245 (kill intact). Gate 2/2 PASS.
- **M49 DEFEND carriers return:** lecture Small ba W r560, finalsbot Large ab L r322 (kill lost). REVERTED. Final build is M32+M48.
- Preserved replays: `mining/r10-screens/m48-lecture-Small-ba-W558.bc26`,
  `mining/r10-screens/m49-finalsbot-Large-ab-L322.bc26`, probes in `mining/r10-screens/probes/`.
  (M48's finalsbot replay and M49's lecture replay did not survive — overwritten by later games.
  The lecture file's own header says rounds=558, which identifies it as M48's game; M49's was r560.)

## M49 finalsbot loss — mechanism (KingProbe/CarryDump/CurveDump)

Preserved replay vs M32 win (curves/kings in `mining/r7-final100/`):

- Games identical through r100 (transA 220/220, bank 825/825, babies 16/16).
- r125: M49 already delivering more (transA 320 vs 280) — M49's RETURN rule is active.
- r150: divergence decisive. Their bank 598 (M49) vs 173 (M32). Army 16→8–9 in BOTH
  (same clash) — the difference is what the survivors do.
- M32 r160–245: their king HP 580→440→300→240→180→100→40, dies r238 at (28,24);
  our allies25 at our king grows 18→26→31 (kill squad massed on their king).
- M49 r150–322: their king HP 600 throughout, retreats (28,18)→(22–24,15–21),
  bank recovers to 1459; our allies25 collapses 10→8→4→1→0; babiesA 0 by r300;
  our king dies r322 with bank 0.
- M49 delivers MORE cheese overall (transA 590 vs M32's 440) but loses the king race.
  Trade: the kill for ~+150 cheese delivered. Bad trade.
- Mechanism: M49's DEFEND-carriers-RETURN peels the kill squad off their king exactly
  when the r125–150 trade is decided; the ring thins, their king walks out, we lose
  the bank race. The r125 transA jump + r150 their-bank divergence pin the timing to
  M49's rule firing. (Radius counts can't fully separate "carriers leaving the kill"
  from "DEFEND rats leaving the ring" — both are the same rule's two faces.)

## M48 lecture win (W r558 vs M32 W r742)

- Our king HP 600 all game, bank ~1900–2480, allies25 grows 16→30, enemies25 only 1–6.
  King untouched; army grows unthreatened; win 184 rounds faster than M32.
- CarryDump: our rats hold cheese continuously (carriedB 40–180, holders 2–6) —
  delivery works; the faster win is the king-guard killing approaching lecture rats,
  not a delivery change.
- M48 vs M49 lecture: 558 vs 560 rounds — noise. M49 adds nothing on lecture.

## M48 finalsbot — no replay, outcome evidence only

- W r245, the EXACT round as the M32 verify game (ts 1341) and the original M32 set win.
  In a deterministic engine, same round + same outcome means the game played
  (near-)identically: M48 most likely never fired in the finalsbot game (no enemy ever
  adjacent to our king before the kill lands) or fired without changing the outcome.
  Either way: M48 does not break the kill. Stated as inference, not probe fact.
- Contrast: M48 acts only when an enemy is ADJACENT to our king (defensive, no chase,
  no departure from the form); M49 acts whenever a DEFEND rat holds cheese (carriers
  leave the form/ring to deliver). That is why M48 keeps the kill and M49 loses it.

## Verdicts

- M48: KEEP — first idea that keeps the r245 kill AND speeds a win (lecture −184r).
- M49: DEAD — net negative on the finals shape; do not re-test, do not stack.
- M43+M45 verdict from round 9 stands (net −3, do not stack or re-test).

## Final set (M32+M48, tag m48) — MINED: 27/100, TIED with pure M32

- Landed ~09:26 EST (rows ts 1345–1424; results-boss.csv now 1174 rows, 1170 real).
  **27/100 (27.0%), phase 1: 27/90, phase 2 (+10 GST repeats): 0/10.**
  Per-opponent: example 10/10, lecture 10/10, benchbot 3/10, finalsbot 1/10,
  3Mice 3/10, GST/SPAARK/sprint/usquals 0/10. All-time: 263/1170 = 22.5% (excl. 4 BOGUS).
  Gate (builder-reported): 90 PASS / 10 FAIL, all examplefuncsplayer by design.
- Diff vs pure M32's 27/100 (verified row-by-row against the ts 0827 set):
  - benchbot 4→3: HELD Medium ba (r1153→r882, faster) + Large ab (r994→r2000, points
    not king kill); LOST Medium ab (W r1314→L) + ZeroDay ba (W r2000→L); GAINED ZeroDay ab
    (M32 L→W r2000). Net −1.
  - 3Mice 2→3: HELD both ZeroDay points wins (ab/ba r2000); GAINED Meow ab r728. Net +1.
  - finalsbot 1→1: Large ab r245 king-bait kill HELD — exact round, third reproduction
    (M32 set, M32 verify, M48 set).
  - lecture 10/10 both; Small ba r742→r558 in-set (−184r, M48 screen effect reproduced).
  - Net: 27 = 27. M48 is the ONLY tested stack that does not regress — but it does not
    add wins either. The composition changes (3Mice +1, benchbot −1) while the headline holds.
- Ops notes (builder WORKLOG): first attempt OOM-killed at 50/90 (5 concurrent JVMs >
  ~6GB cap); resumed 40 missing games at 4 concurrent + phase 2 in 2 waves; a VM
  replacement mid-resume wiped /usr/lib/jvm (restored from ~/workspace/tools/jdk-21,
  watcher restarted pid 2870); first resume died rc=127 on missing java, second attempt
  completed all 50 games. Lesson: run future sets at 4 concurrent, not 5 (C17).
- Burst verdict: pure M32 (27/100) and M32+M48 (27/100) are joint-best. Every other
  tested stack regresses (26/26/23/24/24/24). No idea in the burst flipped a game vs
  GST/SPAARK/sprint/usquals (0/40 in every set). 53% was out of reach; the burst's real
  gain is M48 (cluster-safe template: act only adjacent to our king, never leave the form)
  + the delivery-freeze and r125–250-trade diagnoses for the next burst.
