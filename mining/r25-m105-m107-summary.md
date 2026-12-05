# Miner round 25c (builder round 25, 2026-12-05 ~16:00–18:00 EST) — M105 + M107 (C37 mechanisms), both DEAD; queue EXHAUSTED

## M105 heard-enemy convergence — DEAD, REVERTED
Design: design/m105-design.md. In doMicroInner, after the carrying branch: zero sensed enemies + fresh heardEnemyLoc (≤2 rounds, dist²≤64) → one step toward heardEnemyLoc (Nav.goTo) + return. Never while assembling (BUILD_KING ring guard).
Screen (tag -m105, gate 12/12 PASS): **0 wins.**
- GST Medium ab L r334 (r286, -48); ba L r327 (exact)
- finalsbot Large ab **L r313 — KILL LOST** (was W r245)
- benchbot Medium ab **L r927 — WIN LOST** (was W r835)
- SPAARK Small ab L r199 (+7), ba L r242 (+27); GST Small ab L r206 (+75), ba L r183 (-42); sprint Small ab L r184 (-34), ba L r314 (-185); usquals Small ab L r259 (-21), ba L r287 (exact). Small net **-173**. Best single +75 (below +100 bar).
- Falsifier leg 1 (RatAttack counts, GST Medium): ab us 14→**1**, ba us 12→12 (flat). Attacks did NOT rise ≥3× — they FELL or stayed flat. GST ab 131→109, ba 214→127.
- Verdict: engaged (outcomes changed, not bit-for-bit) but net-negative everywhere it engaged. Walking single rats toward the heard mass feeds them into it alone (M66 hunter shape) and breaks the kill + benchbot win. The feared risk in the design doc materialized exactly.

## M107 face-in-place toward the heard enemy — DEAD, REVERTED
Design: design/m107-design.md. M105's actuation fixed: same trigger (zero sensed enemies + fresh heardEnemyLoc) but dist²≤25 (5 tiles, vision edge) + TURN to face heardEnemyLoc + return — DO NOT MOVE. The rat ends its turn facing the enemy, so next turn it senses the enemy and real micro engages from its CURRENT position, with allies nearby. Never while assembling; only when not already facing the heard loc.
Screen (tag -m107, gate 12/12 PASS): **0 wins.**
- GST Medium ab L r325 (r286, -39); ba L r345 (r327, -18)
- finalsbot Large ab **L r369 — KILL LOST** (was W r245)
- benchbot Medium ab **L r2000pts — WIN LOST on points** (was W r835 by king destruction; the game lasted the full 2000 rounds and we lost on points)
- SPAARK Small ab L r207 (+15), ba L r220 (+5); GST Small ab L r181 (+50), ba L r182 (-43); sprint Small ab L r212 (-6), ba L r431 (-68); usquals Small ab L r210 (-70), ba L r260 (-27). Small net **-144**. Best single +50 (below +100 bar).
- Falsifier leg 1 (RatAttack counts, GST Medium): ab us 14→**1**, ba us 12→12 (flat). Attacks did NOT rise — identical failure to M105.
- Verdict: engaged but net-negative, two hard fails (same as M105). Facing the enemy did not convert to attacks.

## C37 refined — sensing without parity triggers RETREAT, not fighting
M105/M107 together prove the refinement: making a blind rat SEE the fight does not make it fight. The cascade's bold/retreat uses SENSED counts: a dispersed rat that finally senses the mass (16–25 enemies vs 1–3 allies nearby) has diff very negative → inRetreat → it flees (or, if it cannot retreat, dies). GST's rats sense the same fight with diff positive (their mass is there) → bold → attack. **The asymmetry is not just sensing — it is the LOCAL NUMBERS at the point of sensing.** Our rats are dispersed (foraging) so whenever one senses the mass it is alone → retreats; GST's rats are massed so whenever one senses us it is with friends → attacks. M105/M107 both fail on this: converging/turning single rats into a sensed fight just triggers their retreat logic (or gets them killed). The face-turn also costs the turn (return true — no movement, no attack that turn), so rats that fire it often thrash on turns instead of foraging/fighting — consistent with the benchbot game stretching to r2000 on points and the kill breaking (the kill is a knife's-edge economy; any perturbation breaks it — M91).
- What would actually fix C37: our rats must be MASSSED before sensing (diff favorable when they sense) — i.e., the army moves/fights as a group. That is the coherence-vs-collection opposition (M92: fundamental): M76's static ring massed the army but collected nothing (trans=0, set 11/100); M73's pack starved the bank + broke the kill; M85's half-and-half split (28/100) is the best compromise found. A "massed + facing" variant (ring + face-outward, M108) or "group convergence" (M106) are untested but LOW-PRIOR variants of dead families: M107 proved facing the (known) enemy reduces attacks, so facing outward blindly is strictly weaker; M106 converges a group of 4–8 into 16–25, still outnumbered, cascade still retreats. NOT built (see queue status).

## Ops note
- VM replacement during the M107 screen wiped /usr/lib/jvm entirely (the whole directory, not just the JDK) and SIGTERM'd the poll. Restored with `sudo mkdir -p /usr/lib/jvm && sudo cp -r ~/workspace/tools/jdk-21 /usr/lib/jvm/java-21-openjdk-amd64` (21.0.13.1); wakatime watcher restarted (pid 1942). The screen itself completed (all 12 results present). **AGENTS.md lesson: after a VM replacement, check for /usr/lib/jvm itself, not just the JDK inside it.**
- Screen-script header comments for screen-m105.sh / screen-m107.sh still carry the M75 baselines/pass-bar text (a sed across a line break did not match) — cosmetic only; the correct pass bars are in design/m105-design.md / design/m107-design.md. Fix if the scripts are ever reused.

## Queue status — EXHAUSTED (round 25 close-out)
- Tested this round: M75 (mesh) DEAD, M105 (converge) DEAD, M107 (face-in-place) DEAD. Closed with data: M68 (ratnap-feed — C37 counting rule), M60 (2nd king — assembly time), M61 (cat mass), M62 (backstab read), M104 (throw asymmetry — no throw bug; the grab never happens).
- Every mechanism family on the M32+M48+M85+M95 base is now dead with data: economy (M2/M3/M91/M93/M94/M95), ring/pack (M73/M73b/M73c/M76/M77/M84/M85-kept), combat micro (M78/M79/M80/M102/M102b), hunt/ambush/hold (M96–M102b/M101c), traps (M67/M80/M103), cats (M65/M68/M83/M90), 2nd king (M60/M70/M70b/M87), points-max (M92), delivery (M91/M93/M94/M95), info/mesh (M75), sensing/facing (M105/M107), ratapult (M86), rush/turtle (M69/M72/M74).
- The only remaining path to 40%+ / Small wins is a full rewrite from scratch — **explicitly ruled out by Sripad (Dec 5 09:59: "dont rewrite like start from zero")**. Best stays M32+M48+M85+M95 at 28/100 (sets #4/#5 tied); all-time 382/1670 (22.9%); results-boss.csv untouched (1674 rows). No builder running. Follow-up GitHub push OWED (25ef06a lacks M86 + rounds 19–25 records).
