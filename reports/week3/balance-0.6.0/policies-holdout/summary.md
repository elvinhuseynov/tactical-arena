# Suite `policies-holdout`

engine `0.6.0-zone-v0`, balance `balance-0.6.0-unvalidated`, config hash `f58ae5666ed9c165`, 1000 pairs per matchup, base seed 1000001.

Intervals are 95% normal-approximation CIs over **pairs** (each seed played twice with sides swapped).

| Matchup (A vs B) | Pairs | A W/D/L | A points share | A goal diff/game | BLUE points share | Goals/game | Shots/game | Pass % | Offsides/game |
|---|---:|---|---|---|---|---:|---:|---:|---:|
| RANDOM/POSSESSION/4-2-3-1 vs PASSIVE/COUNTER/4-4-2 | 1000 | 454/418/1128 | 0.332 [0.313, 0.350] **≠0.5** | -0.846 [-0.933, -0.758] | 0.502 [0.485, 0.519] | 3.46 | 33.4 | 85.9 | 3.99 |
| RANDOM/COUNTER/4-4-2 vs PASSIVE/POSSESSION/4-2-3-1 | 1000 | 735/498/767 | 0.492 [0.472, 0.512] | 0.002 [-0.078, 0.081] | 0.499 [0.481, 0.517] | 3.21 | 32.3 | 84.5 | 5.13 |
| REACTIVE/POSSESSION/4-2-3-1 vs PASSIVE/COUNTER/4-4-2 | 1000 | 604/500/896 | 0.427 [0.408, 0.446] **≠0.5** | -0.414 [-0.490, -0.337] | 0.512 [0.494, 0.529] | 3.35 | 32.2 | 84.8 | 5.35 |
| REACTIVE/COUNTER/4-4-2 vs PASSIVE/POSSESSION/4-2-3-1 | 1000 | 855/476/669 | 0.547 [0.528, 0.565] **≠0.5** | 0.135 [0.058, 0.212] | 0.478 [0.458, 0.498] **≠0.5** | 3.67 | 34.6 | 83.5 | 5.13 |
| COUNTER/POSSESSION/4-2-3-1 vs PASSIVE/COUNTER/4-4-2 | 1000 | 746/364/890 | 0.464 [0.444, 0.484] **≠0.5** | -0.241 [-0.338, -0.143] | 0.510 [0.490, 0.529] | 4.93 | 44.8 | 84.4 | 3.26 |
| COUNTER/COUNTER/4-4-2 vs PASSIVE/POSSESSION/4-2-3-1 | 1000 | 842/463/695 | 0.537 [0.517, 0.556] **≠0.5** | 0.143 [0.058, 0.227] | 0.506 [0.487, 0.525] | 3.83 | 36.9 | 85.4 | 2.14 |
| REACTIVE/POSSESSION/4-2-3-1 vs RANDOM/COUNTER/4-4-2 | 1000 | 845/450/705 | 0.535 [0.515, 0.555] **≠0.5** | 0.058 [-0.018, 0.134] | 0.510 [0.491, 0.528] | 3.22 | 31.4 | 83.9 | 8.56 |
| REACTIVE/COUNTER/4-4-2 vs RANDOM/POSSESSION/4-2-3-1 | 1000 | 1113/453/434 | 0.670 [0.652, 0.688] **≠0.5** | 0.696 [0.621, 0.771] | 0.507 [0.489, 0.524] | 3.41 | 32.9 | 84.0 | 7.40 |
| COUNTER/POSSESSION/4-2-3-1 vs RANDOM/COUNTER/4-4-2 | 1000 | 611/455/934 | 0.419 [0.399, 0.439] **≠0.5** | -0.397 [-0.490, -0.304] | 0.492 [0.474, 0.509] | 3.72 | 36.2 | 83.7 | 6.41 |
| COUNTER/COUNTER/4-4-2 vs RANDOM/POSSESSION/4-2-3-1 | 1000 | 807/453/740 | 0.517 [0.497, 0.537] | 0.091 [-0.000, 0.181] | 0.490 [0.472, 0.509] | 3.63 | 34.7 | 84.6 | 5.37 |
| COUNTER/POSSESSION/4-2-3-1 vs REACTIVE/COUNTER/4-4-2 | 1000 | 237/350/1413 | 0.206 [0.191, 0.221] **≠0.5** | -1.171 [-1.242, -1.099] | 0.498 [0.483, 0.513] | 4.37 | 38.9 | 84.1 | 4.17 |
| COUNTER/COUNTER/4-4-2 vs REACTIVE/POSSESSION/4-2-3-1 | 1000 | 393/438/1169 | 0.306 [0.288, 0.324] **≠0.5** | -0.714 [-0.787, -0.641] | 0.499 [0.482, 0.515] | 3.96 | 38.0 | 84.3 | 3.67 |

## Strategy distribution (rounds in force, all games)

- **COUNTER**: {afterRegain=COUNTER=31290, afterRegain=SECURE=88710, attackFocus=BALANCED=100275, attackFocus=LEFT=13945, attackFocus=RIGHT=5780, buildUp=DIRECT=53532, buildUp=MIXED=44425, buildUp=SHORT=22043, defensivePosture=HIGH=25749, defensivePosture=LOW=31673, defensivePosture=MID=62578, defensiveWidth=BALANCED=30802, defensiveWidth=NARROW=68514, defensiveWidth=WIDE=20684, formation=4-2-3-1=60000, formation=4-4-2=60000, targetedOrder=MARK_PLAYER=89817, targetedOrder=TARGET_DEFENDER=30183}
- **PASSIVE**: {afterRegain=SECURE=120000, attackFocus=BALANCED=120000, buildUp=MIXED=120000, defensivePosture=MID=120000, defensiveWidth=BALANCED=120000, formation=4-2-3-1=60000, formation=4-4-2=60000, targetedOrder=NONE=120000}
- **RANDOM**: {afterRegain=COUNTER=60040, afterRegain=SECURE=59960, attackFocus=BALANCED=29712, attackFocus=CENTER=29996, attackFocus=LEFT=30692, attackFocus=RIGHT=29600, buildUp=DIRECT=39064, buildUp=MIXED=40472, buildUp=SHORT=40464, defensivePosture=HIGH=39800, defensivePosture=LOW=40436, defensivePosture=MID=39764, defensiveWidth=BALANCED=40180, defensiveWidth=NARROW=39728, defensiveWidth=WIDE=40092, formation=4-2-3-1=40036, formation=4-3-3=40344, formation=4-4-2=39620, targetedOrder=MARK_PLAYER=30480, targetedOrder=NONE=59796, targetedOrder=TARGET_DEFENDER=29724}
- **REACTIVE**: {afterRegain=COUNTER=48803, afterRegain=SECURE=71197, attackFocus=BALANCED=120000, buildUp=DIRECT=62785, buildUp=MIXED=57215, defensivePosture=HIGH=48803, defensivePosture=LOW=51890, defensivePosture=MID=19307, defensiveWidth=BALANCED=48461, defensiveWidth=NARROW=71539, formation=4-2-3-1=60000, formation=4-4-2=60000, targetedOrder=NONE=120000}
