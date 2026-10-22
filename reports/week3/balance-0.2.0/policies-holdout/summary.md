# Suite `policies-holdout`

engine `0.2.0-zone-v0`, balance `balance-0.2.0-unvalidated`, config hash `ac2d954c0e1fb24a`, 300 pairs per matchup, base seed 1000001.

Intervals are 95% normal-approximation CIs over **pairs** (each seed played twice with sides swapped).

| Matchup (A vs B) | Pairs | A W/D/L | A points share | A goal diff/game | BLUE points share | Goals/game | Shots/game | Pass % | Offsides/game |
|---|---:|---|---|---|---|---:|---:|---:|---:|
| RANDOM/POSSESSION/4-2-3-1 vs PASSIVE/COUNTER/4-4-2 | 300 | 33/55/512 | 0.101 [0.077, 0.125] **≠0.5** | -2.923 [-3.162, -2.685] | 0.508 [0.490, 0.525] | 4.13 | 22.3 | 77.9 | 3.52 |
| RANDOM/COUNTER/4-4-2 vs PASSIVE/POSSESSION/4-2-3-1 | 300 | 24/31/545 | 0.066 [0.045, 0.087] **≠0.5** | -3.857 [-4.120, -3.593] | 0.504 [0.490, 0.518] | 5.01 | 29.8 | 75.5 | 4.79 |
| REACTIVE/POSSESSION/4-2-3-1 vs PASSIVE/COUNTER/4-4-2 | 300 | 52/135/413 | 0.199 [0.172, 0.226] **≠0.5** | -1.242 [-1.400, -1.083] | 0.463 [0.439, 0.486] **≠0.5** | 4.30 | 24.7 | 73.9 | 8.52 |
| REACTIVE/COUNTER/4-4-2 vs PASSIVE/POSSESSION/4-2-3-1 | 300 | 16/85/499 | 0.098 [0.079, 0.116] **≠0.5** | -2.823 [-3.059, -2.588] | 0.494 [0.476, 0.512] | 5.18 | 30.1 | 72.7 | 9.04 |
| COUNTER/POSSESSION/4-2-3-1 vs PASSIVE/COUNTER/4-4-2 | 300 | 12/17/571 | 0.034 [0.022, 0.047] **≠0.5** | -4.193 [-4.411, -3.976] | 0.499 [0.486, 0.512] | 5.73 | 31.1 | 80.7 | 2.03 |
| COUNTER/COUNTER/4-4-2 vs PASSIVE/POSSESSION/4-2-3-1 | 300 | 1/8/591 | 0.008 [0.003, 0.014] **≠0.5** | -4.817 [-5.018, -4.615] | 0.498 [0.493, 0.504] | 5.59 | 39.1 | 79.4 | 1.06 |
| REACTIVE/POSSESSION/4-2-3-1 vs RANDOM/COUNTER/4-4-2 | 300 | 358/119/123 | 0.696 [0.657, 0.734] **≠0.5** | 1.488 [1.237, 1.739] | 0.506 [0.481, 0.530] | 7.55 | 32.1 | 75.2 | 8.64 |
| REACTIVE/COUNTER/4-4-2 vs RANDOM/POSSESSION/4-2-3-1 | 300 | 424/101/75 | 0.791 [0.759, 0.823] **≠0.5** | 1.907 [1.681, 2.132] | 0.486 [0.463, 0.509] | 5.95 | 27.1 | 76.1 | 8.35 |
| COUNTER/POSSESSION/4-2-3-1 vs RANDOM/COUNTER/4-4-2 | 300 | 189/70/341 | 0.373 [0.332, 0.415] **≠0.5** | -1.063 [-1.347, -0.780] | 0.503 [0.474, 0.533] | 6.04 | 27.4 | 78.7 | 4.49 |
| COUNTER/COUNTER/4-4-2 vs RANDOM/POSSESSION/4-2-3-1 | 300 | 318/108/174 | 0.620 [0.581, 0.659] **≠0.5** | 0.808 [0.546, 1.071] | 0.483 [0.453, 0.513] | 4.77 | 24.1 | 78.5 | 3.54 |
| COUNTER/POSSESSION/4-2-3-1 vs REACTIVE/COUNTER/4-4-2 | 300 | 44/75/481 | 0.136 [0.111, 0.161] **≠0.5** | -2.590 [-2.796, -2.384] | 0.516 [0.494, 0.538] | 7.34 | 33.8 | 78.3 | 4.89 |
| COUNTER/COUNTER/4-4-2 vs REACTIVE/POSSESSION/4-2-3-1 | 300 | 134/116/350 | 0.320 [0.286, 0.354] **≠0.5** | -1.280 [-1.470, -1.090] | 0.512 [0.480, 0.544] | 7.15 | 35.7 | 78.2 | 1.98 |

## Strategy distribution (rounds in force, all games)

- **COUNTER**: {afterRegain=COUNTER=401, afterRegain=SECURE=35599, attackFocus=BALANCED=31318, attackFocus=LEFT=2631, attackFocus=RIGHT=2051, buildUp=DIRECT=22512, buildUp=MIXED=5121, buildUp=SHORT=8367, defensivePosture=HIGH=111, defensivePosture=LOW=27049, defensivePosture=MID=8840, defensiveWidth=BALANCED=6649, defensiveWidth=NARROW=26591, defensiveWidth=WIDE=2760, formation=4-2-3-1=18000, formation=4-4-2=18000, targetedOrder=MARK_PLAYER=28713, targetedOrder=TARGET_DEFENDER=7287}
- **PASSIVE**: {afterRegain=SECURE=36000, attackFocus=BALANCED=36000, buildUp=MIXED=36000, defensivePosture=MID=36000, defensiveWidth=BALANCED=36000, formation=4-2-3-1=18000, formation=4-4-2=18000, targetedOrder=NONE=36000}
- **RANDOM**: {afterRegain=COUNTER=17676, afterRegain=SECURE=18324, attackFocus=BALANCED=8616, attackFocus=CENTER=9124, attackFocus=LEFT=9412, attackFocus=RIGHT=8848, buildUp=DIRECT=11656, buildUp=MIXED=12048, buildUp=SHORT=12296, defensivePosture=HIGH=11916, defensivePosture=LOW=12592, defensivePosture=MID=11492, defensiveWidth=BALANCED=12156, defensiveWidth=NARROW=11920, defensiveWidth=WIDE=11924, formation=4-2-3-1=11896, formation=4-3-3=12200, formation=4-4-2=11904, targetedOrder=MARK_PLAYER=9052, targetedOrder=NONE=17836, targetedOrder=TARGET_DEFENDER=9112}
- **REACTIVE**: {afterRegain=COUNTER=16938, afterRegain=SECURE=19062, attackFocus=BALANCED=36000, buildUp=DIRECT=17833, buildUp=MIXED=18167, defensivePosture=HIGH=16938, defensivePosture=LOW=12461, defensivePosture=MID=6601, defensiveWidth=BALANCED=23081, defensiveWidth=NARROW=12919, formation=4-2-3-1=18000, formation=4-4-2=18000, targetedOrder=NONE=36000}
