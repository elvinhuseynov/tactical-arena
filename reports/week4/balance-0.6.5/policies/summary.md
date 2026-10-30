# Suite `policies`

engine `0.6.5-zone-v0`, balance `balance-0.6.5-unvalidated`, config hash `3cdd9005806d6484`, 1000 pairs per matchup, base seed 1.

Intervals are 95% normal-approximation CIs over **pairs** (each seed played twice with sides swapped).

| Matchup (A vs B) | Pairs | A W/D/L | A points share | A goal diff/game | BLUE points share | Goals/game | Shots/game | Pass % | Offsides/game |
|---|---:|---|---|---|---|---:|---:|---:|---:|
| PASSIVE/BALANCED/4-3-3 vs PASSIVE/BALANCED/4-3-3 | 1000 | 728/544/728 | 0.500 [0.500, 0.500] | 0.000 [0.000, 0.000] | 0.496 [0.470, 0.522] | 2.49 | 27.6 | 84.1 | 1.23 |
| RANDOM/BALANCED/4-3-3 vs PASSIVE/BALANCED/4-3-3 | 1000 | 760/491/749 | 0.503 [0.484, 0.522] | 0.007 [-0.065, 0.079] | 0.506 [0.487, 0.525] | 2.63 | 31.9 | 81.1 | 3.40 |
| REACTIVE/BALANCED/4-3-3 vs PASSIVE/BALANCED/4-3-3 | 1000 | 1016/427/557 | 0.615 [0.597, 0.633] **≠0.5** | 0.250 [0.184, 0.316] | 0.506 [0.486, 0.525] | 2.96 | 33.0 | 79.1 | 3.83 |
| COUNTER/BALANCED/4-3-3 vs PASSIVE/BALANCED/4-3-3 | 1000 | 800/534/666 | 0.534 [0.514, 0.553] **≠0.5** | 0.195 [0.118, 0.271] | 0.511 [0.492, 0.529] | 3.17 | 33.7 | 80.2 | 4.59 |
| RANDOM/BALANCED/4-3-3 vs RANDOM/BALANCED/4-3-3 | 1000 | 733/516/751 | 0.496 [0.476, 0.515] | -0.023 [-0.098, 0.053] | 0.495 [0.477, 0.513] | 2.71 | 35.5 | 78.9 | 5.67 |
| REACTIVE/BALANCED/4-3-3 vs RANDOM/BALANCED/4-3-3 | 1000 | 1166/409/425 | 0.685 [0.667, 0.703] **≠0.5** | 0.603 [0.533, 0.672] | 0.490 [0.473, 0.508] | 2.98 | 35.0 | 77.7 | 6.49 |
| COUNTER/BALANCED/4-3-3 vs RANDOM/BALANCED/4-3-3 | 1000 | 840/572/588 | 0.563 [0.544, 0.582] **≠0.5** | 0.290 [0.216, 0.364] | 0.511 [0.493, 0.529] | 2.69 | 33.5 | 79.0 | 5.64 |
| REACTIVE/BALANCED/4-3-3 vs REACTIVE/BALANCED/4-3-3 | 1000 | 731/538/731 | 0.500 [0.500, 0.500] | 0.000 [0.000, 0.000] | 0.514 [0.487, 0.540] | 3.52 | 36.2 | 73.0 | 8.04 |
| COUNTER/BALANCED/4-3-3 vs REACTIVE/BALANCED/4-3-3 | 1000 | 552/501/947 | 0.401 [0.382, 0.420] **≠0.5** | -0.230 [-0.299, -0.161] | 0.503 [0.485, 0.521] | 2.79 | 32.3 | 76.6 | 6.20 |
| COUNTER/BALANCED/4-3-3 vs COUNTER/BALANCED/4-3-3 | 1000 | 710/580/710 | 0.500 [0.500, 0.500] | 0.000 [0.000, 0.000] | 0.503 [0.477, 0.529] | 2.50 | 29.4 | 79.7 | 4.90 |

## Strategy distribution (rounds in force, all games)

- **COUNTER**: {afterRegain=COUNTER=24039, afterRegain=SECURE=75961, attackFocus=BALANCED=73363, attackFocus=LEFT=14675, attackFocus=RIGHT=11962, buildUp=DIRECT=58623, buildUp=MIXED=22999, buildUp=SHORT=18378, defensivePosture=HIGH=22935, defensivePosture=LOW=40731, defensivePosture=MID=36334, defensiveWidth=BALANCED=31889, defensiveWidth=NARROW=34428, defensiveWidth=WIDE=33683, formation=4-3-3=100000, targetedOrder=MARK_PLAYER=61078, targetedOrder=TARGET_DEFENDER=38922}
- **PASSIVE**: {afterRegain=SECURE=100000, attackFocus=BALANCED=100000, buildUp=MIXED=100000, defensivePosture=MID=100000, defensiveWidth=BALANCED=100000, formation=4-3-3=100000, targetedOrder=NONE=100000}
- **RANDOM**: {afterRegain=COUNTER=50068, afterRegain=SECURE=49932, attackFocus=BALANCED=25022, attackFocus=CENTER=24780, attackFocus=LEFT=25044, attackFocus=RIGHT=25154, buildUp=DIRECT=33508, buildUp=MIXED=33076, buildUp=SHORT=33416, defensivePosture=HIGH=33278, defensivePosture=LOW=33340, defensivePosture=MID=33382, defensiveWidth=BALANCED=33778, defensiveWidth=NARROW=33002, defensiveWidth=WIDE=33220, formation=4-2-3-1=33050, formation=4-3-3=33666, formation=4-4-2=33284, targetedOrder=MARK_PLAYER=25344, targetedOrder=NONE=49466, targetedOrder=TARGET_DEFENDER=25190}
- **REACTIVE**: {afterRegain=COUNTER=46086, afterRegain=SECURE=53914, attackFocus=BALANCED=100000, buildUp=DIRECT=62007, buildUp=MIXED=37993, defensivePosture=HIGH=46086, defensivePosture=LOW=39594, defensivePosture=MID=14320, defensiveWidth=BALANCED=40854, defensiveWidth=NARROW=59146, formation=4-3-3=100000, targetedOrder=NONE=100000}
