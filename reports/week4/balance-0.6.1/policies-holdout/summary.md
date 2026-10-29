# Suite `policies-holdout`

engine `0.6.1-zone-v0`, balance `balance-0.6.1-unvalidated`, config hash `42d6766fa3874fdd`, 1000 pairs per matchup, base seed 1000001.

Intervals are 95% normal-approximation CIs over **pairs** (each seed played twice with sides swapped).

| Matchup (A vs B) | Pairs | A W/D/L | A points share | A goal diff/game | BLUE points share | Goals/game | Shots/game | Pass % | Offsides/game |
|---|---:|---|---|---|---|---:|---:|---:|---:|
| RANDOM/POSSESSION/4-2-3-1 vs PASSIVE/COUNTER/4-4-2 | 1000 | 496/442/1062 | 0.359 [0.339, 0.378] **≠0.5** | -0.677 [-0.758, -0.595] | 0.498 [0.480, 0.515] | 3.23 | 32.9 | 86.1 | 4.16 |
| RANDOM/COUNTER/4-4-2 vs PASSIVE/POSSESSION/4-2-3-1 | 1000 | 750/458/792 | 0.490 [0.470, 0.509] | -0.036 [-0.113, 0.041] | 0.508 [0.489, 0.527] | 3.00 | 32.2 | 84.7 | 5.24 |
| REACTIVE/POSSESSION/4-2-3-1 vs PASSIVE/COUNTER/4-4-2 | 1000 | 551/495/954 | 0.399 [0.380, 0.419] **≠0.5** | -0.514 [-0.590, -0.438] | 0.502 [0.485, 0.520] | 3.12 | 32.2 | 84.8 | 5.45 |
| REACTIVE/COUNTER/4-4-2 vs PASSIVE/POSSESSION/4-2-3-1 | 1000 | 889/497/614 | 0.569 [0.550, 0.588] **≠0.5** | 0.195 [0.120, 0.269] | 0.479 [0.461, 0.497] **≠0.5** | 3.34 | 34.4 | 83.6 | 5.14 |
| COUNTER/POSSESSION/4-2-3-1 vs PASSIVE/COUNTER/4-4-2 | 1000 | 874/458/668 | 0.552 [0.532, 0.571] **≠0.5** | 0.246 [0.161, 0.330] | 0.492 [0.473, 0.511] | 3.76 | 36.9 | 84.8 | 5.78 |
| COUNTER/COUNTER/4-4-2 vs PASSIVE/POSSESSION/4-2-3-1 | 1000 | 822/496/682 | 0.535 [0.516, 0.554] **≠0.5** | 0.163 [0.087, 0.238] | 0.494 [0.475, 0.513] | 3.40 | 35.3 | 85.4 | 2.95 |
| REACTIVE/POSSESSION/4-2-3-1 vs RANDOM/COUNTER/4-4-2 | 1000 | 727/550/723 | 0.501 [0.482, 0.520] | -0.065 [-0.134, 0.004] | 0.516 [0.497, 0.534] | 2.87 | 30.9 | 83.9 | 8.76 |
| REACTIVE/COUNTER/4-4-2 vs RANDOM/POSSESSION/4-2-3-1 | 1000 | 1084/463/453 | 0.658 [0.639, 0.676] **≠0.5** | 0.611 [0.538, 0.683] | 0.507 [0.489, 0.524] | 3.18 | 32.6 | 84.1 | 7.63 |
| COUNTER/POSSESSION/4-2-3-1 vs RANDOM/COUNTER/4-4-2 | 1000 | 725/480/795 | 0.483 [0.463, 0.502] | -0.058 [-0.139, 0.023] | 0.502 [0.484, 0.520] | 2.94 | 32.0 | 84.0 | 8.48 |
| COUNTER/COUNTER/4-4-2 vs RANDOM/POSSESSION/4-2-3-1 | 1000 | 944/486/570 | 0.594 [0.575, 0.612] **≠0.5** | 0.411 [0.329, 0.493] | 0.494 [0.475, 0.512] | 3.02 | 30.8 | 84.9 | 7.23 |
| COUNTER/POSSESSION/4-2-3-1 vs REACTIVE/COUNTER/4-4-2 | 1000 | 634/414/952 | 0.421 [0.401, 0.440] **≠0.5** | -0.264 [-0.340, -0.187] | 0.484 [0.465, 0.503] | 3.23 | 34.1 | 84.2 | 6.48 |
| COUNTER/COUNTER/4-4-2 vs REACTIVE/POSSESSION/4-2-3-1 | 1000 | 720/501/779 | 0.485 [0.466, 0.505] | 0.010 [-0.065, 0.084] | 0.501 [0.482, 0.519] | 2.97 | 33.1 | 84.4 | 5.04 |

## Strategy distribution (rounds in force, all games)

- **COUNTER**: {afterRegain=COUNTER=27934, afterRegain=SECURE=92066, attackFocus=BALANCED=86414, attackFocus=LEFT=24094, attackFocus=RIGHT=9492, buildUp=DIRECT=52540, buildUp=MIXED=45440, buildUp=SHORT=22020, defensivePosture=HIGH=26403, defensivePosture=LOW=32841, defensivePosture=MID=60756, defensiveWidth=BALANCED=30740, defensiveWidth=NARROW=65147, defensiveWidth=WIDE=24113, formation=4-2-3-1=60000, formation=4-4-2=60000, targetedOrder=MARK_PLAYER=89930, targetedOrder=TARGET_DEFENDER=30070}
- **PASSIVE**: {afterRegain=SECURE=120000, attackFocus=BALANCED=120000, buildUp=MIXED=120000, defensivePosture=MID=120000, defensiveWidth=BALANCED=120000, formation=4-2-3-1=60000, formation=4-4-2=60000, targetedOrder=NONE=120000}
- **RANDOM**: {afterRegain=COUNTER=60040, afterRegain=SECURE=59960, attackFocus=BALANCED=29712, attackFocus=CENTER=29996, attackFocus=LEFT=30692, attackFocus=RIGHT=29600, buildUp=DIRECT=39064, buildUp=MIXED=40472, buildUp=SHORT=40464, defensivePosture=HIGH=39800, defensivePosture=LOW=40436, defensivePosture=MID=39764, defensiveWidth=BALANCED=40180, defensiveWidth=NARROW=39728, defensiveWidth=WIDE=40092, formation=4-2-3-1=40036, formation=4-3-3=40344, formation=4-4-2=39620, targetedOrder=MARK_PLAYER=30480, targetedOrder=NONE=59796, targetedOrder=TARGET_DEFENDER=29724}
- **REACTIVE**: {afterRegain=COUNTER=52392, afterRegain=SECURE=67608, attackFocus=BALANCED=120000, buildUp=DIRECT=66825, buildUp=MIXED=53175, defensivePosture=HIGH=52392, defensivePosture=LOW=48327, defensivePosture=MID=19281, defensiveWidth=BALANCED=51156, defensiveWidth=NARROW=68844, formation=4-2-3-1=60000, formation=4-4-2=60000, targetedOrder=NONE=120000}
