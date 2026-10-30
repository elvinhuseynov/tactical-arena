# Suite `transitions`

engine `0.7.0-zone-v0`, balance `balance-0.7.0-unvalidated`, config hash `fa97d7f2a4cec575`, 200 pairs per matchup, base seed 1.

2400 matches: DIRECT-MID and MIXED-MID plans (balanced focus and width), COUNTER vs SECURE, COUNTER mirror and SECURE mirror, Balanced squads 4-3-3, 200 pairs each. Every ball lost (interception or turnover) is classed by the loser's after-regain order, the winner's, and whether the loser had won the ball itself within the last 12 s (its regain window, so for COUNTER a failed counter). Goal-side = loser's outfield players between the ball and their own goal (of 10). Committed = loser's full-backs and central midfielders ahead of the ball. A loss is exposed when fewer than 8 are goal-side; recovery is the time until that many are, unless the loser wins the ball back first. The winner's shots, chance quality (xG) and goals are counted for 30 s.

| Loser's order | Winner's order | Loser in regain window | Losses | Per team per match | Goal-side at loss / +5 s / +10 s | Committed ahead (m ahead) | Exposed (< 8 goal-side) · median s to recover · not recovered in 30 s | Winner's shots per 100 losses | xG per 100 | Goals per 100 | Lost in own half | xG per 100, lost in own half / opponent half | Losses by quarter (own goal → theirs) | xG per 100 by quarter |
|---|---|---|---:|---:|---|---|---|---:|---:|---:|---:|---|---|---|
| COUNTER | SECURE | yes | 63329 | 79.2 | 6.4 / 6.4 / 6.3 | 1.33 (8.2 m) | 68% · 9 s · 11% | 9.3 | 0.82 | 0.85 | 38% | 1.02 / 0.70 | 0% / 38% / 51% / 11% | 20.42 / 0.78 / 0.68 / 0.77 |
| COUNTER | SECURE | no | 44786 | 56.0 | 7.9 / 7.8 / 6.8 | 0.40 (4.1 m) | 38% · 7 s · 11% | 12.0 | 1.08 | 1.09 | 18% | 3.02 / 0.65 | 5% / 13% / 56% / 26% | 8.39 / 0.69 / 0.64 / 0.68 |
| COUNTER | COUNTER | yes | 116206 | 72.6 | 6.8 / 6.8 / 5.6 | 1.13 (7.4 m) | 62% · 8 s · 16% | 16.6 | 1.20 | 1.22 | 34% | 1.48 / 1.05 | 1% / 33% / 55% / 11% | 16.60 / 1.10 / 1.10 / 0.84 |
| COUNTER | COUNTER | no | 99076 | 61.9 | 7.9 / 7.8 / 6.1 | 0.40 (3.9 m) | 37% · 8 s · 17% | 16.6 | 1.41 | 1.43 | 21% | 3.42 / 0.89 | 8% / 13% / 56% / 23% | 7.20 / 1.08 / 0.86 / 0.96 |
| SECURE | SECURE | yes | 112584 | 70.4 | 7.4 / 7.4 / 7.1 | 0.41 (2.8 m) | 48% · 10 s · 14% | 11.2 | 1.45 | 1.45 | 43% | 2.33 / 0.79 | 2% / 40% / 51% / 7% | 29.57 / 0.94 / 0.78 / 0.87 |
| SECURE | SECURE | no | 105138 | 65.7 | 7.9 / 7.8 / 7.2 | 0.19 (2.6 m) | 35% · 9 s · 14% | 11.7 | 1.08 | 1.07 | 30% | 2.19 / 0.60 | 5% / 25% / 57% / 13% | 8.17 / 0.92 / 0.55 / 0.80 |
| SECURE | COUNTER | yes | 57682 | 72.1 | 7.6 / 7.6 / 6.5 | 0.39 (3.2 m) | 44% · 9 s · 19% | 18.5 | 2.08 | 2.03 | 40% | 3.59 / 1.09 | 3% / 37% / 54% / 6% | 31.51 / 1.43 / 1.10 / 0.95 |
| SECURE | COUNTER | no | 55456 | 69.3 | 7.9 / 7.7 / 6.6 | 0.20 (2.8 m) | 33% · 8 s · 18% | 17.3 | 1.51 | 1.47 | 32% | 2.90 / 0.86 | 8% / 24% / 56% / 12% | 7.93 / 1.29 / 0.84 / 0.96 |
