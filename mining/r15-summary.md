# Miner round 15 — M73 pack foraging mined (2026-12-04 ~13:37–14:10 EST)

Mined: builder round 12's M73 screens (GST Medium ab L r285, ba L r285,
benchbot Medium ab W r774 +540, finalsbot Large ab L r446 kill lost) and the
round-12 diagnosis (BUILD_KING-pin story wrong; real failure = foraging
dispersion). Tools: new `BabyProbe.java` (scaffold root, compiled to
`build/mining/`) — dumps EVERY robot's ground-truth position per sampled
round. Curves in `mining/r15/curves/`, KingProbe in `mining/r15/kings/`,
baby positions in `mining/r15/babies/`. Caveat: KingProbe/BabyProbe count
turn-participants, so they include robots that died during that round
(CurveDump counts end-of-round alive) — counts run ~1–4 higher; trajectories
agree.

## C21 — the vision artifact (corrects the whole [FORT] reading)

Spec (`research_notes/.../notes/01-spec.md`): king vision sqrt(25) = **5
tiles** 360°, baby rat sqrt(20) ≈ **4.5 tiles**, 90° cone. The [FORT] diag
is computed from `rc.senseNearbyRobots()` — the KING's own 5-tile bubble — so
`babies25`, `enemyD`, `mass25` are 5-tile artifacts, not 25-tile facts.
Probe r100, ground truth vs bot-eye: KingProbe allies25=16, enemies25=12 vs
[FORT] babies25=1, enemyD=999, mass25=0. The king's entire defensive
machinery (SOS, fortress, M48 guard trigger dist²≤4, anchor drift gate
alliesNear10≥8) can only ever see a 5-tile bubble; the battle happens at
10–25 tiles. The king is blind, not alone.

## Q1 — dispersion VERIFIED, refined

CurveDump (probe, M32 GST ba L r305): babiesB 16→15 (r100) →8 (r125) →8→6→2
→1; bank 18301→6601→5001→901→1; transB flat 120→275 after r125; king HP
600 until r250, dies r305. BabyProbe r100: our 18 babies in **6 clusters**
(6,5,2,2,2,1) spanning x=11–34; local odds (allies≤5, foes≤5) worst (0,2),
(1,3), (1,3); 13/18 babies have foes ≤5; median allies≤5 = 3. **1v2/1v3
confirmed.** But the deeper truth: only **3 of our babies are within 10
tiles of the king**; 0 foes within 10, 12 within 25. The fort (10-tile
radius) holds 3 rats; the army's center of mass is ~15 tiles out. The king
sits blind in an empty fort while the army dies at 10–25 tiles in local
minorities. By r125 we are 9 babies in 5 fragments (incl. 3 stragglers deep
east at x~35); GST holds a 9-mass + a 3-rat detachment near our corner.

## Q2 — the pack DID cohere on Medium; distance is what differs

Ground truth, r100: Medium ab **16/18 in one cluster** (centroid (22.2,25.9)),
Medium ba **14/15** ((11.1,13.2)), benchbot **16/16** ((34.1,30.8)), Large
**16/16** at r125. "Pack never cohered on Medium" was a bot-eye artifact.
What differs is pack–king distance: Medium **9–17 tiles** (ab 17.5, ba 9.3,
bench 11.2) vs Large **~2–3 tiles**. Cause: mines are learned ONLY by
sensing (5-tile vision, `G.addMine` from sensed MapInfo) + symmetry
inference — per-rat knowledge, discovered by random-walk wandering.
Convergence takes ~75–100 rounds on whichever mine is learned first; the
nearest-cheese priority does not prevent coherence (1–2 stragglers) but
fragments the pack over time as the mine depletes (ba 14 → 7+3 by r125).
Consequence: Medium → drift gate (bot-eye alliesNear10≥8) never fires → king
stays home (kill safe, but no SOS/fortress either); Large → gate fires at
r125 → king walks out to (16,40) → kill breaks.

## Q3 — benchbot +540 is REAL, and NOT generalizable to GST

PointsDump: M73 benchbot W r774 **RATKING_DESTROYED**, points 46–4, cheese
3115v685; M32 benchbot W r1314 RATKING_DESTROYED, points 97–3, cheese
13733v2350. Mechanism (curves): pack holds 16v16 through r450 while
benchbot declines 16→11; our bank holds ~1100–1500; benchbot's bank →10;
king dies r774. But vs GST the same pack, same build, loses identically
(ab/ba both L r285; babies 16→15→9→8→7→1→0; GST 16→17→19→21→25). At
m73ba r100 the pack fights GST's 11-mass at EVEN local odds (median 8
allies vs 4–5 foes ≤5) and still loses 5v1 by r125. GST's edge is compound:
mass (16→25, 2nd king ~r190) + economy (bank **1947 vs 580 at r100**; GST
transA grows 775→2975, ours flat 115→190 — the pack does NOT fix the
delivery freeze, rats 10+ tiles from the king never deliver) + micro.
Benchbot never masses (max 20, declines) and never out-economizes (its bank
also collapses). Cat damage (GST 410–1000 vs ours 90) is a symptom of the
lost field fight, not a lever (CatProbe r13).

## Q4 — architecture openings for builder round 13

**0. M73b stay-home pack (in flight).** Screen bar: finalsbot Large ab kill
held W r245 AND benchbot Medium ab W ≤ r900 AND GST Medium ba death ≥ r350
or babies@r125 ≥ 12. PRELIMINARY observation (round 13 owns the verdict —
replay outcomes only, from `matches/*m73b.bc26` + PointsDump + FORT logs):
GST ba/ab both L r285; benchbot W r2000 on POINTS (not a king kill); finalsbot
Large ab L r369, our king dead (kingsA=0), pack wiped 16→1 by r150 despite
the king held at [16,34]. M73b is worse than M73 on the kill game (r369 vs
r446). If round 13 confirms, M73b is dead — do not iterate further M73
variants; the fort fight itself is lost even at home.

**1. M74 nomadic mobile mass (NEW).** Abandon the fort: king + army move
together as one mass toward the enemy spawn from ~r25, navigating by
symmetry/dead reckoning (`enemyKingLoc` is already computed via `symLoc`;
no sensing needed). Attacks all three constraints at once: no stay-home kill
to break (accept losing the finalsbot kill — 1/10 per set; the mass must gain
more elsewhere); no sensing needed (dead reckoning sidesteps the reachability
wall); no 2nd king needed (the mass IS the win condition — kill their king by
contact, or outlast on points via army survival → cat-damage share).
Falsifiable screen: GST Medium ab/ba — our king alive past r400 AND
babies@r200 ≥ 10; finalsbot Large ab — kill may be lost, but our king must be
alive at r300. If the mass dies en route like M66/M69 hunters, dead.

**2. M75 squeak-mesh information layer (NEW).** Rebuild Comms so every rat
squeaks position + enemy contact every turn; movement uses the mesh (known
allied/enemy positions) instead of 5-tile local sensing — e.g. "move toward
the largest reported allied cluster", "flee toward the fort when the mesh
shows a superior enemy mass". Attacks the root cause (blindness) rather than
the symptom (dispersion). Falsifiable screen: GST Medium ba — babies@r125
≥ 12 AND ≥1 rat within 5 tiles of GST's king by r200 (reachability broken
via mesh guidance). Risk: bytecode — GST squeaks every turn at bytecode cost;
that is their model, and our budget must fit it.
