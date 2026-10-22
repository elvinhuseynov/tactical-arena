# Suite `realism`

engine `0.5.0-zone-v0`, balance `balance-0.5.0-unvalidated`, config hash `29298cb69e237e53`, 300 pairs per matchup, base seed 1.

900 mirrored PASSIVE matches (300 per squad, 4-3-3). Reference ranges are rough real-football orientation values, not calibration targets.

| Per match | Engine | Real football (rough) |
|---|---:|---|
| Goals | 2.50 | 2.5–2.9 |
| Shots | 24.6 | 22–28 |
| Chance quality per shot | 0.099 | ≈ 0.10 (xG/shot) |
| Average shot distance (m) | 19.5 | 16–18 |
| Passes | 818 | 850–1000 |
| Pass completion | 88.0% | 78–85% |
| Carries (engine steps) | 429 | — |
| Possession changes | 200 | ≈ 200–300 |
| Offsides | 2.22 | 3–5 |
| Corners | 9.2 | 9–11 |
| Fouls | 26.1 | 20–25 |
| Penalties | 0.28 | 0.25–0.35 |

## Where goals come from

Real football (rough): set pieces incl. penalties ≈ 25–35%; goals from possessions won near the opponent's goal ≈ 20–30%.

| Origin | Share |
|---|---:|
| open play after CORNER | 0.4% |
| open play after FREE_KICK | 4.7% |
| open play after GOAL_KICK | 0.4% |
| open play after KICKOFF | 0.6% |
| open play after OFFSIDE_FREE_KICK | 0.2% |
| open play after THROW_IN | 0.2% |
| open play: ball won in opponent's ATTACKING | 13.3% |
| open play: ball won in opponent's BUILDUP | 13.2% |
| open play: ball won in opponent's DEFENSIVE | 23.9% |
| open play: ball won in opponent's FINAL_THIRD | 4.4% |
| open play: carried over | 2.9% |
| set piece: CORNER | 19.7% |
| set piece: FREE_KICK | 6.7% |
| set piece: PENALTY | 9.4% |

## Who shoots

| Position | Share of shots |
|---|---:|
| CB | 0.0% |
| CM | 6.6% |
| FB | 0.8% |
| ST | 74.5% |
| W | 18.0% |
