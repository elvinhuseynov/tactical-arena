# Suite `policies-holdout`

engine `0.4.0-zone-v0`, balance `balance-0.4.0-unvalidated`, config hash `342990986c52c8ee`, 1000 pairs per matchup, base seed 1000001.

Intervals are 95% normal-approximation CIs over **pairs** (each seed played twice with sides swapped).

| Matchup (A vs B) | Pairs | A W/D/L | A points share | A goal diff/game | BLUE points share | Goals/game | Shots/game | Pass % | Offsides/game |
|---|---:|---|---|---|---|---:|---:|---:|---:|
| RANDOM/POSSESSION/4-2-3-1 vs PASSIVE/COUNTER/4-4-2 | 1000 | 331/447/1222 | 0.277 [0.260, 0.295] **≠0.5** | -1.030 [-1.106, -0.954] | 0.505 [0.489, 0.520] | 2.43 | 31.6 | 81.3 | 4.93 |
| RANDOM/COUNTER/4-4-2 vs PASSIVE/POSSESSION/4-2-3-1 | 1000 | 598/621/781 | 0.454 [0.435, 0.473] **≠0.5** | -0.193 [-0.259, -0.127] | 0.498 [0.481, 0.515] | 1.97 | 31.7 | 79.9 | 4.93 |
| REACTIVE/POSSESSION/4-2-3-1 vs PASSIVE/COUNTER/4-4-2 | 1000 | 371/509/1120 | 0.313 [0.295, 0.330] **≠0.5** | -0.792 [-0.860, -0.723] | 0.501 [0.484, 0.518] | 3.04 | 36.4 | 79.8 | 7.71 |
| REACTIVE/COUNTER/4-4-2 vs PASSIVE/POSSESSION/4-2-3-1 | 1000 | 461/566/973 | 0.372 [0.353, 0.391] **≠0.5** | -0.527 [-0.594, -0.460] | 0.514 [0.497, 0.531] | 2.73 | 36.0 | 78.7 | 5.95 |
| COUNTER/POSSESSION/4-2-3-1 vs PASSIVE/COUNTER/4-4-2 | 1000 | 977/432/591 | 0.597 [0.577, 0.616] **≠0.5** | 0.433 [0.354, 0.512] | 0.506 [0.487, 0.524] | 3.07 | 40.1 | 79.9 | 3.81 |
| COUNTER/COUNTER/4-4-2 vs PASSIVE/POSSESSION/4-2-3-1 | 1000 | 1090/421/489 | 0.650 [0.632, 0.669] **≠0.5** | 0.654 [0.575, 0.732] | 0.498 [0.480, 0.516] | 2.90 | 38.5 | 79.7 | 3.08 |
| REACTIVE/POSSESSION/4-2-3-1 vs RANDOM/COUNTER/4-4-2 | 1000 | 661/624/715 | 0.487 [0.468, 0.505] | -0.089 [-0.153, -0.025] | 0.503 [0.485, 0.520] | 2.30 | 35.4 | 79.1 | 8.79 |
| REACTIVE/COUNTER/4-4-2 vs RANDOM/POSSESSION/4-2-3-1 | 1000 | 1047/510/443 | 0.651 [0.632, 0.670] **≠0.5** | 0.587 [0.517, 0.657] | 0.496 [0.479, 0.513] | 2.60 | 35.2 | 79.7 | 7.95 |
| COUNTER/POSSESSION/4-2-3-1 vs RANDOM/COUNTER/4-4-2 | 1000 | 846/539/615 | 0.558 [0.539, 0.577] **≠0.5** | 0.258 [0.184, 0.331] | 0.509 [0.491, 0.527] | 2.44 | 37.7 | 79.3 | 8.03 |
| COUNTER/COUNTER/4-4-2 vs RANDOM/POSSESSION/4-2-3-1 | 1000 | 1114/465/421 | 0.673 [0.655, 0.692] **≠0.5** | 0.726 [0.654, 0.798] | 0.506 [0.490, 0.523] | 2.44 | 35.0 | 79.8 | 7.24 |
| COUNTER/POSSESSION/4-2-3-1 vs REACTIVE/COUNTER/4-4-2 | 1000 | 669/541/790 | 0.470 [0.451, 0.489] **≠0.5** | 0.012 [-0.059, 0.083] | 0.501 [0.482, 0.519] | 3.29 | 43.2 | 79.6 | 5.41 |
| COUNTER/COUNTER/4-4-2 vs REACTIVE/POSSESSION/4-2-3-1 | 1000 | 846/621/533 | 0.578 [0.560, 0.596] **≠0.5** | 0.394 [0.326, 0.461] | 0.501 [0.483, 0.518] | 2.84 | 43.7 | 79.4 | 4.98 |

## Strategy distribution (rounds in force, all games)

- **COUNTER**: {afterRegain=COUNTER=11670, afterRegain=SECURE=108330, attackFocus=BALANCED=93557, attackFocus=LEFT=14096, attackFocus=RIGHT=12347, buildUp=DIRECT=70337, buildUp=MIXED=34843, buildUp=SHORT=14820, defensivePosture=HIGH=29816, defensivePosture=LOW=23938, defensivePosture=MID=66246, defensiveWidth=BALANCED=30951, defensiveWidth=NARROW=69899, defensiveWidth=WIDE=19150, formation=4-2-3-1=60000, formation=4-4-2=60000, targetedOrder=MARK_PLAYER=86450, targetedOrder=TARGET_DEFENDER=33550}
- **PASSIVE**: {afterRegain=SECURE=120000, attackFocus=BALANCED=120000, buildUp=MIXED=120000, defensivePosture=MID=120000, defensiveWidth=BALANCED=120000, formation=4-2-3-1=60000, formation=4-4-2=60000, targetedOrder=NONE=120000}
- **RANDOM**: {afterRegain=COUNTER=60040, afterRegain=SECURE=59960, attackFocus=BALANCED=29712, attackFocus=CENTER=29996, attackFocus=LEFT=30692, attackFocus=RIGHT=29600, buildUp=DIRECT=39064, buildUp=MIXED=40472, buildUp=SHORT=40464, defensivePosture=HIGH=39800, defensivePosture=LOW=40436, defensivePosture=MID=39764, defensiveWidth=BALANCED=40180, defensiveWidth=NARROW=39728, defensiveWidth=WIDE=40092, formation=4-2-3-1=40036, formation=4-3-3=40344, formation=4-4-2=39620, targetedOrder=MARK_PLAYER=30480, targetedOrder=NONE=59796, targetedOrder=TARGET_DEFENDER=29724}
- **REACTIVE**: {afterRegain=COUNTER=51793, afterRegain=SECURE=68207, attackFocus=BALANCED=120000, buildUp=DIRECT=68197, buildUp=MIXED=51803, defensivePosture=HIGH=51793, defensivePosture=LOW=47199, defensivePosture=MID=21008, defensiveWidth=BALANCED=59807, defensiveWidth=NARROW=60193, formation=4-2-3-1=60000, formation=4-4-2=60000, targetedOrder=NONE=120000}
