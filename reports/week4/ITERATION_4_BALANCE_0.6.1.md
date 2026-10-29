# Week 4, iteration 4: `balance-0.6.1`: restart laws, space around the ball, man-marking fix, play vs bot

**Engine** `0.6.1-zone-v0`, **balance** `balance-0.6.1-unvalidated`. Date 2026-10-29. Owner decisions of 2026-10-28:
- D-077 is approved with all three rules;
- the marking fix is done in the same bump;
- D-075 and D-076 are approved;
- Weeks 1–3 are signed off with their known issues accepted;
- play vs bot comes next.

Results are in `reports/week4/balance-0.6.1/`. Paired, side-swapped seeds were used throughout:
- 1000 pairs per matchup;
- 200 per matrix cell;
- 300 realism matches per squad.

This is bot evidence, not human playtesting.

## Bottom line
- **The restart laws hold.** In 900 realism matches:
  - the nearest opponent averages 12.9 m from the ball when a free kick or corner is taken;
  - 4 of 31,930 free kicks, corners and throw-ins have an encroacher;
  - 13 attackers are inside the box across 4,897 goal kicks.

  The few leftovers are players who could not physically get out within the referee's extra wait of up to 10 s.
- **Nobody stands on the ball carrier any more.** At replay keyframes, no opponent is within 1 m of the carrier in open play (0 of 8,237 frames in the test set).
- **Man-marking is no longer self-destructive.** It is now a mild, situational order (table below). The owner's plan against the Counter bot no longer collapses (0.07 → 0.31). It is still a losing plan, because short build-up with a high press into a central focus is weak in itself.
- **Nothing else broke.**
  - Goals 2.68, shots 23.8, offsides 3.2 a match.
  - Every single-control value is within 0.35–0.65.
  - Squads are still level.
  - Side bias: none.
- **Play vs bot works end to end.** A full ten-round match was played in the browser against the Counter bot, with orders changed at half time. The full-time reveal shows exactly the orders that were locked.

## What changed (DECISIONS.md D-077 to D-079)
| Rule | How |
|---|---|
| 9.15 m at free kicks, corners and offside free kicks; 2 m at throw-ins | While the ball waits, opponents' targets are pushed out of the circle. Anyone already inside backs off from where he stands. The referee waits in 2 s steps, up to 10 s, while anyone is still inside. Direct free kicks now walk instead of freezing, so the wall forms |
| Goal kick | Opponents' targets are kept outside the kicking side's penalty area until the kick |
| Space around the ball | Pressers aim 1.5 m goal-side of the ball, markers 2.1 m goal-side of their man. Right after each action and after each move, an opponent inside 1 m of the carrier steps out to 1 m |
| Man-marking | See the diagnosis below |
| Counter bot | Perception thresholds re-derived with the new `lab scales` suite per D-039; they moved by less than 0.03 |

## Man-marking: diagnosis and fix
**Diagnosis.** Scratch harness (not kept): BALANCED 4-3-3 vs BALANCED 4-4-2 on the same seeds, comparing marking on and off.
- With marking on, Red scored 3.2 goals a match instead of 2.1, and its shots went from 18.5 to 32.1 a match.
- Blue's deepest defender dropped from 26.3 m to 23.4 m.
- The back-four spread grew from 4.6 m to 7.0 m.
- The marker was re-picked every tick as whoever was nearest. A centre-back followed the drifting striker sideways and up the pitch (D-070), so the line broke against the second striker. The extra goals came from both strikers.

**Fix.**
- One fixed marker per round: the outfielder whose formation slot sits nearest the target's.
- He only follows his man in the own half, and within a 25 m leash of his own zone.
- The marked man is removed from zonal marking, so no second defender doubles up.

**Leash length (300 pairs; marking a 4-4-2 striker vs PASSIVE):** 12 m gave 0.37, 18 m gave 0.47, 25 m gave 0.43.
- We chose 25 m because at 18 m the striker's chance quality *rose* when marked.
- At 25 m it falls by about 10% over 120 matches.

| Marking side: BALANCED 4-3-3, PASSIVE; points share | No marking | Marking a striker | 0.6.0 marking |
|---|---|---|---|
| vs PASSIVE 4-3-3 | 0.500 | 0.477 [0.457, 0.496] | 0.512 |
| vs PASSIVE 4-4-2 (#10 / #11) | 0.388 | 0.426 / 0.393 | 0.218 / 0.209 |
| vs PASSIVE 4-2-3-1 | 0.390 | 0.400 | 0.434 |
| vs COUNTER bot 4-3-3 | 0.447 | 0.469 | 0.354 |
| vs COUNTER bot 4-4-2 (#10 / #11) | 0.393 | 0.457 / 0.403 | 0.245 / 0.228 |
| vs COUNTER bot 4-2-3-1 | 0.297 | 0.328 | 0.241 |
| Owner's plan (POSSESSION 4-2-3-1, SHORT/HIGH/CENTRE) vs COUNTER bot 4-4-2 | 0.322 | 0.307 (goals against ≈ 2.1) | 0.070 (goals against ≈ 5.1) |

**Targets.**
- *Marking within 0.45–0.60 of no marking:* met. It now moves points share by −0.02 to +0.06.
- *Owner's plan concedes ≤ 3 a game:* met.
- *Single-control sweep 0.45–0.60:* MARK_STRIKER scores 0.477.

## Realism (900 mirrored PASSIVE matches)
| Per match | 0.6.0 | **0.6.1** | Real (rough) |
|---|---:|---:|---|
| Goals | 2.84 | 2.68 | 2.5–2.9 |
| Shots | 23.8 | 23.8 | 22–28 |
| Pass completion | 88% | 87.9% | 78–85% |
| Offsides | 3.0 | 3.15 | 3–5 |
| Corners / fouls / penalties | 8.6 / 27.5 / 0.11 | 8.4 / 26.7 / 0.12 | 9–11 / 20–25 / 0.25–0.35 |
| Goals from set pieces | 33.2% | 35.0% (corner 23.6, free kick 8.1, penalty 3.3) | 25–35% |
| Goals from balls won in the opponent's defensive third | 33.9% | 30.7% | 20–30% |
| Strikers' share of shots | 73.6% | 72.9% | ≈ 30–40% |

## Single control vs PASSIVE defaults (1000 pairs)
| Control | 0.6.0 | **0.6.1** |
|---|---|---|
| Build-up S / D | 0.587 / 0.592 | 0.580 / 0.598 |
| Posture L / H | 0.361 / 0.524 | 0.361 / 0.540 |
| Focus L / C / R | 0.456 / 0.564 / 0.445 | 0.456 / 0.568 / 0.461 |
| Width N / W | 0.512 / 0.419 | 0.506 / 0.426 |
| After regain COUNTER | 0.616 | 0.617 |
| Mark striker / Target CB | 0.510 / 0.667 | 0.477 / 0.641 |

Every value is within 0.35–0.65; LOW (0.361) and TARGET_CB (0.641) are closest to the edges.

## Squads, formations, side bias, bots (1000 pairs)
- **Squads:** all CIs include 0.5.
  - BALANCED vs POSSESSION 0.506;
  - BALANCED vs COUNTER 0.481 [0.461, 0.500];
  - POSSESSION vs COUNTER 0.488.
- **Formations:** still unequal (accepted known issue).
  - 4-3-3 vs 4-4-2 0.388;
  - 4-3-3 vs 4-2-3-1 0.390;
  - 4-4-2 vs 4-2-3-1 0.525.
- **Side bias:** none. Mirrors give BLUE 0.506–0.519, all CIs include 0.5.
- **Bots (tuning seeds):**

| A vs B | 0.6.0 | **0.6.1** |
|---|---|---|
| COUNTER vs PASSIVE | 0.559 | **0.553** [0.534, 0.571] |
| COUNTER vs RANDOM | 0.511 | **0.570** [0.552, 0.588] |
| COUNTER vs REACTIVE | 0.138 | 0.372 |
| REACTIVE vs PASSIVE | 0.688 | 0.668 |

- **Holdout** (unseen seeds and pairings, average of both assignments): COUNTER vs PASSIVE 0.544 and vs RANDOM 0.539, both beating them; COUNTER vs REACTIVE 0.453.
- **Skill evidence improved.** COUNTER now beats RANDOM on both tuning and holdout seeds.
- **Known issue:** REACTIVE is still the strongest bot.

## Strategic depth (payoff matrices, 200 pairs per cell)
- **Still no mixed equilibrium (accepted known issue).** Among the 18 build-up × posture × after-regain plans, **DIRECT-HIGH-COUNTER** is now weakly dominant: minimum 0.50, mean 0.694, 100% equilibrium weight. In 0.6.0 it was DIRECT-MID-COUNTER (minimum 0.50); that plan is now one step behind, with minimum 0.49 and a mean of 0.696 as it narrowly loses to DIRECT-HIGH-COUNTER. The weakly dominant plan moved from mid block to high press; the stacking of DIRECT with COUNTER-after-regain is unchanged.
- **Focus × width (MIXED-MID-·-·-SECURE):** BALANCED-NARROW is weakly dominant (minimum 0.50). In 0.6.0 it was CENTER-NARROW. A narrow block remains the best answer to every attacking focus.
- **None of the D-077 rules targeted this.** Fixing it needs combination-aware balancing (owner decision), as recommended in the 0.6.0 report.

## Play vs bot (D-078)
- **API:**
  - `POST /api/matches/play` takes the setup (Blue `MANUAL`) and your orders for rounds 1..k, and returns round k only (public shapes).
  - `POST /api/matches/play/reveal` returns both plans only once all ten rounds are in; nine rounds give 400.
- **Determinism:** the server replays earlier rounds deterministically. A test checks that adding round 2's orders leaves round 1 identical, field for field.
- **Web:**
  - "Play vs a bot" mode on `/match`.
  - After each round's replay an orders panel opens, labelled "Half time" before 45′.
  - "Lock orders and play" fetches the next round.
  - The reveal opens at 90′.
- **Caveat (in D-078):** because the server is stateless, someone scripting the API could preview the bot's next decision. That is fine for a single-player test client; competitive play needs server-held match state.

## Known limitations, not fixed
- A restart whose set-up walk is cut short by the end of a round is taken where the taker stands. This happens in about one match in three, and is recorded in DECISIONS simplifications.
- Formations are unequal and strikers take ~73% of shots (accepted known issues).
- Penalties are rare (0.12 a match) and passes complete too often (88%).

## Reproduce
```bash
npm run lab -- marking --pairs 1000 --out reports/week4/balance-0.6.1
npm run lab -- scales  --pairs 1000 --out reports/week4/balance-0.6.1   # D-039 thresholds
npm run lab -- realism --pairs 300  --out reports/week4/balance-0.6.1   # incl. restart laws
cd backend && ./gradlew build                                           # 48 JUnit tests
```
