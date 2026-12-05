# Miner round 23 — M100 centre ambush autopsy (Small only)

Screen (tag -m100, gate 8/8 PASS): **0–8, NO Small win, no +100 on any
pair.** SPAARK 195/178 (baseline 192/215), GST 161/244 (131/225),
sprint 201/280 (218/499), usquals 254/241 (280/287). 5 of 8 games got
WORSE; sprint ba collapsed 499 → 280. M100 DEAD, reverted to clean
M32+M48+M85+M95 (GST Small ab L r131 exactly, gate PASS).

## Ground truth (files in mining/r23/)
- KingProbe (r23-m100-gst-spaark-kings.txt): their king HP **600 flat**
  in every probed game (GST ab/ba, SPAARK ab) — **zero bites**, same as
  M96–M99. The camp is real (GST ab (19,10), SPAARK ab (19,11)) and the
  t=0.76 station is (20,10) — right on it. No hunter ever stood there.
- Simlogs: **5 [M100-STATION] lines, 0 [M100-KING] lines** across 8 games
  (48 hunters). Only t=0.55 stations ever logged an arrival. No hunter
  ever sensed the enemy king. GST ab simlog: ZERO [M100-*] lines.
- BabyProbe GST ab (r23-m100-gst-ab-babies.txt): r25 hunters in transit
  (x=7–15, y=11–22, several already hurt: HP 88/38/70/8). **r50: they
  retreated HOME behind our king** (x=3–8, y=21–28); only 1 baby forward
  at (19,17). r75: still at home. r100: 9 alive, at home. r125: 3 alive.
  r150: 0 alive.
- BabyProbe sprint ba (r23-m100-sprint-ba-babies.txt): same shape, B side.
  r25 in transit (11–17, 8–16); r50 retreated home past the king into the
  corner (21–28, 1–7); r75/r100 pinned at home, HP mostly 100 (safe, not
  fighting) while sprint's king camps at (10,19) untouched.

## Root cause (C34) — the station is only a destination when nothing is sensed
1. `runAttack()` walks to the station ONLY when `nearestEnemy == null`.
   The corridor is full of enemies from r25, so the station branch almost
   never fires after r25. Hunters chase the sensed mass instead — and the
   mass is advancing toward OUR king, so the chase drags them home.
2. The micro cascade retreats outnumbered hunters: `inRetreat` is true
   whenever the hunter is outnumbered and the king isn't sensed (the M100
   bold override only fires when the king IS sensed within dist²≤64, which
   never happens). Every micro turn walks the hunter backward, faster than
   Nav.goTo advances it. Net: oscillation + drift home, taking bites
   along the way (HP 88/38/70/8 at r25).
3. The ambush's core assumption — "the king comes to the hunters" — fails
   because the hunters never STAY at the station. The king camps at
   (19,10); the station is (20,10); no hunter ever held (20,10).

## C35 — the courier is dead on this evidence (do NOT build it)
The courier would only change HOW hunters learn the king's location.
M100 already had the location geometrically (the station IS the camp,
within ~0–3 tiles) and still failed — the failure is reachability +
holding, not knowledge. The courier fixes neither the chase-drag (C34.1)
nor the cascade retreat (C34.2). Building it would repeat M96–M99's
failure with a different knowledge source.

## What remains untested (one idea, honest odds)
- **Hold-the-station:** hunters walk to the station and STAY — ignore
  sensed enemies, never micro-retreat, only engage when the king is
  sensed. This is a substantial rewrite of hunter behaviour, not a small
  variant. Odds are poor: the mass (13–16 rats) walks through the corridor
  r25–50 biting adjacent hunters ~10–20 dmg/round; 100 HP lasts ~5–10
  rounds of contact, the pass takes ~15–25 rounds — most hunters would die
  before the king arrives. Needs a parent/Sripad call; do NOT build
  unprompted.

## Close-out
Small-map close-combat family exhausted with data: M96–M100, 5 screens,
0 Small wins, 0 bites on the enemy king in ~2800+ Small rounds. The
mechanism never engaged once in any of the five — every variant died on
the same wall: our mass cannot reach or hold the enemy king's camp.
Best stays M32+M48+M85+M95 at 28/100; all-time 382/1670 (22.9%).
