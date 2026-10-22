# Suite `realism`

engine `0.6.0-zone-v0`, balance `balance-0.6.0-unvalidated`, config hash `f58ae5666ed9c165`, 300 matches per squad, base seed 1.

900 mirrored PASSIVE matches (300 per squad, 4-3-3). Reference ranges are rough real-football orientation values, not calibration targets.

| Per match | Engine | Real football (rough) |
|---|---:|---|
| Goals | 2.84 | 2.5–2.9 |
| Shots | 23.8 | 22–28 |
| Chance quality per shot | 0.119 | ≈ 0.10 (xG/shot) |
| Average shot distance (m) | 19.3 | 16–18 |
| Passes | 807 | 850–1000 |
| Pass completion | 88.0% | 78–85% |
| Carries (engine steps) | 449 | — |
| Possession changes | 201 | ≈ 200–300 |
| Offsides | 2.99 | 3–5 |
| Corners | 8.6 | 9–11 |
| Fouls | 27.5 | 20–25 |
| Penalties | 0.11 | 0.25–0.35 |

## Where goals come from

Real football (rough): set pieces incl. penalties ≈ 25–35%; goals from possessions won near the opponent's goal ≈ 20–30%.

| Origin | Share |
|---|---:|
| open play after CORNER | 0.5% |
| open play after FREE_KICK | 4.2% |
| open play after GOAL_KICK | 0.3% |
| open play after KICKOFF | 0.5% |
| open play after OFFSIDE_FREE_KICK | 0.2% |
| open play after THROW_IN | 0.3% |
| open play: ball won in opponent's ATTACKING | 8.7% |
| open play: ball won in opponent's BUILDUP | 13.7% |
| open play: ball won in opponent's DEFENSIVE | 33.9% |
| open play: ball won in opponent's FINAL_THIRD | 2.5% |
| open play: carried over | 2.2% |
| set piece: CORNER | 21.8% |
| set piece: FREE_KICK | 8.1% |
| set piece: PENALTY | 3.3% |

## Who shoots

| Position | Share of shots |
|---|---:|
| CM | 7.4% |
| FB | 0.8% |
| ST | 73.6% |
| W | 18.2% |
