# Suite `scales`

engine `0.6.1-zone-v0`, balance `balance-0.6.1-unvalidated`, config hash `42d6766fa3874fdd`, 1000 pairs per matchup, base seed 1.

Opponent (side A) plays one setting changed from the defaults; a PASSIVE observer reads it with the COUNTER bot's single-round observations (D-039). Means over all rounds of all games.

| Setting | lineM | pressure | passM | leftShare | centralShare | sideShare |
|---|---|---|---|---|---|---|
| buildUp=SHORT | 27.598 | 0.885 | 19.884 | 0.213 | 0.498 | 0.502 |
| buildUp=MIXED | 26.782 | 0.944 | 20.743 | 0.239 | 0.459 | 0.541 |
| buildUp=DIRECT | 27.183 | 0.927 | 28.513 | 0.259 | 0.451 | 0.549 |
| defensivePosture=LOW | 21.004 | 0.460 | 21.301 | 0.234 | 0.420 | 0.580 |
| defensivePosture=MID | 26.782 | 0.944 | 20.743 | 0.239 | 0.459 | 0.541 |
| defensivePosture=HIGH | 33.767 | 1.375 | 21.035 | 0.223 | 0.492 | 0.508 |
| attackFocus=LEFT | 26.891 | 0.934 | 20.928 | 0.522 | 0.322 | 0.678 |
| attackFocus=CENTER | 27.398 | 0.908 | 20.138 | 0.188 | 0.561 | 0.439 |
| attackFocus=RIGHT | 26.914 | 0.933 | 20.939 | 0.127 | 0.308 | 0.692 |
| attackFocus=BALANCED | 26.782 | 0.944 | 20.743 | 0.239 | 0.459 | 0.541 |
| defensiveWidth=NARROW | 25.548 | 1.036 | 20.798 | 0.243 | 0.452 | 0.548 |
| defensiveWidth=BALANCED | 26.782 | 0.944 | 20.743 | 0.239 | 0.459 | 0.541 |
| defensiveWidth=WIDE | 26.183 | 0.989 | 20.671 | 0.239 | 0.459 | 0.541 |

## Thresholds (midpoints between neighbouring settings)

| Constant | Value | Between |
|---|---:|---|
| LOW_LINE_M | 23.89 | defensivePosture=LOW / defensivePosture=MID |
| HIGH_LINE_M | 30.27 | defensivePosture=MID / defensivePosture=HIGH |
| HIGH_PRESSURE | 1.16 | defensivePosture=MID / defensivePosture=HIGH |
| SHORT_PASSING_M | 20.31 | buildUp=SHORT / buildUp=MIXED |
| LONG_PASSING_M | 24.63 | buildUp=MIXED / buildUp=DIRECT |
| FLANK_SHARE | 0.38 | attackFocus=BALANCED / attackFocus=LEFT |
| CENTRAL_SHARE | 0.51 | attackFocus=BALANCED / attackFocus=CENTER |
| WIDE_SHARE | 0.61 | attackFocus=BALANCED / attackFocus=LEFT |
