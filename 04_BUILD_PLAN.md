# 04 — Four-Week Spike, Work Backlog, Acceptance Gates

## 1. Scope authority
**Authorized now:** Four-week validation spike (full-time estimate); no commercial release, full accounts, complete matchmaking, purchases, or all planned tactical controls. Solo part-time effort may require 6–8+ calendar weeks.

**Primary hypotheses:**
H1 — tactical choices change simulated space and events in testable, non-arbitrary ways.  
H2 — observing previous actions helps a human manager make better plans.  
H3 — matches and explanations are enjoyable/understandable enough to motivate replay.

## 2. Week-by-week delivery

### Week 1 — Rules, types and fixtures
**Deliverable:** Runnable TypeScript monorepo, source-of-truth rule config, 22-player fixtures, pitch-zone specification, validation, unit tests.

Tickets:
- **TA-001** Create monorepo packages (`match-engine`, `tactics`, `game-data`, `shared-types`) and `apps/simulator`, `apps/web`; TypeScript strict, lint and test runner.
- **TA-002** Create types for match state, players, attributes, formation, zones, hidden orders, round events, public projection and match config; document versioning.
- **TA-003** Implement seeded RNG module with serializable state; test deterministic sequences and replay of state.
- **TA-004** Implement 20-zone pitch model and 11v11 formation/anchor mappings with unique IDs and legal-position tests.
- **TA-005** Define three fixed squads (Balanced, Possession, Counter), with 11 unique fictional starters, including GK, and coherent six-stat attribute profiles. All ratings range 1–100.
- **TA-006** Implement strict order validation and separation of private server state from public client state.
- **TA-007** Create simple CLI that loads a match fixture, validates it and prints both formations/zones. It needn't simulate goals yet.

**Week 1 done when:** `typecheck`, `test`, and fixture CLI pass; 22 players appear in appropriate zones; same RNG seed reproduces sequence; invalid targeted player/order gets rejected; no React/database dependency inside engine.

### Week 2 — Actual event-based football engine
**Deliverable:** Reproducible `simulateRound` that advances nine simulated minutes, updates state and emits a meaningful event log.

Tickets:
- **TA-008** Implement strategy influence on zone movement/pressure, connected movement, role tendencies, and valid action generation.
- **TA-009** Implement weighted possession choices and situational completion probabilities for passes/carries/interceptions. Distinguish choosing a risky action from succeeding at it.
- **TA-010** Implement basic shooting and GK resolution, possession changes, scoring and restarts; ensure goals have shot ancestry.
- **TA-011** Implement stamina effects with bounded values and an approximate offside rule for runs in behind.
- **TA-012** Implement engine event evidence, public-safe reason codes and round summary (territory, shots, chance quality, turnover information).
- **TA-013** Write deterministic tests, state invariants and round-to-round persistence tests.

**Week 2 done when:** a 90-minute AI-vs-AI test match runs headlessly through ten rounds and produces a consistent score, log, summaries and legal field state. A developer can inspect *why* specific events occurred. Explicitly log all unrealistic simplifications.

### Week 3 — Balance and skill-expression experiments
**Deliverable:** Reproducible batch runner, simple bot policies, matchup report, defects list.

Tickets:
- **TA-014** Implement Passive and Random policies with identical command permissions as humans.
- **TA-015** Implement Reactive and Observational Counter policies from public prior-match evidence **only**, without reading secret orders.
- **TA-016** Batch simulation runner with paired seeds, team/side swapping, policy selection, config hash, and output CSV/JSON summaries.
- **TA-017** Run large-sample suites (goal and draw rates, chance quality, turnovers, side bias, strategy distribution, win rates with uncertainty estimates).
- **TA-018** Fix obvious engine pathologies, e.g., side bias, no scoring, unrealistic instant passes, tactics that do not change movement, unbounded stamina penalties.
- **TA-019** Validate that each of the five tactical controls has a measurable observable consequence for at least one scenario.

**Week 3 done when:** headless sims run unattended, traces can be reproduced from seed+config, engine invariants pass, and results provide *some credible evidence or a clear negative finding* about adaptive skill. Do not tune exclusively against the Counter bot.

### Week 4 — Playable test client and human assessment
**Deliverable:** Minimal web or local two-manager playable interface, curated highlight playback, post-match order timeline, and an experiment report.

Tickets:
- **TA-020** Build a minimal two-player local/hotseat or simple private test UI: assign teams, choose 5 tactics, lock private orders, display deadline, resolve round.
- **TA-021** Draw the 20-zone pitch with 22 player dots and logged pass/shot/key action arrows. Labels must match generated events. No fabricated movements.
- **TA-022** Show per-round score, shots, possession/territory, chance quality, and sanitized reason explanations. In-match exact opponent orders never appear.
- **TA-023** At full time, display both submitted tactical timelines and the linked match events.
- **TA-024** Run >=10 total matches with approximately 8–12 distinct football-minded testers where feasible. Gather unobtrusive notes and ask open-ended comprehension/interest questions.
- **TA-025** Publish `SPIKE_RESULT.md` with evidence, uncertainties, video/demo, tactical usability findings, and one of GO / ITERATE / STOP.

**Week 4 done when:** two managers can complete all ten tactical rounds without development intervention, inspect match consequences and request a rematch; results are recorded without pretending small samples prove market fit.

## 3. Regression acceptance tests (P0)
- [ ] Exactly 22 uniquely identified players; 11 each side; each starting XI includes exactly one goalkeeper.
- [ ] Initial formations map legal roles/zones; team sides mirror correctly.
- [ ] Each engine call consumes exactly one nine-simulated-minute round; after ten rounds, full time is reached.
- [ ] Half-time occurs at simulated 45'.
- [ ] Same seed+state+orders+config generates same score and serialized event data.
- [ ] New tactic selection persists until replaced; no-change orders leave plan intact.
- [ ] A tactic affects movement/choice in a repeatable controlled experiment and does not just apply a canned goal bonus.
- [ ] A pass can be lost; the opponent can counter within the same round.
- [ ] Goals and saves correspond to a valid shot sequence; energy never becomes negative.
- [ ] Public match payload cannot include opponent secret orders until full time.
- [ ] Round reason text reflects observed events; exact chosen opponent strategies are shown only post-match.
- [ ] The visual client depicts only authoritative event positions/keyframes.
- [ ] Passive, random, reactive, and counter-observation bots obey the same public information restrictions.
- [ ] Batch runner supports side-swapped paired seeds and generates aggregate report.

## 4. Decision gates — evidence, not fake certainty
### Gate A (end of spike)
**GO** if (i) engine invariants/determinism and privacy pass, (ii) at least some meaningful decision effects survive paired-seed/holdout tests, (iii) humans can point to genuine tactical causes and show spontaneous interest in repeat matches.

**ITERATE (up to two further weeks)** if rules are understandable but pacing/balance/replay feedback is deficient and there is a plausible fix.

**STOP or REFRAME** if tactics fail to affect anything beyond hardcoded bonuses, no credible human player understands the action, or there is no rematch interest even after a focused improvement cycle.

These criteria are deliberately **not** based on an 8-person rematch rate pretending to estimate retention, or a universal 60% win-rate balance cutoff. Record the sample size and uncertainty explicitly.

### Gate B (after playable prototype)
Add selected target depth (pressure triggers, role interactions, tempo, conditional plan) and test whether it improves decision quality/interest, not just UI complexity.

### Gate C (after private online alpha)
Validate real-time order privacy, connection resilience, matches with friends, and repeated engagement.

### Gate D (before beta/ranked)
Demonstrate fair side/squad balance, controlled cheating/disconnect rules, reasonable matchmaking wait times, and stable performance on mobile web.

## 5. Future backlog, not authorized in spike
- Tactical API/schema expansion, pressing trigger, formation transition, off-ball runs, counterpress, conditional plans.
- 22-agent continuous spatial model and PixiJS rendering after zone engine earns it.
- Traits, captaincy, leadership, consistency, capped form, substitutions and set pieces.
- Accounts, AI tutorial, friend challenge online, reconnection, match history, replay UI.
- Casual queue, ranked ELO/MMR, onboarding, operational monitoring, analytics.
- Analyst Focus test, async play test, player roster builder, tournaments, cosmetics.

## 6. Known risks and mitigations
| Risk | Mitigation |
|---|---|
| Zone rules become rock-paper-scissors | Never direct-map counter labels to win bonuses; use spatial occupancy and event context |
| Simulation logs claim causes that aren't true | Include evidence fields and public/private explanation scopes |
| Full 11v11 slows spike | Represent 22 players in 20 zones, limit roles/action families, avoid physics |
| Engine tuning consumes entire spike | Fixed four-week timebox; instrument before tuning |
| Human feedback is unrepresentative | Separate qualitative insight from quantitative claims; recruit more users for beta |
| Live game has empty queue | Test friends-first; AI practice; async only if evidence warrants it |
| Too few tactical choices in final product | Clearly keep five controls as spike-only, targeted expansion in Gate B |

## 7. Working agreement for AI-assisted development
Every change must include: what changed, why it is needed, affected rule, tests added, and which product constraints remain unvalidated. Do not allow AI-generated code to invent tactical mechanics from convenience; unresolved design questions are recorded in `DECISIONS.md` and explicitly surfaced.

Suggested review cadence: a short playable/demo artifact at least weekly, rather than accumulating untested engine code.
