# Suite `policies-holdout`

engine `0.6.3-zone-v0`, balance `balance-0.6.3-unvalidated`, config hash `ee0b4f238afa04f5`, 1000 pairs per matchup, base seed 1000001.

Intervals are 95% normal-approximation CIs over **pairs** (each seed played twice with sides swapped).

| Matchup (A vs B) | Pairs | A W/D/L | A points share | A goal diff/game | BLUE points share | Goals/game | Shots/game | Pass % | Offsides/game |
|---|---:|---|---|---|---|---:|---:|---:|---:|
| RANDOM/POSSESSION/4-2-3-1 vs PASSIVE/COUNTER/4-4-2 | 1000 | 521/483/996 | 0.381 [0.362, 0.400] **≠0.5** | -0.541 [-0.616, -0.465] | 0.502 [0.485, 0.520] | 2.93 | 34.9 | 85.2 | 4.17 |
| RANDOM/COUNTER/4-4-2 vs PASSIVE/POSSESSION/4-2-3-1 | 1000 | 827/476/697 | 0.533 [0.513, 0.552] **≠0.5** | 0.128 [0.051, 0.204] | 0.492 [0.473, 0.510] | 2.84 | 33.6 | 83.8 | 5.59 |
| REACTIVE/POSSESSION/4-2-3-1 vs PASSIVE/COUNTER/4-4-2 | 1000 | 717/415/868 | 0.462 [0.443, 0.482] **≠0.5** | -0.286 [-0.360, -0.212] | 0.514 [0.494, 0.533] | 2.75 | 30.2 | 85.1 | 5.90 |
| REACTIVE/COUNTER/4-4-2 vs PASSIVE/POSSESSION/4-2-3-1 | 1000 | 1022/385/593 | 0.607 [0.588, 0.627] **≠0.5** | 0.375 [0.293, 0.457] | 0.483 [0.464, 0.502] | 3.20 | 34.8 | 82.6 | 5.58 |
| COUNTER/POSSESSION/4-2-3-1 vs PASSIVE/COUNTER/4-4-2 | 1000 | 767/408/825 | 0.486 [0.466, 0.505] | -0.003 [-0.091, 0.085] | 0.506 [0.487, 0.525] | 3.66 | 38.0 | 82.9 | 6.75 |
| COUNTER/COUNTER/4-4-2 vs PASSIVE/POSSESSION/4-2-3-1 | 1000 | 944/481/575 | 0.592 [0.574, 0.611] **≠0.5** | 0.425 [0.351, 0.498] | 0.509 [0.490, 0.528] | 2.77 | 31.9 | 83.3 | 3.35 |
| REACTIVE/POSSESSION/4-2-3-1 vs RANDOM/COUNTER/4-4-2 | 1000 | 887/427/686 | 0.550 [0.531, 0.570] **≠0.5** | 0.107 [0.033, 0.180] | 0.494 [0.475, 0.513] | 2.58 | 30.2 | 84.7 | 8.50 |
| REACTIVE/COUNTER/4-4-2 vs RANDOM/POSSESSION/4-2-3-1 | 1000 | 1067/446/487 | 0.645 [0.626, 0.664] **≠0.5** | 0.531 [0.460, 0.601] | 0.496 [0.478, 0.513] | 2.77 | 32.9 | 84.4 | 7.23 |
| COUNTER/POSSESSION/4-2-3-1 vs RANDOM/COUNTER/4-4-2 | 1000 | 772/487/741 | 0.508 [0.488, 0.527] | 0.024 [-0.054, 0.101] | 0.496 [0.477, 0.514] | 2.77 | 32.8 | 84.6 | 7.65 |
| COUNTER/COUNTER/4-4-2 vs RANDOM/POSSESSION/4-2-3-1 | 1000 | 866/469/665 | 0.550 [0.530, 0.570] **≠0.5** | 0.215 [0.139, 0.290] | 0.499 [0.481, 0.517] | 2.70 | 32.0 | 84.7 | 6.15 |
| COUNTER/POSSESSION/4-2-3-1 vs REACTIVE/COUNTER/4-4-2 | 1000 | 740/357/903 | 0.459 [0.439, 0.479] **≠0.5** | -0.097 [-0.172, -0.021] | 0.505 [0.486, 0.525] | 2.49 | 30.5 | 84.9 | 6.31 |
| COUNTER/COUNTER/4-4-2 vs REACTIVE/POSSESSION/4-2-3-1 | 1000 | 771/438/791 | 0.495 [0.475, 0.515] | 0.120 [0.047, 0.192] | 0.521 [0.502, 0.540] **≠0.5** | 2.33 | 29.3 | 84.7 | 5.53 |

## Strategy distribution (rounds in force, all games)

- **COUNTER**: {afterRegain=COUNTER=26977, afterRegain=SECURE=93023, attackFocus=BALANCED=99690, attackFocus=LEFT=10377, attackFocus=RIGHT=9933, buildUp=DIRECT=74248, buildUp=MIXED=28476, buildUp=SHORT=17276, defensivePosture=HIGH=20867, defensivePosture=LOW=49944, defensivePosture=MID=49189, defensiveWidth=BALANCED=30255, defensiveWidth=NARROW=66284, defensiveWidth=WIDE=23461, formation=4-2-3-1=60000, formation=4-4-2=60000, targetedOrder=MARK_PLAYER=82847, targetedOrder=TARGET_DEFENDER=37153}
- **PASSIVE**: {afterRegain=SECURE=120000, attackFocus=BALANCED=120000, buildUp=MIXED=120000, defensivePosture=MID=120000, defensiveWidth=BALANCED=120000, formation=4-2-3-1=60000, formation=4-4-2=60000, targetedOrder=NONE=120000}
- **RANDOM**: {afterRegain=COUNTER=60040, afterRegain=SECURE=59960, attackFocus=BALANCED=29712, attackFocus=CENTER=29996, attackFocus=LEFT=30692, attackFocus=RIGHT=29600, buildUp=DIRECT=39064, buildUp=MIXED=40472, buildUp=SHORT=40464, defensivePosture=HIGH=39800, defensivePosture=LOW=40436, defensivePosture=MID=39764, defensiveWidth=BALANCED=40180, defensiveWidth=NARROW=39728, defensiveWidth=WIDE=40092, formation=4-2-3-1=40036, formation=4-3-3=40344, formation=4-4-2=39620, targetedOrder=MARK_PLAYER=30480, targetedOrder=NONE=59796, targetedOrder=TARGET_DEFENDER=29724}
- **REACTIVE**: {afterRegain=COUNTER=53885, afterRegain=SECURE=66115, attackFocus=BALANCED=120000, buildUp=DIRECT=70001, buildUp=MIXED=49999, defensivePosture=HIGH=53885, defensivePosture=LOW=46972, defensivePosture=MID=19143, defensiveWidth=BALANCED=48993, defensiveWidth=NARROW=71007, formation=4-2-3-1=60000, formation=4-4-2=60000, targetedOrder=NONE=120000}
