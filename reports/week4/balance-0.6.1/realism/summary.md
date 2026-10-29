# Suite `realism`

engine `0.6.1-zone-v0`, balance `balance-0.6.1-unvalidated`, config hash `42d6766fa3874fdd`, 300 matches per squad, base seed 1.

900 mirrored PASSIVE matches (300 per squad, 4-3-3). Reference ranges are rough real-football orientation values, not calibration targets.

| Per match | Engine | Real football (rough) |
|---|---:|---|
| Goals | 2.68 | 2.5–2.9 |
| Shots | 23.8 | 22–28 |
| Chance quality per shot | 0.112 | ≈ 0.10 (xG/shot) |
| Average shot distance (m) | 19.7 | 16–18 |
| Passes | 810 | 850–1000 |
| Pass completion | 87.9% | 78–85% |
| Carries (engine steps) | 449 | — |
| Possession changes | 200 | ≈ 200–300 |
| Offsides | 3.15 | 3–5 |
| Corners | 8.4 | 9–11 |
| Fouls | 26.7 | 20–25 |
| Penalties | 0.12 | 0.25–0.35 |
| Nearest opponent when a free kick or corner is taken (m) | 12.9 | ≥ 9.15 (law) |
| Encroachments at free kicks, corners, throw-ins | 4 of 31930 | 0 (law) |
| Attackers in the box when a goal kick is taken | 13 in 4897 goal kicks | 0 (law) |

## Where goals come from

Real football (rough): set pieces incl. penalties ≈ 25–35%; goals from possessions won near the opponent's goal ≈ 20–30%.

| Origin | Share |
|---|---:|
| open play after CORNER | 0.5% |
| open play after FREE_KICK | 4.3% |
| open play after GOAL_KICK | 0.1% |
| open play after KICKOFF | 0.5% |
| open play after OFFSIDE_FREE_KICK | 0.1% |
| open play after THROW_IN | 0.4% |
| open play: ball won in opponent's ATTACKING | 8.5% |
| open play: ball won in opponent's BUILDUP | 14.5% |
| open play: ball won in opponent's DEFENSIVE | 30.7% |
| open play: ball won in opponent's FINAL_THIRD | 3.1% |
| open play: carried over | 2.4% |
| set piece: CORNER | 23.6% |
| set piece: FREE_KICK | 8.1% |
| set piece: PENALTY | 3.3% |

## Who shoots

| Position | Share of shots |
|---|---:|
| CM | 7.6% |
| FB | 0.8% |
| ST | 72.9% |
| W | 18.7% |
