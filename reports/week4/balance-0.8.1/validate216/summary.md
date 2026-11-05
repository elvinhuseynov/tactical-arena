# Suite `validate216`

engine `0.8.0-zone-v0`, balance `balance-0.8.1-unvalidated`, config hash `fad7f4723b2b8efa`, 10 pairs per matchup, base seed 1.

Fresh seeds: screen base 2000001, confirmation base 3000001 (never used for tuning or earlier reports). All 216 × 216 pairings of the 216 plans screened on 10 pairs (Balanced squads, 4-3-3); every plan's 2 best screened answers re-tested on 400 pairs (10 for plans still without one). An answer takes ≥ 0.55, holding the plan to ≤ 0.45. Fixed plans, never bots.

## Summary

- Plans with a confirmed answer: **208 of 216**.
- Plans without one: `M-M-LN-C` (best answer `M-M-RN-C` 0.513 [0.484, 0.542]), `M-M-RN-C` (best answer `D-M-RN-C` 0.532 [0.502, 0.562]), `M-M-RB-C` (best answer `M-M-CN-C` 0.540 [0.508, 0.572]), `D-M-LN-C` (best answer `M-M-RN-C` 0.542 [0.509, 0.575]), `D-M-CN-C` (best answer `D-M-RN-C` 0.548 [0.517, 0.578]), `D-M-RN-C` (best answer `M-M-LN-C` 0.493 [0.462, 0.523]), `D-M-BN-C` (best answer `M-M-LN-C` 0.494 [0.461, 0.528]), `D-M-BB-C` (best answer `M-M-CN-C` 0.521 [0.489, 0.552])
- Screened equilibrium over all 216 plans: 11 plans at ≥ 1%, largest 25%. On 10-pair cells this is indicative only.

## Equilibrium weight by order

| Order | Weight by value |
|---|---|
| Build-up | SHORT 5%, MIXED 43%, DIRECT 52% |
| Block | LOW 0%, MID 100%, HIGH 0% |
| Attack focus | LEFT 13%, CENTER 6%, RIGHT 52%, BALANCED 30% |
| Defensive width | NARROW 63%, BALANCED 37%, WIDE 0% |
| After regain | COUNTER 100%, SECURE 0% |

## Equilibrium plans (screen)

| Plan | Weight | Screened mean | Best confirmed answer | Its share |
|---|---:|---:|---|---|
| `M-M-RN-C` | 25% | 0.677 | `D-M-RN-C` | 0.532 [0.502, 0.562] |
| `D-M-BB-C` | 13% | 0.679 | `M-M-CN-C` | 0.521 [0.489, 0.552] |
| `D-M-BN-C` | 11% | 0.724 | `M-M-LN-C` | 0.494 [0.461, 0.528] |
| `D-M-LN-C` | 11% | 0.700 | `M-M-RN-C` | 0.542 [0.509, 0.575] |
| `D-M-RN-C` | 11% | 0.709 | `M-M-LN-C` | 0.493 [0.462, 0.523] |
| `M-M-RB-C` | 10% | 0.612 | `M-M-CN-C` | 0.540 [0.508, 0.572] |
| `M-M-BB-C` | 6% | 0.618 | `D-M-CN-C` | 0.630 [0.601, 0.659] |
| `D-M-RB-C` | 6% | 0.664 | `D-M-CN-C` | 0.563 [0.531, 0.595] |
| `S-M-CN-C` | 5% | 0.596 | `M-H-BN-C` | 0.551 [0.521, 0.580] |
| `M-M-LN-C` | 2% | 0.658 | `M-M-RN-C` | 0.513 [0.484, 0.542] |
| `D-M-CB-C` | 1% | 0.650 | `D-M-CN-C` | 0.591 [0.560, 0.622] |

## Hardest plans to answer (lowest best-answer share, Balanced 4-3-3)

| Plan | Best confirmed answer | Its share | Screened mean |
|---|---|---|---:|
| `D-M-RN-C` | `M-M-LN-C` | 0.493 [0.462, 0.523] | 0.709 |
| `D-M-BN-C` | `M-M-LN-C` | 0.494 [0.461, 0.528] | 0.724 |
| `M-M-LN-C` | `M-M-RN-C` | 0.513 [0.484, 0.542] | 0.658 |
| `D-M-BB-C` | `M-M-CN-C` | 0.521 [0.489, 0.552] | 0.679 |
| `M-M-RN-C` | `D-M-RN-C` | 0.532 [0.502, 0.562] | 0.677 |
| `M-M-RB-C` | `M-M-CN-C` | 0.540 [0.508, 0.572] | 0.612 |
| `D-M-LN-C` | `M-M-RN-C` | 0.542 [0.509, 0.575] | 0.700 |
| `D-M-CN-C` | `D-M-RN-C` | 0.548 [0.517, 0.578] | 0.692 |
| `S-M-CN-C` | `M-H-BN-C` | 0.551 [0.521, 0.580] | 0.596 |
| `M-M-BN-C` | `D-M-BN-C` | 0.551 [0.521, 0.581] | 0.651 |
| `S-M-RB-C` | `M-H-BN-C` | 0.552 [0.521, 0.583] | 0.536 |
| `S-M-RN-C` | `D-H-BW-C` | 0.561 [0.530, 0.591] | 0.580 |
| `D-M-RB-C` | `D-M-CN-C` | 0.563 [0.531, 0.595] | 0.664 |
| `M-M-CN-C` | `M-M-RN-C` | 0.564 [0.534, 0.594] | 0.627 |
| `S-M-BN-C` | `M-M-RN-C` | 0.571 [0.540, 0.601] | 0.607 |

## Other squads and formations

The hardest and equilibrium plans above, re-checked: all 215 challengers screened on 20 pairs, the best 3 re-tested on 400 pairs.

### Possession squads, 4-3-3

| Plan | Best confirmed answer | Its share | Has an answer |
|---|---|---|---|
| `D-M-RN-C` | `D-M-CN-S` | 0.434 [0.403, 0.464] | **no** |
| `D-M-BN-C` | `D-M-RB-C` | 0.480 [0.447, 0.513] | **no** |
| `M-M-LN-C` | `D-M-RN-C` | 0.549 [0.518, 0.580] | **no** |
| `D-M-BB-C` | `D-M-CN-C` | 0.548 [0.517, 0.579] | **no** |
| `M-M-RN-C` | `D-M-RN-C` | 0.556 [0.525, 0.588] | yes |
| `M-M-RB-C` | `D-M-BN-C` | 0.572 [0.541, 0.602] | yes |
| `D-M-LN-C` | `D-M-RN-C` | 0.547 [0.516, 0.578] | **no** |

### Counter squads, 4-4-2

| Plan | Best confirmed answer | Its share | Has an answer |
|---|---|---|---|
| `D-M-RN-C` | `S-M-BN-C` | 0.583 [0.551, 0.614] | yes |
| `D-M-BN-C` | `S-M-CN-C` | 0.552 [0.519, 0.585] | yes |
| `M-M-LN-C` | `S-M-BN-C` | 0.619 [0.590, 0.648] | yes |
| `D-M-BB-C` | `D-M-RN-C` | 0.508 [0.476, 0.540] | **no** |
| `M-M-RN-C` | `S-M-BN-C` | 0.584 [0.555, 0.613] | yes |
| `M-M-RB-C` | `M-M-BN-C` | 0.653 [0.623, 0.684] | yes |
| `D-M-LN-C` | `S-M-CN-C` | 0.552 [0.523, 0.581] | yes |

### Possession 4-2-3-1 (plan) vs Counter 4-4-2 (answers)

| Plan | Best confirmed answer | Its share | Has an answer |
|---|---|---|---|
| `D-M-RN-C` | `D-H-BB-C` | 0.441 [0.410, 0.473] | **no** |
| `D-M-BN-C` | `D-M-CB-C` | 0.439 [0.406, 0.471] | **no** |
| `M-M-LN-C` | `D-M-BN-C` | 0.494 [0.460, 0.528] | **no** |
| `D-M-BB-C` | `D-M-LN-C` | 0.533 [0.501, 0.565] | **no** |
| `M-M-RN-C` | `M-M-BN-C` | 0.440 [0.410, 0.470] | **no** |
| `M-M-RB-C` | `D-M-BN-C` | 0.531 [0.500, 0.562] | **no** |
| `D-M-LN-C` | `D-H-BN-C` | 0.473 [0.443, 0.504] | **no** |

### Counter 4-4-2 (plan) vs Possession 4-2-3-1 (answers)

| Plan | Best confirmed answer | Its share | Has an answer |
|---|---|---|---|
| `D-M-RN-C` | `D-L-CN-S` | 0.589 [0.558, 0.619] | yes |
| `D-M-BN-C` | `D-M-RN-C` | 0.597 [0.567, 0.627] | yes |
| `M-M-LN-C` | `D-M-RN-C` | 0.679 [0.649, 0.710] | yes |
| `D-M-BB-C` | `D-L-CN-S` | 0.588 [0.556, 0.619] | yes |
| `M-M-RN-C` | `D-L-CN-S` | 0.671 [0.645, 0.698] | yes |
| `M-M-RB-C` | `D-L-CN-S` | 0.711 [0.685, 0.738] | yes |
| `D-M-LN-C` | `D-L-RN-S` | 0.599 [0.571, 0.628] | yes |

## Single controls and realism (confirmation seeds)

- Single controls vs PASSIVE defaults (1000 pairs): 0.335 – 0.658 (limit 0.35–0.65).
  - buildUp=SHORT 0.577
  - buildUp=DIRECT 0.624
  - defensivePosture=LOW 0.535
  - defensivePosture=HIGH 0.339 **out of range**
  - attackFocus=LEFT 0.493
  - attackFocus=CENTER 0.597
  - attackFocus=RIGHT 0.487
  - defensiveWidth=NARROW 0.561
  - defensiveWidth=WIDE 0.335 **out of range**
  - afterRegain=COUNTER 0.658 **out of range**
  - targetedOrder=MARK_STRIKER 0.602
  - targetedOrder=TARGET_CB 0.582
- Realism (300 mirrored matches): goals 2.66 (2.5–2.9), shots 25.0 (22–28), pass completion 84.6% (78–85%).

Run time 4672 s.
