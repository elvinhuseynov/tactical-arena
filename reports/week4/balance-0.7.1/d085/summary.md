# Suite `d085`

engine `0.7.1-zone-v0`, balance `balance-0.7.1-unvalidated`, config hash `a9cc49488e60e348`, 100 pairs per matchup, base seed 1.

Four variants on the same seeds. Baseline switches D-085 off (chaseWeight 1, perPlayer 0, secureEscape 0), which reproduces balance-0.7.0 exactly. 100 pairs for traces, matrices and attribute tests, 50 for each Counter-vs-Secure pairing, 300 matches for realism. Fixed plans, never bots.

| Measure | Baseline | Overload only | Secure escape only | Both |
|---|---|---|---|---|
| Goals / shots / pass completion (mirrored defaults) | 2.88 / 28.3 / 82.6% | 3.76 / 30.4 / 83.9% | 2.71 / 26.4 / 83.2% | 3.64 / 28.7 / 84.3% |
| Turnovers per team per match (traced D-M / M-M plans) | 136.0 | 127.9 | 136.4 | 128.4 |
| Balls won back by quarter, own goal → theirs | 13 / 54 / 29 / 4% | 17 / 51 / 27 / 5% | 13 / 54 / 29 / 4% | 17 / 51 / 27 / 5% |
| xG conceded per 100 losses, quarter 2: failed counter / ordinary | 0.98 / 1.03 | 1.40 / 1.57 | 1.00 / 1.05 | 1.38 / 1.62 |
| xG conceded per 100 losses, quarter 3: failed counter / ordinary | 0.99 / 0.73 | 1.08 / 0.88 | 0.98 / 0.72 | 1.05 / 0.83 |
| Secure's losses within 12 s of winning the ball: in own deepest quarter / xG per 100 | 2.4% / 1.63 | 3.2% / 1.69 | 2.9% / 1.67 | 3.8% / 1.74 |
| Counter vs Secure (108 configurations): mean / Counter better / Secure better | 0.599 / 61 / 0 | 0.618 / 74 / 0 | 0.624 / 72 / 0 | 0.630 / 71 / 0 |
| Build-up × block × regain matrix: best worst-matchup / equilibrium plans / largest weight | 0.553 (D-M-BB-C) / 1 / 100% | 0.513 (D-M-BB-C) / 1 / 100% | 0.553 (D-M-BB-C) / 1 / 100% | 0.513 (D-M-BB-C) / 1 / 100% |
| Focus × width matrix: best worst-matchup / equilibrium plans / largest weight | 0.498 (M-M-RN-S) / 3 / 70% | 0.488 (M-M-RN-S) / 3 / 46% | 0.490 (M-M-RN-S) / 3 / 54% | 0.488 (M-M-CN-S) / 4 / 76% |
| +10 pace / +10 passing for one side, both on D-M-BB-C | 0.585 [0.528, 0.642] / 0.515 [0.451, 0.579] | 0.558 [0.489, 0.626] / 0.563 [0.502, 0.623] | 0.585 [0.528, 0.642] / 0.515 [0.451, 0.579] | 0.558 [0.489, 0.626] / 0.563 [0.502, 0.623] |
| +10 pace / +10 passing for one side, both on M-M-BB-S | 0.615 [0.554, 0.676] / 0.540 [0.474, 0.606] | 0.663 [0.608, 0.717] / 0.605 [0.546, 0.664] | 0.598 [0.530, 0.665] / 0.590 [0.539, 0.641] | 0.633 [0.573, 0.692] / 0.525 [0.465, 0.585] |
