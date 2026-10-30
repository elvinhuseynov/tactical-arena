# Suite `policies-holdout`

engine `0.6.5-zone-v0`, balance `balance-0.6.5-unvalidated`, config hash `3cdd9005806d6484`, 1000 pairs per matchup, base seed 1000001.

Intervals are 95% normal-approximation CIs over **pairs** (each seed played twice with sides swapped).

| Matchup (A vs B) | Pairs | A W/D/L | A points share | A goal diff/game | BLUE points share | Goals/game | Shots/game | Pass % | Offsides/game |
|---|---:|---|---|---|---|---:|---:|---:|---:|
| RANDOM/POSSESSION/4-2-3-1 vs PASSIVE/COUNTER/4-4-2 | 1000 | 705/426/869 | 0.459 [0.439, 0.479] **≠0.5** | -0.189 [-0.275, -0.103] | 0.502 [0.483, 0.521] | 3.36 | 41.4 | 81.2 | 2.86 |
| RANDOM/COUNTER/4-4-2 vs PASSIVE/POSSESSION/4-2-3-1 | 1000 | 656/455/889 | 0.442 [0.423, 0.461] **≠0.5** | -0.257 [-0.339, -0.175] | 0.493 [0.474, 0.512] | 3.48 | 43.3 | 78.6 | 4.19 |
| REACTIVE/POSSESSION/4-2-3-1 vs PASSIVE/COUNTER/4-4-2 | 1000 | 1003/415/582 | 0.605 [0.586, 0.624] **≠0.5** | 0.274 [0.199, 0.348] | 0.507 [0.489, 0.526] | 3.07 | 35.2 | 81.1 | 3.12 |
| REACTIVE/COUNTER/4-4-2 vs PASSIVE/POSSESSION/4-2-3-1 | 1000 | 603/500/897 | 0.427 [0.408, 0.445] **≠0.5** | -0.444 [-0.526, -0.362] | 0.485 [0.466, 0.504] | 3.97 | 45.3 | 76.3 | 3.92 |
| COUNTER/POSSESSION/4-2-3-1 vs PASSIVE/COUNTER/4-4-2 | 1000 | 1019/392/589 | 0.608 [0.588, 0.627] **≠0.5** | 0.640 [0.547, 0.733] | 0.498 [0.479, 0.516] | 4.27 | 46.6 | 78.1 | 4.90 |
| COUNTER/COUNTER/4-4-2 vs PASSIVE/POSSESSION/4-2-3-1 | 1000 | 560/447/993 | 0.392 [0.373, 0.411] **≠0.5** | -0.425 [-0.502, -0.347] | 0.513 [0.495, 0.532] | 3.46 | 39.4 | 77.2 | 1.69 |
| REACTIVE/POSSESSION/4-2-3-1 vs RANDOM/COUNTER/4-4-2 | 1000 | 1086/404/510 | 0.644 [0.625, 0.663] **≠0.5** | 0.496 [0.421, 0.571] | 0.513 [0.495, 0.531] | 3.18 | 38.0 | 79.3 | 6.09 |
| REACTIVE/COUNTER/4-4-2 vs RANDOM/POSSESSION/4-2-3-1 | 1000 | 888/515/597 | 0.573 [0.554, 0.592] **≠0.5** | 0.211 [0.137, 0.285] | 0.498 [0.480, 0.516] | 3.44 | 41.8 | 78.7 | 5.62 |
| COUNTER/POSSESSION/4-2-3-1 vs RANDOM/COUNTER/4-4-2 | 1000 | 927/411/662 | 0.566 [0.547, 0.586] **≠0.5** | 0.351 [0.265, 0.437] | 0.497 [0.478, 0.516] | 3.35 | 42.0 | 78.9 | 6.12 |
| COUNTER/COUNTER/4-4-2 vs RANDOM/POSSESSION/4-2-3-1 | 1000 | 692/479/829 | 0.466 [0.446, 0.486] **≠0.5** | -0.100 [-0.181, -0.018] | 0.520 [0.502, 0.538] **≠0.5** | 3.22 | 40.3 | 79.5 | 4.25 |
| COUNTER/POSSESSION/4-2-3-1 vs REACTIVE/COUNTER/4-4-2 | 1000 | 1031/423/546 | 0.621 [0.602, 0.640] **≠0.5** | 0.658 [0.575, 0.740] | 0.499 [0.481, 0.518] | 3.52 | 42.3 | 77.6 | 4.43 |
| COUNTER/COUNTER/4-4-2 vs REACTIVE/POSSESSION/4-2-3-1 | 1000 | 377/439/1184 | 0.298 [0.281, 0.315] **≠0.5** | -0.687 [-0.752, -0.621] | 0.497 [0.480, 0.515] | 3.04 | 37.3 | 78.8 | 3.26 |

## Strategy distribution (rounds in force, all games)

- **COUNTER**: {afterRegain=COUNTER=27163, afterRegain=SECURE=92837, attackFocus=BALANCED=101773, attackFocus=LEFT=9746, attackFocus=RIGHT=8481, buildUp=DIRECT=80202, buildUp=MIXED=21671, buildUp=SHORT=18127, defensivePosture=HIGH=15755, defensivePosture=LOW=53179, defensivePosture=MID=51066, defensiveWidth=BALANCED=28105, defensiveWidth=NARROW=70470, defensiveWidth=WIDE=21425, formation=4-2-3-1=60000, formation=4-4-2=60000, targetedOrder=MARK_PLAYER=79649, targetedOrder=TARGET_DEFENDER=40351}
- **PASSIVE**: {afterRegain=SECURE=120000, attackFocus=BALANCED=120000, buildUp=MIXED=120000, defensivePosture=MID=120000, defensiveWidth=BALANCED=120000, formation=4-2-3-1=60000, formation=4-4-2=60000, targetedOrder=NONE=120000}
- **RANDOM**: {afterRegain=COUNTER=60040, afterRegain=SECURE=59960, attackFocus=BALANCED=29712, attackFocus=CENTER=29996, attackFocus=LEFT=30692, attackFocus=RIGHT=29600, buildUp=DIRECT=39064, buildUp=MIXED=40472, buildUp=SHORT=40464, defensivePosture=HIGH=39800, defensivePosture=LOW=40436, defensivePosture=MID=39764, defensiveWidth=BALANCED=40180, defensiveWidth=NARROW=39728, defensiveWidth=WIDE=40092, formation=4-2-3-1=40036, formation=4-3-3=40344, formation=4-4-2=39620, targetedOrder=MARK_PLAYER=30480, targetedOrder=NONE=59796, targetedOrder=TARGET_DEFENDER=29724}
- **REACTIVE**: {afterRegain=COUNTER=44332, afterRegain=SECURE=75668, attackFocus=BALANCED=120000, buildUp=DIRECT=59596, buildUp=MIXED=60404, defensivePosture=HIGH=44332, defensivePosture=LOW=55673, defensivePosture=MID=19995, defensiveWidth=BALANCED=44850, defensiveWidth=NARROW=75150, formation=4-2-3-1=60000, formation=4-4-2=60000, targetedOrder=NONE=120000}
