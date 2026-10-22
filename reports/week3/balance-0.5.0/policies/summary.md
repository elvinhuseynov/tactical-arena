# Suite `policies`

engine `0.5.0-zone-v0`, balance `balance-0.5.0-unvalidated`, config hash `29298cb69e237e53`, 1000 pairs per matchup, base seed 1.

Intervals are 95% normal-approximation CIs over **pairs** (each seed played twice with sides swapped).

| Matchup (A vs B) | Pairs | A W/D/L | A points share | A goal diff/game | BLUE points share | Goals/game | Shots/game | Pass % | Offsides/game |
|---|---:|---|---|---|---|---:|---:|---:|---:|
| PASSIVE/BALANCED/4-3-3 vs PASSIVE/BALANCED/4-3-3 | 1000 | 701/598/701 | 0.500 [0.500, 0.500] | 0.000 [0.000, 0.000] | 0.503 [0.477, 0.528] | 2.30 | 24.5 | 87.8 | 2.14 |
| RANDOM/BALANCED/4-3-3 vs PASSIVE/BALANCED/4-3-3 | 1000 | 533/529/938 | 0.399 [0.380, 0.418] **≠0.5** | -0.359 [-0.428, -0.290] | 0.497 [0.479, 0.514] | 2.40 | 27.9 | 84.8 | 4.06 |
| REACTIVE/BALANCED/4-3-3 vs PASSIVE/BALANCED/4-3-3 | 1000 | 750/416/834 | 0.479 [0.460, 0.498] **≠0.5** | -0.269 [-0.344, -0.194] | 0.506 [0.486, 0.526] | 2.84 | 28.5 | 82.7 | 5.59 |
| COUNTER/BALANCED/4-3-3 vs PASSIVE/BALANCED/4-3-3 | 1000 | 820/556/624 | 0.549 [0.530, 0.568] **≠0.5** | 0.213 [0.146, 0.279] | 0.487 [0.468, 0.505] | 2.37 | 26.4 | 86.8 | 3.06 |
| RANDOM/BALANCED/4-3-3 vs RANDOM/BALANCED/4-3-3 | 1000 | 770/531/699 | 0.518 [0.498, 0.537] | 0.063 [-0.010, 0.136] | 0.497 [0.479, 0.515] | 2.60 | 32.4 | 83.7 | 5.62 |
| REACTIVE/BALANCED/4-3-3 vs RANDOM/BALANCED/4-3-3 | 1000 | 1133/447/420 | 0.678 [0.660, 0.696] **≠0.5** | 0.660 [0.586, 0.734] | 0.507 [0.490, 0.524] | 3.01 | 33.1 | 82.9 | 7.07 |
| COUNTER/BALANCED/4-3-3 vs RANDOM/BALANCED/4-3-3 | 1000 | 737/515/748 | 0.497 [0.478, 0.517] | -0.036 [-0.113, 0.042] | 0.495 [0.477, 0.514] | 2.73 | 32.6 | 83.9 | 5.26 |
| REACTIVE/BALANCED/4-3-3 vs REACTIVE/BALANCED/4-3-3 | 1000 | 738/524/738 | 0.500 [0.500, 0.500] | 0.000 [0.000, 0.000] | 0.498 [0.471, 0.525] | 3.31 | 34.9 | 81.6 | 9.23 |
| COUNTER/BALANCED/4-3-3 vs REACTIVE/BALANCED/4-3-3 | 1000 | 370/415/1215 | 0.289 [0.272, 0.306] **≠0.5** | -0.654 [-0.717, -0.591] | 0.499 [0.482, 0.517] | 2.89 | 33.0 | 83.9 | 4.65 |
| COUNTER/BALANCED/4-3-3 vs COUNTER/BALANCED/4-3-3 | 1000 | 733/534/733 | 0.500 [0.500, 0.500] | 0.000 [0.000, 0.000] | 0.497 [0.470, 0.523] | 2.69 | 31.7 | 84.9 | 3.17 |

## Strategy distribution (rounds in force, all games)

- **COUNTER**: {afterRegain=COUNTER=12093, afterRegain=SECURE=87907, attackFocus=BALANCED=46859, attackFocus=LEFT=28347, attackFocus=RIGHT=24794, buildUp=DIRECT=29108, buildUp=MIXED=50285, buildUp=SHORT=20607, defensivePosture=HIGH=31030, defensivePosture=LOW=25081, defensivePosture=MID=43889, defensiveWidth=BALANCED=36350, defensiveWidth=NARROW=8780, defensiveWidth=WIDE=54870, formation=4-3-3=100000, targetedOrder=MARK_PLAYER=77809, targetedOrder=TARGET_DEFENDER=22191}
- **PASSIVE**: {afterRegain=SECURE=100000, attackFocus=BALANCED=100000, buildUp=MIXED=100000, defensivePosture=MID=100000, defensiveWidth=BALANCED=100000, formation=4-3-3=100000, targetedOrder=NONE=100000}
- **RANDOM**: {afterRegain=COUNTER=50068, afterRegain=SECURE=49932, attackFocus=BALANCED=25022, attackFocus=CENTER=24780, attackFocus=LEFT=25044, attackFocus=RIGHT=25154, buildUp=DIRECT=33508, buildUp=MIXED=33076, buildUp=SHORT=33416, defensivePosture=HIGH=33278, defensivePosture=LOW=33340, defensivePosture=MID=33382, defensiveWidth=BALANCED=33778, defensiveWidth=NARROW=33002, defensiveWidth=WIDE=33220, formation=4-2-3-1=33050, formation=4-3-3=33666, formation=4-4-2=33284, targetedOrder=MARK_PLAYER=25344, targetedOrder=NONE=49466, targetedOrder=TARGET_DEFENDER=25190}
- **REACTIVE**: {afterRegain=COUNTER=46255, afterRegain=SECURE=53745, attackFocus=BALANCED=100000, buildUp=DIRECT=63169, buildUp=MIXED=36831, defensivePosture=HIGH=46255, defensivePosture=LOW=39437, defensivePosture=MID=14308, defensiveWidth=BALANCED=43796, defensiveWidth=NARROW=56204, formation=4-3-3=100000, targetedOrder=NONE=100000}
