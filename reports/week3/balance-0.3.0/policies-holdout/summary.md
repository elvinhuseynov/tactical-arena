# Suite `policies-holdout`

engine `0.3.0-zone-v0`, balance `balance-0.3.0-unvalidated`, config hash `abfbfaec4d7ce882`, 1000 pairs per matchup, base seed 1000001.

Intervals are 95% normal-approximation CIs over **pairs** (each seed played twice with sides swapped).

| Matchup (A vs B) | Pairs | A W/D/L | A points share | A goal diff/game | BLUE points share | Goals/game | Shots/game | Pass % | Offsides/game |
|---|---:|---|---|---|---|---:|---:|---:|---:|
| RANDOM/POSSESSION/4-2-3-1 vs PASSIVE/COUNTER/4-4-2 | 1000 | 581/466/953 | 0.407 [0.387, 0.427] **≠0.5** | -0.411 [-0.490, -0.332] | 0.521 [0.503, 0.538] **≠0.5** | 2.66 | 28.8 | 81.6 | 3.28 |
| RANDOM/COUNTER/4-4-2 vs PASSIVE/POSSESSION/4-2-3-1 | 1000 | 308/373/1319 | 0.247 [0.230, 0.264] **≠0.5** | -1.244 [-1.328, -1.160] | 0.496 [0.481, 0.512] | 3.16 | 33.8 | 80.2 | 3.08 |
| REACTIVE/POSSESSION/4-2-3-1 vs PASSIVE/COUNTER/4-4-2 | 1000 | 627/660/713 | 0.479 [0.460, 0.497] **≠0.5** | -0.114 [-0.177, -0.051] | 0.494 [0.476, 0.512] | 3.17 | 31.2 | 80.5 | 5.06 |
| REACTIVE/COUNTER/4-4-2 vs PASSIVE/POSSESSION/4-2-3-1 | 1000 | 339/499/1162 | 0.294 [0.277, 0.311] **≠0.5** | -0.921 [-0.995, -0.847] | 0.512 [0.495, 0.528] | 3.67 | 36.5 | 78.6 | 4.35 |
| COUNTER/POSSESSION/4-2-3-1 vs PASSIVE/COUNTER/4-4-2 | 1000 | 1395/333/272 | 0.781 [0.764, 0.797] **≠0.5** | 1.531 [1.444, 1.618] | 0.494 [0.478, 0.509] | 3.65 | 37.4 | 80.7 | 2.85 |
| COUNTER/COUNTER/4-4-2 vs PASSIVE/POSSESSION/4-2-3-1 | 1000 | 666/449/885 | 0.445 [0.426, 0.464] **≠0.5** | -0.282 [-0.361, -0.202] | 0.486 [0.467, 0.505] | 3.10 | 34.8 | 80.5 | 2.64 |
| REACTIVE/POSSESSION/4-2-3-1 vs RANDOM/COUNTER/4-4-2 | 1000 | 1106/496/398 | 0.677 [0.659, 0.695] **≠0.5** | 0.733 [0.657, 0.809] | 0.492 [0.475, 0.508] | 3.79 | 35.5 | 79.7 | 4.75 |
| REACTIVE/COUNTER/4-4-2 vs RANDOM/POSSESSION/4-2-3-1 | 1000 | 897/556/547 | 0.588 [0.568, 0.607] **≠0.5** | 0.290 [0.212, 0.367] | 0.505 [0.489, 0.521] | 3.47 | 35.0 | 79.4 | 5.73 |
| COUNTER/POSSESSION/4-2-3-1 vs RANDOM/COUNTER/4-4-2 | 1000 | 1317/318/365 | 0.738 [0.720, 0.756] **≠0.5** | 1.361 [1.261, 1.460] | 0.510 [0.494, 0.526] | 3.85 | 38.6 | 79.8 | 4.12 |
| COUNTER/COUNTER/4-4-2 vs RANDOM/POSSESSION/4-2-3-1 | 1000 | 812/442/746 | 0.517 [0.496, 0.537] | 0.097 [0.016, 0.177] | 0.507 [0.488, 0.526] | 3.06 | 33.6 | 80.2 | 4.07 |
| COUNTER/POSSESSION/4-2-3-1 vs REACTIVE/COUNTER/4-4-2 | 1000 | 740/486/774 | 0.492 [0.472, 0.511] | 0.237 [0.152, 0.322] | 0.497 [0.478, 0.516] | 4.55 | 45.6 | 79.6 | 3.41 |
| COUNTER/COUNTER/4-4-2 vs REACTIVE/POSSESSION/4-2-3-1 | 1000 | 265/482/1253 | 0.253 [0.237, 0.269] **≠0.5** | -0.899 [-0.965, -0.833] | 0.501 [0.485, 0.516] | 3.59 | 41.3 | 79.8 | 2.97 |

## Strategy distribution (rounds in force, all games)

- **COUNTER**: {afterRegain=COUNTER=15969, afterRegain=SECURE=104031, attackFocus=BALANCED=97619, attackFocus=LEFT=13296, attackFocus=RIGHT=9085, buildUp=DIRECT=57338, buildUp=MIXED=47443, buildUp=SHORT=15219, defensivePosture=HIGH=13766, defensivePosture=LOW=30234, defensivePosture=MID=76000, defensiveWidth=BALANCED=40011, defensiveWidth=NARROW=71330, defensiveWidth=WIDE=8659, formation=4-2-3-1=60000, formation=4-4-2=60000, targetedOrder=MARK_PLAYER=86421, targetedOrder=TARGET_DEFENDER=33579}
- **PASSIVE**: {afterRegain=SECURE=120000, attackFocus=BALANCED=120000, buildUp=MIXED=120000, defensivePosture=MID=120000, defensiveWidth=BALANCED=120000, formation=4-2-3-1=60000, formation=4-4-2=60000, targetedOrder=NONE=120000}
- **RANDOM**: {afterRegain=COUNTER=60040, afterRegain=SECURE=59960, attackFocus=BALANCED=29712, attackFocus=CENTER=29996, attackFocus=LEFT=30692, attackFocus=RIGHT=29600, buildUp=DIRECT=39064, buildUp=MIXED=40472, buildUp=SHORT=40464, defensivePosture=HIGH=39800, defensivePosture=LOW=40436, defensivePosture=MID=39764, defensiveWidth=BALANCED=40180, defensiveWidth=NARROW=39728, defensiveWidth=WIDE=40092, formation=4-2-3-1=40036, formation=4-3-3=40344, formation=4-4-2=39620, targetedOrder=MARK_PLAYER=30480, targetedOrder=NONE=59796, targetedOrder=TARGET_DEFENDER=29724}
- **REACTIVE**: {afterRegain=COUNTER=49571, afterRegain=SECURE=70429, attackFocus=BALANCED=120000, buildUp=DIRECT=64167, buildUp=MIXED=55833, defensivePosture=HIGH=49571, defensivePosture=LOW=50141, defensivePosture=MID=20288, defensiveWidth=BALANCED=57983, defensiveWidth=NARROW=62017, formation=4-2-3-1=60000, formation=4-4-2=60000, targetedOrder=NONE=120000}
