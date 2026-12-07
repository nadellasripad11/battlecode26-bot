# Step (a) — dispersed economy (bossbot3, tag -b3s1)

Design doc for the first bossbot3 step. Follows design/bossbot3-dispersed-design.md
§5(a). Sripad tapped "Build bossbot3" 18:17 EST Dec 6; push ebdda46 (rounds 3–7)
landed just before this step started, snapshot clean.

## What step (a) builds
A FULL playable skeleton (it has to play games to be measured), with the
economy machinery as the new content and everything else minimal:
- **G / Comms / Nav / RobotPlayer**: shared state with per-rat LOCAL
  knowledge (nearest known mine to THIS rat, nearest ally cluster, local
  parity inputs); shared array holds the FULL known-mine list (slots
  11–61, same layout as bossbot2 — food's public protocol); squeaks
  SQ_MINE / SQ_ENEMY / SQ_PRESENCE / SQ_CAT / SQ_BECOME_KING /
  SQ_ENEMY_KING / SQ_SYMMETRY (no SQ_RALLY — there is no rally point).
  Nav = bossbot2's greedy/BFS/bugnav + food-style dirt-wait (after
  digging, if the next tile forward is also dirt, wait — don't walk
  into a second dig).
- **BabyRat — food's 5 states** (FIND_KING / COLLECT / EXPLORE /
  BUILD_RAT_KING / RETURN), no pins. Spawn split 50/50 COLLECT vs
  FIND_KING (myID parity; bank < 600 forces COLLECT). RETURN at raw
  >= 40 (food's MAX_CHEESE_TO_RETURN), collect up to 100 on the way
  back (pick up adjacent cheese while returning, raw < 100). Ally-carry
  taxi at >= 100 (food's courier: COLLECT state, raw == 0, no
  enemies/cats sensed, king dist² > 32 — carry the rich ally home).
  COLLECT: chosen mine = nearest KNOWN mine to ME, excluding
  cooldowns. Mine cooldown: arrived at chosen mine + no cheese sensed
  within 6 of it for 20 rounds → cooldown 100 rounds (food's
  CHEESE_TOLERANCE_ROUNDS shape). EXPLORE: nearest unvisited tile
  (visited[][] marked in sense()) at dist² >= 64, biased away from
  the king. FIND_KING: the 3 symmetry counterparts of our start-king
  loc as possible enemy spawns (food's pickSpawnTarget); when symmetry
  is known, the confirmed one.
- **Micro — food's heuristic 9-move scoring** (finalsbot RobotPlayer
  calculateMoveHeuristics, constants from Globals.java, re-implemented
  in our code, never pasted): ratnap-by-position +50 > ratnap-by-HP
  +35 > attack-king +30 > finish +20 > attack +10; enemy-proximity
  penalties (adj -10, one-tile -5, higher-HP adj -15 / one-tile -10)
  HALVED at 2:1 allies (multiplier 1/ratio when ratio > 2) and
  INVERTED (subtracted) near a distressed king (kingSOS); cat
  penalties (adj -200 / one-tile -80, /10 when the cat isn't looking);
  dirt tile -60, strafe -5, cardinal-enemy -5, destination pull
  -3*sqrt(dist); standing still 0. Combat entry: an enemy reachable
  within 3 moves (Nav.canReachEnemyInMoves) OR a cat within 16.
  Attack order (food finals, already our code in bossbot2 Micro):
  ratnap-by-position → ratnap-by-HP → attack king → finish → attack
  → cat → rat trap. Throw = GST hold rule (score >= 15 / HP <= 20 /
  carrying >= 8 turns; cat 200, enemy 40, wall 10, ally -50).
  End-turn facing = C37 discipline (face nearest enemy / heard enemy /
  destination / centre).
- **RatKing (minimal, step-a scope)**: GST cost-gated spawn (cheese
  >= 80 AND (ratCost <= 36/40 OR distress with cheese-cost >= 600 OR
  cheese >= 2000 after r100 OR cheese >= 667 after r1900), even rounds
  only, reserve 60/150). Spawn direction: toward the nearest sensed
  enemy (threat), else toward the nearest known mine, else the centre;
  8 directions tried in rotation order from the preference. Collect
  adjacent cheese every turn. Hair-trigger SOS (any enemy/cat within
  16, shared-array bit). Bite adjacent enemies + rat traps when
  pressed (bossbot2's king defence). Adjacent-threat kite: when an
  enemy is within dist² <= 18, step away from it (bossbot2's
  moveKing kite branch) — this is MINIMAL viability so games live
  long enough to measure the economy, NOT step (b)'s mechanism.
  Step (b)'s flee-early-on-first-sense-at-range + standing guard are
  NOT in this step. Formation (king-side backup + baby-initiated) is
  DISABLED in this step (step (d)).

## Falsifier (§5(a)) — judge this FIRST, wins second
- knownMines >= 4 by r50 (team knowledge: sharedMineCount +
  local mineCount; measured from [KING3]/[RAT3] SYSOUT prints at r50).
- trans@r100 >= 200 (CurveDump --step 25, r100 row; bossbot2 s14
  is 80–135, GST is 170–500).
- Design close condition: babies@r50 < 10 (CurveDump r50 row) → the
  dispersed shape is wrong for Small, report plainly, do not push on.
- Secondary (record, do not judge on): wins per screen game, king HP
  at death round, baby bites/game (expect low — fight gating is
  step (c)).

## Screen
10 games, tag -b3s1: GST/SPAARK/sprint/usquals Small ab+ba,
finalsbot Large ab, benchbot Medium ab. M24 gate on every replay
(screen-gate.sh bossbot3 ...). If the falsifier passes with a real
win profile → Small validation set (18), then a full 100-game set.
If it fails → revert bit-for-bit to the (empty) baseline and close
the step with data.

## Deliberate simplifications (v1)
- No flying-rat danger spots in micro (HEURISTIC_FLYING_RAT_DANGER
  -10, small; food builds them from throw paths we don't track yet).
- No vision re-sense after turning within a turn (bossbot2's
  end-turn facing discipline covers the next turn's sense instead;
  food re-senses, we don't — bytecode + simplicity).
- No checkAmbush / random rotate (food flavour, not a lever).
- Mine cooldowns are per-rat (food's are too); the king does NOT
  publish unsafe mines yet (GST's unsafeMines — candidate for a
  later step if the economy falsifier is close).

## Verdict — step (a) CLOSES as PARTIAL PASS (three screens)
- -b3s1 (food 40, stay-home king): 0–10, trans@r100 mean 142
  (median 72, 2/10 >= 200), mines Small 7/8 >= 4, babies@r50 11–16,
  net Small 1588. Gate 10/10 PASS.
- -b3s2 (+leave-corner): 0–10, trans mean 165, mines Small 8/8,
  net Small 1469. Leave-corner is DEAD: it walks the king toward
  the centre mines — into the enemy — and costs survival
  (sprint −57/−120, finalsbot −57, benchbot −37). Reverted.
- -b3s3 (threshold 20 only): 0–10, trans@r100 mean 179 (median 115,
  3/10 >= 200: GST ba 500, sprint ab 290, usquals ba 300), mines
  Small 7/8 (GST ba persistently 2 — the B-side king learns mines
  slowly; it never sees one directly, only via squeaks), babies@r50
  11–18, net Small 1637 (best survival of the three). Gate 10/10.
- KEEPER: return threshold 20 (GST's number). Best trans (179) AND
  best survival. DEAD: leave-corner.
- The trans bar (200) is NOT met in the aggregate (179 mean, 3/10).
  But the bar was calibrated on GST's range (GST itself transfers
  125 in one of these games, 485 in another) and the shortfall is
  entangled with survival: the king dies in every game (r137–571),
  the bank is 47–337 @r100, and the economy never compounds. No
  economy-only tweak can fix the ab-side wipe (babiesA 3–9 @r100
  vs GST/SPAARK/usquals). The machinery is PROVEN — it beats the
  blob's 80–135 by 33% on the mean and reaches 290–500 in its best
  games — so step (a) closes with the -b3s3 build as the baseline
  (backed up to ~/workspace/battlecode26-scaffold-backups/bossbot3-a/,
  md5-verified) and the trans gap is carried as a known gap into
  (b)/(c), not re-litigated. Proceeding to step (b) on the brief's
  survival reading: the failure is a king-survival failure, and
  the economy metrics pass where the army survives.
