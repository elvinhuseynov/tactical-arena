# Suite `d086`

engine `0.7.2-zone-v0`, balance `balance-0.7.2-unvalidated`, config hash `f00b8fed782f9ced`, 100 pairs per matchup, base seed 1.

8 variants on the same seeds. Baseline switches D-085 to D-088 off, which reproduces balance-0.7.0 exactly. 100 pairs for traces, matrices and attribute tests, 50 for each Counter-vs-Secure pairing, 300 matches for realism. Fixed plans, never bots.

| Measure | Baseline | P1 recovery | P2 exposure | P3 regain orders | P1+P2+P3 | Overload | Overload+P1 | All |
|---|---|---|---|---|---|---|---|---|
| Goals / shots / pass completion (mirrored defaults) | 2.88 / 28.3 / 82.6% | 2.89 / 27.9 / 82.5% | 2.64 / 28.0 / 83.9% | 2.66 / 25.1 / 84.6% | 2.50 / 24.5 / 85.4% | 3.76 / 30.4 / 83.9% | 3.82 / 29.7 / 84.0% | 3.39 / 26.6 / 86.2% |
| Turnovers per team per match (traced D-M / M-M plans) | 136.0 | 137.8 | 130.8 | 134.1 | 129.3 | 127.9 | 129.4 | 121.5 |
| Balls won back by quarter, own goal → theirs | 13 / 54 / 29 / 4% | 13 / 54 / 29 / 4% | 13 / 55 / 28 / 4% | 12 / 54 / 30 / 4% | 11 / 55 / 30 / 4% | 17 / 51 / 27 / 5% | 16 / 51 / 27 / 5% | 14 / 52 / 28 / 5% |
| xG conceded per 100 losses, quarter 2: failed counter / ordinary | 0.98 / 1.03 | 0.93 / 1.07 | 1.05 / 1.13 | 1.14 / 1.05 | 1.17 / 1.15 | 1.40 / 1.57 | 1.34 / 1.64 | 1.61 / 1.55 |
| xG conceded per 100 losses, quarter 3: failed counter / ordinary | 0.99 / 0.73 | 0.95 / 0.67 | 1.00 / 0.70 | 0.93 / 0.66 | 0.95 / 0.59 | 1.08 / 0.88 | 1.07 / 0.81 | 0.92 / 0.67 |
| Failed counters: exposed (< 8 goal-side) / median s to recover / not recovered in 30 s | 64% / 9 / 14% | 64% / 9 / 14% | 63% / 9 / 15% | 57% / 9 / 15% | 56% / 9 / 16% | 61% / 10 / 15% | 61% / 9 / 14% | 53% / 9 / 16% |
| Secure's losses within 12 s of winning the ball: in own deepest quarter / xG per 100 | 2.4% / 1.63 | 2.2% / 1.60 | 2.4% / 1.76 | 2.4% / 1.58 | 2.4% / 1.61 | 3.2% / 1.69 | 3.2% / 1.72 | 3.1% / 1.69 |
| Counter vs Secure (108 configurations): mean / Counter better / Secure better | 0.599 / 61 / 0 | 0.604 / 64 / 0 | 0.624 / 71 / 0 | 0.555 / 33 / 0 | 0.565 / 34 / 0 | 0.618 / 74 / 0 | 0.610 / 65 / 0 | 0.568 / 42 / 1 |
| Build-up × block × regain matrix: best worst-matchup / equilibrium plans / largest weight | 0.553 (D-M-BB-C) / 1 / 100% | 0.508 (D-M-BB-C) / 1 / 100% | 0.545 (D-M-BB-C) / 1 / 100% | 0.488 (D-M-BB-C) / 3 / 71% | 0.483 (D-M-BB-C) / 3 / 79% | 0.513 (D-M-BB-C) / 1 / 100% | 0.508 (D-M-BB-C) / 1 / 100% | 0.508 (D-M-BB-C) / 1 / 100% |
| Focus × width matrix: best worst-matchup / equilibrium plans / largest weight | 0.498 (M-M-RN-S) / 3 / 70% | 0.515 (M-M-RN-S) / 1 / 100% | 0.525 (M-M-RN-S) / 1 / 100% | 0.505 (M-M-BN-S) / 1 / 100% | 0.498 (M-M-RN-S) / 3 / 69% | 0.488 (M-M-RN-S) / 3 / 46% | 0.488 (M-M-BN-S) / 3 / 61% | 0.493 (M-M-LN-S) / 4 / 47% |
| +10 pace / +10 passing for one side, both on D-M-BB-C | 0.585 [0.528, 0.642] / 0.515 [0.451, 0.579] | 0.605 [0.540, 0.670] / 0.545 [0.481, 0.609] | 0.598 [0.533, 0.662] / 0.555 [0.493, 0.617] | 0.565 [0.504, 0.626] / 0.515 [0.454, 0.576] | 0.525 [0.459, 0.591] / 0.525 [0.462, 0.588] | 0.558 [0.489, 0.626] / 0.563 [0.502, 0.623] | 0.625 [0.560, 0.690] / 0.538 [0.475, 0.600] | 0.660 [0.603, 0.717] / 0.588 [0.525, 0.650] |
| +10 pace / +10 passing for one side, both on M-M-BB-S | 0.615 [0.554, 0.676] / 0.540 [0.474, 0.606] | 0.578 [0.511, 0.644] / 0.560 [0.503, 0.617] | 0.635 [0.578, 0.692] / 0.525 [0.462, 0.588] | 0.585 [0.522, 0.648] / 0.583 [0.523, 0.642] | 0.545 [0.487, 0.603] / 0.525 [0.466, 0.584] | 0.663 [0.608, 0.717] / 0.605 [0.546, 0.664] | 0.663 [0.608, 0.717] / 0.548 [0.487, 0.608] | 0.630 [0.569, 0.691] / 0.613 [0.554, 0.671] |
