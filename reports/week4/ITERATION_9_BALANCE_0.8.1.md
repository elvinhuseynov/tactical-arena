# Week 4, iteration 9: `balance-0.8.1` candidate, gate FAILED

**Engine** `0.8.0-zone-v0`, **balance** `balance-0.8.1-unvalidated`, config hash `fad7f4723b2b8efa`. Date 2026-11-05.

**What the candidate is.**
- "P3 alone" (D-096, balance-0.8.0) plus the delivery lookahead at 0.5 (D-097).
- The owner's latest decision: "Gate + validation on 0.8.1 now". The lookahead stays at its first value.

**Where the results are.** `reports/week4/balance-0.8.1/gate/` and `reports/week4/balance-0.8.1/validate216/`.

**What this evidence is.** Fixed plans and PASSIVE bots, no human playtesting.

## Bottom line
- **The D-084 gate fails.** So there is no sign-off, and the version keeps `-unvalidated`.
- **Realism passes:**
  - goals 2.68;
  - shots 25.3;
  - pass completion 84.6%, at the top of its range.
- **On fresh seeds, 208 of 216 plans have a confirmed answer.** An answer means holding the plan to ≤ 0.45.
  - The 8 plans without one all combine a MID block with COUNTER.
- **The binding constraint is two orders that are close to useless, plus one that is still strong.**
  - Useless: a WIDE defensive block (0.335–0.340 as a single control) and a HIGH press (0.339–0.349). Nobody should pick either, and the equilibrium gives both 0%.
  - Still strong: COUNTER (0.634 on tuning seeds, 0.658 on fresh seeds).
- **The plan matrix still collapses onto one plan:**
  - `D-M-BB-C`, DIRECT build-up, MID block, BALANCED focus and width, COUNTER, as in every matrix since 0.6.0;
  - its worst matchup is 0.511 on tuning seeds and 0.490 on holdout seeds. The limit is ≤ 0.45.

## Gate (`npm run lab -- gate --pairs 200 --out reports/week4/balance-0.8.1`, 845 s, exit 1)

| Check | 0.7.0 candidate (iteration 8) | 0.8.1 candidate | Pass |
|---|---|---|---|
| Plan matrix, tuning seeds | 0.560 (D-M-BB-C); 1 plan at 100% | 0.511 (D-M-BB-C); 1 plan at 100% | no |
| Plan matrix, holdout seeds | 0.559 (D-M-BB-C); 1 plan at 100% | 0.490 (D-M-BB-C); 3 plans, largest 80.2% | no |
| Focus matrix, tuning seeds | 0.491 (M-M-RN-S); 3 plans, largest 66.7% | 0.514 (M-M-RN-S); 1 plan at 100% | no |
| Focus matrix, holdout seeds | 0.500 (M-M-LN-S); 1 plan at 100% | 0.516 (M-M-RN-S); 1 plan at 100% | no |
| Single controls within 0.35–0.65 | 0.355 – 0.711 | 0.340 – 0.638 | no |
| Goals 2.5–2.9 | 2.90 | 2.68 | yes |
| Shots 22–28 | 28.4 | 25.3 | yes |
| Pass completion 78–85% | 82.5% | 84.6% | yes |

**Limits for the matrix checks:**
- the best plan's worst matchup ≤ 0.45;
- an equilibrium of at least 3 plans;
- no plan above 50%.

**Single controls vs PASSIVE defaults** (1000 pairs). The tuning seeds come from the gate; the fresh seeds are validate216's confirmation seeds.

| Control | 0.7.0 | 0.8.1 tuning | 0.8.1 fresh |
|---|---:|---:|---:|
| buildUp=SHORT | 0.633 | 0.581 | 0.577 |
| buildUp=DIRECT | 0.584 | 0.638 | 0.624 |
| defensivePosture=LOW | 0.504 | 0.521 | 0.535 |
| defensivePosture=HIGH | 0.355 | **0.349** | **0.339** |
| attackFocus=LEFT | 0.514 | 0.511 | 0.493 |
| attackFocus=CENTER | 0.581 | 0.596 | 0.597 |
| attackFocus=RIGHT | 0.505 | 0.503 | 0.487 |
| defensiveWidth=NARROW | 0.516 | 0.550 | 0.561 |
| defensiveWidth=WIDE | 0.394 | **0.340** | **0.335** |
| afterRegain=COUNTER | **0.711** | 0.634 | **0.658** |
| targetedOrder=MARK_STRIKER | 0.539 | 0.582 | 0.602 |
| targetedOrder=TARGET_CB | 0.577 | 0.580 | 0.582 |

**What changed since 0.7.0:**
- COUNTER fell from 0.711 to 0.634/0.658, thanks to the P3 regain orders.
- The worst matchup of the dominant plan improved from 0.56 to 0.49–0.51.
- Goals and shots came back into range.
- But the out-of-range controls moved to the other end. WIDE got weaker (0.394 → 0.34) and HIGH stayed at the floor.

## Fresh-seed validation (`npm run lab -- validate216 --pairs 10 --confirm-pairs 400 --out reports/week4/balance-0.8.1`, 4,672 s, exit 0)

**Method.**
- All 216 × 216 plan pairings are screened on 10 pairs (Balanced squads, 4-3-3), screen seeds from 2,000,001.
- Each plan's 2 best screened answers are then re-tested on 400 pairs, confirmation seeds from 3,000,001.
- None of these seeds were used for tuning or for any earlier report.

**Result: 208 of 216 plans have a confirmed answer.**

These 8 have none (best answer share, 95% CI):

| Plan | Best answer | Share |
|---|---|---|
| `D-M-RN-C` | `M-M-LN-C` | 0.493 [0.462, 0.523] |
| `D-M-BN-C` | `M-M-LN-C` | 0.494 [0.461, 0.528] |
| `M-M-LN-C` | `M-M-RN-C` | 0.513 [0.484, 0.542] |
| `D-M-BB-C` | `M-M-CN-C` | 0.521 [0.489, 0.552] |
| `M-M-RN-C` | `D-M-RN-C` | 0.532 [0.502, 0.562] |
| `M-M-RB-C` | `M-M-CN-C` | 0.540 [0.508, 0.572] |
| `D-M-LN-C` | `M-M-RN-C` | 0.542 [0.509, 0.575] |
| `D-M-CN-C` | `D-M-RN-C` | 0.548 [0.517, 0.578] |

**All 8 share a pattern:**
- MIXED or DIRECT build-up;
- a MID block;
- NARROW or BALANCED width;
- COUNTER.

Their best answers come from the same family, so the top of the game is one cluster of near-identical plans, not a rock-paper-scissors cycle.

**Screened equilibrium over all 216 plans.** It is indicative only, on 10-pair cells: 11 plans at ≥ 1%, the largest 25%.

| Order | Equilibrium weight |
|---|---|
| Build-up | SHORT 5%, MIXED 43%, DIRECT 52% |
| Block | LOW 0%, **MID 100%**, HIGH 0% |
| Attack focus | LEFT 13%, CENTER 6%, RIGHT 52%, BALANCED 30% |
| Defensive width | NARROW 63%, BALANCED 37%, **WIDE 0%** |
| After regain | **COUNTER 100%**, SECURE 0% |

**Other squads and formations.** The hardest and equilibrium plans were re-checked against all 215 challengers (20-pair screen, best 3 on 400 pairs).

| Squads and shapes | Plans without an answer |
|---|---|
| Possession squads, 4-3-3 | 5 of 7 (best: `D-M-RN-C` held to 0.434 by `D-M-CN-S`) |
| Counter squads, 4-4-2 | 1 of 7 (`D-M-BB-C`, 0.508) |
| Possession 4-2-3-1 plans, Counter 4-4-2 answers | 7 of 7: no 4-4-2 plan holds a 4-2-3-1 plan to 0.45 |
| Counter 4-4-2 plans, Possession 4-2-3-1 answers | 0 of 7: every 4-4-2 plan has a 4-2-3-1 answer |

The last two rows mix squad and formation, so they show a gap between these two set-ups, not a flaw in any single order.

**Realism on the fresh seeds** (300 mirrored matches): goals 2.66, shots 25.0, completion 84.6%, all in range.

## Reading (hypotheses, not proven)

The gate and the lane measurement point the same way.
- In open play, width produces almost no chances: 86% of shots come from the centre (`LANES_0.8.0.md`).
- So a NARROW or MID block that crowds the middle concedes nothing extra out wide.
- A WIDE block or a HIGH press spreads defenders away from the only productive route and pays for it.
- With the opponent packed centrally, the best way to attack is to go fast and early: DIRECT and COUNTER, before the block sets.

On this reading, WIDE, HIGH and COUNTER are three symptoms of one gap: there is no value in reaching the wing near the box. Three things suggest it:
- the delivery lookahead (D-097) at 0.5 barely moved crosses (3.55 → 3.62 a game), because the ball seldom gets there;
- the equilibrium gives a WIDE block 0%;
- the equilibrium gives NARROW 63%.

This would need checking before any change. A cheap check is the lanes suite restricted to the WIDE and HIGH controls: does a WIDE block concede fewer central chances and nothing else?

## Next design question: reaching the wing (P4, value of position)

The lookahead values a pass only to someone already in a crossing spot, about 3 times a game. The missing piece is valuing a reception further back by what it can lead to after a carry or a further pass. That is the P4 value-of-position grid in `MATCH_ENGINE_ARCHITECTURE_REVIEW.md` §4.

The owner has to decide between these:

1. **P4 value grid (recommended to explore first).**
   - What it is: a per-zone value (lane × band, own frame), derived from the engine's own models, not tuned on results. For example, the expected best delivery or shot reachable from a zone within one action.
   - How it is used: it replaces the plain shot quality in the danger term of pass and carry options. It changes choice only, and a weight of 0 reproduces 0.8.1.
   - What happens first: it would be entered in DECISIONS as PROPOSED, measured with `lanes` and `formations`, then gated.
2. **Sign off with known issues.** As Weeks 1–3 did, the owner can accept 0.8.1 with DIRECT + MID + COUNTER dominance, WIDE ≈ 0.34 and HIGH ≈ 0.34 recorded as known balance issues. Only the owner can relax the blocking gate.
3. **Option B or C from `LANES_0.8.0.md`:**
   - crowding costs success;
   - deliveries can start earlier.

   Both are smaller levers. B also moves pass completion, which is already at 84.6% against a limit of 85%.

## Tests and checks
- `npm run lab -- gate --pairs 200 --out reports/week4/balance-0.8.1`: FAIL (exit 1), 14 min 6 s wall time.
- `npm run lab -- validate216 --pairs 10 --confirm-pairs 400 --out reports/week4/balance-0.8.1`: completed (exit 0), 77 min 53 s wall time.
- Builds and tests: see the commit for this iteration. They are run just before it and reported in chat.
