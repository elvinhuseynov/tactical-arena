# Suite `realism`

engine `0.6.5-zone-v0`, balance `balance-0.6.5-unvalidated`, config hash `3cdd9005806d6484`, 300 matches per squad, base seed 1.

900 mirrored PASSIVE matches (300 per squad, 4-3-3). Reference ranges are rough real-football orientation values, not calibration targets.

| Per match | Engine | Real football (rough) |
|---|---:|---|
| Goals | 2.72 | 2.5–2.9 |
| Shots | 28.3 | 22–28 |
| Chance quality per shot | 0.095 | ≈ 0.10 (xG/shot) |
| Average shot distance (m) | 20.6 | 16–18 |
| Passes | 651 | 850–1000 |
| Pass completion | 84.2% | 78–85% |
| Carries (engine steps) | 597 | — |
| Possession changes | 250 | ≈ 200–300 |
| Offsides | 1.34 | 3–5 |
| Corners | 10.4 | 9–11 |
| Fouls | 24.9 | 20–25 |
| Penalties | 0.04 | 0.25–0.35 |
| Nearest opponent when a free kick or corner is taken (m) | 13.7 | ≥ 9.15 (law) |
| Encroachments at free kicks, corners, throw-ins | 0 of 36037 | 0 (law) |
| Attackers in the box when a goal kick is taken | 16 in 5531 goal kicks | 0 (law) |
| Open-play crosses (share won in the air) | 6.8 (20%) | ≈ 30–40 (≈ 20–25%) |
| Completion short / forward / long / switch / through | 92% / 86% / 73% / 72% / 43% | ≈ 90 / 75 / 55 / 60 / 40% |
| Cut-backs (completed) | 0.1 (86%) | — |
| Headers among open-play shots (mean chance quality) | 5.4% (0.095) | ≈ 15–25% (≈ 0.10) |
| Open-play frames with two teammates within 1.5 m | 2.2% | rare |
| Open-play frames with 3+ defenders within 4 m of the ball | 1.6% | rare |
| Open-play frames with a defender on top of an attacker away from the ball (< 1 m) | 0.6% | rare |

## Where goals come from

Real football (rough): set pieces incl. penalties ≈ 25–35%; goals from possessions won near the opponent's goal ≈ 20–30%.

| Origin | Share |
|---|---:|
| open play after CORNER | 0.4% |
| open play after FREE_KICK | 5.1% |
| open play after GOAL_KICK | 0.5% |
| open play after KICKOFF | 0.6% |
| open play after OFFSIDE_FREE_KICK | 0.1% |
| open play after THROW_IN | 1.1% |
| open play: ball won in opponent's ATTACKING | 13.2% |
| open play: ball won in opponent's BUILDUP | 21.0% |
| open play: ball won in opponent's DEFENSIVE | 34.1% |
| open play: ball won in opponent's FINAL_THIRD | 2.9% |
| open play: carried over | 3.1% |
| set piece: CORNER | 15.2% |
| set piece: FREE_KICK | 1.6% |
| set piece: PENALTY | 1.2% |

## Who shoots

| Position | Share of shots |
|---|---:|
| CB | 10.1% |
| CM | 5.8% |
| FB | 0.1% |
| ST | 58.8% |
| W | 25.3% |
