# Formations at balance-0.7.3: measurement only

**Date:** 2026-11-04 · engine `0.8.0-zone-v0` · balance `balance-0.7.3-unvalidated` (config hash `58a8edb85340ea4d`) · D-092, D-093, D-094

**Status: not signed off.** Nothing was tuned for the new shapes. This report records what the engine does with them.

## How it was measured
```
npm run lab -- formations --pairs 1000 --out reports/week4/balance-0.7.3
```
- **Matches:**
  - every pairing of the nine formations, 36 pairings;
  - 1,000 seeds per pairing, each played twice with sides swapped: 72,000 matches;
  - both sides PASSIVE, both BALANCED squads, default orders;
  - no substitutions (bots do not substitute yet).
- **Run time:** 337 s.
- **Raw data:** [balance-0.7.3/formations/summary.md](balance-0.7.3/formations/summary.md) (with 95% intervals) and `games.csv`.
- **Points share:** (wins + half the draws) ÷ matches, as in the suite.

## What did not change
- With no change of formation and no substitution, today's three formations give exactly the same results as before this change. Checked before and after:
  - `npm run match -- --seed 42 --trace 40` and a 4-2-3-1 vs 4-4-2 trace: identical apart from the version line;
  - `transitions-baseline --pairs 200`: identical;
  - the 1,800 rows of the three original pairings at 300 pairs: identical, row for row.
- The new formations are therefore the only source of the differences below.
- The D-084 gate uses 4-3-3 only, so its results do not move.

## Results
| Formation | Points share vs the other eight | Goals for | Goals against | Shots for | Shots against | Worst pairing |
|---|---:|---:|---:|---:|---:|---|
| 3-5-2 | 0.672 | 1.82 | 0.99 | 17.7 | 9.9 | 0.527 vs 5-3-2 |
| 4-1-2-1-2 | 0.638 | 2.32 | 1.52 | 23.9 | 15.1 | 0.391 vs 3-5-2 |
| 5-3-2 | 0.614 | 1.65 | 1.12 | 15.6 | 10.7 | 0.473 vs 3-5-2 |
| 5-4-1 | 0.550 | 1.45 | 1.25 | 13.0 | 11.6 | 0.415 vs 3-5-2 |
| 4-1-4-1 | 0.474 | 1.44 | 1.57 | 12.5 | 16.3 | 0.286 vs 4-1-2-1-2 |
| 3-4-3 | 0.473 | 1.28 | 1.38 | 11.1 | 12.8 | 0.357 vs 5-4-1 |
| 4-4-2 | 0.389 | 1.45 | 1.98 | 13.8 | 17.6 | 0.221 vs 3-5-2 |
| 4-2-3-1 | 0.373 | 1.66 | 2.39 | 16.5 | 20.4 | 0.162 vs 3-5-2 |
| 4-3-3 | 0.317 | 1.12 | 2.00 | 9.5 | 19.3 | 0.204 vs 4-1-2-1-2 |

| Row vs column | 4-3-3 | 4-2-3-1 | 4-4-2 | 4-1-2-1-2 | 4-1-4-1 | 3-5-2 | 3-4-3 | 5-3-2 | 5-4-1 |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| **4-3-3** | — | 0.399 | 0.414 | 0.204 | 0.387 | 0.208 | 0.363 | 0.266 | 0.297 |
| **4-2-3-1** | 0.601 | — | 0.442 | 0.197 | 0.399 | 0.162 | 0.498 | 0.283 | 0.401 |
| **4-4-2** | 0.586 | 0.558 | — | 0.254 | 0.479 | 0.221 | 0.353 | 0.283 | 0.375 |
| **4-1-2-1-2** | 0.796 | 0.803 | 0.746 | — | 0.714 | 0.391 | 0.596 | 0.500 | 0.563 |
| **4-1-4-1** | 0.613 | 0.601 | 0.520 | 0.286 | — | 0.345 | 0.600 | 0.386 | 0.440 |
| **3-5-2** | 0.792 | 0.838 | 0.779 | 0.610 | 0.655 | — | 0.587 | 0.527 | 0.585 |
| **3-4-3** | 0.637 | 0.501 | 0.646 | 0.404 | 0.401 | 0.413 | — | 0.425 | 0.357 |
| **5-3-2** | 0.734 | 0.717 | 0.717 | 0.500 | 0.614 | 0.473 | 0.575 | — | 0.583 |
| **5-4-1** | 0.703 | 0.599 | 0.625 | 0.437 | 0.560 | 0.415 | 0.643 | 0.417 | — |


## What this shows
- **3-5-2 is weakly dominant.** Its share is at least 0.527 against every other shape, so it is never worse than any of them. By the rule in `docs/FORMATIONS.md` that blocks sign-off.
  - It concedes the fewest goals (0.99 a game) and the fewest shots (9.9), while scoring 1.82.
- **The 4-4-2 diamond is second (0.638).**
  - It produces the most shots (23.9) and goals (2.32).
  - It loses only to 3-5-2 (0.391) and is level with 5-3-2 (0.500).
- **The pattern: two strikers and a crowded centre win; wingers lose.**
  - The four shapes with two strikers or five at the back lead the table.
  - Every shape built on wingers is in the bottom half: 4-3-3, 4-2-3-1, 3-4-3, 4-1-4-1.
  - 4-3-3 is last again. Week 3 already recorded it as weak.

## Possible readings (hypotheses, not tested yet)
1. **The wing-back drop builds a back five out of possession.** It costs nothing in midfield with the ball, so a back three may be getting the best of both. This fits 3-5-2's 9.9 shots against.
2. **Two strikers.**
   - The engine keeps both as outlets (`outletMinX`) and both on the offside line.
   - The diamond and 3-5-2 also crowd the middle, where D-085 counts local numbers.
   - This fits the known finding that strikers take most shots.
3. **Wide forwards get little out of width.**
   - Wingers are pinned to the offside line as runners, with an inside pull.
   - Crosses and cut-backs (D-082) may not reward width enough to make up for fewer central players.

## Probes (2026-11-04, measurement only)
- **Command:** `npm run lab -- formation-probes --pairs 1000 --out reports/week4/balance-0.7.4`.
- **Setup:** five matchups, each replayed with one control switched off; PASSIVE vs PASSIVE, BALANCED squads; 50,000 matches in 231 s.
- **Full table:** [balance-0.7.4/formation-probes/summary.md](balance-0.7.4/formation-probes/summary.md).
- **The new switch:** `shape.wingBackDrop` (D-092 addendum, balance-0.7.4). At its default of 1 the match traces and formations rows are identical to balance-0.7.3.

Points share of the first formation:

| Matchup | base | no wing-back drop | strikers drop with the block | no local-numbers edge | wingers stay wide |
|---|---:|---:|---:|---:|---:|
| 3-5-2 vs 4-4-2 | 0.779 | 0.761 (−0.018) | 0.779 (0) | 0.762 (−0.018) | 0.779 (0) |
| 3-5-2 vs 4-3-3 | 0.792 | **0.636 (−0.156)** | 0.792 (0) | 0.765 (−0.027) | 0.772 (−0.021) |
| 4-1-2-1-2 vs 4-3-3 | 0.796 | 0.796 (0) | 0.796 (0) | 0.752 (−0.044) | 0.777 (−0.019) |
| 4-1-2-1-2 vs 4-2-3-1 | 0.803 | 0.803 (0) | 0.803 (0) | 0.759 (−0.044) | 0.739 (−0.064) |
| 4-1-4-1 vs 4-3-3 | 0.613 | 0.613 (0) | 0.613 (0) | 0.651 (+0.038) | 0.645 (+0.032) |

95% intervals are about ±0.016.

### What the probes show
- **The wing-back drop explains part of 3-5-2's edge, but only against a front three.**
  - Without it, 3-5-2 against 4-3-3 falls from 0.792 to 0.636, and its shots against rise from 6.5 to 10.6.
  - Against 4-4-2 it barely matters: 0.779 → 0.761.
  - So the free back five is not the main cause.
- **"Strikers held high" was not actually tested.** `movement.outletMinX` = 0 gave identical results in every matchup. In these games strikers out of possession are already further forward than that floor, so it never binds. A real test of the two-striker hypothesis needs a different control. Mark this one inconclusive.
- **The local-numbers edge (D-085) and the wingers' inside pull are small effects.**
  - Each moves the central shapes by 0.02–0.06.
  - Switching either off helps 4-1-4-1 against 4-3-3 a little.
- **Most of the dominance survives every single switch.** 3-5-2 still takes 0.76–0.78 against 4-4-2, and the diamond 0.74–0.80. The shots say the same: 3-5-2 has 19.8 shots for and 8.0 against versus 4-4-2; the diamond has 29.8 for and 11.1 against versus 4-3-3, both unchanged by the switches.

### Possible reading (a hypothesis to test next)
The shapes that win have more players in the central lanes: three or four central midfielders against two or three. In this engine much of the ball's life may happen near the middle. Pressure, passing options and support then come from whoever is close, and wide players add little either way.

**How to test it (no tuning):** per formation, record:
- the share of the ball's time in each lane;
- passes received by players in each lane;
- the pressure on the carrier by lane.

If the ball rarely reaches the wide lanes, width is undervalued. The fix would then be a general mechanic, such as how attractive a switch or wide pass is, and never a formation bonus.

## Suggested next step (first proposal, superseded by the probes above)
These are single-control experiments on mirrored PASSIVE games, as CLAUDE.md requires. They locate the cause; they are not tuning.
- **a.** 3-5-2 with the wing-back drop switched off (WBs keep their midfield anchor without the ball), against 4-4-2 and 4-3-3.
- **b.** The diamond with one striker moved to an AM slot, to separate "two strikers" from "central numbers".
- **c.** 4-3-3 with its wingers as wide midfielders (CM in the wide lanes, as 4-4-2 does), to see how much the winger role itself costs.

Each takes about 10 s per pairing at 1,000 pairs. The coefficients involved are `outletMinX`, `runnerLineOffset*`, `wingerInsidePull` and the D-085 local-edge weights. They would be changed only after the owner picks a reading.
