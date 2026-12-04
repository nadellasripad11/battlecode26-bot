# M38 — BUILD_KING release

## Census proof (miner round 7 §3 + census diag 2026-12-04 ~06:20 UTC)
GST ZeroDay ba, M32+M39 build, SYSOUT [RAT] census every 25 rounds:
- r100: 8 rats — EXPLORE 2, COLLECT 1, RETURN 5 (carrying 100 raw).
- r125/150/175/200: **ALL alive rats in BUILD_KING** — 12/12/12/11 rats
  holding 140/100/120/120 raw cheese. ZERO in DEFEND, ZERO in RETURN.
- FORT lines: enemyD=999, mass25=0 at r100-200 (no mass near the king),
  babies25 7->1->0->0; form=[24,2] active since before r100; king's bank
  1752->1472, hp 600 (not starving yet — spending, not earning).
- At r250 the form times out (60-round per-rat persistence) and rats go
  back to EXPLORE/COLLECT/RETURN; the form then re-forms (bank still
  >1500) and re-pins. The form NEVER fills in 400+ rounds.
So the pin on ZeroDay ba is BUILD_KING, not DEFEND (M36 aimed at the
wrong pin — which is why its (ii)/(iii) never fired). DEFEND share is 0%.

## Rule
(i) Carriers never assemble: `StateUpdater.decide()` BUILD_KING entry
    requires `raw == 0`; the persistence clause releases a rat that is
    carrying (falls through to the RETURN rules below, no formIgnore
    set — it rejoins assembly after delivering).
(ii) Assembly timeout 120 -> 40 rounds in `RatKing.manageFormation()`
     (a form that cannot fill in 40 rounds is a dead form, not a slow
     one). Cooldown stays 100.
(iii) No new form while any SOS/fortress bit is active
      (`G.sosActive || G.fortressActive` guard in manageFormation) —
      don't assemble during a rush.

## Test
Fast screen: GST ZeroDay ba only (the frozen game) + ab for the pair.
M32 baselines ab r407 / ba r879 (M36 screen: ba r657). Success: a 2nd
king forms before r400, or transferred@r200 >= 1000 (was 440).
Falsify: no 2nd king and no transfer gain -> revert.
