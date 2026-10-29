# Suite `realism`

engine `0.6.4-zone-v0`, balance `balance-0.6.4-unvalidated`, config hash `111645163b50a808`, 300 matches per squad, base seed 1.

900 mirrored PASSIVE matches (300 per squad, 4-3-3). Reference ranges are rough real-football orientation values, not calibration targets.

| Per match | Engine | Real football (rough) |
|---|---:|---|
| Goals | 2.80 | 2.5–2.9 |
| Shots | 25.1 | 22–28 |
| Chance quality per shot | 0.109 | ≈ 0.10 (xG/shot) |
| Average shot distance (m) | 18.6 | 16–18 |
| Passes | 702 | 850–1000 |
| Pass completion | 86.1% | 78–85% |
| Carries (engine steps) | 521 | — |
| Possession changes | 210 | ≈ 200–300 |
| Offsides | 2.87 | 3–5 |
| Corners | 8.9 | 9–11 |
| Fouls | 29.7 | 20–25 |
| Penalties | 0.05 | 0.25–0.35 |
| Nearest opponent when a free kick or corner is taken (m) | 12.7 | ≥ 9.15 (law) |
| Encroachments at free kicks, corners, throw-ins | 0 of 39339 | 0 (law) |
| Attackers in the box when a goal kick is taken | 35 in 5023 goal kicks | 0 (law) |
| Open-play crosses (share won in the air) | 9.7 (21%) | ≈ 30–40 (≈ 20–25%) |
| Cut-backs (completed) | 0.2 (81%) | — |
| Headers among open-play shots (mean chance quality) | 9.9% (0.094) | ≈ 15–25% (≈ 0.10) |
| Open-play frames with two teammates within 1.5 m | 2.1% | rare |
| Open-play frames with 3+ defenders within 4 m of the ball | 0.7% | rare |
| Open-play frames with a defender on top of an attacker away from the ball (< 1 m) | 0.7% | rare |

## Where goals come from

Real football (rough): set pieces incl. penalties ≈ 25–35%; goals from possessions won near the opponent's goal ≈ 20–30%.

| Origin | Share |
|---|---:|
| open play after CORNER | 0.3% |
| open play after FREE_KICK | 6.4% |
| open play after GOAL_KICK | 1.0% |
| open play after KICKOFF | 0.6% |
| open play after OFFSIDE_FREE_KICK | 0.4% |
| open play after THROW_IN | 1.7% |
| open play: ball won in opponent's ATTACKING | 16.0% |
| open play: ball won in opponent's BUILDUP | 17.3% |
| open play: ball won in opponent's DEFENSIVE | 28.9% |
| open play: ball won in opponent's FINAL_THIRD | 4.7% |
| open play: carried over | 4.0% |
| set piece: CORNER | 13.2% |
| set piece: FREE_KICK | 4.2% |
| set piece: PENALTY | 1.4% |

## Who shoots

| Position | Share of shots |
|---|---:|
| CB | 9.7% |
| CM | 8.0% |
| FB | 0.0% |
| ST | 59.7% |
| W | 22.6% |
