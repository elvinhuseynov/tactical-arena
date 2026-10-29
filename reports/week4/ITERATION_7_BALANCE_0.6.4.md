# Week 4, iteration 7: `balance-0.6.4`: open-play crosses and cut-backs

**Engine** `0.6.4-zone-v0`, **balance** `balance-0.6.4-unvalidated`. Date 2026-10-29. Stage 3 of the plan approved on 2026-10-29: spread the chances out, so that attacking and defending wide matter.

Results are in `reports/week4/balance-0.6.4/`. Paired, side-swapped seeds were used throughout:
- 1000 pairs per matchup;
- 200 per matrix cell;
- 300 realism matches per squad.

This is bot evidence, not human playtesting.

## Bottom line
- **Wide play now goes somewhere.** There are 9.7 open-play crosses a match; 21% are won in the air. Headers are 9.9% of open-play shots (mean chance quality 0.094).
- **The focus × width matrix has real counterplay.**
  - In 0.6.3 CENTER-NARROW was weakly dominant.
  - Now every focus plan's worst matchup is ≤ 0.49.
  - The equilibrium mixes five plans, including LEFT- and RIGHT-focus ones.
  - Single-control LEFT / RIGHT focus moved from 0.460 / 0.455 to 0.503 / 0.492.
- **4-3-3 vs 4-4-2 is level** (0.490); it was 0.435.
- **Not fixed:**
  - DIRECT-MID-COUNTER is still weakly dominant in the plan matrix (minimum 0.50).
  - A WIDE block is never an answer: the four WIDE plans have the lowest minimums (0.32–0.36).
  - Strikers still take 59.7% of shots.
  - Cut-backs are rare (0.2 a match).

## Diagnosis (scratch harness, not kept)
In 60 mirrored 0.6.3 matches, a winger with the ball wide in the final third (1,635 decisions):
- carried it *backwards* (CARRY_RETAIN) 58% of the time;
- passed inside to a CM 22% of the time;
- played to the striker ~6% of the time.

Strikers in the final third passed out to a winger 51% of the time. Wide possession circulated and came back. No option from wide threatened the box, so wide attacks and wide defending were worth little.

## What changed (DECISIONS.md D-082)
| Rule | How |
|---|---|
| Open-play cross | From wide of the box at `Crossing.minRelX` (final third) or deeper, a cross to the near post, the penalty spot or the far post. It is attacked by the onside teammate who gets there first (runs start when the ball is struck; offside is judged at the cross) |
| Delivery and duel | Accuracy is a logistic over passing, pressure and length. The target then duels the defender who gets there first: heading gap plus the arrival gap, as at corners (D-059). A won duel is a header; a lost one is a second ball at the edge of the box that neither duellist can reach; an inaccurate cross goes to the defence |
| Header quality | Pressure and blockers are at least the set-piece box assumptions. `SetPieces.headerPenalty` 0.8 → 1.2. Without this, open-play headers averaged 0.30 chance quality against ≈ 0.10 in real football |
| Cut-back | From `cutBackMinRelX` or deeper, wide of the centre, a ground pass back to a teammate arriving behind the holder near the box. Only defenders level or in front press him, because the rest have been dragged toward their goal line. He shoots first time |
| Second balls | At set pieces and crosses, the two players who just went up for the header cannot also run onto the second ball in the same instant. This had let one player cover two collect windows in zero time |
| Retune (D-072 coefficients) | `Shooting.bias` 2.1 → 2.05. Counter thresholds re-derived (D-039); every change ≤ 0.35 m / 0.01 |
| Explanations | Events carry `accuracy` and `headerWinProbability` (public, computed only from positions and ratings). The match text says "cut-back" and "heads at goal" |

Volume was tuned on mirrored PASSIVE realism only:
- `choiceBias` 1.2 gives 9.7 crosses a match;
- cut-backs are bounded by how rarely a holder reaches the byline, about three times a match.

## Realism (900 mirrored PASSIVE matches)
| Per match | 0.6.3 | **0.6.4** | Real (rough) |
|---|---:|---:|---|
| Goals | 2.68 | 2.80 | 2.5–2.9 |
| Shots | 24.0 | 25.1 | 22–28 |
| Chance quality per shot | 0.109 | 0.109 | ≈ 0.10 |
| Average shot distance (m) | 19.6 | 18.6 | 16–18 |
| Pass completion | 86.8% | 86.1% | 78–85% |
| Open-play crosses (won in the air) | — | 9.7 (21%) | ≈ 30–40 (≈ 20–25%) |
| Headers among open-play shots | — | 9.9% (chance quality 0.094) | ≈ 15–25% (≈ 0.10) |
| Cut-backs | — | 0.2 | — |
| Corners / fouls / penalties | 8.8 / 30.7 / 0.06 | 8.9 / 29.7 / 0.05 | 9–11 / 20–25 / 0.25–0.35 |
| Goals from set pieces | 27.6% | 18.8% (corner 13.2, free kick 4.2, penalty 1.4) | 25–35% |
| Goals from balls won in the opponent's defensive third | 21.3% | 28.9% | 20–30% |
| Shots by position (ST / W / CB / CM / FB) | 59.4 / 22.4 / 10.1 / 8.0 / 0% | 59.7 / 22.6 / 9.7 / 8.0 / 0% | ST ≈ 30–40% |
| Restart laws | 0 / 40,071; 18 / 4,541 | 0 encroachments / 39,339; 35 attackers in box / 5,023 goal kicks | 0 |

Set-piece goals are now below the reference range. The higher header penalty also applies at corners (13.2% of goals is about right for corners alone), and penalties remain rare.

## Single control vs PASSIVE defaults (1000 pairs)
| Control | 0.6.3 | **0.6.4** |
|---|---|---|
| Build-up S / D | 0.556 / 0.573 | 0.542 / 0.564 |
| Posture L / H | 0.618 / 0.515 | 0.613 / 0.500 |
| Focus L / C / R | 0.460 / 0.548 / 0.455 | 0.503 / 0.517 / 0.492 |
| Width N / W | 0.510 / 0.436 | 0.504 / 0.458 |
| After regain COUNTER | 0.557 | 0.607 |
| Mark striker / Target CB | 0.518 / 0.572 | 0.498 / 0.550 |

Every value is within 0.35–0.65.

## Squads, formations, side bias, bots (1000 pairs)
- **Squads:** all CIs include 0.5.
  - BALANCED vs POSSESSION 0.489;
  - BALANCED vs COUNTER 0.496;
  - POSSESSION vs COUNTER 0.515.
- **Formations:**
  - 4-3-3 vs 4-4-2 **0.490** (CI includes 0.5);
  - 4-3-3 vs 4-2-3-1 0.442;
  - 4-4-2 vs 4-2-3-1 0.480.
- **Side bias:** none. BLUE 0.479–0.523, and all CIs include 0.5. The 0.6.3 COUNTER-mirror flag (0.537) did not recur: 0.523 [0.497, 0.549].
- **Bots (thresholds re-derived):**
  - COUNTER beats PASSIVE (0.537) and RANDOM (0.561); holdout averages 0.526 and 0.543;
  - REACTIVE is still the strongest: COUNTER vs REACTIVE 0.407, holdout 0.443.

## Man-marking (1000 pairs)
Marking a striker moves points share by −0.01 to +0.05 against no marking. The owner's plan against the Counter bot: 0.327 without marking, 0.328 with it.

## Strategic depth (payoff matrices, 200 pairs per cell)
- **Build-up × posture × after-regain:**
  - DIRECT-MID-COUNTER: minimum 0.50, mean 0.631.
  - DIRECT-HIGH-COUNTER: minimum 0.49.
  - DIRECT-HIGH-SECURE: minimum 0.46.
  - Equilibrium: DIRECT-HIGH-COUNTER 72%, DIRECT-MID-COUNTER 22.5%, MIXED-MID-COUNTER 5.5%.
  - DIRECT plus COUNTER is still the core of every strong plan; Stage 4 (risk and stamina) targets it.
- **Focus × width:**
  - No plan is weakly dominant. The best minimums are 0.49 (RIGHT-NARROW, BALANCED-NARROW).
  - Equilibrium: BALANCED-BALANCED 42%, RIGHT-NARROW 23%, BALANCED-NARROW 22%, CENTER-NARROW 8%, LEFT-NARROW 5%.
  - Not yet at the Stage 5 gate, which needs every minimum ≤ 0.45. A WIDE block remains dominated.

## Known issues, not fixed
- DIRECT + COUNTER dominance (Stage 4).
- A WIDE block is dominated.
- Strikers take 59.7% of shots.
- Cut-backs are rare: wingers' attacking-half carries head diagonally toward goal (D-033), so they seldom reach the byline.
- Set-piece goals are 18.8% of goals; penalties are rare (0.05) and fouls high (29.7).
- Attackers caught in the box at goal kicks: 35 of 5,023.
- A restart cut short by the end of a round is taken where the taker stands (Stage 4b).

## Tests and checks
- `cd backend && ./gradlew build`: 51 JUnit tests pass. New: `CrossingTest`, which checks that every open-play cross shows its accuracy and duel, and that a won cross is followed at once by a header from its target. The public-evidence whitelist gains `accuracy` and `headerWinProbability`.
- `npm run typecheck -w apps/web`, `npm run lint` and `npm run test:web` (14 tests) are clean.
- Determinism: `npm run match -- --seed 42 --trace 40` gives identical output on two runs.

## Reproduce
```bash
for s in side-bias squads formations sweep marking scales policies policies-holdout; do npm run lab -- $s --pairs 1000 --out reports/week4/balance-0.6.4; done
npm run lab -- matrix --pairs 200 --out reports/week4/balance-0.6.4
npm run lab -- matrix-focus --pairs 200 --out reports/week4/balance-0.6.4
npm run lab -- realism --pairs 300 --out reports/week4/balance-0.6.4   # incl. crosses, cut-backs, headers
```
