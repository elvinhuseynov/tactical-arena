# Suite `policies`

engine `0.6.3-zone-v0`, balance `balance-0.6.3-unvalidated`, config hash `ee0b4f238afa04f5`, 1000 pairs per matchup, base seed 1.

Intervals are 95% normal-approximation CIs over **pairs** (each seed played twice with sides swapped).

| Matchup (A vs B) | Pairs | A W/D/L | A points share | A goal diff/game | BLUE points share | Goals/game | Shots/game | Pass % | Offsides/game |
|---|---:|---|---|---|---|---:|---:|---:|---:|
| PASSIVE/BALANCED/4-3-3 vs PASSIVE/BALANCED/4-3-3 | 1000 | 732/536/732 | 0.500 [0.500, 0.500] | 0.000 [0.000, 0.000] | 0.489 [0.462, 0.516] | 2.56 | 23.6 | 86.4 | 3.05 |
| RANDOM/BALANCED/4-3-3 vs PASSIVE/BALANCED/4-3-3 | 1000 | 676/564/760 | 0.479 [0.460, 0.498] **≠0.5** | -0.078 [-0.146, -0.010] | 0.503 [0.485, 0.520] | 2.17 | 25.0 | 85.6 | 4.91 |
| REACTIVE/BALANCED/4-3-3 vs PASSIVE/BALANCED/4-3-3 | 1000 | 1062/381/557 | 0.626 [0.608, 0.644] **≠0.5** | 0.341 [0.275, 0.406] | 0.496 [0.476, 0.516] | 2.49 | 26.4 | 84.8 | 5.78 |
| COUNTER/BALANCED/4-3-3 vs PASSIVE/BALANCED/4-3-3 | 1000 | 849/483/668 | 0.545 [0.527, 0.564] **≠0.5** | 0.222 [0.152, 0.292] | 0.500 [0.480, 0.519] | 2.89 | 28.3 | 84.6 | 6.73 |
| RANDOM/BALANCED/4-3-3 vs RANDOM/BALANCED/4-3-3 | 1000 | 718/581/701 | 0.504 [0.486, 0.523] | 0.024 [-0.041, 0.088] | 0.492 [0.474, 0.511] | 2.18 | 27.9 | 84.7 | 6.74 |
| REACTIVE/BALANCED/4-3-3 vs RANDOM/BALANCED/4-3-3 | 1000 | 1127/406/467 | 0.665 [0.646, 0.684] **≠0.5** | 0.548 [0.482, 0.614] | 0.499 [0.481, 0.516] | 2.44 | 28.6 | 83.9 | 8.57 |
| COUNTER/BALANCED/4-3-3 vs RANDOM/BALANCED/4-3-3 | 1000 | 880/587/533 | 0.587 [0.569, 0.605] **≠0.5** | 0.306 [0.241, 0.371] | 0.498 [0.480, 0.516] | 2.27 | 27.4 | 84.5 | 7.59 |
| REACTIVE/BALANCED/4-3-3 vs REACTIVE/BALANCED/4-3-3 | 1000 | 778/444/778 | 0.500 [0.500, 0.500] | 0.000 [0.000, 0.000] | 0.472 [0.445, 0.499] **≠0.5** | 2.69 | 28.6 | 82.4 | 11.70 |
| COUNTER/BALANCED/4-3-3 vs REACTIVE/BALANCED/4-3-3 | 1000 | 685/469/846 | 0.460 [0.440, 0.479] **≠0.5** | -0.068 [-0.131, -0.004] | 0.502 [0.483, 0.521] | 2.13 | 25.1 | 84.2 | 8.69 |
| COUNTER/BALANCED/4-3-3 vs COUNTER/BALANCED/4-3-3 | 1000 | 715/570/715 | 0.500 [0.500, 0.500] | 0.000 [0.000, 0.000] | 0.510 [0.483, 0.536] | 2.08 | 24.3 | 85.3 | 6.69 |

## Strategy distribution (rounds in force, all games)

- **COUNTER**: {afterRegain=COUNTER=24353, afterRegain=SECURE=75647, attackFocus=BALANCED=76378, attackFocus=LEFT=13350, attackFocus=RIGHT=10272, buildUp=DIRECT=57094, buildUp=MIXED=25229, buildUp=SHORT=17677, defensivePosture=HIGH=27060, defensivePosture=LOW=38158, defensivePosture=MID=34782, defensiveWidth=BALANCED=37054, defensiveWidth=NARROW=31287, defensiveWidth=WIDE=31659, formation=4-3-3=100000, targetedOrder=MARK_PLAYER=66005, targetedOrder=TARGET_DEFENDER=33995}
- **PASSIVE**: {afterRegain=SECURE=100000, attackFocus=BALANCED=100000, buildUp=MIXED=100000, defensivePosture=MID=100000, defensiveWidth=BALANCED=100000, formation=4-3-3=100000, targetedOrder=NONE=100000}
- **RANDOM**: {afterRegain=COUNTER=50068, afterRegain=SECURE=49932, attackFocus=BALANCED=25022, attackFocus=CENTER=24780, attackFocus=LEFT=25044, attackFocus=RIGHT=25154, buildUp=DIRECT=33508, buildUp=MIXED=33076, buildUp=SHORT=33416, defensivePosture=HIGH=33278, defensivePosture=LOW=33340, defensivePosture=MID=33382, defensiveWidth=BALANCED=33778, defensiveWidth=NARROW=33002, defensiveWidth=WIDE=33220, formation=4-2-3-1=33050, formation=4-3-3=33666, formation=4-4-2=33284, targetedOrder=MARK_PLAYER=25344, targetedOrder=NONE=49466, targetedOrder=TARGET_DEFENDER=25190}
- **REACTIVE**: {afterRegain=COUNTER=52359, afterRegain=SECURE=47641, attackFocus=BALANCED=100000, buildUp=DIRECT=65903, buildUp=MIXED=34097, defensivePosture=HIGH=52359, defensivePosture=LOW=34477, defensivePosture=MID=13164, defensiveWidth=BALANCED=44299, defensiveWidth=NARROW=55701, formation=4-3-3=100000, targetedOrder=NONE=100000}
