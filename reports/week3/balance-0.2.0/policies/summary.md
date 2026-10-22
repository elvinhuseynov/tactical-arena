# Suite `policies`

engine `0.2.0-zone-v0`, balance `balance-0.2.0-unvalidated`, config hash `ac2d954c0e1fb24a`, 300 pairs per matchup, base seed 1.

Intervals are 95% normal-approximation CIs over **pairs** (each seed played twice with sides swapped).

| Matchup (A vs B) | Pairs | A W/D/L | A points share | A goal diff/game | BLUE points share | Goals/game | Shots/game | Pass % | Offsides/game |
|---|---:|---|---|---|---|---:|---:|---:|---:|
| PASSIVE/BALANCED/4-3-3 vs PASSIVE/BALANCED/4-3-3 | 300 | 214/172/214 | 0.500 [0.500, 0.500] | 0.000 [0.000, 0.000] | 0.467 [0.419, 0.514] | 1.91 | 21.4 | 81.4 | 0.13 |
| RANDOM/BALANCED/4-3-3 vs PASSIVE/BALANCED/4-3-3 | 300 | 28/46/526 | 0.085 [0.062, 0.108] **≠0.5** | -3.327 [-3.581, -3.072] | 0.495 [0.480, 0.510] | 4.43 | 23.7 | 77.7 | 3.49 |
| REACTIVE/BALANCED/4-3-3 vs PASSIVE/BALANCED/4-3-3 | 300 | 37/145/418 | 0.183 [0.155, 0.210] **≠0.5** | -1.830 [-2.037, -1.623] | 0.526 [0.506, 0.546] **≠0.5** | 4.68 | 24.7 | 73.0 | 9.58 |
| COUNTER/BALANCED/4-3-3 vs PASSIVE/BALANCED/4-3-3 | 300 | 3/15/582 | 0.018 [0.008, 0.027] **≠0.5** | -4.608 [-4.821, -4.395] | 0.506 [0.498, 0.513] | 5.24 | 35.4 | 83.7 | 0.77 |
| RANDOM/BALANCED/4-3-3 vs RANDOM/BALANCED/4-3-3 | 300 | 236/106/258 | 0.482 [0.436, 0.527] | 0.083 [-0.192, 0.358] | 0.502 [0.478, 0.526] | 4.59 | 23.3 | 76.0 | 6.28 |
| REACTIVE/BALANCED/4-3-3 vs RANDOM/BALANCED/4-3-3 | 300 | 383/100/117 | 0.722 [0.684, 0.759] **≠0.5** | 1.558 [1.319, 1.798] | 0.508 [0.483, 0.533] | 6.78 | 28.8 | 75.1 | 8.54 |
| COUNTER/BALANCED/4-3-3 vs RANDOM/BALANCED/4-3-3 | 300 | 181/105/314 | 0.389 [0.349, 0.429] **≠0.5** | -0.732 [-0.974, -0.489] | 0.503 [0.473, 0.532] | 4.75 | 24.1 | 78.5 | 3.12 |
| REACTIVE/BALANCED/4-3-3 vs REACTIVE/BALANCED/4-3-3 | 300 | 214/172/214 | 0.500 [0.500, 0.500] | 0.000 [0.000, 0.000] | 0.537 [0.489, 0.584] | 10.10 | 36.6 | 71.6 | 13.65 |
| COUNTER/BALANCED/4-3-3 vs REACTIVE/BALANCED/4-3-3 | 300 | 99/107/394 | 0.254 [0.222, 0.286] **≠0.5** | -1.668 [-1.888, -1.449] | 0.523 [0.494, 0.551] | 6.60 | 31.8 | 76.4 | 2.79 |
| COUNTER/BALANCED/4-3-3 vs COUNTER/BALANCED/4-3-3 | 300 | 234/132/234 | 0.500 [0.500, 0.500] | 0.000 [0.000, 0.000] | 0.467 [0.417, 0.517] | 2.51 | 21.9 | 82.9 | 0.47 |

## Strategy distribution (rounds in force, all games)

- **COUNTER**: {afterRegain=COUNTER=374, afterRegain=SECURE=29626, attackFocus=BALANCED=24844, attackFocus=LEFT=3076, attackFocus=RIGHT=2080, buildUp=DIRECT=11820, buildUp=MIXED=5854, buildUp=SHORT=12326, defensivePosture=HIGH=64, defensivePosture=LOW=19567, defensivePosture=MID=10369, defensiveWidth=BALANCED=6911, defensiveWidth=NARROW=19744, defensiveWidth=WIDE=3345, formation=4-3-3=30000, targetedOrder=MARK_PLAYER=25034, targetedOrder=TARGET_DEFENDER=4966}
- **PASSIVE**: {afterRegain=SECURE=30000, attackFocus=BALANCED=30000, buildUp=MIXED=30000, defensivePosture=MID=30000, defensiveWidth=BALANCED=30000, formation=4-3-3=30000, targetedOrder=NONE=30000}
- **RANDOM**: {afterRegain=COUNTER=15050, afterRegain=SECURE=14950, attackFocus=BALANCED=7544, attackFocus=CENTER=7494, attackFocus=LEFT=7540, attackFocus=RIGHT=7422, buildUp=DIRECT=9954, buildUp=MIXED=9906, buildUp=SHORT=10140, defensivePosture=HIGH=10028, defensivePosture=LOW=9978, defensivePosture=MID=9994, defensiveWidth=BALANCED=10342, defensiveWidth=NARROW=9858, defensiveWidth=WIDE=9800, formation=4-2-3-1=10084, formation=4-3-3=9884, formation=4-4-2=10032, targetedOrder=MARK_PLAYER=7708, targetedOrder=NONE=14942, targetedOrder=TARGET_DEFENDER=7350}
- **REACTIVE**: {afterRegain=COUNTER=15511, afterRegain=SECURE=14489, attackFocus=BALANCED=30000, buildUp=DIRECT=16434, buildUp=MIXED=13566, defensivePosture=HIGH=15511, defensivePosture=LOW=9552, defensivePosture=MID=4937, defensiveWidth=BALANCED=20209, defensiveWidth=NARROW=9791, formation=4-3-3=30000, targetedOrder=NONE=30000}
