# Week 4, iteration 6: `balance-0.6.3`: heading rating, centre-backs up at set pieces, man-marking that works

**Engine** `0.6.3-zone-v0`, **balance** `balance-0.6.3-unvalidated`. Date 2026-10-29. This is Stage 2 of the plan the owner approved on 2026-10-29. The owner chose:
- a new heading rating rather than the finishing/defending stand-ins;
- to fix man-marking now, in this stage.

Results are in `reports/week4/balance-0.6.3/`. Paired, side-swapped seeds were used throughout:
- 1000 pairs per matchup;
- 200 per matrix cell;
- 300 realism matches per squad.

This is bot evidence, not human playtesting.

## Bottom line
- **Heading decides aerial duels.**
  - With BLUE's heading raised by 20, BLUE wins clearly more set-piece deliveries (new test).
  - Centre-backs go up for corners and take 10.1% of shots.
  - Set pieces are 27.6% of goals.
- **Man-marking now does something.**
  - The marked striker receives 38% fewer passes. His marker is within 3 m at 30% of his receptions (7% unmarked).
  - Points share moves by −0.02 to +0.05: marking helps against the man, and the marker's empty zone costs elsewhere.
- **Strikers' share of shots fell from 69.8% to 59.4%.** Wingers take 22.4% and centre-backs 10.1%.
- **Regression in the plan matrix.** DIRECT-MID-COUNTER is weakly dominant again (minimum 0.50, 100% equilibrium weight); in 0.6.2 no plan was. CENTER-NARROW is weakly dominant in the focus matrix. Both are Stage 3–5 targets.

## What changed (DECISIONS.md D-081)
| Rule | How |
|---|---|
| Heading rating | New outfield attribute. Base values: CB 80, ST 74, DM 68, FB 62, CM 60, W 52, AM 50. Squad modifier 0 for all three squads. Keepers use handling in the air |
| Set-piece duels | The best header *in the box* on each side contests the delivery: heading vs heading, previously best finisher vs best defender. A won duel's header uses the header's heading rating instead of finishing |
| Open-play aerial duels (D-069) | Receiver heading vs challenger heading, previously control vs defending |
| Set-piece shape | Attacking centre-backs go into the box. The two full-backs stay back (previously the centre-backs stayed back, so a side's best headers never contested a corner) |
| Striker drift (D-070) | `markedDriftUnits` 2000 → 0 |
| Chance quality | `Shooting.bias` 2.15 → 2.1 (D-072 coefficient). Central strikers are more dangerous without the drift |
| Counter bot | D-039 thresholds re-derived. CENTRAL_SHARE 0.48 → 0.55, WIDE_SHARE 0.65 → 0.61, HIGH_PRESSURE 1.00 → 0.97; the others moved < 0.2 m |

**Why the drift went.** In 0.6.2, a striker with any defender within 3.5 m instantly re-targeted 14 m sideways, so no marker could stay with him.

| Measure | Free striker | Marked striker |
|---|---:|---:|
| Passes received | 7,633 | 8,684 (+14%) |
| Nearest defender at a reception | 8.2 m | 7.5 m |

That is 120 matches for passes received and 60 for the distance.

We tried two alternatives:
- **Half the drift (7 m):** marking still did nothing to the striker.
- **Marker ball-side as well as goal-side:** Red's goals rose from 154 to 172.

With no drift, marking cuts his receptions by 38% while team goals stay level. The fixed marker with a leash (D-077) is now what keeps marking from being overpowered, so the drift is no longer needed for that.

The marking test was rewritten from "his total chance quality falls" to "he receives ≥ 20% fewer passes and takes ≥ 5% fewer shots". The old measure assumed the drift ("he still receives, but in worse places").

## Realism (900 mirrored PASSIVE matches)
| Per match | 0.6.2 | **0.6.3** | Real (rough) |
|---|---:|---:|---|
| Goals | 2.62 | 2.68 | 2.5–2.9 |
| Shots | 26.2 | 24.0 | 22–28 |
| Chance quality per shot | 0.102 | 0.109 | ≈ 0.10 |
| Pass completion | 86.6% | 86.8% | 78–85% |
| Corners / fouls / penalties | 9.8 / 29.0 / 0.07 | 8.8 / 30.7 / 0.06 | 9–11 / 20–25 / 0.25–0.35 |
| Goals from set pieces | 32.7% | 27.6% (corner 20.2, free kick 5.6, penalty 1.8) | 25–35% |
| Goals from balls won in the opponent's defensive third | 20.9% | 21.3% | 20–30% |
| Shots by position (ST / W / CB / CM / FB) | 69.8 / 20.6 / 0 / 8.7 / 0.9% | 59.4 / 22.4 / 10.1 / 8.0 / 0% | ST ≈ 30–40% |
| Spacing (teammates < 1.5 m / 3+ on ball / defender on attacker) | 1.7 / 1.0 / 1.2% | 2.1 / 0.9 / 0.7% | rare |
| Restart laws | 0 / 39,610; 28 / 4,964 | 0 encroachments / 40,071; 18 attackers in box / 4,541 goal kicks | 0 |

Fouls (30.7) remain high, penalties (0.06) rare, and corners (8.8) slightly low.

## Single control vs PASSIVE defaults (1000 pairs)
| Control | 0.6.2 | **0.6.3** |
|---|---|---|
| Build-up S / D | 0.513 / 0.580 | 0.556 / 0.573 |
| Posture L / H | 0.555 / 0.576 | 0.618 / 0.515 |
| Focus L / C / R | 0.451 / 0.519 / 0.474 | 0.460 / 0.548 / 0.455 |
| Width N / W | 0.511 / 0.441 | 0.510 / 0.436 |
| After regain COUNTER | 0.585 | 0.557 |
| Mark striker / Target CB | 0.471 / 0.574 | 0.518 / 0.572 |

Every value is within 0.35–0.65. LOW (0.618) is closest to the edge.

## Squads, formations, side bias, bots (1000 pairs)
- **Squads:** all CIs include 0.5.
  - BALANCED vs POSSESSION 0.514;
  - BALANCED vs COUNTER 0.482;
  - POSSESSION vs COUNTER 0.492.
- **Formations:**
  - 4-3-3 vs 4-4-2 0.435;
  - 4-3-3 vs 4-2-3-1 0.456;
  - 4-4-2 vs 4-2-3-1 0.548.

  4-3-3 slipped back a little, from 0.455 / 0.475.
- **Side bias:** BLUE 0.489, 0.506 and 0.492 in three mirrors. In the COUNTER-squad mirror BLUE scores **0.537 [0.511, 0.563]**, which excludes 0.5. With four mirrors at 95%, one exclusion happens by chance about one time in five, so this is reported, not treated as a defect. Re-check at 0.7.0.
- **Bots (thresholds re-derived):**
  - COUNTER beats PASSIVE (0.545) and RANDOM (0.587); holdout averages 0.539 and 0.529;
  - REACTIVE is still the strongest: COUNTER vs REACTIVE 0.460, holdout 0.477.

## Man-marking (1000 pairs)
| Marking side BALANCED 4-3-3, PASSIVE | No marking | Marking a striker |
|---|---|---|
| vs PASSIVE 4-3-3 | 0.500 | 0.518 |
| vs PASSIVE 4-4-2 (#10 / #11) | 0.435 | 0.453 / 0.449 |
| vs PASSIVE 4-2-3-1 | 0.456 | 0.506 |
| vs COUNTER bot 4-3-3 | 0.453 | 0.464 |
| vs COUNTER bot 4-4-2 (#10 / #11) | 0.411 | 0.446 / 0.439 |
| vs COUNTER bot 4-2-3-1 | 0.424 | 0.455 |
| Owner's plan (POSSESSION 4-2-3-1, SHORT/HIGH/CENTRE) vs COUNTER bot 4-4-2 | 0.332 | 0.323 |

## Strategic depth (payoff matrices, 200 pairs per cell)
- **Build-up × posture × after-regain:** DIRECT-MID-COUNTER is weakly dominant (minimum 0.50, mean 0.600, 100% weight). Next are DIRECT-LOW-SECURE and DIRECT-LOW-COUNTER (minimum 0.45). DIRECT is in every top plan.
- **Focus × width:** CENTER-NARROW is weakly dominant (minimum 0.50, mean 0.603).
- Neither is addressed by this stage. Crosses (Stage 3), risk and stamina (Stage 4) and the gate (Stage 5) are next.

## Tests and checks
- `cd backend && ./gradlew build`: 50 JUnit tests pass. New: `SetPieceRulesTest.betterHeadersWinMoreSetPieceDuels`. Rewritten: `TacticalBehaviourTest.markingTheStrikerCutsThePassesAndShotsHeGets`. `Week1PortTest` compares the six Week 1 attributes.
- `npm run typecheck -w apps/web` and `npm run lint` are clean. `heading` is added to `OutfieldAttributes` in the contracts.
- Determinism: `npm run match -- --seed 42 --trace 40` gives identical output on two runs (FULL TIME 0:2).

## Reproduce
```bash
for s in side-bias squads formations sweep marking scales policies policies-holdout; do npm run lab -- $s --pairs 1000 --out reports/week4/balance-0.6.3; done
npm run lab -- matrix --pairs 200 --out reports/week4/balance-0.6.3
npm run lab -- matrix-focus --pairs 200 --out reports/week4/balance-0.6.3
npm run lab -- realism --pairs 300 --out reports/week4/balance-0.6.3
```
