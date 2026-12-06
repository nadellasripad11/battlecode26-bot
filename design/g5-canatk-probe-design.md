# G5 — canAtk gate probe (round 5, first)

## The mystery (from round 4, C39)

Two probe cases had an adjacent sensed enemy, exact facing, action
ready — and `canAttack` false. Diagonal-ness was ruled out (a diagonal
exact-facing canAtk=true case exists). Target state / tile /
obstruction unknown. Do NOT build a mechanism on a guess: probe first.

## Engine ground truth (read firsthand from the engine jar, 1.2.6)

`RobotControllerImpl.assertCanAttackRat` (disassembled with javap,
`/tmp/eng`, 2026-12-06) gates `canAttack(loc)` for a baby rat on ALL of:

1. `assertIsActionReady()` — action ready.
2. `assertCanActLocation(loc, visionRadiusSquared)` — loc within vision
   (√20) and sensible. Adjacent passes.
3. Distance: `dist² == 0` or `dist² > 2` (baby rat; 8 for a king) →
   "Rats can only attack adjacent squares!". **No facing check anywhere.**
4. `GameWorld.isPassable(loc)` = not wall AND not dirt AND **no flying
   robot (cat) on the tile** → "Rats cannot attack squares with walls
   or dirt on them!".
5. `getAllCheese() >= cheese` (0 for a plain bite — always true).
6. Attacker is not a CAT.
7. `GameWorld.getRobot(loc) != null` — a robot must be AT that exact
   tile ("No robot to attack at the specified location!"). The grid
   lookup is `robots[x][y]` — a king is stored at its CENTER tile only
   (to verify by probe: body tiles may return null).
8. Target team != my team.

So for an adjacent sensed enemy with the action ready, canAttack=false
means exactly one of: **(a)** the enemy is a king whose CENTER is at
dist² 4/5/8 while only its BODY is adjacent; **(b)** the enemy's tile
has DIRT on it; **(c)** a CAT is flying over the enemy's tile;
**(d)** no robot is at the sensed location anymore (stale sense —
carried/thrown between sense and attack, or a king whose body tile
was sensed). Facing does NOT gate the attack.

## The probe

TEMP prints at the top of `Micro.doAttack()` (removed before any
screen): for every sensed enemy with dist² ≤ 2, action ready, and
`canAttack(e.location) == false`, print `[CANATK r<round>]` with:
my loc/dir, enemy type/loc/dir/HP, dist², dirTo, tile model at the
enemy tile (0 unknown / 1 passable / 2 wall / 3 dirt), whether a
sensed cat shares the enemy tile, and — for a king — `canAttack` on
each of the 9 body tiles within dist² ≤ 2. Run on the CLEAN s14 build:
GST Small ab + ba (the two games where the siege is measured).
Denominator: count of adjacent-enemy doAttack entries (print every
adjacent-enemy case, can or can't, so the false rate is measurable).

## Falsifier / decision rule

- If the false cases are (a) king-center-out-of-range AND they fire
  ≥ 5× per siege game AND body-tile canAttack is true for at least
  one body tile → BUILD the body-tile king attack (attack the
  nearest body tile, not the center) as screen 35.
- If the false cases are (b)/(c)/(d) and fire ≥ 5× per siege game →
  design the counter for the dominant gate (dirt: don't chase onto
  dirt / clear it; cat-over: wait it out — likely unfixable, close).
- If the false cases fire < 2× per siege game in BOTH games → CLOSE
  the mystery with data: the gate is real but negligible (≤ 2 lost
  bites/game vs a ~50-bite gap), not a mechanism. Move on to the
  siege-only sweep.
- If the probe itself changes the game (rounds differ from s14
  baselines GST 122/142) → the prints are not free; drop the probe
  and use the engine reading alone.
