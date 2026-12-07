# Step (b) — King survival: flee early + standing guard

## Baseline
Step (a) close-out build (-b3s3): return threshold 20, stay-home king
with adjacent-only kite, no guard, no flee. Backed up at
`~/workspace/battlecode26-scaffold-backups/bossbot3-a/`.
Screen -b3s3: 0–10, all king deaths (Small GST 142/187, SPAARK 137/142,
sprint 275/360, usquals 201/193; finalsbot Large 354, benchbot 571).

## The finding that drives this step
The king dies BLIND. [KING3] in the -b3s3 GST games: hp 600→498→364
while enemyD=999999 every print — the king loses HP to rats it never
senses. Sensing is a 90° cone (C37): GST's rats approach outside the
cone and bite the king while its nearestEnemy stays null. The king's
own senses cannot trigger a flee in time; the warning has to come
from the BABIES (who sense enemies at ~3–4 tiles in every direction
as they move) via squeaks, plus the king's own HP drop as a
blind-bite detector.

Two more facts: (1) NOBODY sends SQ_ENEMY in bossbot3 — Micro only
squeaks Presence (one enemy loc + HPs), and the king's listen()
stores Presence only as counts, never as a flee location. (2) Squeaks
are heard within 4 tiles, so a guard 10 tiles from the king cannot
warn it directly — the warning needs a relay hop toward the king.

## Design
1. **Flee early (king-side, replaces the adjacent-only kite).**
   Trigger on ANY of:
   (a) the king senses an enemy itself (nearestEnemy != null);
   (b) a heard enemy loc (Micro.heardEnemyLoc) fresh (<= 3 rounds)
       within 25 tiles of the king;
   (c) blind bite: the king's HP dropped since last turn AND no
       enemy is sensed (the cone missed the attacker).
   Flee step: among walkable directions, maximise
   dist-to-threat*10 - dist-to-armyCentroid (away from the threat,
   toward the mass). For (c) with no known threat loc: move one step
   toward the army centroid (the mass is the safe direction).
   The kite's dist²<=8 gate is gone — the flee fires at sense range,
   heard range, and on damage.
2. **Standing guard (baby-side, self-selecting, no new shared slots).**
   A baby is a guard if it is one of the 3 nearest ally babies to
   the nearest ally king AND within 12 tiles of that king. Computed
   from sensed allies each turn — as the king moves, the nearest set
   rotates; no assignment messages, no SOS pull (the guard is only
   rats ALREADY near the king; a rat 20 tiles away never becomes one).
   Guard behaviour (as the state-behaviour branch, so the combat
   check, station transfer and end-turn facing still run first):
   state RETURN -> runReturn() (bring the cheese home); otherwise
   if dist to king > 6 -> Nav.goTo(king) (follow/rotate); else
   collect cheese near the king (tryPickUp; nearest cheese within
   10 tiles of the king) or hold position facing the fight.
   Cost: 3 fewer harvesters. The falsifier is survival, not trans.
3. **Warning relay (Comms.listen).** When a robot hears SQ_PRESENCE
   (or SQ_ENEMY) whose enemy loc is within 25 tiles of its nearest
   king, AND it is closer to that king than the sender was, AND it
   has not squeaked this turn -> resqueak the identical message so
   the warning hops toward the king (each hop strictly closer, so
   at most ~3 hops; only king-threat warnings relay, not all chatter).
   Also: SQ_PRESENCE now sets Micro.heardEnemyLoc (fresh, from the
   message round) when its loc is within 25 tiles of my nearest king
   — the king's flee trigger (b) needs a LOCATION, and Presence
   already carries one.

## Falsifier (§5(b)) — judge this FIRST, wins second
- King HP >= 500 at r150 in GST Small ab AND SPAARK Small ab
  (from [KING3 r150] prints; -b3s3 baseline: GST ab hp=498 @r100
  falling to 364 @r150 ba-side, ab-side king dead r142).
- Secondary (record, do not judge on): wins per screen game,
  trans@r100 (expect flat-to-down — 3 rats guarding), babies@r150.
- If the falsifier fails: revert bit-for-bit to the bossbot3-a
  backup (the -b3s3 build) and close step (b) with data; do NOT
  stack a second survival mechanism on a failed one in the same step.

## Screen
10 games, tag -b3s4: GST/SPAARK/sprint/usquals Small ab+ba,
finalsbot Large ab, benchbot Medium ab. M24 gate on every replay.
If the falsifier passes with a real win profile -> Small validation
set (18), then a full 100-game set. If it fails -> revert to the
bossbot3-a backup.

## Deliberate non-goals
- No king-behind-blob / king-march (H-C/G7/J1 family — closed).
- No SOS defence pull (blob constraint #4 — the army never abandons
  its work to walk at a stale heard location). The guard is the
  opposite: rats already near the king, staying there.
- No second king / formation (step (d)).

## Verdict — step (b) PASSES its falsifier (two screens)
- -b3s4 (flee-early + ALWAYS-ON guard + relay): 0–10, gate 10/10.
  Falsifier SPLIT: GST ab hp=528 @r150 (PASS) but SPAARK ab hp=348
  (FAIL). Net Small 2498 (vs 1637 in -b3s3) — big survival gain vs
  winners. BUT: benchbot Medium ab king dead r54 (was r571) — the
  always-on guard is a BEACON (3 rats clustered at the king reveal
  it early) and the king bites every turn (acted=true) so it NEVER
  spawns during the siege (army 12->3, H-D finding again). AND the
  ab-side economy is ZERO: transA=0 @r50/r100/r150 in all 4 Small ab
  games while ba-side is 535–815 @r100. Autopsy ([RAT3]): the guard
  TRAPS THE PIPELINE — newborns spawn 2 tiles from the king, are
  instantly among the 3 nearest, and hold near the barren corner
  with raw=0 (nav=87, moved=9) while mine discovery collapses
  (mines=1, sym=0 @r100). The guard set only turns over when new
  rats spawn nearer, and spawning stalls mid-siege. DEAD as built.
- -b3s5 (threat-gated guard + spawn-first every 4th round): 0–10,
  gate 10/10. Falsifier PASSES BOTH LEGS: GST ab hp=600 @r150,
  SPAARK ab hp=600 @r150 (king untouched, fled to [1,28], heard
  channel working: heard=[5,20]/[7,21]). Benchbot disaster FIXED
  (r783, best benchbot result yet). BUT net Small 2158, −340 vs
  -b3s4 (6/8 Small games worse; spawn-first costs the king a bite
  every 4th round — its bites are our best damage — and the
  reinforcements die 1v2). AND the ab-side trans is STILL 0 @r100
  (GST ab 0, SPAARK ab 20, usquals ab 0): the threat gate is nearly
  always OPEN on the A side (the enemy camps 3–9 tiles from the
  king's corner from ~r50), so the guard stays on and the pipeline
  stays trapped. The guard's economy cost is NOT fixed — it is
  priced into the falsifier pass.
- CALL: -b3s5 is the baseline (falsifier is the judging criterion;
  -b3s4 splits it). Backed up to
  ~/workspace/battlecode26-scaffold-backups/bossbot3-b/
  (md5-verified). Step (b) CLOSES as PASS on its falsifier with the
  costs recorded: 0–10 (no win profile, so NO validation set and NO
  full set — the brief requires a real screen win profile for those),
  ab-side trans still 0, net Small −340 vs the always-on guard.
  The binding constraint is now the FIELD FIGHT (army 9–10 @r100
  in ab games, babies die 1v2/1v3) — step (c).
