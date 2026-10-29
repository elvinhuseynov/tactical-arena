# Suite `scales`

engine `0.6.2-zone-v0`, balance `balance-0.6.2-unvalidated`, config hash `636a7346fa136914`, 1000 pairs per matchup, base seed 1.

Opponent (side A) plays one setting changed from the defaults; a PASSIVE observer reads it with the COUNTER bot's single-round observations (D-039). Means over all rounds of all games.

| Setting | lineM | pressure | passM | leftShare | centralShare | sideShare |
|---|---|---|---|---|---|---|
| buildUp=SHORT | 26.437 | 0.916 | 19.749 | 0.251 | 0.457 | 0.543 |
| buildUp=MIXED | 25.975 | 0.942 | 20.413 | 0.270 | 0.416 | 0.584 |
| buildUp=DIRECT | 26.121 | 0.939 | 27.652 | 0.258 | 0.456 | 0.544 |
| defensivePosture=LOW | 21.383 | 0.375 | 20.992 | 0.305 | 0.353 | 0.647 |
| defensivePosture=MID | 25.975 | 0.942 | 20.413 | 0.270 | 0.416 | 0.584 |
| defensivePosture=HIGH | 33.243 | 1.057 | 20.899 | 0.223 | 0.515 | 0.485 |
| attackFocus=LEFT | 26.051 | 0.939 | 21.015 | 0.571 | 0.283 | 0.717 |
| attackFocus=CENTER | 26.242 | 0.934 | 19.977 | 0.216 | 0.540 | 0.460 |
| attackFocus=RIGHT | 26.013 | 0.941 | 21.034 | 0.133 | 0.279 | 0.721 |
| attackFocus=BALANCED | 25.975 | 0.942 | 20.413 | 0.270 | 0.416 | 0.584 |
| defensiveWidth=NARROW | 24.997 | 0.986 | 20.448 | 0.272 | 0.411 | 0.589 |
| defensiveWidth=BALANCED | 25.975 | 0.942 | 20.413 | 0.270 | 0.416 | 0.584 |
| defensiveWidth=WIDE | 25.649 | 0.962 | 20.491 | 0.271 | 0.414 | 0.586 |

## Thresholds (midpoints between neighbouring settings)

| Constant | Value | Between |
|---|---:|---|
| LOW_LINE_M | 23.68 | defensivePosture=LOW / defensivePosture=MID |
| HIGH_LINE_M | 29.61 | defensivePosture=MID / defensivePosture=HIGH |
| HIGH_PRESSURE | 1.00 | defensivePosture=MID / defensivePosture=HIGH |
| SHORT_PASSING_M | 20.08 | buildUp=SHORT / buildUp=MIXED |
| LONG_PASSING_M | 24.03 | buildUp=MIXED / buildUp=DIRECT |
| FLANK_SHARE | 0.42 | attackFocus=BALANCED / attackFocus=LEFT |
| CENTRAL_SHARE | 0.48 | attackFocus=BALANCED / attackFocus=CENTER |
| WIDE_SHARE | 0.65 | attackFocus=BALANCED / attackFocus=LEFT |
