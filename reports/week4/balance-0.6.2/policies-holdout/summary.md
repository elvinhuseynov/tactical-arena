# Suite `policies-holdout`

engine `0.6.2-zone-v0`, balance `balance-0.6.2-unvalidated`, config hash `636a7346fa136914`, 1000 pairs per matchup, base seed 1000001.

Intervals are 95% normal-approximation CIs over **pairs** (each seed played twice with sides swapped).

| Matchup (A vs B) | Pairs | A W/D/L | A points share | A goal diff/game | BLUE points share | Goals/game | Shots/game | Pass % | Offsides/game |
|---|---:|---|---|---|---|---:|---:|---:|---:|
| RANDOM/POSSESSION/4-2-3-1 vs PASSIVE/COUNTER/4-4-2 | 1000 | 564/470/966 | 0.400 [0.380, 0.419] **≠0.5** | -0.499 [-0.578, -0.420] | 0.479 [0.461, 0.496] **≠0.5** | 3.05 | 35.1 | 85.4 | 3.84 |
| RANDOM/COUNTER/4-4-2 vs PASSIVE/POSSESSION/4-2-3-1 | 1000 | 718/508/774 | 0.486 [0.467, 0.505] | -0.069 [-0.146, 0.008] | 0.511 [0.492, 0.529] | 2.95 | 34.3 | 84.0 | 5.11 |
| REACTIVE/POSSESSION/4-2-3-1 vs PASSIVE/COUNTER/4-4-2 | 1000 | 747/459/794 | 0.488 [0.469, 0.508] | -0.189 [-0.264, -0.113] | 0.503 [0.484, 0.522] | 2.90 | 32.3 | 85.2 | 5.39 |
| REACTIVE/COUNTER/4-4-2 vs PASSIVE/POSSESSION/4-2-3-1 | 1000 | 954/450/596 | 0.590 [0.570, 0.609] **≠0.5** | 0.290 [0.213, 0.367] | 0.501 [0.482, 0.519] | 3.15 | 35.2 | 83.1 | 5.06 |
| COUNTER/POSSESSION/4-2-3-1 vs PASSIVE/COUNTER/4-4-2 | 1000 | 873/422/705 | 0.542 [0.523, 0.561] **≠0.5** | 0.212 [0.125, 0.298] | 0.507 [0.488, 0.526] | 3.76 | 39.5 | 83.2 | 6.24 |
| COUNTER/COUNTER/4-4-2 vs PASSIVE/POSSESSION/4-2-3-1 | 1000 | 846/457/697 | 0.537 [0.518, 0.557] **≠0.5** | 0.173 [0.095, 0.251] | 0.487 [0.468, 0.506] | 3.06 | 35.6 | 83.3 | 3.01 |
| REACTIVE/POSSESSION/4-2-3-1 vs RANDOM/COUNTER/4-4-2 | 1000 | 904/449/647 | 0.564 [0.544, 0.584] **≠0.5** | 0.183 [0.108, 0.258] | 0.516 [0.498, 0.535] | 2.86 | 32.4 | 84.7 | 8.02 |
| REACTIVE/COUNTER/4-4-2 vs RANDOM/POSSESSION/4-2-3-1 | 1000 | 1051/475/474 | 0.644 [0.626, 0.663] **≠0.5** | 0.555 [0.479, 0.630] | 0.508 [0.491, 0.526] | 2.91 | 34.2 | 84.3 | 7.22 |
| COUNTER/POSSESSION/4-2-3-1 vs RANDOM/COUNTER/4-4-2 | 1000 | 814/471/715 | 0.525 [0.505, 0.544] **≠0.5** | 0.113 [0.034, 0.191] | 0.506 [0.488, 0.525] | 2.92 | 34.5 | 84.4 | 7.54 |
| COUNTER/COUNTER/4-4-2 vs RANDOM/POSSESSION/4-2-3-1 | 1000 | 925/454/621 | 0.576 [0.556, 0.596] **≠0.5** | 0.334 [0.257, 0.411] | 0.485 [0.467, 0.503] | 2.91 | 33.7 | 84.7 | 6.09 |
| COUNTER/POSSESSION/4-2-3-1 vs REACTIVE/COUNTER/4-4-2 | 1000 | 608/420/972 | 0.409 [0.390, 0.428] **≠0.5** | -0.280 [-0.353, -0.206] | 0.506 [0.487, 0.524] | 2.89 | 34.8 | 84.5 | 6.08 |
| COUNTER/COUNTER/4-4-2 vs REACTIVE/POSSESSION/4-2-3-1 | 1000 | 738/448/814 | 0.481 [0.461, 0.501] | 0.022 [-0.054, 0.097] | 0.507 [0.488, 0.526] | 2.76 | 33.8 | 84.6 | 4.80 |

## Strategy distribution (rounds in force, all games)

- **COUNTER**: {afterRegain=COUNTER=26702, afterRegain=SECURE=93298, attackFocus=BALANCED=96490, attackFocus=LEFT=14306, attackFocus=RIGHT=9204, buildUp=DIRECT=71266, buildUp=MIXED=29518, buildUp=SHORT=19216, defensivePosture=HIGH=21029, defensivePosture=LOW=44975, defensivePosture=MID=53996, defensiveWidth=BALANCED=32384, defensiveWidth=NARROW=69318, defensiveWidth=WIDE=18298, formation=4-2-3-1=60000, formation=4-4-2=60000, targetedOrder=MARK_PLAYER=90988, targetedOrder=TARGET_DEFENDER=29012}
- **PASSIVE**: {afterRegain=SECURE=120000, attackFocus=BALANCED=120000, buildUp=MIXED=120000, defensivePosture=MID=120000, defensiveWidth=BALANCED=120000, formation=4-2-3-1=60000, formation=4-4-2=60000, targetedOrder=NONE=120000}
- **RANDOM**: {afterRegain=COUNTER=60040, afterRegain=SECURE=59960, attackFocus=BALANCED=29712, attackFocus=CENTER=29996, attackFocus=LEFT=30692, attackFocus=RIGHT=29600, buildUp=DIRECT=39064, buildUp=MIXED=40472, buildUp=SHORT=40464, defensivePosture=HIGH=39800, defensivePosture=LOW=40436, defensivePosture=MID=39764, defensiveWidth=BALANCED=40180, defensiveWidth=NARROW=39728, defensiveWidth=WIDE=40092, formation=4-2-3-1=40036, formation=4-3-3=40344, formation=4-4-2=39620, targetedOrder=MARK_PLAYER=30480, targetedOrder=NONE=59796, targetedOrder=TARGET_DEFENDER=29724}
- **REACTIVE**: {afterRegain=COUNTER=50890, afterRegain=SECURE=69110, attackFocus=BALANCED=120000, buildUp=DIRECT=67241, buildUp=MIXED=52759, defensivePosture=HIGH=50890, defensivePosture=LOW=49584, defensivePosture=MID=19526, defensiveWidth=BALANCED=47984, defensiveWidth=NARROW=72016, formation=4-2-3-1=60000, formation=4-4-2=60000, targetedOrder=NONE=120000}
