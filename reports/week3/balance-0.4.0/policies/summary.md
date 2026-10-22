# Suite `policies`

engine `0.4.0-zone-v0`, balance `balance-0.4.0-unvalidated`, config hash `342990986c52c8ee`, 1000 pairs per matchup, base seed 1.

Intervals are 95% normal-approximation CIs over **pairs** (each seed played twice with sides swapped).

| Matchup (A vs B) | Pairs | A W/D/L | A points share | A goal diff/game | BLUE points share | Goals/game | Shots/game | Pass % | Offsides/game |
|---|---:|---|---|---|---|---:|---:|---:|---:|
| PASSIVE/BALANCED/4-3-3 vs PASSIVE/BALANCED/4-3-3 | 1000 | 734/532/734 | 0.500 [0.500, 0.500] | 0.000 [0.000, 0.000] | 0.522 [0.495, 0.549] | 2.26 | 25.6 | 83.3 | 3.63 |
| RANDOM/BALANCED/4-3-3 vs PASSIVE/BALANCED/4-3-3 | 1000 | 369/554/1077 | 0.323 [0.305, 0.341] **≠0.5** | -0.696 [-0.766, -0.626] | 0.504 [0.488, 0.520] | 2.04 | 25.8 | 81.0 | 5.98 |
| REACTIVE/BALANCED/4-3-3 vs PASSIVE/BALANCED/4-3-3 | 1000 | 582/670/748 | 0.459 [0.441, 0.476] **≠0.5** | -0.205 [-0.262, -0.148] | 0.511 [0.493, 0.529] | 2.61 | 27.8 | 79.8 | 10.29 |
| COUNTER/BALANCED/4-3-3 vs PASSIVE/BALANCED/4-3-3 | 1000 | 855/585/560 | 0.574 [0.556, 0.592] **≠0.5** | 0.302 [0.236, 0.368] | 0.496 [0.477, 0.514] | 2.27 | 29.2 | 82.0 | 3.36 |
| RANDOM/BALANCED/4-3-3 vs RANDOM/BALANCED/4-3-3 | 1000 | 653/690/657 | 0.499 [0.480, 0.518] | -0.009 [-0.071, 0.053] | 0.510 [0.494, 0.526] | 1.69 | 28.7 | 80.0 | 7.04 |
| REACTIVE/BALANCED/4-3-3 vs RANDOM/BALANCED/4-3-3 | 1000 | 992/629/379 | 0.653 [0.636, 0.671] **≠0.5** | 0.529 [0.469, 0.588] | 0.498 [0.482, 0.514] | 2.36 | 30.8 | 79.0 | 10.20 |
| COUNTER/BALANCED/4-3-3 vs RANDOM/BALANCED/4-3-3 | 1000 | 930/606/464 | 0.617 [0.598, 0.635] **≠0.5** | 0.493 [0.426, 0.559] | 0.516 [0.499, 0.533] | 2.04 | 31.1 | 79.7 | 7.56 |
| REACTIVE/BALANCED/4-3-3 vs REACTIVE/BALANCED/4-3-3 | 1000 | 643/714/643 | 0.500 [0.500, 0.500] | 0.000 [0.000, 0.000] | 0.493 [0.468, 0.517] | 3.37 | 33.7 | 77.7 | 13.29 |
| COUNTER/BALANCED/4-3-3 vs REACTIVE/BALANCED/4-3-3 | 1000 | 540/626/834 | 0.427 [0.408, 0.445] **≠0.5** | -0.138 [-0.201, -0.075] | 0.512 [0.494, 0.530] | 2.60 | 36.2 | 78.8 | 6.42 |
| COUNTER/BALANCED/4-3-3 vs COUNTER/BALANCED/4-3-3 | 1000 | 710/580/710 | 0.500 [0.500, 0.500] | 0.000 [0.000, 0.000] | 0.499 [0.473, 0.525] | 2.27 | 36.3 | 80.7 | 4.19 |

## Strategy distribution (rounds in force, all games)

- **COUNTER**: {afterRegain=COUNTER=11144, afterRegain=SECURE=88856, attackFocus=BALANCED=58892, attackFocus=LEFT=22228, attackFocus=RIGHT=18880, buildUp=DIRECT=43588, buildUp=MIXED=40603, buildUp=SHORT=15809, defensivePosture=HIGH=22615, defensivePosture=LOW=24514, defensivePosture=MID=52871, defensiveWidth=BALANCED=43408, defensiveWidth=NARROW=25891, defensiveWidth=WIDE=30701, formation=4-3-3=100000, targetedOrder=MARK_PLAYER=82169, targetedOrder=TARGET_DEFENDER=17831}
- **PASSIVE**: {afterRegain=SECURE=100000, attackFocus=BALANCED=100000, buildUp=MIXED=100000, defensivePosture=MID=100000, defensiveWidth=BALANCED=100000, formation=4-3-3=100000, targetedOrder=NONE=100000}
- **RANDOM**: {afterRegain=COUNTER=50068, afterRegain=SECURE=49932, attackFocus=BALANCED=25022, attackFocus=CENTER=24780, attackFocus=LEFT=25044, attackFocus=RIGHT=25154, buildUp=DIRECT=33508, buildUp=MIXED=33076, buildUp=SHORT=33416, defensivePosture=HIGH=33278, defensivePosture=LOW=33340, defensivePosture=MID=33382, defensiveWidth=BALANCED=33778, defensiveWidth=NARROW=33002, defensiveWidth=WIDE=33220, formation=4-2-3-1=33050, formation=4-3-3=33666, formation=4-4-2=33284, targetedOrder=MARK_PLAYER=25344, targetedOrder=NONE=49466, targetedOrder=TARGET_DEFENDER=25190}
- **REACTIVE**: {afterRegain=COUNTER=50626, afterRegain=SECURE=49374, attackFocus=BALANCED=100000, buildUp=DIRECT=60292, buildUp=MIXED=39708, defensivePosture=HIGH=50626, defensivePosture=LOW=33890, defensivePosture=MID=15484, defensiveWidth=BALANCED=54689, defensiveWidth=NARROW=45311, formation=4-3-3=100000, targetedOrder=NONE=100000}
