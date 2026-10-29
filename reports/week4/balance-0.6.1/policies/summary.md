# Suite `policies`

engine `0.6.1-zone-v0`, balance `balance-0.6.1-unvalidated`, config hash `42d6766fa3874fdd`, 1000 pairs per matchup, base seed 1.

Intervals are 95% normal-approximation CIs over **pairs** (each seed played twice with sides swapped).

| Matchup (A vs B) | Pairs | A W/D/L | A points share | A goal diff/game | BLUE points share | Goals/game | Shots/game | Pass % | Offsides/game |
|---|---:|---|---|---|---|---:|---:|---:|---:|
| PASSIVE/BALANCED/4-3-3 vs PASSIVE/BALANCED/4-3-3 | 1000 | 726/548/726 | 0.500 [0.500, 0.500] | 0.000 [0.000, 0.000] | 0.510 [0.484, 0.536] | 2.61 | 23.9 | 87.7 | 3.10 |
| RANDOM/BALANCED/4-3-3 vs PASSIVE/BALANCED/4-3-3 | 1000 | 688/594/718 | 0.493 [0.474, 0.511] | -0.002 [-0.071, 0.068] | 0.494 [0.476, 0.512] | 2.27 | 24.2 | 85.6 | 4.98 |
| REACTIVE/BALANCED/4-3-3 vs PASSIVE/BALANCED/4-3-3 | 1000 | 1092/488/420 | 0.668 [0.651, 0.685] **≠0.5** | 0.530 [0.470, 0.589] | 0.500 [0.482, 0.518] | 2.53 | 25.6 | 84.7 | 5.94 |
| COUNTER/BALANCED/4-3-3 vs PASSIVE/BALANCED/4-3-3 | 1000 | 814/583/603 | 0.553 [0.534, 0.571] **≠0.5** | 0.236 [0.169, 0.303] | 0.485 [0.466, 0.503] | 2.61 | 24.6 | 86.4 | 5.59 |
| RANDOM/BALANCED/4-3-3 vs RANDOM/BALANCED/4-3-3 | 1000 | 695/545/760 | 0.484 [0.464, 0.503] | -0.080 [-0.151, -0.009] | 0.501 [0.483, 0.519] | 2.40 | 26.2 | 84.8 | 6.97 |
| REACTIVE/BALANCED/4-3-3 vs RANDOM/BALANCED/4-3-3 | 1000 | 1095/492/413 | 0.671 [0.653, 0.688] **≠0.5** | 0.588 [0.525, 0.651] | 0.510 [0.493, 0.527] | 2.62 | 27.5 | 83.6 | 9.48 |
| COUNTER/BALANCED/4-3-3 vs RANDOM/BALANCED/4-3-3 | 1000 | 842/596/562 | 0.570 [0.552, 0.588] **≠0.5** | 0.268 [0.200, 0.336] | 0.499 [0.481, 0.516] | 2.37 | 25.9 | 84.4 | 8.72 |
| REACTIVE/BALANCED/4-3-3 vs REACTIVE/BALANCED/4-3-3 | 1000 | 742/516/742 | 0.500 [0.500, 0.500] | 0.000 [0.000, 0.000] | 0.497 [0.470, 0.524] | 2.66 | 27.5 | 82.2 | 14.05 |
| COUNTER/BALANCED/4-3-3 vs REACTIVE/BALANCED/4-3-3 | 1000 | 481/526/993 | 0.372 [0.354, 0.390] **≠0.5** | -0.416 [-0.478, -0.354] | 0.503 [0.485, 0.520] | 2.45 | 26.2 | 83.8 | 8.74 |
| COUNTER/BALANCED/4-3-3 vs COUNTER/BALANCED/4-3-3 | 1000 | 694/612/694 | 0.500 [0.500, 0.500] | 0.000 [0.000, 0.000] | 0.491 [0.465, 0.517] | 2.22 | 23.5 | 85.2 | 7.82 |

## Strategy distribution (rounds in force, all games)

- **COUNTER**: {afterRegain=COUNTER=26563, afterRegain=SECURE=73437, attackFocus=BALANCED=48536, attackFocus=LEFT=37487, attackFocus=RIGHT=13977, buildUp=DIRECT=44904, buildUp=MIXED=39379, buildUp=SHORT=15717, defensivePosture=HIGH=27047, defensivePosture=LOW=30036, defensivePosture=MID=42917, defensiveWidth=BALANCED=31971, defensiveWidth=NARROW=26446, defensiveWidth=WIDE=41583, formation=4-3-3=100000, targetedOrder=MARK_PLAYER=73334, targetedOrder=TARGET_DEFENDER=26666}
- **PASSIVE**: {afterRegain=SECURE=100000, attackFocus=BALANCED=100000, buildUp=MIXED=100000, defensivePosture=MID=100000, defensiveWidth=BALANCED=100000, formation=4-3-3=100000, targetedOrder=NONE=100000}
- **RANDOM**: {afterRegain=COUNTER=50068, afterRegain=SECURE=49932, attackFocus=BALANCED=25022, attackFocus=CENTER=24780, attackFocus=LEFT=25044, attackFocus=RIGHT=25154, buildUp=DIRECT=33508, buildUp=MIXED=33076, buildUp=SHORT=33416, defensivePosture=HIGH=33278, defensivePosture=LOW=33340, defensivePosture=MID=33382, defensiveWidth=BALANCED=33778, defensiveWidth=NARROW=33002, defensiveWidth=WIDE=33220, formation=4-2-3-1=33050, formation=4-3-3=33666, formation=4-4-2=33284, targetedOrder=MARK_PLAYER=25344, targetedOrder=NONE=49466, targetedOrder=TARGET_DEFENDER=25190}
- **REACTIVE**: {afterRegain=COUNTER=53067, afterRegain=SECURE=46933, attackFocus=BALANCED=100000, buildUp=DIRECT=64453, buildUp=MIXED=35547, defensivePosture=HIGH=53067, defensivePosture=LOW=33538, defensivePosture=MID=13395, defensiveWidth=BALANCED=46626, defensiveWidth=NARROW=53374, formation=4-3-3=100000, targetedOrder=NONE=100000}
