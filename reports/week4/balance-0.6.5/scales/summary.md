# Suite `scales`

engine `0.6.5-zone-v0`, balance `balance-0.6.5-unvalidated`, config hash `3cdd9005806d6484`, 1000 pairs per matchup, base seed 1.

Opponent (side A) plays one setting changed from the defaults; a PASSIVE observer reads it with the COUNTER bot's single-round observations (D-039). Means over all rounds of all games.

| Setting | lineM | pressure | passM | leftShare | centralShare | sideShare |
|---|---|---|---|---|---|---|
| buildUp=SHORT | 27.795 | 0.789 | 18.898 | 0.210 | 0.598 | 0.402 |
| buildUp=MIXED | 26.913 | 0.809 | 18.513 | 0.260 | 0.488 | 0.512 |
| buildUp=DIRECT | 27.319 | 0.800 | 26.737 | 0.226 | 0.555 | 0.445 |
| defensivePosture=LOW | 21.343 | 0.343 | 20.024 | 0.292 | 0.428 | 0.572 |
| defensivePosture=MID | 26.913 | 0.809 | 18.513 | 0.260 | 0.488 | 0.512 |
| defensivePosture=HIGH | 34.680 | 0.904 | 18.787 | 0.201 | 0.596 | 0.404 |
| attackFocus=LEFT | 27.057 | 0.802 | 19.234 | 0.547 | 0.344 | 0.656 |
| attackFocus=CENTER | 27.323 | 0.799 | 18.908 | 0.159 | 0.677 | 0.323 |
| attackFocus=RIGHT | 27.058 | 0.805 | 19.319 | 0.104 | 0.353 | 0.647 |
| attackFocus=BALANCED | 26.913 | 0.809 | 18.513 | 0.260 | 0.488 | 0.512 |
| defensiveWidth=NARROW | 26.037 | 0.832 | 18.572 | 0.254 | 0.500 | 0.500 |
| defensiveWidth=BALANCED | 26.913 | 0.809 | 18.513 | 0.260 | 0.488 | 0.512 |
| defensiveWidth=WIDE | 26.348 | 0.847 | 18.546 | 0.267 | 0.479 | 0.521 |

## Thresholds (midpoints between neighbouring settings)

| Constant | Value | Between |
|---|---:|---|
| LOW_LINE_M | 24.13 | defensivePosture=LOW / defensivePosture=MID |
| HIGH_LINE_M | 30.80 | defensivePosture=MID / defensivePosture=HIGH |
| HIGH_PRESSURE | 0.86 | defensivePosture=MID / defensivePosture=HIGH |
| SHORT_PASSING_M | 18.71 | buildUp=SHORT / buildUp=MIXED |
| LONG_PASSING_M | 22.63 | buildUp=MIXED / buildUp=DIRECT |
| FLANK_SHARE | 0.40 | attackFocus=BALANCED / attackFocus=LEFT |
| CENTRAL_SHARE | 0.58 | attackFocus=BALANCED / attackFocus=CENTER |
| WIDE_SHARE | 0.58 | attackFocus=BALANCED / attackFocus=LEFT |
