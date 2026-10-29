# Suite `realism`

engine `0.6.2-zone-v0`, balance `balance-0.6.2-unvalidated`, config hash `636a7346fa136914`, 300 matches per squad, base seed 1.

900 mirrored PASSIVE matches (300 per squad, 4-3-3). Reference ranges are rough real-football orientation values, not calibration targets.

| Per match | Engine | Real football (rough) |
|---|---:|---|
| Goals | 2.62 | 2.5–2.9 |
| Shots | 26.2 | 22–28 |
| Chance quality per shot | 0.102 | ≈ 0.10 (xG/shot) |
| Average shot distance (m) | 20.4 | 16–18 |
| Passes | 719 | 850–1000 |
| Pass completion | 86.6% | 78–85% |
| Carries (engine steps) | 502 | — |
| Possession changes | 207 | ≈ 200–300 |
| Offsides | 2.76 | 3–5 |
| Corners | 9.8 | 9–11 |
| Fouls | 29.0 | 20–25 |
| Penalties | 0.07 | 0.25–0.35 |
| Nearest opponent when a free kick or corner is taken (m) | 13.1 | ≥ 9.15 (law) |
| Encroachments at free kicks, corners, throw-ins | 0 of 39610 | 0 (law) |
| Attackers in the box when a goal kick is taken | 28 in 4964 goal kicks | 0 (law) |
| Open-play frames with two teammates within 1.5 m | 1.7% | rare |
| Open-play frames with 3+ defenders within 4 m of the ball | 1.0% | rare |
| Open-play frames with a defender on top of an attacker away from the ball (< 1 m) | 1.2% | rare |

## Where goals come from

Real football (rough): set pieces incl. penalties ≈ 25–35%; goals from possessions won near the opponent's goal ≈ 20–30%.

| Origin | Share |
|---|---:|
| open play after CORNER | 0.3% |
| open play after FREE_KICK | 6.0% |
| open play after GOAL_KICK | 0.3% |
| open play after KICKOFF | 0.3% |
| open play after OFFSIDE_FREE_KICK | 0.3% |
| open play after PENALTY | 0.0% |
| open play after THROW_IN | 1.4% |
| open play: ball won in opponent's ATTACKING | 16.3% |
| open play: ball won in opponent's BUILDUP | 13.6% |
| open play: ball won in opponent's DEFENSIVE | 20.9% |
| open play: ball won in opponent's FINAL_THIRD | 4.7% |
| open play: carried over | 3.0% |
| set piece: CORNER | 23.5% |
| set piece: FREE_KICK | 7.0% |
| set piece: PENALTY | 2.2% |

## Who shoots

| Position | Share of shots |
|---|---:|
| CB | 0.0% |
| CM | 8.7% |
| FB | 0.9% |
| ST | 69.8% |
| W | 20.6% |
