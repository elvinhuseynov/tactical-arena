# Suite `gate`

engine `0.8.0-zone-v0`, balance `balance-0.8.1-unvalidated`, config hash `fad7f4723b2b8efa`, 200 pairs per matchup, base seed 1.

200 pairs per matrix cell; sweep 1000 pairs; realism 300 matches per squad. **FAIL**

| Check | Result | Pass |
|---|---|---|
| Plan matrix, tuning seeds | FAIL: best worst-matchup 0.511 (D-M-BB-C, needs ≤ 0.45), equilibrium support 1 (needs ≥ 3), largest weight 100.0% (needs ≤ 50%) | **no** |
| Focus matrix, tuning seeds | FAIL: best worst-matchup 0.514 (M-M-RN-S, needs ≤ 0.45), equilibrium support 1 (needs ≥ 3), largest weight 100.0% (needs ≤ 50%) | **no** |
| Plan matrix, holdout seeds | FAIL: best worst-matchup 0.490 (D-M-BB-C, needs ≤ 0.45), equilibrium support 3 (needs ≥ 3), largest weight 80.2% (needs ≤ 50%) | **no** |
| Focus matrix, holdout seeds | FAIL: best worst-matchup 0.516 (M-M-RN-S, needs ≤ 0.45), equilibrium support 1 (needs ≥ 3), largest weight 100.0% (needs ≤ 50%) | **no** |
| Single controls within 0.35–0.65 | 0.340 – 0.638 | **no** |
| Goals 2.5–2.9 | 2.68 | yes |
| Shots 22–28 | 25.3 | yes |
| Pass completion 78–85% | 84.6% | yes |

## Single controls

| Control | Points share |
|---|---:|
| buildUp=SHORT | 0.581 |
| buildUp=DIRECT | 0.638 |
| defensivePosture=LOW | 0.521 |
| defensivePosture=HIGH | 0.349 |
| attackFocus=LEFT | 0.511 |
| attackFocus=CENTER | 0.596 |
| attackFocus=RIGHT | 0.503 |
| defensiveWidth=NARROW | 0.550 |
| defensiveWidth=WIDE | 0.340 |
| afterRegain=COUNTER | 0.634 |
| targetedOrder=MARK_STRIKER | 0.582 |
| targetedOrder=TARGET_CB | 0.580 |
