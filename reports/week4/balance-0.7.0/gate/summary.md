# Suite `gate`

engine `0.7.0-zone-v0`, balance `balance-0.7.0-unvalidated`, config hash `fa97d7f2a4cec575`, 200 pairs per matchup, base seed 1.

200 pairs per matrix cell; sweep 1000 pairs; realism 300 matches per squad. **FAIL**

| Check | Result | Pass |
|---|---|---|
| Plan matrix, tuning seeds | FAIL: best worst-matchup 0.560 (D-M-BB-C, needs ≤ 0.45), equilibrium support 1 (needs ≥ 3), largest weight 100.0% (needs ≤ 50%) | **no** |
| Focus matrix, tuning seeds | FAIL: best worst-matchup 0.491 (M-M-RN-S, needs ≤ 0.45), equilibrium support 3 (needs ≥ 3), largest weight 66.7% (needs ≤ 50%) | **no** |
| Plan matrix, holdout seeds | FAIL: best worst-matchup 0.559 (D-M-BB-C, needs ≤ 0.45), equilibrium support 1 (needs ≥ 3), largest weight 100.0% (needs ≤ 50%) | **no** |
| Focus matrix, holdout seeds | FAIL: best worst-matchup 0.500 (M-M-LN-S, needs ≤ 0.45), equilibrium support 1 (needs ≥ 3), largest weight 100.0% (needs ≤ 50%) | **no** |
| Single controls within 0.35–0.65 | 0.355 – 0.711 | **no** |
| Goals 2.5–2.9 | 2.90 | **no** |
| Shots 22–28 | 28.4 | **no** |
| Pass completion 78–85% | 82.5% | yes |

## Single controls

| Control | Points share |
|---|---:|
| buildUp=SHORT | 0.633 |
| buildUp=DIRECT | 0.584 |
| defensivePosture=LOW | 0.504 |
| defensivePosture=HIGH | 0.355 |
| attackFocus=LEFT | 0.514 |
| attackFocus=CENTER | 0.581 |
| attackFocus=RIGHT | 0.505 |
| defensiveWidth=NARROW | 0.516 |
| defensiveWidth=WIDE | 0.394 |
| afterRegain=COUNTER | 0.711 |
| targetedOrder=MARK_STRIKER | 0.539 |
| targetedOrder=TARGET_CB | 0.577 |
