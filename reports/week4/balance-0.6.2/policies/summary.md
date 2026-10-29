# Suite `policies`

engine `0.6.2-zone-v0`, balance `balance-0.6.2-unvalidated`, config hash `636a7346fa136914`, 1000 pairs per matchup, base seed 1.

Intervals are 95% normal-approximation CIs over **pairs** (each seed played twice with sides swapped).

| Matchup (A vs B) | Pairs | A W/D/L | A points share | A goal diff/game | BLUE points share | Goals/game | Shots/game | Pass % | Offsides/game |
|---|---:|---|---|---|---|---:|---:|---:|---:|
| PASSIVE/BALANCED/4-3-3 vs PASSIVE/BALANCED/4-3-3 | 1000 | 741/518/741 | 0.500 [0.500, 0.500] | 0.000 [0.000, 0.000] | 0.493 [0.466, 0.519] | 2.60 | 25.7 | 86.1 | 2.82 |
| RANDOM/BALANCED/4-3-3 vs PASSIVE/BALANCED/4-3-3 | 1000 | 726/566/708 | 0.505 [0.486, 0.523] | 0.028 [-0.039, 0.094] | 0.511 [0.493, 0.529] | 2.23 | 26.1 | 85.4 | 4.85 |
| REACTIVE/BALANCED/4-3-3 vs PASSIVE/BALANCED/4-3-3 | 1000 | 1162/349/489 | 0.668 [0.650, 0.687] **≠0.5** | 0.521 [0.457, 0.585] | 0.510 [0.492, 0.529] | 2.52 | 27.5 | 84.9 | 5.28 |
| COUNTER/BALANCED/4-3-3 vs PASSIVE/BALANCED/4-3-3 | 1000 | 835/521/644 | 0.548 [0.529, 0.567] **≠0.5** | 0.215 [0.143, 0.287] | 0.515 [0.497, 0.534] | 2.87 | 29.5 | 84.5 | 5.92 |
| RANDOM/BALANCED/4-3-3 vs RANDOM/BALANCED/4-3-3 | 1000 | 720/532/748 | 0.493 [0.474, 0.512] | -0.043 [-0.114, 0.028] | 0.507 [0.488, 0.526] | 2.37 | 29.0 | 84.6 | 6.66 |
| REACTIVE/BALANCED/4-3-3 vs RANDOM/BALANCED/4-3-3 | 1000 | 1141/440/419 | 0.681 [0.663, 0.698] **≠0.5** | 0.581 [0.514, 0.647] | 0.490 [0.472, 0.507] | 2.58 | 29.5 | 84.1 | 8.41 |
| COUNTER/BALANCED/4-3-3 vs RANDOM/BALANCED/4-3-3 | 1000 | 880/551/569 | 0.578 [0.559, 0.596] **≠0.5** | 0.326 [0.256, 0.396] | 0.497 [0.479, 0.515] | 2.38 | 28.2 | 84.5 | 7.55 |
| REACTIVE/BALANCED/4-3-3 vs REACTIVE/BALANCED/4-3-3 | 1000 | 747/506/747 | 0.500 [0.500, 0.500] | 0.000 [0.000, 0.000] | 0.494 [0.467, 0.520] | 2.69 | 29.1 | 82.6 | 11.49 |
| COUNTER/BALANCED/4-3-3 vs REACTIVE/BALANCED/4-3-3 | 1000 | 601/482/917 | 0.421 [0.402, 0.440] **≠0.5** | -0.222 [-0.284, -0.160] | 0.494 [0.475, 0.513] | 2.28 | 26.5 | 84.1 | 8.20 |
| COUNTER/BALANCED/4-3-3 vs COUNTER/BALANCED/4-3-3 | 1000 | 720/560/720 | 0.500 [0.500, 0.500] | 0.000 [0.000, 0.000] | 0.483 [0.457, 0.509] | 2.13 | 24.9 | 85.3 | 6.22 |

## Strategy distribution (rounds in force, all games)

- **COUNTER**: {afterRegain=COUNTER=24695, afterRegain=SECURE=75305, attackFocus=BALANCED=64619, attackFocus=LEFT=23909, attackFocus=RIGHT=11472, buildUp=DIRECT=53731, buildUp=MIXED=29457, buildUp=SHORT=16812, defensivePosture=HIGH=24451, defensivePosture=LOW=35359, defensivePosture=MID=40190, defensiveWidth=BALANCED=36240, defensiveWidth=NARROW=32082, defensiveWidth=WIDE=31678, formation=4-3-3=100000, targetedOrder=MARK_PLAYER=72754, targetedOrder=TARGET_DEFENDER=27246}
- **PASSIVE**: {afterRegain=SECURE=100000, attackFocus=BALANCED=100000, buildUp=MIXED=100000, defensivePosture=MID=100000, defensiveWidth=BALANCED=100000, formation=4-3-3=100000, targetedOrder=NONE=100000}
- **RANDOM**: {afterRegain=COUNTER=50068, afterRegain=SECURE=49932, attackFocus=BALANCED=25022, attackFocus=CENTER=24780, attackFocus=LEFT=25044, attackFocus=RIGHT=25154, buildUp=DIRECT=33508, buildUp=MIXED=33076, buildUp=SHORT=33416, defensivePosture=HIGH=33278, defensivePosture=LOW=33340, defensivePosture=MID=33382, defensiveWidth=BALANCED=33778, defensiveWidth=NARROW=33002, defensiveWidth=WIDE=33220, formation=4-2-3-1=33050, formation=4-3-3=33666, formation=4-4-2=33284, targetedOrder=MARK_PLAYER=25344, targetedOrder=NONE=49466, targetedOrder=TARGET_DEFENDER=25190}
- **REACTIVE**: {afterRegain=COUNTER=51471, afterRegain=SECURE=48529, attackFocus=BALANCED=100000, buildUp=DIRECT=64632, buildUp=MIXED=35368, defensivePosture=HIGH=51471, defensivePosture=LOW=34844, defensivePosture=MID=13685, defensiveWidth=BALANCED=44301, defensiveWidth=NARROW=55699, formation=4-3-3=100000, targetedOrder=NONE=100000}
