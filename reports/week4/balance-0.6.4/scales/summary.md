# Suite `scales`

engine `0.6.4-zone-v0`, balance `balance-0.6.4-unvalidated`, config hash `111645163b50a808`, 1000 pairs per matchup, base seed 1.

Opponent (side A) plays one setting changed from the defaults; a PASSIVE observer reads it with the COUNTER bot's single-round observations (D-039). Means over all rounds of all games.

| Setting | lineM | pressure | passM | leftShare | centralShare | sideShare |
|---|---|---|---|---|---|---|
| buildUp=SHORT | 27.228 | 0.854 | 20.140 | 0.231 | 0.559 | 0.441 |
| buildUp=MIXED | 26.499 | 0.884 | 20.287 | 0.265 | 0.472 | 0.528 |
| buildUp=DIRECT | 26.833 | 0.874 | 27.986 | 0.250 | 0.500 | 0.500 |
| defensivePosture=LOW | 21.435 | 0.343 | 21.647 | 0.279 | 0.445 | 0.555 |
| defensivePosture=MID | 26.499 | 0.884 | 20.287 | 0.265 | 0.472 | 0.528 |
| defensivePosture=HIGH | 33.712 | 1.035 | 21.226 | 0.213 | 0.566 | 0.434 |
| attackFocus=LEFT | 26.670 | 0.875 | 21.291 | 0.575 | 0.318 | 0.682 |
| attackFocus=CENTER | 26.924 | 0.873 | 20.068 | 0.174 | 0.644 | 0.356 |
| attackFocus=RIGHT | 26.677 | 0.874 | 21.372 | 0.102 | 0.325 | 0.675 |
| attackFocus=BALANCED | 26.499 | 0.884 | 20.287 | 0.265 | 0.472 | 0.528 |
| defensiveWidth=NARROW | 25.330 | 0.920 | 20.298 | 0.265 | 0.474 | 0.526 |
| defensiveWidth=BALANCED | 26.499 | 0.884 | 20.287 | 0.265 | 0.472 | 0.528 |
| defensiveWidth=WIDE | 25.759 | 0.948 | 20.318 | 0.273 | 0.463 | 0.537 |

## Thresholds (midpoints between neighbouring settings)

| Constant | Value | Between |
|---|---:|---|
| LOW_LINE_M | 23.97 | defensivePosture=LOW / defensivePosture=MID |
| HIGH_LINE_M | 30.11 | defensivePosture=MID / defensivePosture=HIGH |
| HIGH_PRESSURE | 0.96 | defensivePosture=MID / defensivePosture=HIGH |
| SHORT_PASSING_M | 20.21 | buildUp=SHORT / buildUp=MIXED |
| LONG_PASSING_M | 24.14 | buildUp=MIXED / buildUp=DIRECT |
| FLANK_SHARE | 0.42 | attackFocus=BALANCED / attackFocus=LEFT |
| CENTRAL_SHARE | 0.56 | attackFocus=BALANCED / attackFocus=CENTER |
| WIDE_SHARE | 0.60 | attackFocus=BALANCED / attackFocus=LEFT |
