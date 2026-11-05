# Lanes per formation — balance-0.8.0 (measurement only)

**Question.** Why do central shapes win? `FORMATIONS_0.7.3.md` proposed a hypothesis: the engine rewards central numbers and gives width little value. This report measures it.

**What I ran**
- `npm run lab -- formations --pairs 1000 --out reports/week4/balance-0.8.0`: 72,000 matches, 288 s.
- `npm run lab -- lanes --pairs 500 --out reports/week4/balance-0.8.0`: 36,000 matches, 153 s.

Both are PASSIVE vs PASSIVE with BALANCED squads and side-swapped pairs, on the new defaults (balance-0.8.0, "P3 alone", D-096). The tables are in `balance-0.8.0/lanes/summary.md`.

**Lanes.** All lanes are in the side's own frame:
- **wide:** y < 2000 or > 8000;
- **half:** the half-spaces;
- **centre:** 4000–6000.

The final third starts at x 7400. Open play only.

## 1. P3 alone already narrows the formations

Points share per formation: the mean over its 8 opponents, with its worst single matchup in brackets.

| Formation | 0.7.3 (all mechanics on) | 0.8.0 (P3 alone) |
|---|---:|---:|
| 4-1-2-1-2 diamond | 0.638 (0.391) | 0.611 (0.419) |
| 3-5-2 | 0.672 (0.527) | 0.598 (0.460) |
| 5-4-1 | 0.550 (0.415) | 0.566 (0.463) |
| 5-3-2 | 0.614 (0.473) | 0.538 (0.445) |
| 4-1-4-1 | 0.474 (0.286) | 0.531 (0.339) |
| 3-4-3 | 0.473 (0.357) | 0.487 (0.375) |
| 4-2-3-1 | 0.373 (0.162) | 0.415 (0.257) |
| 4-3-3 | 0.317 (0.204) | 0.378 (0.252) |
| 4-4-2 | 0.389 (0.221) | 0.376 (0.263) |

- 3-5-2 is no longer weakly dominant: its worst matchup is now 0.460.
- The spread shrinks from 0.317–0.672 to 0.376–0.611.
- Goals per game across all pairings fall from 3.15 to 2.40.
- The four back-four shapes with wide players are still at the bottom, and the diamond leads.

## 2. Findings (all formations pooled unless named)

1. **Almost all chances come through the centre.**
   - Shots per game per side: 0.01 from the wide lanes, 1.76 from the half-spaces, 10.27 from the centre (86%).
   - Chance value that follows a reception is 0.02 per 100 wide receptions, 0.03 in the half-spaces and **1.02 in the centre**.
   - Final-third receptions per game: 3.0 wide, 3.6 half, 13.9 centre.
2. **A wide ball that gets into the final third does pay.**
   - Credited to the lane the last pass came from (so a cross counts for the wing), passes from wide are worth 0.28 per 100 completed passes, against 0.30 half and 0.22 centre.
   - The decision model takes a cross 73% of the times it is offered.
   - But a cross is offered in only 0.8% of decisions and a cut-back in 0.1%, because the ball rarely reaches a crossing position.
   - The result is 3.6 crosses per game (0.5–0.9 for the central shapes, 5–7 for shapes with wingers), with 16.7% completion. Together they are worth 0.05 chance value a game, about 5% of the total.
3. **The decision model does not value a wide reception for what it leads to.**
   - A pass's utility is progress + safety + `choice.danger` × the shot quality at the receiver's spot, minus the loss cost (`sim/Options.java` `utility`).
   - From the wing, shot quality is about 0, so a wide reception is worth only its metres gained. The cross or cut-back it would set up is not counted.
   - Switches are offered in 87% of decisions and chosen in 2.7%.
4. **The centre is the most pressed lane but barely punished.**
   - Mean carrier pressure: 1.18 in the centre, 0.85 in the half-spaces, 0.82 wide.
   - Success barely differs: pass completion without crosses is 0.859 from the centre, 0.846 half, 0.876 wide. Carry success is 0.646, 0.673 and 0.687.
   - Receivers are almost never pressed anywhere (0.02–0.05), since receiver pressure counts only above one tight marker (D-066).
5. **Shapes win by conceding fewer shots.**
   - Opponent shots per game: 3-5-2 9.0, 5-4-1 9.7, 5-3-2 10.1, 3-4-3 10.6, diamond 11.7, 4-1-4-1 12.6, 4-4-2 14.5, 4-3-3 14.8, 4-2-3-1 15.4.
   - Whatever the formation, opponents spend 56–70% of their final-third time in the centre.
   - A back three or five, or a holding midfielder plus two central midfielders, crowds the only route that produces chances. Defending narrow costs nothing because width threatens nothing.
6. **The diamond scores by volume.**
   - It has the most final-third central receptions (27.9 a game) and the most central shots (16.8).
   - Each reception is worth less (0.81 per 100) than in the lone-striker shapes (5-4-1 1.59, 3-4-3 1.68, 4-2-3-1 1.50).
   - Against 4-2-3-1 it spends 82.5% of its final-third time in the centre and wins 0.747.

## 3. Reading (hypotheses, not proven)

The engine has one productive route: a central reception in or near the box, then a shot. Width contributes progress, not threat, so:
- shapes that put many players centrally attack that route more often;
- they defend it with more bodies;
- they lose nothing by leaving the wings open.

This fits the hypothesis. The sharpest candidate cause is finding 3: a wide reception is valued only by the shot quality at the spot. A second candidate is finding 4: crowding in the centre costs little success.

None of this has been tried yet. Each option below is a general rule for every side, never a bonus for a formation or a strategy.

## 4. Options for the owner (pick one; I implement it, then rerun formations, lanes, the gate and the validation)

| | Option | Change | Config (0 = off, reproduces 0.8.0) | Expected effect | Risk |
|---|---|---|---|---|---|
| **A** (recommended) | **A pass is worth what the receiver can do next** | For a pass option, the danger term becomes the larger of the shot quality at the receiver's spot and `w` × the best delivery he would have from there. The delivery value uses the existing functions: cross accuracy × aerial duel × header quality, or the cut-back shot quality. | `choice.deliveryLookahead` (w; first value 0.5) | Wide final-third receptions and crosses rise, and narrow defending starts to cost something. Success models are untouched. | A little more compute per decision; crosses may become too frequent if `w` is too high. |
| B | **Crowding costs success** | Passer and carrier pressure above `crowdFree` lowers pass and carry success by `crowdWeight` per unit, as receiver pressure already does above one marker (D-066). | `passing.crowdFree` 1.0, `passing.crowdWeight` (first value 0.3) | Central overloads lose more balls, and wide options become relatively safer. | It moves completion (gate realism 78–85%) and turnovers everywhere, not only in the centre. |
| C | **Easier to reach a delivery** | Crosses allowed from x 7000 (now 7400) and cut-backs from x 8300 (now 8600). Cross accuracy set toward about 22%, a rough football reference, not tuned on results. | `crossing.minRelX`, `crossing.cutBackMinRelX`, `crossing.accuracyBias` | More crosses from shapes that already have width. | Probably small on its own: the ball seldom reaches the wing in the final third (finding 2). |

A and C can be combined, with A first. Whichever option is picked, I implement a single first value and report it. If the value clearly overshoots or undershoots, I ask before changing it; I don't search for one.

## 5. Option A, first value (balance-0.8.1, D-097)

**Owner's pick.** Option A, 2026-11-05. It is implemented as `crossing.lookahead` 0.5.

**Identity check.** With the lookahead at 0, 200 mixed matches are identical to 0.8.0. At 0.5, 87 of those 200 matches change.

**Commands:**
- `npm run lab -- formations --pairs 1000 --out reports/week4/balance-0.8.1` (302 s);
- `npm run lab -- lanes --pairs 500 --out reports/week4/balance-0.8.1` (147 s).

| All formations pooled | 0.8.0 | 0.8.1 |
|---|---:|---:|
| Final-third receptions per game, wide / centre | 2.97 / 13.87 | 3.04 / 13.87 |
| Crosses per game (completion) | 3.55 (16.7%) | 3.62 (16.8%) |
| Chance value after crosses per game | 0.054 | 0.056 |
| Shots per game from wide / half / centre | 0.01 / 1.76 / 10.27 | 0.01 / 1.76 / 10.28 |
| Goals / shots / pass completion per match | 2.40 / 28.1 / 81.5% | 2.40 / 28.1 / 81.5% |

Formation shares move by 0.007 at most (diamond 0.612, 3-5-2 0.598, …, 4-4-2 0.374), which is within noise.

**The first value undershoots, and the reason is clear.**
- A cross is worth about 0.016 chance quality (0.056 over 3.6 crosses). That is already more than a central reception (about 0.010).
- On the utility scale it is tiny: 0.5 × 0.016 × `choice.danger` 2.0 against a choice temperature of 0.55 makes a wide pass only about 3% more likely.
- The lookahead only helps a receiver who is already in a crossing spot, and that happens about 3 times a game.

So the bottleneck is reaching the wing near the box, not choosing the delivery once there. Valuing a reception further back by the delivery it could lead to after a carry or another pass is a value-of-position question, the P4 grid in `MATCH_ENGINE_ARCHITECTURE_REVIEW.md` §4.

**Owner's decision (2026-11-05).** Keep A at 0.5, which is harmless and ready for later. Run the gate and the fresh-seed validation on 0.8.1 now. Reaching the wing is the next design question.
