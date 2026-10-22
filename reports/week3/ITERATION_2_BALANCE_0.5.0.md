# Week 3, iteration 2: `balance-0.5.0`

**Status:** superseded by [ITERATION_3_BALANCE_0.6.0.md](ITERATION_3_BALANCE_0.6.0.md). Note: the claim below that set-piece players walk without teleporting was wrong; corner takers, throw-in takers and duellists jumped (fixed in 0.6.0, D-064). **Engine** `0.5.0-zone-v0`, **balance** `balance-0.5.0-unvalidated`. Date 2026-10-22.
**Scope (owner decision):** fix turnover lethality and add set pieces. Same method as before: paired side-swapped seeds, 1000 pairs per matchup, 200 per matrix cell. Results are in `reports/week3/balance-0.5.0/`.

## Bottom line

- **The diagnosed distortion is fixed.** Goals from possessions won near the opponent's goal fell from **65% to 23.9%**. Set pieces now produce 35.8% of goals. Match statistics are realistic across the board (table below).
- **D1 (LOW) and D2 (after-regain) are largely fixed** in the single-control sweep. LOW went **0.04 → 0.40** and COUNTER-after-regain **0.69 → 0.54**. No posture, build-up or after-regain value is now a free win or a dead option against the default.
- **New dominant option: marking the striker (0.768).** Strikers take 74.5% of shots, so shadowing one player removes most of an attack. This is D6 (striker dependence) surfacing as a balance problem.
- **Still no mixed equilibrium.** Among the 18 build-up × posture × after-regain plans, DIRECT-MID-COUNTER weakly dominates (minimum 0.50). LOW plans are no longer hopeless, though: DIRECT-LOW averages 0.53. In the focus × width matrix, CENTER-NARROW weakly dominates.
- **Squads and formations drifted** with the engine changes. The COUNTER squad is now strongest (0.552 / 0.603) and 4-4-2 beats both other formations (0.578 / 0.579). Squad data should be re-balanced last, once the mechanics settle.
- **Skill expression is weaker:** COUNTER still beats PASSIVE (0.549, holdout average 0.558), but no longer beats RANDOM (0.497).

## Realism (900 mirrored PASSIVE matches, `realism` suite)
| Per match | 0.4.0 | **0.5.0** | Real football (rough) |
|---|---:|---:|---|
| Goals | 2.2 | **2.50** | 2.5–2.9 |
| Shots | ~25 | 24.6 | 22–28 |
| Chance quality per shot | 0.085 | 0.099 | ≈ 0.10 |
| Pass completion | 83% | 88.0% | 78–85% (slightly high) |
| Corners / fouls / penalties | — | 9.2 / 26.1 / 0.28 | 9–11 / 20–25 / 0.25–0.35 |
| Goals from possessions won in the opponent's defensive third | 65% | **23.9%** | 20–30% |
| Goals from set pieces (corner / free kick / penalty) | 0% | **35.8%** (19.7 / 6.7 / 9.4) | 25–35% |
| Shots by strikers | 84% | 74.5% | ≈ 30–40% |

## Single control vs PASSIVE defaults (points share, 1000 pairs)
| Control | 0.4.0 | **0.5.0** |
|---|---|---|
| Build-up S / M / D | 0.52 / 0.50 / 0.71 | 0.56 / 0.50 / 0.55 |
| Posture L / M / H | 0.04 / 0.50 / 0.49 | **0.40** / 0.50 / 0.44 |
| Focus L / C / R | 0.43 / 0.56 / 0.43 | 0.43 / 0.56 / 0.45 |
| Width N / W | 0.49 / 0.50 | 0.57 / 0.44 |
| After regain COUNTER | 0.69 | **0.54** |
| Mark striker / Target CB | 0.56 / 0.53 | **0.77** / 0.54 |

## Bots (A's points share; holdout = average of both squad assignments)
| A vs B | Tuning | Holdout |
|---|---|---|
| COUNTER vs PASSIVE | 0.549 [0.530, 0.568] | 0.558 (0.390 / 0.726) |
| COUNTER vs RANDOM | 0.497 [0.478, 0.517] | 0.494 |
| COUNTER vs REACTIVE | 0.289 | 0.372 |
| REACTIVE vs PASSIVE | 0.479 | 0.450 |
| RANDOM vs PASSIVE | 0.399 | 0.379 |

The holdout pairs show a large squad/formation edge: COUNTER squad in 4-4-2 vs POSSESSION in 4-2-3-1.

## What changed (PROPOSED, DECISIONS.md D-058 to D-063)
- **Reaction delay:** applies only to players caught ahead of the ball.
- **Set pieces:**
  - corners come from deflections and parries;
  - deliveries are an aerial duel that can lead to a header;
  - fouls give free kicks or penalties;
  - central free kicks within range are shot over a wall;
  - players walk into set-piece positions (no teleporting);
  - the summary gains `corners` and `foulsCommitted`.
- **Passing:** completion now strongly depends on pressure around the receiver, so dense blocks make entries harder.
- **Hold the line:** defenders stay at about 19 m until the ball comes close. This was the decisive LOW fix (LOW 0.08 → 0.47 in isolation).
- **COUNTER after regain:** a smaller choice boost and a more committed (exposed) shape.
- **Through balls:** need more space behind the line.
- **Lab:** a new `realism` suite.
- **Bug fixed:** set-piece crosses lacked the standard pass evidence. A new invariant test now requires full evidence on every PASS and SHOT.

## Open defects and proposed next steps
1. **D6 → striker dependence**, which now also drives the striker-marking dominance. Spread shooting via midfield arrivals and wingers attacking the far post, and give marked strikers a decoy effect (marking one player frees space for another). Target: strikers ≤ 45% of shots, marking ≈ 0.5–0.6.
2. **Re-balance squads and formations last**, after (1). Both moved with every mechanics change.
3. **Strategic depth:** re-run the matrices after (1) and (2). DIRECT-MID-COUNTER is weakly dominant; check whether it survives.
4. **Smaller items:**
   - pass completion is slightly high (88%);
   - offsides are slightly low (2.2 per match);
   - COUNTER-bot thresholds must be re-derived after every balance change (D-039).
