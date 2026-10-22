# Suite `policies`

engine `0.3.0-zone-v0`, balance `balance-0.3.0-unvalidated`, config hash `abfbfaec4d7ce882`, 1000 pairs per matchup, base seed 1.

Intervals are 95% normal-approximation CIs over **pairs** (each seed played twice with sides swapped).

| Matchup (A vs B) | Pairs | A W/D/L | A points share | A goal diff/game | BLUE points share | Goals/game | Shots/game | Pass % | Offsides/game |
|---|---:|---|---|---|---|---:|---:|---:|---:|
| PASSIVE/BALANCED/4-3-3 vs PASSIVE/BALANCED/4-3-3 | 1000 | 704/592/704 | 0.500 [0.500, 0.500] | 0.000 [0.000, 0.000] | 0.511 [0.485, 0.537] | 2.11 | 21.5 | 83.5 | 4.17 |
| RANDOM/BALANCED/4-3-3 vs PASSIVE/BALANCED/4-3-3 | 1000 | 444/487/1069 | 0.344 [0.324, 0.363] **≠0.5** | -0.622 [-0.698, -0.545] | 0.499 [0.483, 0.515] | 2.35 | 23.8 | 81.6 | 4.59 |
| REACTIVE/BALANCED/4-3-3 vs PASSIVE/BALANCED/4-3-3 | 1000 | 667/719/614 | 0.513 [0.496, 0.531] | 0.018 [-0.039, 0.075] | 0.502 [0.484, 0.519] | 2.75 | 24.2 | 80.6 | 8.50 |
| COUNTER/BALANCED/4-3-3 vs PASSIVE/BALANCED/4-3-3 | 1000 | 944/557/499 | 0.611 [0.593, 0.630] **≠0.5** | 0.445 [0.378, 0.511] | 0.515 [0.498, 0.532] | 2.29 | 25.1 | 82.3 | 3.23 |
| RANDOM/BALANCED/4-3-3 vs RANDOM/BALANCED/4-3-3 | 1000 | 718/517/765 | 0.488 [0.467, 0.509] | -0.048 [-0.132, 0.037] | 0.505 [0.488, 0.521] | 2.61 | 27.9 | 80.1 | 4.96 |
| REACTIVE/BALANCED/4-3-3 vs RANDOM/BALANCED/4-3-3 | 1000 | 1120/513/367 | 0.688 [0.670, 0.707] **≠0.5** | 0.737 [0.662, 0.812] | 0.487 [0.471, 0.502] | 3.33 | 29.9 | 79.3 | 6.87 |
| COUNTER/BALANCED/4-3-3 vs RANDOM/BALANCED/4-3-3 | 1000 | 936/447/617 | 0.580 [0.560, 0.600] **≠0.5** | 0.319 [0.233, 0.404] | 0.504 [0.486, 0.522] | 2.97 | 29.6 | 80.0 | 4.08 |
| REACTIVE/BALANCED/4-3-3 vs REACTIVE/BALANCED/4-3-3 | 1000 | 620/760/620 | 0.500 [0.500, 0.500] | 0.000 [0.000, 0.000] | 0.512 [0.488, 0.536] | 4.91 | 34.6 | 77.6 | 8.72 |
| COUNTER/BALANCED/4-3-3 vs REACTIVE/BALANCED/4-3-3 | 1000 | 266/428/1306 | 0.240 [0.224, 0.256] **≠0.5** | -0.886 [-0.950, -0.821] | 0.500 [0.484, 0.515] | 3.34 | 37.4 | 79.2 | 4.36 |
| COUNTER/BALANCED/4-3-3 vs COUNTER/BALANCED/4-3-3 | 1000 | 745/510/745 | 0.500 [0.500, 0.500] | 0.000 [0.000, 0.000] | 0.510 [0.483, 0.536] | 2.71 | 34.0 | 80.7 | 2.40 |

## Strategy distribution (rounds in force, all games)

- **COUNTER**: {afterRegain=COUNTER=14110, afterRegain=SECURE=85890, attackFocus=BALANCED=64722, attackFocus=LEFT=20822, attackFocus=RIGHT=14456, buildUp=DIRECT=40468, buildUp=MIXED=42737, buildUp=SHORT=16795, defensivePosture=HIGH=17314, defensivePosture=LOW=26647, defensivePosture=MID=56039, defensiveWidth=BALANCED=61780, defensiveWidth=NARROW=26253, defensiveWidth=WIDE=11967, formation=4-3-3=100000, targetedOrder=MARK_PLAYER=85506, targetedOrder=TARGET_DEFENDER=14494}
- **PASSIVE**: {afterRegain=SECURE=100000, attackFocus=BALANCED=100000, buildUp=MIXED=100000, defensivePosture=MID=100000, defensiveWidth=BALANCED=100000, formation=4-3-3=100000, targetedOrder=NONE=100000}
- **RANDOM**: {afterRegain=COUNTER=50068, afterRegain=SECURE=49932, attackFocus=BALANCED=25022, attackFocus=CENTER=24780, attackFocus=LEFT=25044, attackFocus=RIGHT=25154, buildUp=DIRECT=33508, buildUp=MIXED=33076, buildUp=SHORT=33416, defensivePosture=HIGH=33278, defensivePosture=LOW=33340, defensivePosture=MID=33382, defensiveWidth=BALANCED=33778, defensiveWidth=NARROW=33002, defensiveWidth=WIDE=33220, formation=4-2-3-1=33050, formation=4-3-3=33666, formation=4-4-2=33284, targetedOrder=MARK_PLAYER=25344, targetedOrder=NONE=49466, targetedOrder=TARGET_DEFENDER=25190}
- **REACTIVE**: {afterRegain=COUNTER=50335, afterRegain=SECURE=49665, attackFocus=BALANCED=100000, buildUp=DIRECT=59675, buildUp=MIXED=40325, defensivePosture=HIGH=50335, defensivePosture=LOW=35639, defensivePosture=MID=14026, defensiveWidth=BALANCED=54998, defensiveWidth=NARROW=45002, formation=4-3-3=100000, targetedOrder=NONE=100000}
