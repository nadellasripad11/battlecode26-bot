# M101 — Hold-the-station (Small only)

## Scope (Sripad 23:05 EST): SMALL ONLY, close range, nothing else

Full autonomy within close-range Small. No rewrite, no other scope. No
Medium/Large games at all. No canaries — the r245 kill and benchbot win
are protected by the Small gate itself. No 100-game set #6; if a Small
screen passes, validate with a SMALL-ONLY set (all 9 opponents, both
sides, 18 games).

## Why this is the next build (round 23 close-out)

M96–M100 all died with the same signature: 0 Small wins, 0 bites on the
enemy king in ~2800+ Small rounds, mechanism never engaged. The one
untested idea left was hold-the-station, and Sripad authorized it at
23:05 EST ("try anything u want just make us the best at close range").

## What killed M100 (C34) and what M101 changes

C34: the station is only a destination when nothing is sensed.
(1) runAttack() walks to the station ONLY when nearestEnemy == null;
the corridor is full of enemies from r25, so hunters chase the sensed
mass — which advances toward OUR king, dragging them home.
(2) The micro cascade retreats outnumbered hunters every turn
(inRetreat whenever outnumbered and the king isn't sensed).

M101 removes both failure modes by removing the hunter from the
chase/retreat machinery entirely: a holder NEVER enters
runAttack(), NEVER enters Micro, NEVER takes the BabyRat.run step-2
rally/retreat, NEVER flees cats, NEVER does state behaviour. It has
exactly one job: walk to its station, stand there, and bite what
comes into range. The king is the only thing it goes out of its way
for (one greedy step onto an adjacent tile when sensed).

## Ground truth the hold uses (rounds 22–23 autopsy, mining/r22/ + r23/)

- Enemy king camps at (19,10) A-side / (10,19) B-side, ~6.4 tiles past
  centre, ~0–3 guards, HP 600 flat in every probed game. The t=0.76
  station is (20,10) — ~1 tile from the camp.
- The enemy mass (13–16 rats) walks through the corridor r25–50 toward
  OUR king. Holders at stations are IN the corridor: the mass passes
  them. While it passes, a holder standing still and biting adjacent
  babies deals 10/round and thins the stream.
- The king arrives at the camp ~r75 and stays. A holder at t=0.76 (and
  neighbours t=0.69/0.83, within vision 4.47) senses the king and
  converges onto an adjacent tile to bite it: 3 holders × 10 = 30/round
  → king dead in ~20 rounds of adjacency.

## Honest odds (round 23, unchanged)

Poor. The mass bites adjacent holders ~10–20 dmg/round while passing;
100 HP lasts ~5–10 rounds of contact and the pass takes ~15–25
rounds, so most holders may die before the king arrives. The bet is
that (a) the mass does not stop at the stations — it walks past toward
our king, so contact per holder is a few rounds, not the whole pass;
(b) holders biting adjacent babies kill attackers and reduce incoming
damage; (c) even 2 surviving holders adjacent to the camping king
deal 20/round, and the king has no retreat on Small (nowhere to go —
but note M78's lesson: on Medium the king retreated 7–10 tiles and
the cage let go; on Small the camp is the retreat).

## Mechanism (all Small-gated, mapW < 40; BabyRat.java ONLY)

1. **Holders:** `myID % 8 ∈ {1,3,5}` — 6 of 16 rats (same set as
   M96/M100; even IDs keep the M85 ring, `%8==7` rats forage).
   Window r15–150 (king camps by ~r75; our king dies r131–225).
2. **Stations:** same as M100 — t = 0.55, 0.62, 0.69, 0.76, 0.83, 0.90
   on the rotate diagonal from `G.startKingLoc` to its rotate
   counterpart (mapW-1-x, mapH-1-y). Hunter index:
   idx = ((res==1)?0:(res==3)?1:2)*2 + ((|myID|/8)%2).
   Fallback if startKingLoc is null: nearestKingLoc(); if that is
   null too, the rat is not a holder this turn.
3. **Hold branch in BabyRat.run()**, immediately after the state
   decision (`G.state = StateUpdater.decide()`), BEFORE the
   rally/retreat check (step 2), micro gating (step 3), cat flee
   (step 4), M7 recall, M95 transfer, state behaviour, trap carpet
   and squeaks. If `runM101Hold()` returns true the turn is done.
   - King sensed (`G.nearestEnemyKing != null`, dist² ≤ 64):
     one greedy step onto the nearest free adjacent-to-king tile
     (min kingBodyDist over 8 dirs + CENTER; canMove accounts for
     occupancy), then holdAttack().
   - Else if not at station (dist² > 4): `Nav.goTo(station)` —
     regardless of sensed enemies. No chase, no retreat, no micro.
     Then holdAttack() (bite anything adjacent after the move).
   - Else (at station): stay (no movement), holdAttack().
4. **holdAttack():** bite the enemy king first if `canAttack` on its
   loc; else bite the lowest-HP adjacent baby (`canAttack` only).
   NO ratnap — carrying would route the rat into Micro.doMicro()
   next turn (BabyRat.run top check) and break the hold. NO trap
   placement, NO cat attack. No squeaks (the hold is pure; the
   rally wire stays with the other 10 rats — M53 lesson).
5. Holders never pick up cheese (they never enter
   runExplore/runCollect/runReturn), so nothing pulls them home.
   A holder carrying an enemy from before r15 resolves via the
   normal top-of-run carrying check (one turn), then holds.

## What it must NOT touch

- Large (60) / Medium (45): hold never runs → kill and benchbot
  win bit-for-bit by construction (one additive branch in
  BabyRat.run, guarded on the Small + holder predicates; no shared
  code changed).
- M85 ring, M48 guard, M95 transfer: disjoint sets / windows.
- The M100 station geometry is reused verbatim (proven camp);
  only the behaviour at the station changes.

## Diagnostics (TEMP, removed before any set)

- `[M101-STATION]` once per holder on first arrival within dist²≤4
  of its station (proves holders reach the line and STAY — the
  M100 failure was the retreat, so arrival alone is not enough;
  BabyProbe must show holders AT stations at r50/r75).
- `[M101-KING]` once per holder on first sensing the enemy king
  (proves engagement; the M96–M100 lesson is to verify engagement,
  never assume it).
- C30 warning: SYSOUT prints can be lost — primary verification is
  replay tools (KingProbe their-king HP curve; BabyProbe holder
  trajectories), prints are secondary.

## Screen (tag -m101, M24 gate on every replay)

Same 8 games as M100: SPAARK/GST/sprint/usquals Small ab/ba,
2 batches of 4, max 4 concurrent (C17). Baselines (set #5):
SPAARK 192/215, GST 131/225, sprint 218/499, usquals 280/287.
- **Pass bar:** a Small win vs SPAARK or GST, OR Small death rounds
  +100 vs baseline on the target pair. Then a SMALL-ONLY validation
  set (all 9 opponents, both sides, 18 games).
- **Fail bar:** no Small win and no +100-round gain → revert, mine
  the screen replays (KingProbe their-king HP; BabyProbe holder
  stations at r50/r75 — did they hold, or die in the corridor?).
  If holders hold stations and sense the king but die before
  killing it, the next fix is holder SURVIVAL (more holders, or
  station spacing), not another destination tweak. If holders die
  in the corridor before r75, the hold is dead on the same wall as
  M100 and the next idea is the fort blob (M102, see below).

## If M101 dies — next ideas (NOT built yet)

- **M102 fort blob (siege-triggered):** the fight comes to US — the
  enemy mass advances toward our king every game. Small-gated:
  when ≥8 enemies are sensed within 25 of our nearest king by r50
  (siege detected; example/lecture never trigger it), ALL
  non-holder babies converge to stations around our king and fight
  as one blob (bite lowest-HP adjacent enemy, no retreat while
  blobbed). Local odds at the fort become 16v16 instead of 3v16;
  if the mass dies at the fort, the surviving army walks the 19
  tiles to the camping king. Risk: economy stalls during the blob,
  but Small games are decided by r130–280 and the trigger keeps
  example/lecture games untouched.
- **M103 trap-mine the corridor:** pre-lay traps along the diagonal
  corridor r25–75 so the advancing mass walks through them (50 dmg
  + stun each; traps DO trigger on babies — 37× in M80). Open
  question: do babies path around visible traps? Needs a probe
  before a build.
- **M104 king-escort advance:** only if M102's mining shows the
  mass dies at the fort but the king still camps — the surviving
  blob escorts our king toward the camp. Vague until M102 lands.

## Ruled out (do NOT rebuild)

- M96–M99 king-hunt (hunt never engages — symmetry sharing
  broken, C31/C33), M100 centre ambush (station never holds under
  sensing, C34), courier (dead per C35 — failure is reachability +
  holding, not knowledge).
- Any destination tweak: the station IS the camp (within ~1 tile);
  the problem was never where to stand, it was staying there.
