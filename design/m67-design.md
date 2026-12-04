# M67 — Trap-carpet the enemy king — design

## The gap (measured, miner round 13 + spec)
- Rat trap (spec §Traps): 50 damage + 3-turn stun (movement cooldown
  +30) to any enemy rat that steps in radius √2. A baby rat has 100 HP
  — one trap is half a rat. A rat KING is a rat: a king stepping on a
  trap takes 50 damage and cannot move for 3 turns (a sitting target
  for bites). 2–3 triggers (100–150 dmg) + bites is the margin a
  600-HP king needs.
- Our traps today are DEFENSIVE: Micro's trap branch drops them around
  our own rats/king (8–15 active in the finalsbot kill). GST's king
  roams to mines/center along predictable paths (KingProbe: GST king
  (32,39)→(21,28)→(36,17) on Medium; (5,24)→(10,19) on Small) — but
  no trap ever waits for it. GST's traps (4–10) sit around THEIR
  king/mines and our rats walk into them in the trade.

## What M67 builds
- In Micro's trap branch (after the attack attempts): if an enemy king
  is sensed within ~12 tiles, place the trap ADJACENT to the king's
  position (on its likely path — toward our king / toward the nearest
  mine), instead of adjacent to self. If no king is sensed, keep the
  current defensive placement.
- Reuses the existing trap branch + cap (25) + cost (20 cheese).
  No new wire, no movement change. Bytecode-cheap (one sensed-king
  check before the existing loop).
- Trap economy: each trap costs 20 cheese from the bank that keeps
  our king alive — cap attack-traps at ~8 (half the cap) so the
  defensive carpet survives.

## Screen (tag -m67)
- GST Medium ab+ba (king HP @r150/r200 — trap triggers visible as
  50-dmg steps; death round; baselines M32 r278/r285), finalsbot
  Large ab (kill MUST hold — hard fail if lost).
- Pass bar: GST king HP < 450 by r200 in 1+ game, or +50 death rounds
  on 1+, or a win — AND the finalsbot kill held. Else revert.
- Expected +0–1 alone; pairs with M66 (trapped king can't flee the
  hunters). If M66 lands first, screen M67 on top of it.
