# Week 3 — Balance and skill-expression experiments

**Status:** signed off by the owner on 2026-10-28, with the open balance issues accepted as known (see the iteration 3 report). Superseded in part by [ITERATION_1_BALANCE_0.4.0.md](ITERATION_1_BALANCE_0.4.0.md) and [ITERATION_2_BALANCE_0.5.0.md](ITERATION_2_BALANCE_0.5.0.md) and [ITERATION_3_BALANCE_0.6.0.md](ITERATION_3_BALANCE_0.6.0.md) (latest: teleports, striker marking and squads fixed; strategic depth, striker dependence, 4-3-3 and bot skill evidence still open). Original status: awaiting project-owner review. **Engine** `0.3.0-zone-v0`, **balance** `balance-0.3.0-unvalidated` (config hash `abfbfaec4d7ce882…`). Date 2026-10-22.

This is exploratory evidence from bots, not human playtesting. Nothing here validates football realism or market interest.

## Bottom line

1. **The engine is internally sound.** Determinism, the information barrier and the invariants all pass in tests. Every batch row reproduces exactly from its seeds and config (checked by replaying a row through the CLI).
2. **Observing and adapting yields a measurable edge.** A bot that uses only public evidence (`COUNTER`) beats a static plan and random play, on both tuning seeds and holdout seeds with unseen squad/formation pairings. The confidence intervals exclude 0.5.
3. **There is genuine but partial counterplay.** Among 18 static plans, no single plan wins. The equilibrium mixes three plans that beat each other in a cycle, and the cycle comes from space (pass length against line height and pressing), not from counter tables.
4. **Two controls are degenerate.**
   - LOW posture is strictly dominated.
   - After-regain is solved: COUNTER always beats SECURE.

   Squads and formations are also measurably unequal. All of these are in the defects list and need owner decisions.

**Recommendation:** Week 3 gives *credible evidence for H1 and H2 in bots, with clear defects*. Fix D1 and D2 (or explicitly accept them) before Week 4 playtests, because human testers will quickly find "never LOW, always COUNTER".

## Method

- **Suites:** `./gradlew :lab:run --args="all --pairs 1000"` (from `backend/`). Outputs are in `reports/week3/balance-0.3.0/<suite>/summary.{md,json}`. Raw `games.csv` files are reproducible and git-ignored.
- **Pairing:** each seed is played twice with policies, squads and formations swapped between BLUE and RED. The **pair** is the independent unit. Intervals are normal-approximation 95% CIs over 1000 pairs (200 for the matrix).
- **Points share:** win 1, draw 0.5, loss 0. 0.5 means equal.
- **Holdout:** base seed 1,000,001 and the unseen pairing POSSESSION 4-2-3-1 vs COUNTER 4-4-2, each assignment both ways.
- **Bots** see only `PolicyContext`: the public view, their own orders, and public summaries, events and replays. A reflection test guarantees that no private type is reachable from it.

| Policy | Behaviour |
|---|---|
| PASSIVE | Keeps the default plan |
| RANDOM | Uniformly random legal plan every round, including formation and targeted order |
| REACTIVE | Reacts to the scoreline and its own last-round shots/chances (a cautious human) |
| COUNTER | Reads the opponent's line height, pressure, pass length, attacking lanes and main threat from the last two rounds, and answers with football reasoning; targets the slowest defender (public attributes) |

Policies never read hidden orders. COUNTER's perception thresholds sit at the midpoints of what each opponent setting looks like against a passive side (D-039).

## Results

### Engine health
| Check | Result |
|---|---|
| Side bias, mirrored matchups (BLUE points share) | 0.511, 0.472, 0.509, 0.505. One marginal (POSSESSION mirror, CI 0.445–0.498); no systematic direction across 16 matchups. Watch item. |
| Mirrored realism (200 matches) | 2.13 goals, 21.4 shots, chance quality 0.099/shot, 17.6 m shot distance, 83.5% pass completion, ~990 passes, 4.0 offsides |
| Determinism and reproducibility | Tests pass; a `games.csv` row replayed via `npm run match` gave an identical score and timeline |

### Skill expression (BALANCED 4-3-3 mirror, 1000 pairs; A's points share)
| A vs B | Tuning seeds | Holdout (avg of both assignments) | Reading |
|---|---|---|---|
| COUNTER vs PASSIVE | **0.611** [0.593, 0.630] | 0.613 (0.781 / 0.445) | Observing beats a static plan; replicates on holdout |
| COUNTER vs RANDOM | **0.580** [0.560, 0.600] | 0.628 (0.738 / 0.517) | Replicates |
| REACTIVE vs PASSIVE | 0.513 [0.496, 0.531] | 0.387 (0.479 / 0.294) | No robust edge |
| REACTIVE vs RANDOM | **0.688** [0.670, 0.707] | 0.633 | Replicates |
| COUNTER vs REACTIVE | **0.240** [0.224, 0.256] | 0.373 | COUNTER loses badly: see D1/D8 |
| RANDOM vs PASSIVE | 0.344 [0.324, 0.363] | 0.327 | Arbitrary switching is punished |

The policy results are **non-transitive** (COUNTER > PASSIVE ≈ REACTIVE > COUNTER). That's partly genuine counterplay and partly COUNTER walking into the LOW defect (D1).

### Is there a dominant plan? (payoff matrix, 18 static plans, 200 pairs per cell)
The approximate equilibrium, from fictitious play over points share, mixes three plans:

| Plan (build-up / posture / after-regain) | Weight |
|---|---:|
| DIRECT / HIGH / COUNTER | 67.7% |
| SHORT / HIGH / COUNTER | 17.9% |
| SHORT / MID / COUNTER | 14.5% |

They form a cycle:
- SHORT-HIGH-COUNTER beats DIRECT-HIGH-COUNTER (0.54).
- SHORT-MID-COUNTER beats SHORT-HIGH-COUNTER (0.67).
- DIRECT-HIGH-COUNTER beats SHORT-MID-COUNTER (0.54).

**Every LOW plan has a minimum of 0.00, and SECURE never appears.** Full matrix: `balance-0.3.0/matrix/summary.md`.

### Each control's observable consequence (TA-019; one control changed vs PASSIVE defaults)
| Control | Measured behaviour change (mean, all CIs tight) | Points share vs default |
|---|---|---|
| Build-up S / M / D | pass length 18.5 / 20.6 / 27.6 m | 0.39 / 0.50 / 0.71 |
| Posture L / M / H | defending line 16.6 / 27.4 / 34.8 m; block 33.8 / 45.5 / 52.4 m; shots against 23.9 / 10.7 / 7.5 | 0.05 / 0.50 / 0.58 |
| Focus L / C / R / B | left-lane share of attacking passes 0.46 / 0.20 / 0.14 / 0.24 | 0.41 / 0.51 / 0.41 / 0.50 |
| Width N / B / W | out-of-possession spread 13.4 / 15.5 / 17.7 m | 0.49 / 0.50 / 0.50 |
| After regain C / S | pass length 23.8 / 20.6 m; through balls 21.9 / 17.2 | 0.69 / 0.50 |
| Mark striker | defending line drops 27.4 → 23.7 m; shots against **rise** 10.7 → 13.0 (marker leaves shape) | 0.56 |
| Target CB | shots for 10.7 → 13.8; play shifts away from the left (0.24 → 0.19) | 0.55 |

### What changed from `balance-0.2.0` (TA-018)
The baseline is in `reports/week3/balance-0.2.0/`. Each fix is a PROPOSED decision (D-040 to D-049).

| Pathology in 0.2.0 | Evidence | Fix in 0.3.0 | Now |
|---|---|---|---|
| LOW = suicide | line 6 m from goal; 52 shots against; 0.000 points | Realistic line heights, box defending, shot blocking, compact low block | still dominated (D1) |
| HIGH and DIRECT nearly free | 0.71 / 0.75 | Sprint cost ×2; long passes less accurate | 0.58 / 0.71 |
| Focus drags the striker wide | 0.33 points; strikers took ~95% of shots | Strikers ignore focus; midfield support runs; wingers attack the box | 0.41; strikers still 89% (D6) |
| Too many offsides under DIRECT | 17 per game (REACTIVE mirror) | Timing jitter 2.5 m; DIRECT runners 1.2 m short of the line | 4.0 mirror, 8.7 REACTIVE mirror |
| Through balls into a goal-line block | 110 per game after an intermediate fix | Need ≥ 19 m behind the line | 33 per game |
| Instant counter-press | Losing side re-targeted with zero reaction time | 2 s transition reaction delay | — |

## Defects list (need owner decisions)

| # | Defect | Evidence | Diagnosis | Candidate fixes (none implemented) |
|---|---|---|---|---|
| D1 | **LOW posture strictly dominated** | 0.047 vs default; matrix min 0.00 for all 6 LOW plans | LOW wins the ball deep and cannot get out: 28 own-third losses per game vs 12 for MID (40 matches, balance-0.3.0). The model has no out-ball to a target forward, keeper distribution choice, clearance into touch or set pieces | Model target-forward hold-up and keeper distribution; let clearances go out of play (throw-in); limit how many attackers can counter-press |
| D2 | **After-regain solved (COUNTER ≫ SECURE)** | 0.686 vs default; SECURE has 0% equilibrium weight | SECURE only reweights the ball-carrier's choices; it never buys defensive security | Make the setting change shape: SECURE keeps rest-defence back during the regain window, COUNTER commits full-backs/midfielders forward and exposes them |
| D3 | Squads unequal (D-010 intends equal value) | POSSESSION > BALANCED (0.529), BALANCED > COUNTER (0.537), POSSESSION > COUNTER (0.560) | Pace matters only through movement, carry edge and through-ball races; passing/control feed every action | Rebalance attributes, or weight pace in transitions after D1/D2 |
| D4 | Formations unequal | 4-2-3-1 > 4-4-2 > 4-3-3 (0.53–0.56) | Unknown; likely central overloads | Investigate after D1/D2 (they interact) |
| D5 | Side focus is a pure cost vs default | LEFT/RIGHT 0.41 | Concentrating play wide lowers chance quality; no opponent weakness to exploit unless their width is narrow (not yet tested as an interaction) | Add focus × width to the matrix before changing anything |
| D6 | Strikers take 89% of shots | Mirrored snapshot | Midfielders rarely arrive in shooting zones; danger term favours the striker | Late-run role for CM/AM in the final third |
| D7 | Marginal side bias in one mirror | POSSESSION mirror BLUE 0.472 [0.445, 0.498] | Probably noise across 16 comparisons; BLUE always kicks off first | Randomise the first-half kickoff from the seed |
| D8 | COUNTER bot walks into D1 | COUNTER vs REACTIVE 0.240 | Its "drop deep against long-ball teams" heuristic picks LOW, which is broken | Re-test after D1; do **not** retune the bot to dodge an engine defect |

## Not done / caveats
- No human data (Week 4). Bot edges show the engine *can* reward observation; they don't show humans will find it fun or readable.
- Policy, squad and formation matchups use 1000 pairs; the matrix uses 200 pairs per cell (CI ≈ ±0.05). Fictitious-play weights are approximate.
- Coefficients were tuned for plausible match statistics and to remove obvious exploits, judged on mirrored PASSIVE games and single-control sweeps. They were never tuned on bot-vs-bot results. COUNTER's thresholds were set from passive observations only.
- The calibration targets are generic football ranges, not this game's data. Chance quality is still **not xG**.

## Reproduce
```bash
cd backend
./gradlew :lab:run --args="all --pairs 1000 --out reports/week3/balance-0.3.0"      # ~4 min here (parallel)
./gradlew :lab:run --args="matrix --pairs 200 --out reports/week3/balance-0.3.0"    # ~2.5 min
# replay any games.csv row as a full trace:
npm run match -- --seed <fixtureSeed> --blue-squad <squadBlue> --red-squad <squadRed> \
  --blue-formation <formationBlue> --red-formation <formationRed> --blue-policy <policyBlue> \
  --red-policy <policyRed> --blue-policy-seed <policySeedBlue> --red-policy-seed <policySeedRed>
```
