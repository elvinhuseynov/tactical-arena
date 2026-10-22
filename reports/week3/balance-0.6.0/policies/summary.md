# Suite `policies`

engine `0.6.0-zone-v0`, balance `balance-0.6.0-unvalidated`, config hash `f58ae5666ed9c165`, 1000 pairs per matchup, base seed 1.

Intervals are 95% normal-approximation CIs over **pairs** (each seed played twice with sides swapped).

| Matchup (A vs B) | Pairs | A W/D/L | A points share | A goal diff/game | BLUE points share | Goals/game | Shots/game | Pass % | Offsides/game |
|---|---:|---|---|---|---|---:|---:|---:|---:|
| PASSIVE/BALANCED/4-3-3 vs PASSIVE/BALANCED/4-3-3 | 1000 | 730/540/730 | 0.500 [0.500, 0.500] | 0.000 [0.000, 0.000] | 0.526 [0.500, 0.552] | 2.78 | 23.6 | 87.7 | 3.04 |
| RANDOM/BALANCED/4-3-3 vs PASSIVE/BALANCED/4-3-3 | 1000 | 727/535/738 | 0.497 [0.478, 0.517] | 0.006 [-0.067, 0.079] | 0.518 [0.500, 0.536] | 2.53 | 24.2 | 85.5 | 4.90 |
| REACTIVE/BALANCED/4-3-3 vs PASSIVE/BALANCED/4-3-3 | 1000 | 1153/446/401 | 0.688 [0.671, 0.705] **≠0.5** | 0.603 [0.541, 0.664] | 0.505 [0.487, 0.523] | 2.69 | 25.5 | 84.7 | 5.76 |
| COUNTER/BALANCED/4-3-3 vs PASSIVE/BALANCED/4-3-3 | 1000 | 829/579/592 | 0.559 [0.541, 0.578] **≠0.5** | 0.287 [0.215, 0.358] | 0.499 [0.481, 0.517] | 2.88 | 27.6 | 86.3 | 3.11 |
| RANDOM/BALANCED/4-3-3 vs RANDOM/BALANCED/4-3-3 | 1000 | 744/543/713 | 0.508 [0.489, 0.527] | 0.040 [-0.033, 0.113] | 0.488 [0.470, 0.506] | 2.65 | 27.0 | 84.6 | 6.73 |
| REACTIVE/BALANCED/4-3-3 vs RANDOM/BALANCED/4-3-3 | 1000 | 1236/405/359 | 0.719 [0.702, 0.737] **≠0.5** | 0.788 [0.721, 0.854] | 0.496 [0.480, 0.513] | 2.86 | 27.4 | 83.7 | 8.81 |
| COUNTER/BALANCED/4-3-3 vs RANDOM/BALANCED/4-3-3 | 1000 | 769/506/725 | 0.511 [0.491, 0.531] | 0.029 [-0.055, 0.113] | 0.507 [0.488, 0.525] | 3.07 | 30.0 | 84.0 | 6.73 |
| REACTIVE/BALANCED/4-3-3 vs REACTIVE/BALANCED/4-3-3 | 1000 | 728/544/728 | 0.500 [0.500, 0.500] | 0.000 [0.000, 0.000] | 0.489 [0.463, 0.515] | 2.84 | 27.5 | 82.2 | 13.71 |
| COUNTER/BALANCED/4-3-3 vs REACTIVE/BALANCED/4-3-3 | 1000 | 137/276/1587 | 0.138 [0.125, 0.150] **≠0.5** | -1.373 [-1.435, -1.311] | 0.492 [0.479, 0.505] | 3.58 | 31.7 | 84.4 | 5.61 |
| COUNTER/BALANCED/4-3-3 vs COUNTER/BALANCED/4-3-3 | 1000 | 703/594/703 | 0.500 [0.500, 0.500] | 0.000 [0.000, 0.000] | 0.487 [0.461, 0.512] | 3.72 | 34.9 | 84.8 | 3.14 |

## Strategy distribution (rounds in force, all games)

- **COUNTER**: {afterRegain=COUNTER=24304, afterRegain=SECURE=75696, attackFocus=BALANCED=68512, attackFocus=LEFT=23894, attackFocus=RIGHT=7594, buildUp=DIRECT=45493, buildUp=MIXED=36304, buildUp=SHORT=18203, defensivePosture=HIGH=27761, defensivePosture=LOW=30206, defensivePosture=MID=42033, defensiveWidth=BALANCED=32630, defensiveWidth=NARROW=30559, defensiveWidth=WIDE=36811, formation=4-3-3=100000, targetedOrder=MARK_PLAYER=75764, targetedOrder=TARGET_DEFENDER=24236}
- **PASSIVE**: {afterRegain=SECURE=100000, attackFocus=BALANCED=100000, buildUp=MIXED=100000, defensivePosture=MID=100000, defensiveWidth=BALANCED=100000, formation=4-3-3=100000, targetedOrder=NONE=100000}
- **RANDOM**: {afterRegain=COUNTER=50068, afterRegain=SECURE=49932, attackFocus=BALANCED=25022, attackFocus=CENTER=24780, attackFocus=LEFT=25044, attackFocus=RIGHT=25154, buildUp=DIRECT=33508, buildUp=MIXED=33076, buildUp=SHORT=33416, defensivePosture=HIGH=33278, defensivePosture=LOW=33340, defensivePosture=MID=33382, defensiveWidth=BALANCED=33778, defensiveWidth=NARROW=33002, defensiveWidth=WIDE=33220, formation=4-2-3-1=33050, formation=4-3-3=33666, formation=4-4-2=33284, targetedOrder=MARK_PLAYER=25344, targetedOrder=NONE=49466, targetedOrder=TARGET_DEFENDER=25190}
- **REACTIVE**: {afterRegain=COUNTER=49707, afterRegain=SECURE=50293, attackFocus=BALANCED=100000, buildUp=DIRECT=60810, buildUp=MIXED=39190, defensivePosture=HIGH=49707, defensivePosture=LOW=36701, defensivePosture=MID=13592, defensiveWidth=BALANCED=44491, defensiveWidth=NARROW=55509, formation=4-3-3=100000, targetedOrder=NONE=100000}
