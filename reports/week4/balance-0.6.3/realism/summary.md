# Suite `realism`

engine `0.6.3-zone-v0`, balance `balance-0.6.3-unvalidated`, config hash `ee0b4f238afa04f5`, 300 matches per squad, base seed 1.

900 mirrored PASSIVE matches (300 per squad, 4-3-3). Reference ranges are rough real-football orientation values, not calibration targets.

| Per match | Engine | Real football (rough) |
|---|---:|---|
| Goals | 2.68 | 2.5–2.9 |
| Shots | 24.0 | 22–28 |
| Chance quality per shot | 0.109 | ≈ 0.10 (xG/shot) |
| Average shot distance (m) | 19.6 | 16–18 |
| Passes | 696 | 850–1000 |
| Pass completion | 86.8% | 78–85% |
| Carries (engine steps) | 535 | — |
| Possession changes | 209 | ≈ 200–300 |
| Offsides | 2.92 | 3–5 |
| Corners | 8.8 | 9–11 |
| Fouls | 30.7 | 20–25 |
| Penalties | 0.06 | 0.25–0.35 |
| Nearest opponent when a free kick or corner is taken (m) | 12.6 | ≥ 9.15 (law) |
| Encroachments at free kicks, corners, throw-ins | 0 of 40071 | 0 (law) |
| Attackers in the box when a goal kick is taken | 18 in 4541 goal kicks | 0 (law) |
| Open-play frames with two teammates within 1.5 m | 2.1% | rare |
| Open-play frames with 3+ defenders within 4 m of the ball | 0.9% | rare |
| Open-play frames with a defender on top of an attacker away from the ball (< 1 m) | 0.7% | rare |

## Where goals come from

Real football (rough): set pieces incl. penalties ≈ 25–35%; goals from possessions won near the opponent's goal ≈ 20–30%.

| Origin | Share |
|---|---:|
| open play after CORNER | 0.1% |
| open play after FREE_KICK | 6.2% |
| open play after GOAL_KICK | 1.0% |
| open play after KICKOFF | 0.6% |
| open play after OFFSIDE_FREE_KICK | 0.2% |
| open play after THROW_IN | 2.0% |
| open play: ball won in opponent's ATTACKING | 17.5% |
| open play: ball won in opponent's BUILDUP | 15.9% |
| open play: ball won in opponent's DEFENSIVE | 21.3% |
| open play: ball won in opponent's FINAL_THIRD | 4.7% |
| open play: carried over | 2.9% |
| set piece: CORNER | 20.2% |
| set piece: FREE_KICK | 5.6% |
| set piece: PENALTY | 1.8% |

## Who shoots

| Position | Share of shots |
|---|---:|
| CB | 10.1% |
| CM | 8.0% |
| FB | 0.0% |
| ST | 59.4% |
| W | 22.4% |
