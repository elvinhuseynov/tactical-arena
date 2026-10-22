# Week 3, iteration 3: `balance-0.6.0`

**Status:** awaiting project-owner review. **Engine** `0.6.0-zone-v0`, **balance** `balance-0.6.0-unvalidated`. Date 2026-10-22.
**Scope (owner decision):** fix the bugs and everything listed as wrong after 0.5.0, still with no UI.
- Owner choices: fix *all* teleports; formation anchors for 4-4-2 and 4-2-3-1 may be tuned, 4-3-3 stays the port reference.
- Method: paired side-swapped seeds, 1000 pairs per matchup, 200 per matrix cell. Results in `reports/week3/balance-0.6.0/`.

## Bottom line

**Fixed**
- **All teleports are gone** (bug). Restart takers walk to the spot, sides walk back after goals, and loose balls are collected within physical reach. A new invariant test checks every replay frame. I proved it catches the old bug: it fails on the 0.5.0 engine (a player "moved" 39 m in one keyframe).
- **Marking the striker is no longer dominant:** 0.77 → **0.51**. It still cuts the marked striker's chance quality by ~27% over full matches; the cost is the marker leaving his zone.
- **Squads are balanced again:** all three CIs include 0.5. **Side bias** is clean.
- **Calibration:** offsides 2.2 → 3.0 per match; goals 2.84.

**Not fixed, or worse**
- **Strategic depth (C2):** DIRECT-MID-COUNTER is still weakly dominant (minimum 0.50 against all 18 plans). The open-play aerial duels did cut DIRECT's single-control edge (0.76 → 0.59 while tuning). But DIRECT (0.59) and COUNTER-after-regain (0.62) each keep a modest edge, and the edges **stack**.
- **Skill evidence (C3): worse.**
  - COUNTER beats PASSIVE on tuning seeds (0.559) but not on holdout (0.464 / 0.537, average 0.50), and not RANDOM (0.511).
  - REACTIVE now dominates (0.69 vs PASSIVE, 0.72 vs RANDOM, COUNTER 0.14 against it), because its late-game and few-shots rules switch to exactly the stacked DIRECT + HIGH + COUNTER plan.
- **Striker dependence (D6):** strikers still take 73.6% of shots. Far-post runs, edge-of-box arrivals and centre-back line tracking cut his final-third receptions (65 → 46 per game), not his share of shots.
- **Formations:** 4-4-2 vs 4-2-3-1 improved (0.579 → 0.534), but **4-3-3 loses to both (0.373)**. It concedes like the others yet creates ~30% fewer shots: one central attacker, while central attackers produce nearly all chances (D6).
- **Single-control outliers:** TARGET_CB 0.667 (new, above the 0.65 guardrail) and LOW 0.361 (just inside it; it was 0.40 in 0.5.0).
- **Realism regressions:**

  | Metric | 0.5.0 | 0.6.0 | Real football (rough) |
  |---|---|---|---|
  | Goals from own-third turnovers | 23.9% | 33.9% | 20–30% |
  | Penalties per match | — | 0.11 | 0.25–0.35 |
  | Pass completion | — | 88% | 78–85% |
  | Chance quality per shot | — | 0.119 | ≈ 0.10 |

## Results (1000 pairs unless noted)

### Single control vs PASSIVE defaults (points share)
| Control | 0.5.0 | **0.6.0** |
|---|---|---|
| Build-up S / M / D | 0.56 / 0.50 / 0.55 | 0.59 / 0.50 / 0.59 |
| Posture L / M / H | 0.40 / 0.50 / 0.44 | 0.36 / 0.50 / 0.52 |
| Focus L / C / R | 0.43 / 0.56 / 0.45 | 0.46 / 0.56 / 0.45 |
| Width N / W | 0.57 / 0.44 | 0.51 / 0.42 |
| After regain COUNTER | 0.54 | 0.62 |
| Mark striker / Target CB | **0.77** / 0.54 | **0.51** / **0.67** |

### Bots (A's points share)
| A vs B | Tuning | Holdout |
|---|---|---|
| COUNTER vs PASSIVE | 0.559 [0.541, 0.578] | 0.464 / 0.537 |
| COUNTER vs RANDOM | 0.511 [0.491, 0.531] | 0.419 / 0.517 |
| COUNTER vs REACTIVE | 0.138 | 0.206 / 0.306 |
| REACTIVE vs PASSIVE | 0.688 | 0.427 / 0.547 |

### Realism (900 mirrored matches)
| Metric | Value | Real (rough) |
|---|---|---|
| Goals / shots | 2.84 / 23.8 | 2.5–2.9 / 22–28 |
| Corners / fouls / penalties | 8.6 / 27.5 / 0.11 | 9–11 / 20–25 / 0.25–0.35 |
| Offsides | 2.99 | 3–5 |
| Set-piece share of goals | 33.2% | 25–35% |
| Strikers' share of shots | 73.6% | ≈ 30–40% |

## What was done (PROPOSED, DECISIONS.md D-064 to D-073)
- **D-064, no fabricated movement:**
  - restarts are walked and emitted when taken;
  - kickoff walk after goals;
  - goal kicks taken where the keeper stands;
  - loose balls collected within 2 s of top speed;
  - a keyframe at every restart;
  - the no-teleport invariant test.
- **D-065 to D-067, striker dependence:**
  - far-post run and edge-of-box arrival;
  - centre-back line tracking;
  - outlet balls aimed at free forwards.
- **D-068:** 4-4-2 wide players are wide midfielders.
- **D-069:** open-play aerial duels for long and switch passes.
- **D-070:** tightly marked strikers drift wide and drag the marker.
- **D-071:** COUNTER bot with hysteresis (both recent rounds must agree), a late scoreline override, and re-derived thresholds.
- **D-072, balancing method:** a coordinate-descent search over documented coefficients. The objective is single-control parity vs default plus goals and completion bounds. Squads, formations, matrices, bots and holdout were held out.
- **D-073:** squad modifiers re-balanced.
- **Small bugs:** the realism suite header; corners and fouls added to the CLI round line; set-piece crosses carry full pass evidence (iteration 2).

## What I learned (why the remaining problems resist tuning)
1. **Single-control parity is not enough.** Tuning each control to within ~0.4–0.6 against the default left DIRECT and COUNTER-after-regain at ~0.6 each, and together they form a weakly dominant plan. The objective must include *combinations* (or matrix cells), not only single controls.
2. **Striker dependence is structural.** Strikers stand on the line centrally and the choice model values receivers by their own scoring chance, so the ball and the shots funnel to them. This in turn drives the 4-3-3 weakness and part of the stacking.
3. **Some realism targets fight balance.** More penalties concentrate against LOW (it defends in its own box most), and higher scoring spreads every edge.
4. **The COUNTER bot's football heuristics are not enough** once the strongest plan is a fixed stack. A bot that simply plays the stack (REACTIVE, by accident) beats one that reads the opponent.

## Proposed next steps (owner decision)
1. **Combination-aware balancing:** add matrix cells (e.g. DIRECT-MID-COUNTER vs its closest challengers) to the search objective, and look for a mechanic that specifically counters direct counter-attacking, such as rest-defence or recovery runs against long balls in transition.
2. **Structural D6 fix:** change how the choice model values a receiver (team chance from that position, not the receiver's personal finishing) and how many attackers occupy the box. Then re-check formations and striker share.
3. **Or trim for playtests:** freeze the controls whose balance is acceptable and let human testers tell us whether the remaining edges are even noticeable.
4. **Housekeeping:** the coefficient-search harness (`Tune` / `Optimize`) lives in the session scratchpad. If you want D-072 reproducible from the repo, I'd add it to `backend/lab`.
