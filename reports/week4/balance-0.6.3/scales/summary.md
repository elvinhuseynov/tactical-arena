# Suite `scales`

engine `0.6.3-zone-v0`, balance `balance-0.6.3-unvalidated`, config hash `ee0b4f238afa04f5`, 1000 pairs per matchup, base seed 1.

Opponent (side A) plays one setting changed from the defaults; a PASSIVE observer reads it with the COUNTER bot's single-round observations (D-039). Means over all rounds of all games.

| Setting | lineM | pressure | passM | leftShare | centralShare | sideShare |
|---|---|---|---|---|---|---|
| buildUp=SHORT | 27.103 | 0.856 | 20.002 | 0.228 | 0.557 | 0.443 |
| buildUp=MIXED | 26.323 | 0.887 | 20.135 | 0.265 | 0.470 | 0.530 |
| buildUp=DIRECT | 26.650 | 0.880 | 27.920 | 0.250 | 0.497 | 0.503 |
| defensivePosture=LOW | 21.437 | 0.345 | 21.538 | 0.278 | 0.444 | 0.556 |
| defensivePosture=MID | 26.323 | 0.887 | 20.135 | 0.265 | 0.470 | 0.530 |
| defensivePosture=HIGH | 33.172 | 1.048 | 21.049 | 0.211 | 0.567 | 0.433 |
| attackFocus=LEFT | 26.482 | 0.879 | 20.887 | 0.584 | 0.307 | 0.693 |
| attackFocus=CENTER | 26.787 | 0.877 | 19.996 | 0.176 | 0.639 | 0.361 |
| attackFocus=RIGHT | 26.460 | 0.879 | 20.960 | 0.105 | 0.309 | 0.691 |
| attackFocus=BALANCED | 26.323 | 0.887 | 20.135 | 0.265 | 0.470 | 0.530 |
| defensiveWidth=NARROW | 25.116 | 0.927 | 20.146 | 0.261 | 0.474 | 0.526 |
| defensiveWidth=BALANCED | 26.323 | 0.887 | 20.135 | 0.265 | 0.470 | 0.530 |
| defensiveWidth=WIDE | 25.627 | 0.952 | 20.124 | 0.273 | 0.461 | 0.539 |

## Thresholds (midpoints between neighbouring settings)

| Constant | Value | Between |
|---|---:|---|
| LOW_LINE_M | 23.88 | defensivePosture=LOW / defensivePosture=MID |
| HIGH_LINE_M | 29.75 | defensivePosture=MID / defensivePosture=HIGH |
| HIGH_PRESSURE | 0.97 | defensivePosture=MID / defensivePosture=HIGH |
| SHORT_PASSING_M | 20.07 | buildUp=SHORT / buildUp=MIXED |
| LONG_PASSING_M | 24.03 | buildUp=MIXED / buildUp=DIRECT |
| FLANK_SHARE | 0.42 | attackFocus=BALANCED / attackFocus=LEFT |
| CENTRAL_SHARE | 0.55 | attackFocus=BALANCED / attackFocus=CENTER |
| WIDE_SHARE | 0.61 | attackFocus=BALANCED / attackFocus=LEFT |
