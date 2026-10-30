# Investigation: is Direct + Mid + Counter dominant, and does a failed counter cost anything?

**Engine** `0.7.0-zone-v0`, **balance** `balance-0.7.0-unvalidated` (candidate, not signed off). Date 2026-10-30. Requested by the owner before any balance change.

Raw results are in `reports/week4/balance-0.7.0/investigation/` (`answers/`, `regain-h2h/`, `transitions/`, each with `summary.md` and `data.json`). New lab suites (`Investigation.java`), run on request only. No engine change. Fixed plans throughout, never bots; every matchup is played with sides swapped on the same seeds.

## Bottom line
1. **Direct–Mid–Counter (`D-M-BB-C`) is not unbeatable in the full 216-plan space.** Its answers all come from its own family, though.
   - The best answer, `D-M-CN-C` (centre focus, narrow width), takes 0.586 [0.557, 0.615] on independent holdout seeds.
   - Clear answers exist in 3 of 5 squad and formation profiles; the other 2 are borderline.
   - Every answer is a Mid block with Counter, and nearly all defend Narrow. No Low or High block and no Secure plan beats it.
   - The real problem is a family, "Mid block + Counter": everything else loses to it.
2. **Counter is never worse than Secure.**
   - Across all 108 configurations, Counter is significantly better in 77, worse in **none**, and level in 31. Its mean share is 0.602.
   - With a Mid block it averages 0.674, up to 0.823.
   - An order that is never worse is not a real choice.
3. **The engine does leave players out of position after a failed counter, but that costs nothing extra.**
   - At the loss, 1.33 full-backs and midfielders are on average 8 m ahead of the ball, against 0.40 normally.
   - 68% of these losses leave fewer than 8 outfielders goal-side (38% normally), and recovery takes a median 9 s.
   - Yet the opponent's chances afterwards are about the same as after an ordinary loss in the same place.
   - **The missing cost is real, and it is an engine-level flaw: being out of position is not exploited.**
4. **Recovery is not too fast.** A player caught ahead of the ball waits 2 s, then jogs back at 55% of top speed (about 3.5 m/s). That is slower than a real recovery sprint.

## 1 · Answers to `D-M-BB-C` across 216 plans (`lab answers`)
- Two stages: every challenger is screened on 60 pairs (tuning seeds), and the 8 best are re-tested on 400 pairs on holdout seeds.
- A challenger needs ≥ 0.55 to count as an answer (it holds the target to ≤ 0.45).

| Profile (both sides) | Screened ≥ 0.55 | Best confirmed answer | Its share on holdout seeds |
|---|---:|---|---|
| Balanced squads, 4-3-3 | 7 of 215 | `D-M-CN-C` | 0.586 [0.557, 0.615] |
| Possession squads, 4-3-3 | 3 | `D-M-BN-C` | 0.576 [0.545, 0.607], borderline |
| Counter squads, 4-3-3 | 4 | `D-M-CN-C` | 0.610 [0.581, 0.639] |
| Balanced squads, 4-4-2 | 1 | `D-M-BN-C` | 0.563 [0.532, 0.593], borderline |
| Balanced squads, 4-2-3-1 | 5 | `D-M-RN-C` | 0.618 [0.588, 0.649] |

- **The top 15 challengers** (Balanced, 4-3-3) are all Counter, and 14 of them use a Mid block.
- **The worst challengers** are Secure with a wide or high block, taking 0.10–0.14 of the points.
- **Why confirmation is needed:** `M-M-CB-C` screened at 0.563 and confirmed at 0.454.

## 2 · Counter vs Secure, everything else identical (`lab regain-h2h`, 100 pairs each)
| Order | Value | Counter's mean share | Range |
|---|---|---:|---|
| Block | Low | 0.553 | 0.488–0.615 |
| Block | **Mid** | **0.674** | 0.553–0.823 |
| Block | High | 0.579 | 0.480–0.640 |
| Build-up | Short / Mixed / Direct | 0.579 / 0.618 / 0.609 | |
| Focus, width | any | 0.596–0.609 | |

The Mid block is the interaction: it wins the ball in midfield, where a counter has the most room. Focus and width hardly change it.

## 3 · Every ball lost, traced (`lab transitions`, 200 pairs per matchup, 2,400 matches)
- **Plans traced:** Direct–Mid and Mixed–Mid (balanced focus and width) in three pairings: Counter against Secure, Counter mirror, and Secure mirror.
- **Failed counter:** a Counter side loses the ball within 12 s of winning it.
- **Opponent's xG:** the opponent's chance quality over the next 30 s, per 100 losses.

| Loser | Winner | Loser mid-counter? | Committed players ahead (m) | Exposed · median recovery | Lost by quarter, own goal → theirs | Winner's xG per 100 losses, by quarter |
|---|---|---|---|---|---|---|
| Counter | Secure | **yes** | 1.33 (8.2 m) | 68% · 9 s | 0 / 38 / 51 / 11% | 20.4 / **0.78** / 0.68 / 0.77 |
| Counter | Secure | no | 0.40 (4.1 m) | 38% · 7 s | 5 / 13 / 56 / 26% | 8.4 / **0.69** / 0.64 / 0.68 |
| Counter | Counter | **yes** | 1.13 (7.4 m) | 62% · 8 s | 1 / 33 / 55 / 11% | 16.6 / **1.10** / 1.10 / 0.84 |
| Counter | Counter | no | 0.40 (3.9 m) | 37% · 8 s | 8 / 13 / 56 / 23% | 7.2 / **1.08** / 0.86 / 0.96 |
| Secure | Secure | in its window | 0.41 (2.8 m) | 48% · 10 s | 2 / 40 / 51 / 7% | 29.6 / 0.94 / 0.78 / 0.87 |
| Secure | Counter | in its window | 0.39 (3.2 m) | 44% · 9 s | 3 / 37 / 54 / 6% | 31.5 / 1.43 / 1.10 / 0.95 |

How to read it:
- **Exposed** means fewer than 8 outfielders between the ball and their own goal.
- **Compare like with like.** In the second quarter (own half, 26–52 m from goal), a failed counter costs 0.78 xG per 100 losses, against 0.69 for an ordinary loss in the same place. With a Counter winner it is 1.10 against 1.08. That is the same within noise, although the counter left three times as many players upfield.
- **Counter rarely loses the ball in its deepest quarter** (0–1%, against Secure's 2–3%), and that is where losses are lethal (20–30 xG per 100). Moving the ball away from goal fast is a real benefit. The risk that should balance it never shows up.
- **A Secure winner creates fewer chances** after any loss: 9–12 shots per 100 losses, against 16–19 for a Counter winner. Secure's 12 s of safe play means it never attacks the space a failed counter leaves.

## Leading hypothesis for the flaw, not yet verified
- Counter pushes full-backs and central midfielders forward but not centre-backs, so the back line the attack has to beat is unchanged.
- The winning side's options are judged mainly by pressure on the receiver and on the back line and offside line, not by how many attackers outnumber the defenders near the ball.
- So a 3-against-2 in transition is worth no more than a 3-against-4.
- **How to check:**
  - after failed counters, compare the winner's next pass and carry options (success probability, progress) with ordinary losses in the same quarter;
  - count attackers against defenders within 20 m of the ball.

## Options for the owner (D-085 would be PROPOSED; not implemented)
1. **Make exposure exploitable.** When the defending side has fewer players goal-side near the ball, the attacking side's carries and forward passes there succeed more often and progress further. The model already prices pressure; this would also price numbers. It is general football, not a Counter penalty, so it also punishes any side caught upfield.
2. **Give Secure a real benefit.** Today Secure's safe play keeps the ball near its own goal, where a loss is lethal (29.6–31.5 xG per 100 losses in the deepest quarter, against 16.6–20.4 for Counter). A Secure side could play its first pass out of pressure, then hold shape. Real "secure" possession is about not being caught, which is the opposite of what it does now.
3. **Both, then rerun the full gate on fresh seeds** with the two-stage method: screen on few pairs, confirm on many independent ones.

Not recommended: reducing Counter's coefficients. Counter is not miscalibrated; its downside does not exist yet.

## Coverage and limits
- The answer search covers five profiles, with both sides using the same squad and formation. Mixed profiles (for example a fast Counter squad against a high line) are not run yet.
- The head-to-head and transition traces use Balanced squads in 4-3-3 only.
- **Chance quality is the engine's xG proxy.** Mean chance quality per shot is 0.109 against 0.096 goals per shot in mirrored realism matches.
- **Reproduce:**
  - `npm run lab -- transitions --pairs 200 --out reports/week4/balance-0.7.0/investigation`
  - `npm run lab -- regain-h2h --pairs 100 --out …`
  - `npm run lab -- answers --pairs 60 --confirm-pairs 400 --out …`
