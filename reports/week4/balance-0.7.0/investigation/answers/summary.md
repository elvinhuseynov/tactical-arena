# Suite `answers`

engine `0.7.0-zone-v0`, balance `balance-0.7.0-unvalidated`, config hash `fa97d7f2a4cec575`, 60 pairs per matchup, base seed 1.

Target `D-M-BB-C` (DIRECT,MID,BALANCED,BALANCED,COUNTER). Each of the other 215 plans plays it with sides swapped: screened on 60 pairs (tuning seeds), then the 8 best re-tested on 400 pairs on holdout seeds (base 1000001). Shares are the **challenger's** points share; an answer holds the target to ≤ 0.45, so the challenger needs ≥ 0.55.

## Overview

| Profile | Challengers ≥ 0.55 in screen | Best confirmed answer | Its share (holdout) | Target holds |
|---|---:|---|---|---|
| Balanced squads, 4-3-3 | 7 of 215 | `D-M-CN-C` | 0.586 [0.557, 0.615] | no: a clear answer exists |
| Possession squads, 4-3-3 | 3 of 215 | `D-M-BN-C` | 0.576 [0.545, 0.607] | borderline: answer ≥ 0.55 but CI includes 0.55 |
| Counter squads, 4-3-3 | 4 of 215 | `D-M-CN-C` | 0.610 [0.581, 0.639] | no: a clear answer exists |
| Balanced squads, 4-4-2 | 1 of 215 | `D-M-BN-C` | 0.563 [0.532, 0.593] | borderline: answer ≥ 0.55 but CI includes 0.55 |
| Balanced squads, 4-2-3-1 | 5 of 215 | `D-M-RN-C` | 0.618 [0.588, 0.649] | no: a clear answer exists |

## Balanced squads, 4-3-3

| Rank | Challenger | Plan | Screen | Confirmed (holdout) |
|---:|---|---|---:|---|
| 1 | `D-M-RN-C` | DIRECT,MID,RIGHT,NARROW,COUNTER | 0.613 | 0.559 [0.528, 0.590] |
| 2 | `D-M-CN-C` | DIRECT,MID,CENTER,NARROW,COUNTER | 0.608 | 0.586 [0.557, 0.615] |
| 3 | `D-M-BN-C` | DIRECT,MID,BALANCED,NARROW,COUNTER | 0.575 | 0.546 [0.516, 0.576] |
| 4 | `M-M-CN-C` | MIXED,MID,CENTER,NARROW,COUNTER | 0.571 | 0.545 [0.512, 0.578] |
| 5 | `M-M-CB-C` | MIXED,MID,CENTER,BALANCED,COUNTER | 0.563 | 0.454 [0.423, 0.486] |
| 6 | `M-M-RN-C` | MIXED,MID,RIGHT,NARROW,COUNTER | 0.550 | 0.522 [0.491, 0.553] |
| 7 | `D-M-CB-C` | DIRECT,MID,CENTER,BALANCED,COUNTER | 0.550 | 0.501 [0.469, 0.533] |
| 8 | `D-M-LN-C` | DIRECT,MID,LEFT,NARROW,COUNTER | 0.538 | 0.551 [0.519, 0.583] |
| 9 | `M-M-BN-C` | MIXED,MID,BALANCED,NARROW,COUNTER | 0.521 |  |
| 10 | `M-M-LN-C` | MIXED,MID,LEFT,NARROW,COUNTER | 0.504 |  |
| 11 | `D-M-LB-C` | DIRECT,MID,LEFT,BALANCED,COUNTER | 0.488 |  |
| 12 | `S-M-RN-C` | SHORT,MID,RIGHT,NARROW,COUNTER | 0.479 |  |
| 13 | `D-L-BB-C` | DIRECT,LOW,BALANCED,BALANCED,COUNTER | 0.475 |  |
| 14 | `D-H-BN-C` | DIRECT,HIGH,BALANCED,NARROW,COUNTER | 0.463 |  |
| 15 | `D-H-CN-C` | DIRECT,HIGH,CENTER,NARROW,COUNTER | 0.458 |  |

Worst 5 challengers in the screen: `M-H-RW-S` 0.138, `S-H-BW-S` 0.129, `M-H-LN-S` 0.125, `M-M-LW-S` 0.121, `M-M-RW-S` 0.100

## Possession squads, 4-3-3

| Rank | Challenger | Plan | Screen | Confirmed (holdout) |
|---:|---|---|---:|---|
| 1 | `D-M-LN-C` | DIRECT,MID,LEFT,NARROW,COUNTER | 0.654 | 0.508 [0.475, 0.540] |
| 2 | `D-M-BN-C` | DIRECT,MID,BALANCED,NARROW,COUNTER | 0.617 | 0.576 [0.545, 0.607] |
| 3 | `D-M-CB-C` | DIRECT,MID,CENTER,BALANCED,COUNTER | 0.579 | 0.514 [0.482, 0.547] |
| 4 | `M-M-RN-C` | MIXED,MID,RIGHT,NARROW,COUNTER | 0.546 | 0.495 [0.463, 0.527] |
| 5 | `D-M-CN-C` | DIRECT,MID,CENTER,NARROW,COUNTER | 0.538 | 0.537 [0.505, 0.569] |
| 6 | `D-M-RB-C` | DIRECT,MID,RIGHT,BALANCED,COUNTER | 0.529 | 0.479 [0.448, 0.510] |
| 7 | `D-M-RN-C` | DIRECT,MID,RIGHT,NARROW,COUNTER | 0.525 | 0.501 [0.470, 0.533] |
| 8 | `D-H-RN-C` | DIRECT,HIGH,RIGHT,NARROW,COUNTER | 0.525 | 0.398 [0.366, 0.429] |
| 9 | `D-M-CN-S` | DIRECT,MID,CENTER,NARROW,SECURE | 0.500 |  |
| 10 | `M-M-LN-C` | MIXED,MID,LEFT,NARROW,COUNTER | 0.496 |  |
| 11 | `D-M-LB-C` | DIRECT,MID,LEFT,BALANCED,COUNTER | 0.496 |  |
| 12 | `M-M-CN-C` | MIXED,MID,CENTER,NARROW,COUNTER | 0.475 |  |
| 13 | `M-M-BN-C` | MIXED,MID,BALANCED,NARROW,COUNTER | 0.475 |  |
| 14 | `M-M-LB-C` | MIXED,MID,LEFT,BALANCED,COUNTER | 0.471 |  |
| 15 | `D-L-CB-C` | DIRECT,LOW,CENTER,BALANCED,COUNTER | 0.467 |  |

Worst 5 challengers in the screen: `S-H-RW-C` 0.129, `S-L-RW-C` 0.121, `S-H-RB-S` 0.121, `M-M-LW-S` 0.121, `S-H-LW-S` 0.088

## Counter squads, 4-3-3

| Rank | Challenger | Plan | Screen | Confirmed (holdout) |
|---:|---|---|---:|---|
| 1 | `M-M-CN-C` | MIXED,MID,CENTER,NARROW,COUNTER | 0.583 | 0.541 [0.509, 0.572] |
| 2 | `D-M-LN-C` | DIRECT,MID,LEFT,NARROW,COUNTER | 0.575 | 0.548 [0.517, 0.578] |
| 3 | `D-M-RN-C` | DIRECT,MID,RIGHT,NARROW,COUNTER | 0.571 | 0.528 [0.496, 0.559] |
| 4 | `D-M-BN-C` | DIRECT,MID,BALANCED,NARROW,COUNTER | 0.571 | 0.576 [0.546, 0.606] |
| 5 | `D-M-CN-C` | DIRECT,MID,CENTER,NARROW,COUNTER | 0.542 | 0.610 [0.581, 0.639] |
| 6 | `D-M-CB-C` | DIRECT,MID,CENTER,BALANCED,COUNTER | 0.521 | 0.524 [0.492, 0.557] |
| 7 | `M-M-RB-C` | MIXED,MID,RIGHT,BALANCED,COUNTER | 0.508 | 0.441 [0.411, 0.472] |
| 8 | `M-M-BN-C` | MIXED,MID,BALANCED,NARROW,COUNTER | 0.496 | 0.526 [0.494, 0.557] |
| 9 | `S-M-BB-C` | SHORT,MID,BALANCED,BALANCED,COUNTER | 0.492 |  |
| 10 | `M-M-LN-C` | MIXED,MID,LEFT,NARROW,COUNTER | 0.488 |  |
| 11 | `M-M-RN-C` | MIXED,MID,RIGHT,NARROW,COUNTER | 0.488 |  |
| 12 | `D-M-LB-C` | DIRECT,MID,LEFT,BALANCED,COUNTER | 0.488 |  |
| 13 | `S-M-RN-C` | SHORT,MID,RIGHT,NARROW,COUNTER | 0.483 |  |
| 14 | `S-M-LN-C` | SHORT,MID,LEFT,NARROW,COUNTER | 0.458 |  |
| 15 | `M-M-LB-C` | MIXED,MID,LEFT,BALANCED,COUNTER | 0.450 |  |

Worst 5 challengers in the screen: `M-L-LW-S` 0.129, `D-L-LW-S` 0.125, `M-M-LW-S` 0.121, `S-H-RW-S` 0.117, `M-H-CW-S` 0.117

## Balanced squads, 4-4-2

| Rank | Challenger | Plan | Screen | Confirmed (holdout) |
|---:|---|---|---:|---|
| 1 | `D-M-RN-C` | DIRECT,MID,RIGHT,NARROW,COUNTER | 0.558 | 0.495 [0.463, 0.527] |
| 2 | `D-M-BN-C` | DIRECT,MID,BALANCED,NARROW,COUNTER | 0.508 | 0.563 [0.532, 0.593] |
| 3 | `D-M-CN-C` | DIRECT,MID,CENTER,NARROW,COUNTER | 0.504 | 0.444 [0.413, 0.476] |
| 4 | `M-L-BN-C` | MIXED,LOW,BALANCED,NARROW,COUNTER | 0.492 | 0.419 [0.389, 0.448] |
| 5 | `M-M-BN-C` | MIXED,MID,BALANCED,NARROW,COUNTER | 0.492 | 0.441 [0.410, 0.471] |
| 6 | `D-H-BB-C` | DIRECT,HIGH,BALANCED,BALANCED,COUNTER | 0.492 | 0.480 [0.448, 0.512] |
| 7 | `D-M-LN-C` | DIRECT,MID,LEFT,NARROW,COUNTER | 0.483 | 0.501 [0.470, 0.533] |
| 8 | `D-M-BW-C` | DIRECT,MID,BALANCED,WIDE,COUNTER | 0.483 | 0.436 [0.405, 0.468] |
| 9 | `D-H-BN-C` | DIRECT,HIGH,BALANCED,NARROW,COUNTER | 0.479 |  |
| 10 | `M-H-BB-C` | MIXED,HIGH,BALANCED,BALANCED,COUNTER | 0.467 |  |
| 11 | `M-M-RB-C` | MIXED,MID,RIGHT,BALANCED,COUNTER | 0.463 |  |
| 12 | `M-M-BB-C` | MIXED,MID,BALANCED,BALANCED,COUNTER | 0.463 |  |
| 13 | `D-H-RB-C` | DIRECT,HIGH,RIGHT,BALANCED,COUNTER | 0.463 |  |
| 14 | `M-M-LB-C` | MIXED,MID,LEFT,BALANCED,COUNTER | 0.458 |  |
| 15 | `M-H-LB-C` | MIXED,HIGH,LEFT,BALANCED,COUNTER | 0.458 |  |

Worst 5 challengers in the screen: `D-L-LW-S` 0.029, `S-L-BB-S` 0.025, `D-L-CW-S` 0.025, `D-L-RW-S` 0.021, `S-L-RW-S` 0.013

## Balanced squads, 4-2-3-1

| Rank | Challenger | Plan | Screen | Confirmed (holdout) |
|---:|---|---|---:|---|
| 1 | `M-M-BN-C` | MIXED,MID,BALANCED,NARROW,COUNTER | 0.617 | 0.528 [0.499, 0.558] |
| 2 | `M-M-LN-C` | MIXED,MID,LEFT,NARROW,COUNTER | 0.596 | 0.555 [0.525, 0.585] |
| 3 | `D-M-CN-C` | DIRECT,MID,CENTER,NARROW,COUNTER | 0.579 | 0.573 [0.541, 0.604] |
| 4 | `D-M-LN-C` | DIRECT,MID,LEFT,NARROW,COUNTER | 0.567 | 0.574 [0.543, 0.606] |
| 5 | `D-M-RN-C` | DIRECT,MID,RIGHT,NARROW,COUNTER | 0.554 | 0.618 [0.588, 0.649] |
| 6 | `D-H-BN-C` | DIRECT,HIGH,BALANCED,NARROW,COUNTER | 0.542 | 0.493 [0.462, 0.525] |
| 7 | `M-M-LB-C` | MIXED,MID,LEFT,BALANCED,COUNTER | 0.538 | 0.497 [0.466, 0.528] |
| 8 | `D-M-BN-C` | DIRECT,MID,BALANCED,NARROW,COUNTER | 0.538 | 0.557 [0.526, 0.588] |
| 9 | `S-M-CN-C` | SHORT,MID,CENTER,NARROW,COUNTER | 0.533 |  |
| 10 | `M-M-CN-C` | MIXED,MID,CENTER,NARROW,COUNTER | 0.529 |  |
| 11 | `D-M-LB-C` | DIRECT,MID,LEFT,BALANCED,COUNTER | 0.529 |  |
| 12 | `M-M-RN-C` | MIXED,MID,RIGHT,NARROW,COUNTER | 0.525 |  |
| 13 | `D-L-CB-C` | DIRECT,LOW,CENTER,BALANCED,COUNTER | 0.508 |  |
| 14 | `D-H-LN-C` | DIRECT,HIGH,LEFT,NARROW,COUNTER | 0.508 |  |
| 15 | `D-H-CN-C` | DIRECT,HIGH,CENTER,NARROW,COUNTER | 0.508 |  |

Worst 5 challengers in the screen: `S-H-BW-S` 0.150, `M-H-BW-S` 0.150, `M-L-BW-S` 0.142, `S-L-RW-S` 0.133, `S-L-RW-C` 0.121

