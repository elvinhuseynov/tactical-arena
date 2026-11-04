# 02 — Game Design Specification v2.1

**This document intentionally differentiates a 4-week spike (S) from the long-term target (T).** Do not mistake a spike simplification for a final rule.

## 1. Core fantasy and win condition
- You are a **manager**, not a joystick-controlled player.
- Your goal is to score more goals than the opponent over 90 simulated minutes.
- Each manager studies visible match evidence, decides how to attack and defend, and privately commits orders for the upcoming segment.
- Simulation resolves both plans within a single continuous match context; possession can switch multiple times per segment. There are **no alternating attack/defense turns**.
- Tactical skill affects chance creation and prevention; passing, finishing, goalkeeper actions, and rebounds remain probabilistic.

## 2. Live match timeline (LOCKED structure; timings TEST)
| Step | Time | Rules |
|---|---:|---|
| Lobby/initial preparation | ~45–60 s | Choose available squad, formation, roles and strategy, lock plan |
| Round 1 | 0'–9' | Both lock secret orders; engine simulates; clients see shared highlights |
| Rounds 2–5 | 9'–45' | Same cycle; persistent orders stay in effect until changed |
| Halftime | 45' | A short dedicated planning window; match state and fatigue persist |
| Rounds 6–10 | 45'–90' | Repeat; substitutions may be added later |
| Full time | 90' | Reveal tactical timelines, result, match statistics, replay explanations |

**Suggested real timing:** Each normal round offers **30 s** planning (ends early when both lock) and **15–20 s** curated highlight playback. With 10 rounds, roughly 7.5–8.3 minutes plus preparation and halftime. These are adjustable parameters.

### Lifecycle states
`LOBBY → PREP → PLAN → RESOLVE → REPLAY → [PLAN/HT] → COMPLETE`

### Turn rules
- Both sides can change allowed settings at the same time. No one sees the opponent's queued changes.
- Orders are validated and become final at lock; end early if both lock.
- A manager may keep previous orders (zero new changes).
- Deadline without a submission preserves the last valid plan. Server decides timeouts; no client-provided clock controls resolution.
- Only the server owns private orders and the random stream in online matches.
- No arbitrary blanket limit of two changes. Later coordinate-cost or switching-delay mechanics must be earned by playtests, not added reflexively.

## 3. 11v11 squads
- 1 goalkeeper + 10 outfield footballers, each independently represented by ID, team, position category, attributes, energy and assigned tactical role.
- **Spike:** three fixed fictional squads — `balanced`, `possession`, `counter`. Each has 11 starters, coherent strengths and weaknesses, equal intended competitive value. No transfer market, no purchased or leveled footballers.
- **Later:** 5+ archetypes, substitute bench, flexible starting XI, salary-cap squad builder with standardized ranked budgets.
- Squads are **not identical**. A midfielder can be slow but excellent at passing; a winger can be fast but poor defensively.
- Same nominal budget does not establish balance. Validate with mirrored squads, side swaps, policy comparisons and confidence intervals.

### Spike outfield attributes (1–100)
`pace`, `passing`, `ballControl`, `finishing`, `defending`, `stamina`.

### Spike goalkeeper attributes
`shotStopping`, `distribution`, `handling`. The v2.0 draft proposed one goalkeeper rating; three narrow goalkeeper ratings better enable realistic shot and buildup differences while remaining small in scope. If schedule slips, use a single `goalkeeping` rating in the actual spike without changing core types later.

### Later attributes/mechanics (NOT IN SPIKE)
Individual positioning, leadership, consistency, match-only form, signature traits, specialist set-piece ratings. A captaincy effect should apply to organization, not generic teamwide boosts. Consistency affects variability, not mean performance. Form is capped and resets at the start of ranked matches.

## 4. Formations and positional responsibilities
- **Spike:** support `4-3-3`, `4-4-2`, and `4-2-3-1` with default roles. Added later at the owner's request (D-092): the 4-4-2 diamond, `4-1-4-1`, `3-5-2`, `3-4-3`, `5-3-2` and `5-4-1`, with wing-backs as a position of their own. Their balance is measured, not yet signed off.
- A player plays the position of the slot he stands in, also after a change of formation or a move between rounds (D-093). Each side has a bench of seven and may make five substitutions in three round breaks plus half-time (D-094).
- An outfield player has a primary position/zone and dynamic nearby zone preferences based on match state.
- A formation sets initial anchors and relative responsibilities, not permanent hardcoded dots.
- Formation changes can alter who covers which zone, affecting congestion, outlets, pressing coverage and defensive exposure.
- Players stay individual across zone changes and do not teleport instantaneously; v0 uses event-based approximate movement delays and zone adjacency.

### Role ideas (gradual implementation)
GK: goalkeeper / distributor. CB: stopper / cover / ball-playing defender. FB: conservative / overlapping. DM: anchor / deep playmaker. CM: ball winner / creator / runner. AM: playmaker / runner. W: hold width / cut inside / run in behind. ST: poacher / target forward / link forward.

**Spike:** default role by position + two contrasting role options in a couple of positions (e.g., fullback stays/overlaps; winger wide/behind). Avoid implementing dozens of roles before they have engine semantics.

## 5. Tactical decisions: spike controls
Every control affects **choices and spatial context**, not a flat "tactic A beats tactic B" bonus. The same tactical combination may work differently with different players and opponent positioning.

| Control (S) | Values | Concrete influence | Typical trade-off |
|---|---|---|---|
| Buildup | Short / Mixed / Direct | Preferred passing distance, recipient zones, risk profile | Short susceptible to local pressure; direct loses control if no useful outlet |
| Defensive posture | Low / Mid / High | Team vertical compactness and line height; high posture enables more advanced ball pressure | High line exposes depth; low block yields territory |
| Attacking focus | Left / Centre / Right / Balanced | Preferred progression lanes and off-ball overload tendencies | Repeated focus can be read and countered |
| Defensive width | Narrow / Balanced / Wide | Allocation of defending players among central/wide lanes | Central protection sacrifices wide coverage and vice versa |
| On regain | Counter / Secure | How quickly and ambitiously team progresses immediately after winning possession | Counter exposes ball security; secure lets defense reset |

### One targeted instruction in spike (S)
Choose one meaningful focus such as `mark <opponent_player_id>` or `attack_through <opponent_defender_id>`. Only show options that the v0 engine can honor and test. Avoid advertising fake controls.

### Advanced controls (T), to activate after five-control tests
1. Independent **pressing intensity** (separate from defensive line).
2. **Pressing triggers** (backward pass, specific zone, vulnerable receiver).
3. **Tempo** independently of passing distance.
4. **Runs** (to feet, mixed, behind line).
5. **After ball loss** (counterpress vs regroup).
6. **Targeted player instructions** — later two active targets, e.g., assign mark and exploit weak flank.
7. **Conditional tactical plan**, e.g., when an opponent overload is *observed*, try a quick switch. At most one initially; triggers cannot inspect secret orders.
8. More roles and formations, with explicit constraints.

The target need not literally have all fields exposed simultaneously. A quick tactical preset fills the same advanced configuration schema and a skilled manager may refine it.

## 6. Strategy must emerge from football interactions
**Bad:** `if (red.press === 'high' && blue.buildUp === 'direct') blueGoalBonus += 0.20`.

**Good:** Red's high line shifts defender anchor zones forward. Blue's direct instructions increase consideration of forward passes. A Blue receiver attempts a run behind a Red defender. The engine checks path, pressure, pass accuracy, recovery pace, and approximate offside; successful creation of a shot depends on that concrete context.

Tactical counters are hypotheses for testing; do not hardcode labels as direct winning relationships.

## 7. Match feedback and information policy
### Visible during play
- All 11 opponent players, their public attributes/roles as designated by rules, observed on-pitch positions and formation, current fatigue/condition display, possession, shots and score.
- An evidence-based round summary: attacking directions, dangerous recoveries, territory, chance quality and important visible events.
- Highlight explanations that name **observable events** only. Example: "Pressure near your box forced an attempted clearance."

### Hidden until full time
- Opponent's exact selected tactical settings, conditional instructions, and next-round orders.
- The internal RNG state and tactical scoring details that would reveal private strategies.

### Post-match
- Reveal each manager's declared orders round-by-round, explain major events using a truthful causal/evidence trace, show chances and key adaptations.
- Do not claim a goal was caused solely by a tactic when multiple factors contributed.

### Analyst Focus (T only)
Tentatively two per match, focused on *past observed actions*, not future orders. Its effectiveness and usefulness must be tested rather than assumed. If used, both sides receive equal free access.

## 8. Shot quality and randomness
- The game score depends solely on goals, not chance quality.
- Chance quality is an internal 0–1 expected scoring estimate tied to shot context and used to test tactical opportunity generation.
- **Until calibrated, label it "chance quality," not xG** in user-facing prototypes. Actual xG labels require statistical calibration against the game's shot outcomes and sufficiently large data.
- A single better performance may lose to luck. Over repeated seeded matches, sound decisions should create measurably better expected opportunities and results.
- Do not assign ranked rating bonuses for simulated chance quality; use actual W/D/L when ranked launches.

## 9. Football realism constraints
- Possession transitions within a round; no strict attack/defend alternation.
- Ball moves through reachable nearby areas; players can make forward runs and retreat depending on shape.
- Basic goalkeeper and shot models.
- Simplified offside for passes in behind should be prototyped early because high defensive lines otherwise become distorted. A coarse approximation should be honestly labeled.
- Restarts, fouls, set pieces, injuries, referee variability, and nuanced physics may be simplified/omitted in the spike; track each explicit omission.
- Persistent stamina modifies physical execution only in proportion to effort and is never allowed below zero.

## 10. Prototype vs product quality bar
**Spike:** 22 players, zones, approximately credible passing/interception/chance chains, five controls, three squads, deterministic results, event explanations, local two-manager input, playtest-ready.

**Product candidate:** More advanced controls, meaningful conditional tactics, consistent positional animation, balanced lineups, actual online simultaneous PvP, robust reconnection, onboarding, match history, and account identity.

## 11. Open questions that testing, not speculation, must answer
- Five-control spike: enough to reveal potential without creating misleading canned matchups?
- 10 × 9-minute rounds vs 12 × 7.5-minute rounds: strategic feedback frequency and planning fatigue?
- Highlight playback length: enough to see why a chance arose?
- Does unrestricted changing cause unrealistic tactical shape shifts? If yes, use movement/coordination costs grounded in the simulation.
- Is an analyst resource worthwhile once the engine already provides free evidence-based match summaries?
- How many squad archetypes remain competitively viable?
