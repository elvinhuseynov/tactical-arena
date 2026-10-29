# Suite `policies-holdout`

engine `0.6.4-zone-v0`, balance `balance-0.6.4-unvalidated`, config hash `111645163b50a808`, 1000 pairs per matchup, base seed 1000001.

Intervals are 95% normal-approximation CIs over **pairs** (each seed played twice with sides swapped).

| Matchup (A vs B) | Pairs | A W/D/L | A points share | A goal diff/game | BLUE points share | Goals/game | Shots/game | Pass % | Offsides/game |
|---|---:|---|---|---|---|---:|---:|---:|---:|
| RANDOM/POSSESSION/4-2-3-1 vs PASSIVE/COUNTER/4-4-2 | 1000 | 693/495/812 | 0.470 [0.451, 0.489] **≠0.5** | -0.116 [-0.192, -0.039] | 0.490 [0.471, 0.508] | 2.83 | 35.7 | 84.6 | 4.07 |
| RANDOM/COUNTER/4-4-2 vs PASSIVE/POSSESSION/4-2-3-1 | 1000 | 646/522/832 | 0.454 [0.435, 0.472] **≠0.5** | -0.193 [-0.267, -0.118] | 0.482 [0.464, 0.500] | 2.88 | 35.2 | 82.8 | 5.57 |
| REACTIVE/POSSESSION/4-2-3-1 vs PASSIVE/COUNTER/4-4-2 | 1000 | 1039/422/539 | 0.625 [0.606, 0.644] **≠0.5** | 0.390 [0.317, 0.463] | 0.506 [0.488, 0.524] | 2.77 | 31.2 | 84.2 | 5.27 |
| REACTIVE/COUNTER/4-4-2 vs PASSIVE/POSSESSION/4-2-3-1 | 1000 | 782/450/768 | 0.504 [0.483, 0.524] | -0.113 [-0.194, -0.032] | 0.493 [0.474, 0.511] | 3.58 | 38.8 | 80.7 | 5.51 |
| COUNTER/POSSESSION/4-2-3-1 vs PASSIVE/COUNTER/4-4-2 | 1000 | 991/430/579 | 0.603 [0.584, 0.622] **≠0.5** | 0.502 [0.417, 0.586] | 0.494 [0.475, 0.512] | 3.73 | 40.1 | 81.9 | 6.90 |
| COUNTER/COUNTER/4-4-2 vs PASSIVE/POSSESSION/4-2-3-1 | 1000 | 649/495/856 | 0.448 [0.429, 0.468] **≠0.5** | -0.194 [-0.267, -0.121] | 0.511 [0.493, 0.529] | 2.99 | 34.6 | 81.7 | 3.26 |
| REACTIVE/POSSESSION/4-2-3-1 vs RANDOM/COUNTER/4-4-2 | 1000 | 1042/419/539 | 0.626 [0.606, 0.645] **≠0.5** | 0.392 [0.320, 0.464] | 0.515 [0.497, 0.533] | 2.61 | 32.2 | 83.3 | 8.00 |
| REACTIVE/COUNTER/4-4-2 vs RANDOM/POSSESSION/4-2-3-1 | 1000 | 946/510/544 | 0.601 [0.582, 0.619] **≠0.5** | 0.318 [0.247, 0.388] | 0.496 [0.478, 0.514] | 2.79 | 35.3 | 83.0 | 7.15 |
| COUNTER/POSSESSION/4-2-3-1 vs RANDOM/COUNTER/4-4-2 | 1000 | 906/503/591 | 0.579 [0.560, 0.598] **≠0.5** | 0.340 [0.266, 0.414] | 0.507 [0.489, 0.526] | 2.74 | 35.0 | 83.4 | 7.76 |
| COUNTER/COUNTER/4-4-2 vs RANDOM/POSSESSION/4-2-3-1 | 1000 | 733/561/706 | 0.507 [0.488, 0.526] | -0.005 [-0.077, 0.067] | 0.507 [0.489, 0.525] | 2.66 | 33.5 | 83.8 | 6.03 |
| COUNTER/POSSESSION/4-2-3-1 vs REACTIVE/COUNTER/4-4-2 | 1000 | 875/477/648 | 0.557 [0.537, 0.576] **≠0.5** | 0.363 [0.286, 0.440] | 0.508 [0.490, 0.527] | 3.05 | 35.1 | 82.5 | 6.08 |
| COUNTER/COUNTER/4-4-2 vs REACTIVE/POSSESSION/4-2-3-1 | 1000 | 392/529/1079 | 0.328 [0.311, 0.345] **≠0.5** | -0.585 [-0.647, -0.522] | 0.501 [0.484, 0.519] | 2.67 | 32.3 | 83.0 | 5.03 |

## Strategy distribution (rounds in force, all games)

- **COUNTER**: {afterRegain=COUNTER=27576, afterRegain=SECURE=92424, attackFocus=BALANCED=102300, attackFocus=LEFT=9651, attackFocus=RIGHT=8049, buildUp=DIRECT=76427, buildUp=MIXED=26406, buildUp=SHORT=17167, defensivePosture=HIGH=20817, defensivePosture=LOW=48964, defensivePosture=MID=50219, defensiveWidth=BALANCED=31128, defensiveWidth=NARROW=66343, defensiveWidth=WIDE=22529, formation=4-2-3-1=60000, formation=4-4-2=60000, targetedOrder=MARK_PLAYER=81659, targetedOrder=TARGET_DEFENDER=38341}
- **PASSIVE**: {afterRegain=SECURE=120000, attackFocus=BALANCED=120000, buildUp=MIXED=120000, defensivePosture=MID=120000, defensiveWidth=BALANCED=120000, formation=4-2-3-1=60000, formation=4-4-2=60000, targetedOrder=NONE=120000}
- **RANDOM**: {afterRegain=COUNTER=60040, afterRegain=SECURE=59960, attackFocus=BALANCED=29712, attackFocus=CENTER=29996, attackFocus=LEFT=30692, attackFocus=RIGHT=29600, buildUp=DIRECT=39064, buildUp=MIXED=40472, buildUp=SHORT=40464, defensivePosture=HIGH=39800, defensivePosture=LOW=40436, defensivePosture=MID=39764, defensiveWidth=BALANCED=40180, defensiveWidth=NARROW=39728, defensiveWidth=WIDE=40092, formation=4-2-3-1=40036, formation=4-3-3=40344, formation=4-4-2=39620, targetedOrder=MARK_PLAYER=30480, targetedOrder=NONE=59796, targetedOrder=TARGET_DEFENDER=29724}
- **REACTIVE**: {afterRegain=COUNTER=50628, afterRegain=SECURE=69372, attackFocus=BALANCED=120000, buildUp=DIRECT=65532, buildUp=MIXED=54468, defensivePosture=HIGH=50628, defensivePosture=LOW=49445, defensivePosture=MID=19927, defensiveWidth=BALANCED=49113, defensiveWidth=NARROW=70887, formation=4-2-3-1=60000, formation=4-4-2=60000, targetedOrder=NONE=120000}
