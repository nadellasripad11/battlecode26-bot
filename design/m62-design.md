# M62 — Backstab engine read (investigation only, no build yet) — design

## The question
- Points formula: Coop weights cat/kings/cheese 0.5/0.3/0.2; Backstab
  weights them 0.3/0.5/0.2 — kings are worth much more in backstab mode.
  Our only repeatable king kill (finalsbot Large ab r245) and our king
  survivals would score differently under backstab weights.
- Engine 1.2.6 evidence (miner round 4): trap triggers do NOT flip mode;
  only `bite()` / `grabRobot()` call backstab. What exactly flips the
  mode, who can flip it, and is a deliberate flip achievable by a legal
  in-game action? Unknown — no one has read the engine on this.

## What M62 does (read, don't build)
- Find the mode-flip logic in the engine: decompile or read
  `lib/battlecode26-*.jar` (GameWorld / RobotController / GameRules) and
  the published spec for the backstab transition — which action, by
  which robot, on which target, flips the mode, and whether the flip is
  per-team or global, reversible, and visible to the opponent.
- Deliverable: a one-page note (design/m62-note.md) stating (a) the exact
  trigger, (b) whether our bot could flip deliberately and what it would
  cost (e.g. a bite on an ally — likely illegal/pointless — vs a bite
  on an enemy king, which we do anyway), (c) whether the OPPONENT could
  flip it against us, (d) the points math: which of our current win
  shapes gain/lose under backstab weights.
- Build ONLY if the note shows a legal, cheap, deliberate flip with a
  points edge on a win shape we already have (e.g. the finalsbot kill or
  the 3Mice points games). If the trigger is an ally bite or otherwise
  self-harming, M62 is CLOSED with no build.

## Why it ranks last
- No measured gap behind it — it is a lottery ticket, not a diagnosis.
  Run it in parallel while M59–M61 screens run; it costs no set time.
  Expected value is low but the burst has Sripad's "no rules, wild
  ideas" order (11:54), so a cheap read is worth it.
