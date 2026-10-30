# Week 4, iteration 8: `balance-0.7.0` candidate, combination gate FAILED

**Engine** `0.7.0-zone-v0`, **balance** `balance-0.7.0-unvalidated` (candidate, not signed off). Date 2026-10-29. Stages 4, 4b and 5 of the plan approved on 2026-10-29. The owner chose a blocking gate. It failed, so there is no 0.7.0 sign-off and nothing is committed. This report gives the closest result, which constraint binds, and the options, for an owner decision.

Results are in `reports/week4/balance-0.7.0/` (`tune/`, `gate/`) and `reports/week4/balance-0.6.5/` (Stage 4 mechanics before the search). This is bot evidence, not human playtesting.

## Bottom line
- **The mechanics work as rules.**
  - Pass completion is 82.5%, inside 78–85%, and fouls are 24.9.
  - Restarts carried across rounds obey the restart laws: 0 / 37,059 encroachments and 0 / 5,362 attackers in the box at goal kicks.
  - All 52 JUnit tests pass.
- **The balance does not.** DIRECT-MID-COUNTER is weakly dominant at full size, with a worst matchup of 0.56 on both tuning and holdout seeds. That is worse than the committed 0.6.4 (0.50).
- **The search did not find a real improvement.** Inside the search it used 30 pairs per matrix cell. At that size one cell's 95% interval is roughly ±0.06, too wide to judge a 0.45 threshold. The search "passed" the gate on noise; the full 200-pair run shows it did not.
- **The binding constraint is After regain: COUNTER.**
  - As a single control it scores 0.711 against PASSIVE defaults, outside 0.35–0.65.
  - It is in the dominant plan of every matrix since 0.6.0.

## Gate result (`npm run lab -- gate --pairs 200`)
| Check | Result | Pass |
|---|---|---|
| Plan matrix, tuning seeds | best worst-matchup 0.560 (D-M-BB-C); equilibrium 1 plan at 100% | no |
| Plan matrix, holdout seeds | 0.559 (D-M-BB-C); 1 plan at 100% | no |
| Focus matrix, tuning seeds | 0.491 (M-M-RN-S); 3 plans, largest 66.7% | no |
| Focus matrix, holdout seeds | 0.500 (M-M-LN-S); 1 plan at 100% | no |
| Single controls within 0.35–0.65 | 0.355 – 0.711 | no |
| Goals 2.5–2.9 | 2.90 | no (edge) |
| Shots 22–28 | 28.4 | no |
| Pass completion 78–85% | 82.5% | yes |

| Single control vs PASSIVE defaults (1000 pairs) | 0.6.4 | 0.7.0 candidate |
|---|---:|---:|
| Build-up S / D | 0.542 / 0.564 | 0.633 / 0.584 |
| Posture L / H | 0.613 / 0.500 | 0.504 / 0.355 |
| Focus L / C / R | 0.503 / 0.517 / 0.492 | 0.514 / 0.581 / 0.505 |
| Width N / W | 0.504 / 0.458 | 0.516 / 0.394 |
| After regain COUNTER | 0.607 | **0.711** |
| Mark striker / Target CB | 0.498 / 0.550 | 0.539 / 0.577 |

Stamina and the bypass delay did what they were meant to: HIGH press now costs something (0.500 → 0.355). The cost also falls on a WIDE block (0.458 → 0.394). COUNTER gained, because a tired press that has been bypassed is exactly what a counter attacks.

## The search (`lab tune`, 2 passes, 68 evaluations, 78 min)
- Objective: single-control sweep Σ(s − 0.5)², plus 10 × each matrix's gate penalty, plus realism.
- Inputs: tuning seeds only; 200 pairs per sweep control and 30 per matrix cell.
- Accepted moves:
  - `counterProgressBoost` 0.23 → 0.43;
  - `secureSafetyBoost` 0.8 → 0.2;
  - `runnerLineOffsetShort` −900 → −300;
  - `widthWide` 0.95 → 0.8;
  - `targetDefender` 0.35 → 0.425.
- **Not adopted:** `widthWide` 0.8 equals `widthBalanced`, so a WIDE block would be the same order as BALANCED. `runnerLineOffsetShort` −300 puts SHORT runners higher than MIXED (−400), which inverts the documented meaning. Neither changed the gate penalty. D-084 now records that such a result is not adopted.
- The candidate keeps only the first two moves. Those were the moves the search credited with passing the gate, and at full size they did not.

## Options for the owner
1. **Measure, then price the counter (recommended).** COUNTER pushes full-backs and CM/DM 25 m forward for 12 s. Nothing yet shows what a failed counter costs.
   - First measure it: goals conceded within 30 s of losing the ball inside a COUNTER regain window vs a SECURE one.
   - If a failed counter is nearly free, propose a mechanic, entered as PROPOSED. For example, players committed forward by COUNTER react `transitionDelaySeconds` late when the ball is lost again, the same rule a bypassed presser now follows (D-083).
   - This prices risk without an `A > B` bonus.
2. **Re-run the search at honest sample sizes.**
   - At 150+ pairs per matrix cell, each evaluation takes about 6 min, so 2 passes take 6–8 hours, for example overnight.
   - The tooling is ready. The outcome is uncertain: the 0.6.5 starting point is already 0.5+ for DIRECT + COUNTER, and no knob showed a clear direction.
3. **Change the gate.** The owner chose a blocking gate. Only the owner can relax it, for example by signing off 0.7.0 with DIRECT + COUNTER dominance as a known issue, as Weeks 1–3 did.

Option 1 and then option 2 can be combined: add the mechanic, then search at full size.

## What is in the working tree (uncommitted)
- **Stage 4 (D-083):** pass risk coefficients, the bypassed-presser delay, stamina costs and foul rates.
- **Stage 4b (D-083):** `PendingRestart` in `MatchState`, `Sim.cutShort` / `resumeRestart`, and the round-end exemptions removed from `SetPieceRulesTest`, `BroadcastTrackTest` and `Realism`.
- **Stage 5 (D-084):** `Configs`, `Tuner`, `BalanceGate`, `PayoffMatrix.Gate`, the `gate` and `tune` suites, and `Realism.quick`.
- **Not done, because they are conditional on sign-off:**
  - Counter bot thresholds re-derived (`scales`) for 0.7.0;
  - the full validation batch at 1000 pairs;
  - the D-032 note and calibration snapshot.

## Tests and checks
- `cd backend && ./gradlew build`: BUILD SUCCESSFUL, 52 JUnit tests, 0 failures.
- `npm run lab -- gate --pairs 200 --out reports/week4/balance-0.7.0` exited non-zero (FAIL), 12 min 43 s.
- `npm run lab -- tune` (2 passes, 30 pairs per cell) ran for 4,690 s; its log is in `reports/week4/balance-0.7.0/tune/summary.md`.
