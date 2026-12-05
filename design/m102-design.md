# M102 — Fort focus fire (Small only): bite the king-biters, not your own neighbour

## Scope (Sripad 23:05 EST): SMALL ONLY, close range, nothing else

No Medium/Large games at all. No canaries. No 100-game set #6; if a
Small screen passes, validate with a SMALL-ONLY set (all 9 opponents,
both sides, 18 games).

## Why M101 died (mining/r24/, KingProbe + BabyProbe on the M101 GST ab replay)

M101 was the first Small mechanism that ENGAGED: 19 [M101-STATION]
lines (holders reached stations) and 9 [M101-KING] lines (holders
sensed the enemy king, e.g. GST ab king at (19,10)/(20,10), HP 600,
sensed r61–66 by 3 holders). Screen still 0–8, no +100: GST 122/236
(131/225), SPAARK 173/188 (192/215), sprint 275/411 (218/499),
usquals 258/268 (280/287).

**C36 — the closing problem is now PROVEN, not just unproven.**
BabyProbe GST ab: holders reached the near stations (t=0.55/0.62) at
r20–27, then died walking/converging — all holders dead by r75, king
HP 600 flat at every KingProbe sample (zero bites). A holder sensing
the king at ~4 tiles needs 3–4 convergence steps to adjacency while
the mass (16–20 rats around the camp) bites it 10–30/round; 100 HP
lasts 3–10 rounds. The far stations (t=0.69–0.90, including the camp
station t=0.76) were never reached. The king never takes a bite.
**No mechanism that sends rats TO the king can work while the mass
screens it — the mass has to die first.** (Also noted: SPAARK's king
did NOT camp at (19,10) in the M101 ab game — it retreated to the
east edge (28,5)/(25,1)/(25,6)/(28,3). The camp is not universal for
SPAARK; the mass, not the camp, is the reliable target.)

## Where the close fight actually is

The enemy mass advances toward OUR king every game and sieges it from
r25. KingProbe GST ab (M101): allies25 near our king 20→19→11→7→1
(r25→r122) while GST holds 16–18 at our king and spawns replacements
(bank 1843@r50); our bank collapses 2488→1210→500→70 as our rats
die, so we cannot replace losses. Our king HP 600→540→480→55. The
fort fight IS the close-range battle — and we lose it on attrition.
The rally already brings the army to the fort (20 allies at r25);
what loses the fight is HOW the damage is dealt, not where the rats
are. M5 focus fire exists only as movement (the rally wire); the
ATTACK choice is still per-rat lowest-HP-adjacent — spread fire.

## Mechanism (Small-gated, mapW < 40; Micro.doAttack() ONLY)

**Lanchester concentration.** In the fort brawl each of our rats
bites its own adjacent target (spread fire: ~10 dmg/rat spread over
16 targets). GST's mass does the same to us — but GST spawns
replacements and we cannot, so spread-vs-spread loses. If all our
fort rats hit the SAME 1–3 rats, one dies every ~3 rounds, their DPS
drops, and the numbers edge compounds (square law). The shared,
always-known target set is the rats actually biting our king.

- In `Micro.doAttack()`, AFTER the two ratnap branches (carrying
  removes an enemy outright — keep that priority) and BEFORE the
  enemy-king attack branch (their king is never adjacent at the
  fort, so nothing is displaced there):
  if Small and an enemy baby is within dist²≤8 of our nearest king
  centre (adjacent to some body tile of the 3×3 king — i.e. a
  king-biter) AND attackable by us, bite the LOWEST-HP such rat.
- No movement change, no state change, no new shared state. Blast
  radius: fires only on Small, only while an enemy is at our king
  (siege). Outside sieges it never fires; on Medium/Large it never
  fires — the r245 kill is untouched by construction.
- If the mass dies at the fort, their camping king (0–3 guards) is
  exposed to our surviving army — the M101 closing problem
  disappears when the screen is gone (no mass, no closing fire).

## What it must NOT touch

- Large/Medium: never fires (mapW < 40 gate). Ratnap priority,
  king-attack, finish, plain-attack chains: unchanged order except
  the one inserted branch.
- M85 ring, M48 guard, M95 transfer: disjoint.

## Screen (tag -m102, M24 gate on every replay)

Same 8 games: SPAARK/GST/sprint/usquals Small ab/ba, 2 batches of 4,
max 4 concurrent (C17). Baselines (set #5): SPAARK 192/215,
GST 131/225, sprint 218/499, usquals 280/287.
- **Pass bar:** a Small win vs SPAARK or GST, OR Small death rounds
  +100 vs baseline on the target pair. Then a SMALL-ONLY validation
  set (all 9 opponents, both sides, 18 games).
- **Fail bar:** no Small win and no +100 → revert, mine with
  KingProbe (allies25 trajectory — did we hold the fort past r100?
  their-king HP — any bites after the mass thins?).
- Mechanism check (not a pass/fail, just the read): if allies25
  holds ≥10 past r100 but the king still camps untouched, the fort
  fight is won but the follow-through is missing — next is M104
  (king-escort advance). If allies25 still collapses 20→1, focus
  fire alone does not change the attrition rate — next is M103
  (idle-DEFEND trap laying at the fort).

## If M102 dies — next ideas (NOT built yet)

- **M103 trap-dense fort:** the doAttack trap branch only fires
  when NO attack was made — in a siege, attacks are always made, so
  it never fires. New: idle DEFEND rats at the fort (runDefend's
  idle branch currently does literally nothing) lay traps on tiles
  around the king instead of standing still. Traps DO trigger on
  babies (37× in M80's Medium game); 50 dmg + 20 move-CD stun each.
  The sieging mass jostles and steps on them. Open question: do
  babies path around visible traps? M80 says the king does; babies
  triggered 37×, so they do not (or cannot).
- **M101b 8 holders:** all odd IDs (residues {1,3,5,7}) hold
  stations instead of 6 — +33% bodies and DPS on the king. Cheap
  fallback; does not fix the per-holder survival problem (C36),
  so it is behind M102/M103, not ahead of them.
- **M104 king-escort advance:** only if M102's mining shows the
  mass dies at the fort but the king still camps — the surviving
  blob escorts our king toward the camp. Vague until M102 lands.

## Ruled out (do NOT rebuild)

- M96–M99 king-hunt (C31/C33), M100 ambush (C34), courier (C35),
  M101 hold-the-station (C36 — holders die closing the last 3–4
  tiles; the mass must die first). Any mechanism that sends rats TO
  the king while its mass screens it.
