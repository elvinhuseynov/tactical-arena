# Match engine architecture review: football intelligence

**Status:** investigation only. No engine change is proposed for merge until the owner approves an architecture direction.
**Date:** 2026-10-30.
**Evidence:**
- D-084 and D-085 lab runs: `reports/week4/INVESTIGATION_COUNTER_0.7.0.md`, `reports/week4/balance-0.7.1/d085/`;
- the controlled test `LocalOverloadTest`;
- the code as it stands in the working tree.

**State of the working tree.** The D-085 mechanics (facing-aware pressure, local overload, Secure escape) exist uncommitted as candidate `balance-0.7.1-unvalidated`. With their switches off, the engine reproduces 0.7.0 exactly; this was checked on 2,400 traced matches. References below are to that tree; D-085 code is marked as such.

Code paths are relative to `backend/engine/src/main/java/com/tacticalarena/engine/`.

---

## 1. Current architecture in one page

Each round simulates 540 s as a loop of **steps**. A step is one decision by the player on the ball, then time advances.

1. `Sim` asks `Options.generate(sim, holder)` (`sim/Options.java:21`) for every feasible action:
   - a pass to each teammate;
   - through balls to runners;
   - crosses and cut-backs;
   - carry forward or carry back;
   - a shot;
   - a clearance, or a clearance into touch.
2. Each option gets a **success probability** from `Models` and a **utility** from `Options.utility` (`sim/Options.java:72`).
3. `Sim` picks one by **softmax over utilities**, at temperature `Choice.temperature` = 0.55 (`sim/Sim.java:325`, `:341`). It then resolves it with one RNG roll against the option's own success probability.
4. Time advances by a fixed duration per action kind (`Sim.duration`, `Timing`, 3–5 s). During that time every other player moves toward a **target** set by `Positioning.assignTargets` (`sim/Positioning.java:36`):
   - formation slot;
   - posture shift and compactness;
   - ball-follow;
   - order-specific offsets;
   - press roles;
   - marking;
   - spacing.
5. Possession changes go through `Sim.changePossession` (`sim/Sim.java:782`), which stamps `lastRegain`. That opens the 12 s regain window, which COUNTER and SECURE read.

**What this means for football intelligence:**
- **Only the ball-carrier decides.** Off-ball behaviour is a deterministic target function, not a choice. No player looks for space, times a run, or chooses to recover; they slide toward a formula.
- **Every outfielder uses the same utility function and temperature.** Ability enters only through the success probabilities.
- **The ball-carrier is omniscient and myopic.** He sees every option's true success probability, and values only the next action: no look-ahead, no perception error.

---

## 2. Answers to the seven questions

### Q1. How do players choose between passing, carrying, shooting and other actions?

Utility per option (`Options.utility`, `sim/Options.java:72-101`):

```
u = progress                       0.5 per 10 m gained toward goal (× 1.43 for COUNTER in its window)
  + safety                         1.4 × ln(success)               (× 1.2 for SECURE in its window)
  + danger                         2.0 × chance quality at the destination (0 unless within 30 m of goal and past 73.5 m)
  − lossCost                       3.0 × (1 − success) × closeness of the likely loss point to own goal (within 36.75 m)
  − length preference              0.8 per 10 m away from 10 / 16 / 28 m (SHORT / MIXED / DIRECT), passes only
  + focus lane                     +0.4 if the destination is in the attack-focus lane
  + kind-specific biases           shot: −1.2 + 8 × chance quality; cross: +1.8; clearance: −1 + pressure; target CB: +0.35
```

Success comes from `Models`:

| Model | Location | Inputs |
|---|---|---|
| `pass` | `sim/Models.java:29` | Passer's passing skill, his pressure, length, lane openness, receiver's ball control, receiver's pressure; plus the D-085 local edge |
| `throughBall` | `:41` | As above, with the race margin to the nearest defender |
| `carry` | `:52` | Ball control, pace gap to the nearest defender (within 10 m), pressure; plus the local edge |
| `chanceQuality` | `:67` | Distance, angle, pressure, blockers, finishing, keeper |

**Factors that matter:** distance gained, risk of failure, risk location, shot value near goal, preferred pass length, lane, pressure.

**Factors that don't:**
- what happens *after* the action: the next pass, the space the receiver will have, or the counter-attack conceded;
- how many teammates are behind the ball;
- whether the opponent is organised.

### Q2. How do the orders act? Rigid instructions or preferences?

| Order | Positioning (`sim/Positioning.java`) | Decisions (`sim/Options.java`) | Nature |
|---|---|---|---|
| Build-up SHORT / MIXED / DIRECT | Runners hold 9.5 / 4.2 / 1.3 m short of the opponent line (`:236`) | Preferred pass length 10 / 16 / 28 m, −0.8 per 10 m off it | Positional is **rigid**; choice is a **soft preference** |
| Block LOW / MID / HIGH | Block shifted −9.4 / 0 / +9.4 m, compactness, ball-follow (`:222-227`, `:324`). Pressers by half: 1-0 / 2-1 / 2-2, at least 3 in the own third (`assignDefensiveDuties`, `:355-365`) | None | **Rigid**: fixed numbers of pressers whatever the score, fatigue or opponent shape |
| Focus / width | Lateral shifts and spread | +0.4 for receivers in the focus lane | Mostly rigid shape, small soft preference |
| COUNTER | For 12 s after a regain, while in possession: full-backs, CM and DM targets +25 m (`:303`) | Progress × 1.43 (`:77`) | **Timer-driven and unconditional.** The team commits even when the ball was won deep, outnumbered, or with no runner free |
| SECURE | For 12 s: back line capped at 31.5 m, CM/DM at 47 m from own goal (`:305-308`) | Safety × 1.2; D-085 candidate adds an "escape pressure" term | **Timer-driven and unconditional.** It holds back even when the opponent is wide open |

**Conclusion.** Orders are implemented as a blend of **hard positional rules** and **fixed utility multipliers on a 12 s timer**. None of them reads the situation. Managers choose a behaviour script, not an intention that players interpret.

### Q3. Does the engine recognise passing lanes, free players, numerical superiority, defensive coverage and dangerous spaces?

| Concept | Recognised? | Where | Limitation |
|---|---|---|---|
| Passing lanes | Partly | `Sim.laneOpenness` (`sim/Sim.java:236`): closest opponent to the pass segment ÷ `laneOpenMeters` | One nearest defender only; ignores whether he can reach the line in time (no interception timing) |
| Free players | Implicitly | Receiver pressure (`Sim.pressureOn`) | "Free" means nobody within 8 m. Being free *between the lines* or *on the blind side* isn't valued |
| Numerical superiority | **Not before D-085** | D-085 `Sim.localEdge` (`:197`) | Candidate only; counts players within 15 m, not structure (e.g. 2v1 on the flank) |
| Defensive coverage | **No**, except `shotBlockers` (`:251`) | D-085 `Sim.facing` (`:177`) makes beaten defenders count less | No notion of cover behind the presser, rest defence or a covering line |
| Dangerous spaces | Only within shooting range | `danger` = `chanceQualityFor` (`:244`), 0 beyond 30 m or short of 73.5 m from own goal | No value for reaching the half-space, the space behind a high line, or a 3v2 in midfield. Everything short of shooting range is worth only linear metres |

**Controlled test:** `LocalOverloadTest`, written to expect football behaviour, failed on the 0.7.0 engine with exactly equal numbers.

| Situation compared | 0.7.0 engine |
|---|---|
| Beaten defender vs goal-side defender, same distance | Same pressure, 0.732 |
| Slow vs fast chaser | Both keep 100% of their pressure |
| Pass with two supporting teammates vs alone | Same success, 0.825 |
| Pass with two covering defenders vs open | Same success, 0.825 |

It passes with D-085 on.

### Q4. Can players evaluate the consequences of losing possession in different areas?

**Only by location, linearly.**
- **The term:** `lossCost × (1 − success) × clamp((3500 − lossRelX) / 3500)` (`sim/Options.java:83`). It is 0 beyond 36.75 m from the player's own goal.
- **What it ignores:**
  - how many teammates are goal-side of the loss point (exposure);
  - the opponent's likely next action;
  - whether the team has just committed players forward.

So a loss at halfway with both full-backs 25 m upfield costs the decision-maker nothing extra.

**Evidence** (`transitions` trace, 2,400 matches):
- **Exposure:** failed counters leave three times as many players stranded (1.33 against 0.40).
- **Cost:** they concede the same xG as ordinary losses in the same quarter: 0.78 against 0.69 per 100 losses.

### Q5. Why does SECURE fail to exploit an exposed opponent? Why does COUNTER outperform SECURE?

**Confirmed causes, each tied to code:**

1. **SECURE throttles exactly when an opportunity appears.**
   - For 12 s after winning the ball it multiplies safety by 1.2 (`Options.java:77`) and caps its own back line and midfield (`Positioning.java:305-308`).
   - The cap stops support runs, so the team has fewer passing options going forward.
   - The safety weight favours the highest-probability pass, which near the ball is usually sideways or back.
   - Neither rule looks at the opponent's shape. It holds back even against a 3v2.
2. **The utility has no term for "the opponent is exposed".**
   - Progress is linear in metres, and danger is 0 outside shooting range.
   - A pass into the space behind a stranded full-back at halfway is worth the same as the same pass against a set defence.
   - So no side, SECURE or COUNTER, *targets* exposure. COUNTER just goes forward anyway.
3. **COUNTER gets the upside without the downside.**
   - It moves the ball away from its own goal quickly. Its losses in its own deepest quarter are 0–1%, against 2–3% for SECURE, and those losses cost 17–31 xG per 100.
   - Its own exposure is not punished (cause 2), and SECURE opponents never attack it (cause 1).
   - Result: COUNTER is significantly better in 61–77 of 108 configurations and **never** worse, in all four D-085 variants.
4. **Recovery runs are jogs.** A player caught ahead after a loss waits `transitionDelaySeconds` (2 s), then moves at `movementEfficiency` (55%) of top speed (`Positioning.java:556-560`). Only pressers and markers sprint (`:411`, `:488`). Median recovery is 9 s.

**What D-085 showed:**
- **Overload:**
  - Facing-aware pressure and local numbers made *every* attack better, not specifically attacks on exposed defences.
  - COUNTER's forward push puts supporting players near the ball, which the outnumbering term rewards.
  - COUNTER vs SECURE went 0.599 → 0.618.
- **SECURE escape:**
  - Rewarding the lowest-pressure destination without bounding its risk made SECURE pick riskier first passes.
  - Its losses in its own deepest quarter rose from 2.4% to 2.9%, and COUNTER vs SECURE went to 0.624.
- **Both:** 0.630. The 18-plan matrix still puts 100% on `D-M-BB-C`, with a worst matchup of 0.513.
- **Realism:**
  - Goals went 2.88 → 3.64–3.82, entirely from facing-aware pressure (`d085-parts`).
  - Beaten defenders stop counting, but recovery is still a jog, so attacks that beat one man run on unopposed for too long.

### Q6. How do attributes influence behaviour?

The engine has 7 outfield attributes (`model/OutfieldAttributes`: pace, passing, ballControl, finishing, defending, stamina, heading) plus keeper attributes.

| Attribute | Used for | Not used for |
|---|---|---|
| pace | Speed (`Body.topSpeed`), carry pace edge, through-ball race, loose balls, D-085 chase | Deciding to run in behind |
| passing | Pass, cross and through-ball success | Which pass is *seen* |
| ballControl | Receiving, carrying, D-085 support weight | Composure under pressure |
| finishing | Chance quality | Shot selection |
| defending | Weight of a defender's pressure, outlet duels | Positioning quality, interception reading |
| stamina | Energy drain, then fitness on every skill | Work rate |
| heading | Aerial duels, headers | |

**Missing entirely:**
- vision: which options a player perceives;
- decisions: how consistently he picks the best option;
- composure: how much pressure degrades him;
- positioning and anticipation: how accurately he holds his target or reads a pass;
- work rate: whether he sprints back.

All players share one utility function and temperature, so a 90-passing midfielder and a 50-passing centre-back make the *same kind* of choices, differing only in success odds.

Attribute sensitivity (`d085`, 100 pairs) is real but modest:
- +10 pace is worth 0.56–0.66 of the points;
- +10 passing is worth 0.52–0.61.

### Q7. Which mechanics can be reused, improved, or are missing?

**Reuse as they are:**
- the step and option architecture;
- softmax choice;
- `Models` logistic success;
- deterministic RNG;
- the event and evidence model, with its information barrier;
- `PendingRestart`;
- press roles (D-080);
- spacing;
- the lab (paired seeds, two-stage screen and confirm, traces).

**Improve:**
- **`lossCost`:** make it exposure-aware.
- **Danger:** extend from shooting range to a pitch-wide value of position.
- **COUNTER and SECURE:** turn them from timers into conditions.
- **Recovery:** allow recovery sprints.
- **`laneOpenness`:** move to an interception-time model (later).

**Missing:**
- a value-of-position model (where on the pitch is dangerous, beyond shooting range);
- rest defence (players kept behind the ball when committing forward);
- counter-press versus retreat as a decision;
- off-ball decisions: free-man and third-man runs, movement between the lines;
- decision-quality attributes.

---

## 3. Confirmed problems and hypotheses

| # | Finding | Status | Evidence |
|---|---|---|---|
| C1 | Pressure, pass and carry success ignore facing, support, cover and chaser pace | **Confirmed** | `LocalOverloadTest` fails on 0.7.0 with identical values |
| C2 | Failed counters cost no more than ordinary losses in the same area | **Confirmed** | `transitions` trace, 2,400 matches |
| C3 | COUNTER is never worse than SECURE | **Confirmed** | `regain-h2h`, 108 configurations × 4 variants, 0 SECURE wins |
| C4 | SECURE's positional cap and safety boost ignore the opponent's shape | **Confirmed (code)** | `Positioning.java:305-308`, `Options.java:77` |
| C5 | Loss evaluation is location-only | **Confirmed (code)** | `Options.java:83` |
| C6 | Recovery after a loss is a jog | **Confirmed (code and trace)** | `Positioning.java:556-560`; median 9 s |
| C7 | Facing-aware pressure alone raises goals 2.88 → 3.82 | **Confirmed** | `d085-parts`, 300 matches each |
| C8 | A risk-unbounded escape bonus makes SECURE worse | **Confirmed** | `d085`: deep losses 2.4 → 2.9%, COUNTER edge 0.599 → 0.624 |
| H1 | The goal inflation in C7 comes from jogging recovery | Hypothesis | Test: recovery-sprint variant with D-085 pressure on; goals should fall back toward 2.9 |
| H2 | SECURE doesn't exploit exposure because no utility term values it (danger is 0 outside shooting range) | Hypothesis | Test: trace the ball-winner's first 3 actions after a failed counter (progressive share, metres gained) for SECURE vs COUNTER winners, with and without an exposure term |
| H3 | COUNTER's edge comes mostly from moving the ball out of the deep zone, not from attacking threat | Partly supported | Loss-location shares; test: compare COUNTER's xG for against xG conceded by loss quarter |
| H4 | Identical decision functions limit squad identity | Hypothesis | Test: per-player temperature (decisions) and pressure scaling (composure) sensitivity |

---

## 4. Prioritised changes (smallest sound steps)

Each step is behind config switches that reproduce the previous version exactly when off, as D-085 does. Each one gets a PROPOSED row in `DECISIONS.md`.

### P1. Recovery runs (small, highest leverage)
- **What:** players caught ahead of the ball after a loss sprint goal-side for `recoverySprintSeconds`, paying the stamina sprint cost.
- **How:** set `sprinting` in `Positioning.assignTeam` from a per-body "recovering until" stamp, set in `move` when `caughtAhead`.
- **Why:**
  - it fixes C6 and is the likely cause of C7 (H1);
  - it makes D-085's facing-aware pressure usable without inflating goals;
  - it is general football, not tied to any tactic.
- **Complexity:** one field, roughly 20 lines.
- **Risk:** a stamina rebalance for HIGH blocks.

### P2. Exposure-aware loss cost and an opportunity term (small to medium)
- **Loss side** (`Options.utility`): scale `lossCost` by the decision-maker's own exposure, meaning teammates *not* goal-side of the likely loss point. A failed forward pass then costs more when the team is committed (C2, C5).
- **Gain side:** add an opportunity term for destinations where the *opponent* is exposed. Reuse `Sim.localEdge` and `Sim.facing`, scaled by progress. Outside shooting range, a pass into a 3v2 is then worth more than the same metres against a set defence (H2).
- **Complexity:** two utility terms; both reuse D-085 functions.
- **Risk:** every utility change shifts realism, so a full lab cycle is needed.

### P3. Situation-aware regain orders (small)
- **COUNTER:** commit forward only while `rest defence ≥ N` (outfielders goal-side of the ball). Its push and progress boost scale with the local edge at the ball, not a flat 12 s.
- **SECURE:**
  - waive the cap and safety boost when the opponent is exposed, using P2's opportunity term over a threshold. "Play safe" should not mean "ignore a gift";
  - replace the D-085 escape bonus with a **risk-bounded** one: only options whose success is within a margin of the safest option can earn the pressure-relief bonus (fixes C8).
- These remain preferences shaped by observable state, not tactic-vs-tactic bonuses.
- **Complexity:** small; the conditions live in `Positioning.assignTeam` and `Options.utility`.

### P4. Value-of-position grid (medium)
- **What:** a documented, versioned zone grid (e.g. 12 × 8) of possession value, like the expected-threat models in football analytics. `danger` and `progress` both read it, replacing "chance quality near goal + linear metres".
- **How:** the grid ships in `EngineBalanceConfig` and is calibrated once from mirrored PASSIVE matches (D-072 method), not from gates.
- **Why:** it gives every action a consistent value anywhere on the pitch, including half-spaces and the space behind a high line.
- **Complexity:** medium. Calibration needs care; it changes all choices.
- **Risk:** largest realism shift of all proposals; do it after P1–P3 show their effect.

### P5. Decision attributes (medium; data and contracts change)
- **What:** add `decisions` and `composure` first.
  - decisions sets a per-player softmax temperature (lower = more consistent);
  - composure scales how much the player's own pressure counts in `Models`.
  - Vision (option perception with seeded error) and positioning (target accuracy) follow later.
- **Complexity:** `OutfieldAttributes`, `Squads`, contracts and web; the golden port test must keep the Week 1 six.
- **Risk:** squad balance (squad parity must hold; no permanent ranked advantages).

### P6. Interception-time passing lanes (medium, later)
- **What:** replace `laneOpenness` (nearest defender to the segment) with each defender's time to reach the lane against the ball's travel time, using pace.
- **Complexity:** medium, and more computation per option.

### Not recommended
- Tactic-vs-tactic probability bonuses.
- Reducing COUNTER's coefficients directly. Its downside is missing, not miscalibrated.
- A learned or black-box decision model: it would break explainable evidence.

**Suggested order:**
1. P1, then measure.
2. P2 and P3 together: they share inputs and fix the asymmetry.
3. Validate.
4. Then P4.
5. P5 and P6 only after the core loop is balanced.

---

## 5. Risks

| Risk | Mitigation |
|---|---|
| Calibration cascade: every utility term moves goals, completion and fouls | Switches that reproduce the previous version; change one mechanic per variant; realism reported, never tuned to the gate |
| Performance: per-option scans of 22 players (D-085 adds lane checks per support) | Measure matches/s per variant; currently about 300/s in the lab; cache per-step pressure maps if needed |
| Information barrier | Decisions may use only observable positions and the side's own orders, never the opponent's orders. Every new term must be computable from positions; keep the evidence whitelist test |
| Determinism | No new RNG draws in P1–P3. Any perception noise (P5 vision) must be seeded |
| Squad parity (P5) | Squads suite at 1000 pairs; new attributes start with squad modifier 0 |
| Overfitting to bots | Judge on fixed plans and mirrored PASSIVE; bots only re-derive thresholds afterwards (D-039) |

## 6. Testing strategy

1. **Controlled scenario tests first** (like `LocalOverloadTest`):
   - hand-placed situations that state the football behaviour;
   - they fail before the change and pass after;
   - examples: a recovering player sprints, and a SECURE side with a 3v2 ahead plays forward.
2. **Identity check:** with a mechanic switched off, a fixed trace (`npm run lab -- transitions --pairs 200`) must match the previous version line for line.
3. **Event-level traces:** `transitions` (loss location, exposure, recovery, xG conceded), plus a new "first actions after a regain" trace for H2.
4. **Variant A/B on the same seeds** (`d085`-style suite), one mechanic at a time and combined. Measures:
   - realism;
   - turnovers and regain locations;
   - failed-counter cost against ordinary losses;
   - COUNTER vs SECURE;
   - matrix diversity;
   - attribute sensitivity.
5. **Two-stage validation on fresh seeds:**
   - screen on few pairs, confirm on many on independent seeds (`answers`, `validate216`);
   - never a single noisy pass.
6. **Engine invariants:** `cd backend && ./gradlew build`, the determinism trace, the evidence whitelist, and restart laws.
7. **Reporting:**
   - every failure is reported with its football cause;
   - coefficients are never moved to satisfy a gate.

## 7. Decision requested

Approve or amend the direction: P1 → P2 + P3 → validate → P4, with P5 and P6 deferred. On approval, each item is entered in `DECISIONS.md` as PROPOSED before implementation.
