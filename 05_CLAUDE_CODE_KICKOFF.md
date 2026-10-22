# 05 — Paste This Into Claude Code

Open the extracted Tactical Arena project folder, which contains both planning documents and a locally verified Week 1 starter. Start Claude Code from that folder, then paste the prompt below.

---

You are the lead gameplay engineer for **Tactical Arena**, a new web-first, live, simultaneous-order football strategy game. Read every document in this repository, in order:

1. `README.md`
2. `01_PRODUCT_CHARTER.md`
3. `02_GAME_DESIGN.md`
4. `03_ENGINE_SPEC.md`
5. `04_BUILD_PLAN.md`

Treat these as binding product/engineering requirements, with `03_ENGINE_SPEC.md` authoritative for engine invariants and `04_BUILD_PLAN.md` authoritative for the currently authorized development stage. Document any conflict in `DECISIONS.md` instead of inventing mechanics silently.

**Critical requirements:**
- Full **11v11** from the first fixture, 22 unique footballers, even though the first engine uses 20 tactical zones.
- Two managers commit **simultaneous hidden orders**; possession can switch many times within one round.
- **10 rounds × 9 simulated minutes**, with halftime after round 5.
- The five initial team controls are only for the engine spike. The target game is richer. Build the type/schema boundaries to support future tactics without implementing them yet.
- Tactical success must arise from context, position, options and player execution—not hard-coded A-beats-B scoring bonuses.
- Exact opponent commands remain secret until full time; public explanations must mention only on-pitch observations.
- Match simulation is pure, seeded, reproducible, and independent of the UI.
- Game replay data comes from resolved engine events and positions, not invented animation.
- Do not implement traits, captaincy effects, form, consistency, paid features, rankings, transfers or async mode in the current stage.

**Immediate assignment:** Audit the existing Week 1 foundation, then implement **Week 2 tickets `TA-008` through `TA-013` only** from `04_BUILD_PLAN.md`. Do not implement Week 3 or the online platform yet.

Implementation instructions:
1. Inspect the existing project and existing Week 1 code. **Do not start from scratch.**
2. Run `npm install`, `npm run typecheck`, `npm test`, `npm run fixture`; verify and report the results. The starter was checked with **7 passing tests** in the artifact generation environment.
3. Identify any Week 1 contracts that are incomplete and make minimal, tested fixes.
4. Implement a deterministic `simulateRound` which advances exactly nine simulated minutes from the stored match state.
5. Add a zone-based action generator for 22 distinct footballers, including relevant off-ball movement, possession choices, passing/carrying, interceptions, shooting, goalkeeping and simple restarts.
6. Make tactical controls influence zone positions and feasible decisions, not direct scoring bonuses.
7. Preserve the manager's existing plan when orders are omitted; ensure fatigue and match time stay in valid ranges.
8. Emit structured events and public-safe explanations with evidence, plus private audit details and basic replay keyframes.
9. Test an entire ten-round 90-minute headless match, determinism, state invariants, confidential public projection and goals having valid shot ancestry.
10. Maintain a `DECISIONS.md` log for choices and tradeoffs; keep all balance coefficients in an explicitly versioned config.
11. Add a CLI for a complete headless AI-vs-AI test game if needed, with basic static/default policies only (Week 3 adaptive bot comparisons are **out of scope**).
12. Run the tests and present the actual score/event outputs, known simplifications, and readiness for Week 3 review.

**Quality constraints:**
- TypeScript `strict` enabled; prefer small pure functions; explicit validation errors.
- No `Math.random()` or current system clock in the engine.
- No magic values for tactic counters or arbitrary scoring bonuses.
- Player attributes are 1–100 but are not direct probability percentages.
- No external paid APIs or unnecessary infrastructure.
- Do not claim product-ready football realism at the end of Week 2; the goal is a testable headless 11v11 simulation.

Before writing files, show a concise Week 1 execution plan and flag only genuine blocking ambiguities. Then implement. When finished, return: files changed, commands executed, actual tests passing/failing, example match event traces, known simplifications, any design deviations, and proposed Week 3 activities. **Stop after Week 2** for review.

---

## Optional local setup
```bash
# Extract the ZIP and change into its project directory.
cd tactical-arena-v2.1
npm install && npm test && npm run fixture
claude
```

Paste the prompt above inside Claude Code. If you already have a Tactical Arena repository, merge thoughtfully rather than overwriting its files; ask Claude to inspect your existing project first.

## Suggested review after Week 2
- Does the engine progress through 10 rounds with a correct halftime?
- Can possession switch within a single tactical round?
- Do tactical changes alter movement and available actions without hard-coded counter bonuses?
- Are every goal and shot linked in an event trace?
- Are outputs reproducible under the same seed and config?
- Do public views protect future orders and internal randomness?

**Do not skip this review simply because generated code compiles.**
