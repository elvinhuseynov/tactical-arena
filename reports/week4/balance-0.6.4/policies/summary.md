# Suite `policies`

engine `0.6.4-zone-v0`, balance `balance-0.6.4-unvalidated`, config hash `111645163b50a808`, 1000 pairs per matchup, base seed 1.

Intervals are 95% normal-approximation CIs over **pairs** (each seed played twice with sides swapped).

| Matchup (A vs B) | Pairs | A W/D/L | A points share | A goal diff/game | BLUE points share | Goals/game | Shots/game | Pass % | Offsides/game |
|---|---:|---|---|---|---|---:|---:|---:|---:|
| PASSIVE/BALANCED/4-3-3 vs PASSIVE/BALANCED/4-3-3 | 1000 | 745/510/745 | 0.500 [0.500, 0.500] | 0.000 [0.000, 0.000] | 0.479 [0.452, 0.505] | 2.61 | 24.0 | 85.8 | 3.08 |
| RANDOM/BALANCED/4-3-3 vs PASSIVE/BALANCED/4-3-3 | 1000 | 721/549/730 | 0.498 [0.479, 0.516] | -0.008 [-0.073, 0.058] | 0.499 [0.480, 0.518] | 2.19 | 26.3 | 84.5 | 4.83 |
| REACTIVE/BALANCED/4-3-3 vs PASSIVE/BALANCED/4-3-3 | 1000 | 964/483/553 | 0.603 [0.584, 0.621] **≠0.5** | 0.271 [0.202, 0.339] | 0.485 [0.466, 0.503] | 2.74 | 29.2 | 82.6 | 5.81 |
| COUNTER/BALANCED/4-3-3 vs PASSIVE/BALANCED/4-3-3 | 1000 | 815/517/668 | 0.537 [0.518, 0.556] **≠0.5** | 0.149 [0.076, 0.222] | 0.498 [0.480, 0.517] | 2.90 | 29.2 | 83.5 | 6.73 |
| RANDOM/BALANCED/4-3-3 vs RANDOM/BALANCED/4-3-3 | 1000 | 724/586/690 | 0.509 [0.490, 0.527] | 0.010 [-0.055, 0.075] | 0.508 [0.490, 0.526] | 2.15 | 28.7 | 83.7 | 6.87 |
| REACTIVE/BALANCED/4-3-3 vs RANDOM/BALANCED/4-3-3 | 1000 | 1151/445/404 | 0.687 [0.669, 0.705] **≠0.5** | 0.636 [0.567, 0.705] | 0.513 [0.496, 0.530] | 2.54 | 30.0 | 82.4 | 8.33 |
| COUNTER/BALANCED/4-3-3 vs RANDOM/BALANCED/4-3-3 | 1000 | 815/612/573 | 0.561 [0.542, 0.579] **≠0.5** | 0.253 [0.187, 0.319] | 0.507 [0.489, 0.525] | 2.26 | 28.5 | 83.3 | 7.73 |
| REACTIVE/BALANCED/4-3-3 vs REACTIVE/BALANCED/4-3-3 | 1000 | 691/618/691 | 0.500 [0.500, 0.500] | 0.000 [0.000, 0.000] | 0.474 [0.448, 0.499] **≠0.5** | 3.32 | 33.8 | 78.3 | 11.09 |
| COUNTER/BALANCED/4-3-3 vs REACTIVE/BALANCED/4-3-3 | 1000 | 495/638/867 | 0.407 [0.390, 0.424] **≠0.5** | -0.241 [-0.299, -0.183] | 0.496 [0.478, 0.514] | 2.49 | 28.7 | 81.7 | 8.38 |
| COUNTER/BALANCED/4-3-3 vs COUNTER/BALANCED/4-3-3 | 1000 | 677/646/677 | 0.500 [0.500, 0.500] | 0.000 [0.000, 0.000] | 0.506 [0.480, 0.531] | 2.31 | 26.6 | 83.7 | 6.66 |

## Strategy distribution (rounds in force, all games)

- **COUNTER**: {afterRegain=COUNTER=25186, afterRegain=SECURE=74814, attackFocus=BALANCED=77092, attackFocus=LEFT=13052, attackFocus=RIGHT=9856, buildUp=DIRECT=58281, buildUp=MIXED=23931, buildUp=SHORT=17788, defensivePosture=HIGH=27009, defensivePosture=LOW=38909, defensivePosture=MID=34082, defensiveWidth=BALANCED=37469, defensiveWidth=NARROW=30782, defensiveWidth=WIDE=31749, formation=4-3-3=100000, targetedOrder=MARK_PLAYER=65369, targetedOrder=TARGET_DEFENDER=34631}
- **PASSIVE**: {afterRegain=SECURE=100000, attackFocus=BALANCED=100000, buildUp=MIXED=100000, defensivePosture=MID=100000, defensiveWidth=BALANCED=100000, formation=4-3-3=100000, targetedOrder=NONE=100000}
- **RANDOM**: {afterRegain=COUNTER=50068, afterRegain=SECURE=49932, attackFocus=BALANCED=25022, attackFocus=CENTER=24780, attackFocus=LEFT=25044, attackFocus=RIGHT=25154, buildUp=DIRECT=33508, buildUp=MIXED=33076, buildUp=SHORT=33416, defensivePosture=HIGH=33278, defensivePosture=LOW=33340, defensivePosture=MID=33382, defensiveWidth=BALANCED=33778, defensiveWidth=NARROW=33002, defensiveWidth=WIDE=33220, formation=4-2-3-1=33050, formation=4-3-3=33666, formation=4-4-2=33284, targetedOrder=MARK_PLAYER=25344, targetedOrder=NONE=49466, targetedOrder=TARGET_DEFENDER=25190}
- **REACTIVE**: {afterRegain=COUNTER=50431, afterRegain=SECURE=49569, attackFocus=BALANCED=100000, buildUp=DIRECT=64686, buildUp=MIXED=35314, defensivePosture=HIGH=50431, defensivePosture=LOW=35969, defensivePosture=MID=13600, defensiveWidth=BALANCED=44868, defensiveWidth=NARROW=55132, formation=4-3-3=100000, targetedOrder=NONE=100000}
