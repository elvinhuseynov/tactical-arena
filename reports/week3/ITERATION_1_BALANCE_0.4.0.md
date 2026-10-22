# Week 3, iteration 1: `balance-0.4.0`

**Status:** superseded by [ITERATION_2_BALANCE_0.5.0.md](ITERATION_2_BALANCE_0.5.0.md). **Engine** `0.4.0-zone-v0`, **balance** `balance-0.4.0-unvalidated`. Date 2026-10-22.
**Scope (owner decision):** balance work only, no UI. Fix D1 with outlet mechanics and D2 by making SECURE change team shape. Address D3–D7.

Same method as [WEEK3_REPORT.md](WEEK3_REPORT.md): paired side-swapped seeds, the pair as the unit, 95% CIs; 1000 pairs per matchup and 200 per matrix cell. Results are in `reports/week3/balance-0.4.0/`.

## Bottom line

- **Solved:** side bias (D7), squad balance (D3), HIGH no longer dominant, SHORT now even with MIXED. Realism holds: 2.2 goals, ~25 shots, 83% pass completion and 3.6 offsides per mirrored match.
- **Holds up:** the observing bot (COUNTER) beats PASSIVE and RANDOM on tuning seeds **and in both holdout squad assignments** (it lost one in 0.3.0).
- **Not solved:** LOW is still dominated (D1), after-regain is still solved in COUNTER's favour (D2), formations are unequal (D4), and one-sided attacking focus never pays (D5).
- **Regression in strategic depth:** the 18-plan payoff matrix now has a pure equilibrium, **DIRECT-HIGH-COUNTER** (minimum 0.50 against every plan). The 0.3.0 "cycle" depended on one cell (0.54 ± ~0.05), so it was never robust.
- **Unifying diagnosis:** **65% of goals come from possessions won inside the opponent's defensive third** (200 mirrored matches). In real football that's closer to 20–25%. Any style that keeps the ball away from its own third (DIRECT, COUNTER after regain, not-LOW) therefore wins. LOW, DIRECT and after-regain look like three symptoms of this one distortion.

## Results

| Check | 0.3.0 | 0.4.0 |
|---|---|---|
| Mirrored BLUE points share (4 matchups) | 0.511 / **0.472** / 0.509 / 0.505 | 0.522 / 0.500 / 0.510 / 0.510 (all CIs include 0.5) |
| Squads: B vs P / B vs C / P vs C (A's share) | 0.471 / 0.537 / 0.560 | 0.486 / 0.508 / 0.517 (all CIs include 0.5) |
| Formations: 4-3-3 vs 4-4-2 / vs 4-2-3-1 / 4-4-2 vs 4-2-3-1 | 0.463 / 0.440 / 0.468 | 0.465 / 0.553 / 0.574 (4-4-2 > 4-3-3 > 4-2-3-1) |
| COUNTER vs PASSIVE (tuning / holdout ×2) | 0.611 / 0.781, 0.445 | **0.574 / 0.597, 0.650** |
| COUNTER vs RANDOM (tuning / holdout ×2) | 0.580 / 0.738, 0.517 | 0.617 / 0.558, 0.673 |
| COUNTER vs REACTIVE (tuning / holdout ×2) | 0.240 / 0.492, 0.253 | 0.427 / 0.470, 0.578 |
| REACTIVE vs PASSIVE (tuning / holdout ×2) | 0.513 / 0.479, 0.294 | 0.459 / 0.313, 0.372 |

### Single control vs PASSIVE defaults (points share)
| Control | 0.3.0 | 0.4.0 | Observable change in 0.4.0 |
|---|---|---|---|
| Build-up S / M / D | 0.39 / 0.50 / 0.71 | 0.52 / 0.50 / **0.71** | pass length 19.6 / 21.7 / 29.1 m; DIRECT shots for 20.0 vs 12.8 |
| Posture L / M / H | **0.05** / 0.50 / 0.58 | **0.04** / 0.50 / 0.49 | line 13.5 / 25.0 / 33.9 m; LOW shots against 26.4 |
| Focus L / C / R | 0.41 / 0.51 / 0.41 | 0.43 / 0.56 / 0.43 | left-lane share 0.38 / 0.20 / 0.18 |
| Width N / W | 0.49 / 0.50 | 0.49 / 0.50 | (unchanged, neutral) |
| After regain COUNTER | 0.69 | **0.69** | shots against 8.9 vs 12.8: counters keep the ball away from the own third |
| Mark striker / Target CB | 0.56 / 0.55 | 0.56 / 0.53 | marking still costs shape (shots against 12.8 → 15.8) |

### Payoff matrices (200 pairs per cell)
- **Build-up × posture × after-regain (18 plans):** pure equilibrium DIRECT-HIGH-COUNTER. All LOW plans have minima of 0.00–0.04. With SECURE, each plan's mean is always below the COUNTER version.
- **Focus × width (12 plans):** pure equilibrium CENTER-NARROW (minimum 0.50). LEFT/RIGHT focus never wins against any width (D5 confirmed as a real defect, not a missing interaction).

## What changed (all PROPOSED in DECISIONS.md)
| ID | Mechanic | Effect seen |
|---|---|---|
| D-050 | Seeded coin-toss kickoff (hash-based; Mulberry32's first output was correlated across nearby seeds) | Side bias gone |
| D-051 | After-regain shape: COUNTER commits FB/CM/DM +12.6 m; SECURE keeps rest defence | COUNTER still 0.69; its counters mostly avoid the costly own-third losses |
| D-052 | Outlets: striker holds ≥ 48 m, outlet balls to the furthest forward (duel), clear into touch → throw-in | LOW's outlet balls rose from ~5 to ~18 per game, but LOW still 0.04 |
| D-053 | Posture-dependent forward follow; zonal engagement of attackers in front | HIGH neutralised; receivers between the lines now engaged |
| D-054 | Location-aware loss cost in decisions | Small effect |
| D-055 | Squad modifiers rebalanced | Squads equal |
| D-056 | Late CM/AM runs into the box | Shots by strikers 89% → 84% (still high, D6 open) |
| D-057 | Runners may check a run that is ≤ 1 m offside | DIRECT again plays more through balls than SHORT; offsides 3.6 per mirrored match |

## What was tried for LOW and did not work
Each lever was measured with LOW vs a MID default over 80 paired seeds:

| Lever | LOW points share |
|---|---|
| Outlet striker + outlet ball | 0.03 |
| Clearances scored on progress | 0.04 |
| Posture-dependent forward follow | 0.03 |
| Shorter blocks | 0.06 |
| Zonal engagement | 0.05 |
| Loss cost | 0.03–0.05 |
| Transition delay 0 / 1 s | 0.07 |

The instrumentation shows why. Against LOW, the opponent completes 81% of passes into the final third (vs 76% against MID). LOW wins the ball in its own third about twice as often as MID, and loses about a third of those regains again almost immediately. Each loss there becomes a shot with ~0.17 chance quality within ~8 s.

## Decisions needed (proposed next iteration)
1. **Target the turnover-lethality model directly** (recommended). Goal: goals from own-third turnovers fall from 65% to about 25–35%, measured by the same script. Candidate mechanisms, each PROPOSED with a test:
   - defenders behind the ball recover without the reaction delay (only players ahead of the ball react late);
   - shots shortly after a turnover get a "set defence" check from the number of defenders between ball and goal;
   - add set pieces (corners and free kicks) so a realistic share of goals has another source.
2. **Or reduce the control set for playtests:** drop LOW and after-regain from the spike until 1 is done (fewer options, none dead).
3. **D4 formations and D6 striker share** are probably linked (two strikers = more shooting power); look at them after 1.

## Reproduce
```bash
cd backend
for s in side-bias squads formations policies policies-holdout sweep; do ./gradlew -q :lab:run --args="$s --pairs 1000 --out reports/week3/balance-0.4.0"; done
for s in matrix matrix-focus; do ./gradlew -q :lab:run --args="$s --pairs 200 --out reports/week3/balance-0.4.0"; done
```
