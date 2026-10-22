# Suite `policies-holdout`

engine `0.5.0-zone-v0`, balance `balance-0.5.0-unvalidated`, config hash `29298cb69e237e53`, 1000 pairs per matchup, base seed 1000001.

Intervals are 95% normal-approximation CIs over **pairs** (each seed played twice with sides swapped).

| Matchup (A vs B) | Pairs | A W/D/L | A points share | A goal diff/game | BLUE points share | Goals/game | Shots/game | Pass % | Offsides/game |
|---|---:|---|---|---|---|---:|---:|---:|---:|
| RANDOM/POSSESSION/4-2-3-1 vs PASSIVE/COUNTER/4-4-2 | 1000 | 280/343/1377 | 0.226 [0.209, 0.242] **≠0.5** | -1.350 [-1.431, -1.268] | 0.502 [0.486, 0.517] | 3.21 | 35.9 | 84.6 | 3.56 |
| RANDOM/COUNTER/4-4-2 vs PASSIVE/POSSESSION/4-2-3-1 | 1000 | 814/499/687 | 0.532 [0.512, 0.551] **≠0.5** | 0.095 [0.017, 0.173] | 0.493 [0.474, 0.511] | 3.09 | 36.9 | 83.7 | 4.46 |
| REACTIVE/POSSESSION/4-2-3-1 vs PASSIVE/COUNTER/4-4-2 | 1000 | 389/353/1258 | 0.283 [0.265, 0.301] **≠0.5** | -1.293 [-1.381, -1.205] | 0.504 [0.487, 0.521] | 3.38 | 36.2 | 81.8 | 5.10 |
| REACTIVE/COUNTER/4-4-2 vs PASSIVE/POSSESSION/4-2-3-1 | 1000 | 1040/385/575 | 0.616 [0.597, 0.636] **≠0.5** | 0.342 [0.257, 0.427] | 0.505 [0.486, 0.523] | 3.40 | 37.8 | 82.6 | 4.08 |
| COUNTER/POSSESSION/4-2-3-1 vs PASSIVE/COUNTER/4-4-2 | 1000 | 554/451/995 | 0.390 [0.371, 0.409] **≠0.5** | -0.501 [-0.581, -0.421] | 0.499 [0.481, 0.518] | 3.29 | 38.1 | 84.2 | 2.86 |
| COUNTER/COUNTER/4-4-2 vs PASSIVE/POSSESSION/4-2-3-1 | 1000 | 1243/418/339 | 0.726 [0.709, 0.743] **≠0.5** | 1.022 [0.947, 1.097] | 0.508 [0.491, 0.524] | 2.89 | 35.2 | 84.7 | 1.88 |
| REACTIVE/POSSESSION/4-2-3-1 vs RANDOM/COUNTER/4-4-2 | 1000 | 594/435/971 | 0.406 [0.386, 0.426] **≠0.5** | -0.573 [-0.658, -0.488] | 0.506 [0.488, 0.524] | 3.45 | 40.0 | 82.5 | 5.87 |
| REACTIVE/COUNTER/4-4-2 vs RANDOM/POSSESSION/4-2-3-1 | 1000 | 1322/371/307 | 0.754 [0.737, 0.771] **≠0.5** | 1.122 [1.041, 1.203] | 0.487 [0.472, 0.503] | 3.49 | 38.9 | 83.0 | 5.32 |
| COUNTER/POSSESSION/4-2-3-1 vs RANDOM/COUNTER/4-4-2 | 1000 | 488/414/1098 | 0.348 [0.329, 0.366] **≠0.5** | -0.724 [-0.805, -0.642] | 0.490 [0.471, 0.508] | 3.48 | 40.9 | 83.2 | 5.05 |
| COUNTER/COUNTER/4-4-2 vs RANDOM/POSSESSION/4-2-3-1 | 1000 | 1065/428/507 | 0.640 [0.621, 0.658] **≠0.5** | 0.699 [0.616, 0.781] | 0.489 [0.471, 0.507] | 3.42 | 38.5 | 83.7 | 4.17 |
| COUNTER/POSSESSION/4-2-3-1 vs REACTIVE/COUNTER/4-4-2 | 1000 | 242/369/1389 | 0.213 [0.198, 0.228] **≠0.5** | -1.192 [-1.263, -1.120] | 0.495 [0.479, 0.510] | 3.66 | 41.1 | 83.6 | 2.92 |
| COUNTER/COUNTER/4-4-2 vs REACTIVE/POSSESSION/4-2-3-1 | 1000 | 813/497/690 | 0.531 [0.512, 0.550] **≠0.5** | 0.314 [0.238, 0.390] | 0.503 [0.485, 0.522] | 3.23 | 41.1 | 83.0 | 3.42 |

## Strategy distribution (rounds in force, all games)

- **COUNTER**: {afterRegain=COUNTER=11857, afterRegain=SECURE=108143, attackFocus=BALANCED=84701, attackFocus=LEFT=18286, attackFocus=RIGHT=17013, buildUp=DIRECT=36191, buildUp=MIXED=59148, buildUp=SHORT=24661, defensivePosture=HIGH=21686, defensivePosture=LOW=34137, defensivePosture=MID=64177, defensiveWidth=BALANCED=54166, defensiveWidth=NARROW=31599, defensiveWidth=WIDE=34235, formation=4-2-3-1=60000, formation=4-4-2=60000, targetedOrder=MARK_PLAYER=86354, targetedOrder=TARGET_DEFENDER=33646}
- **PASSIVE**: {afterRegain=SECURE=120000, attackFocus=BALANCED=120000, buildUp=MIXED=120000, defensivePosture=MID=120000, defensiveWidth=BALANCED=120000, formation=4-2-3-1=60000, formation=4-4-2=60000, targetedOrder=NONE=120000}
- **RANDOM**: {afterRegain=COUNTER=60040, afterRegain=SECURE=59960, attackFocus=BALANCED=29712, attackFocus=CENTER=29996, attackFocus=LEFT=30692, attackFocus=RIGHT=29600, buildUp=DIRECT=39064, buildUp=MIXED=40472, buildUp=SHORT=40464, defensivePosture=HIGH=39800, defensivePosture=LOW=40436, defensivePosture=MID=39764, defensiveWidth=BALANCED=40180, defensiveWidth=NARROW=39728, defensiveWidth=WIDE=40092, formation=4-2-3-1=40036, formation=4-3-3=40344, formation=4-4-2=39620, targetedOrder=MARK_PLAYER=30480, targetedOrder=NONE=59796, targetedOrder=TARGET_DEFENDER=29724}
- **REACTIVE**: {afterRegain=COUNTER=43628, afterRegain=SECURE=76372, attackFocus=BALANCED=120000, buildUp=DIRECT=63934, buildUp=MIXED=56066, defensivePosture=HIGH=43628, defensivePosture=LOW=56625, defensivePosture=MID=19747, defensiveWidth=BALANCED=48161, defensiveWidth=NARROW=71839, formation=4-2-3-1=60000, formation=4-4-2=60000, targetedOrder=NONE=120000}
