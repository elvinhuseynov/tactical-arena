# Tactical Arena — Development Pack v2.1

**Status:** Approved for a **timeboxed discovery/engine spike**, not approved for full production spend. Initial Week 1 foundation is implemented and locally tested.  
**Date:** 2026-10-21  
**Platform:** Responsive web first  
**Genre:** Competitive, live, simultaneous-order 11v11 football tactics duel.

## One-sentence product definition
Two human managers command different but fairly budgeted 11-player teams; each secretly submits a tactical plan for the next portion of a football match, then both watch a shared, reproducible simulation and adapt.

## Start here
1. Read [01_PRODUCT_CHARTER.md](01_PRODUCT_CHARTER.md) — audience, gameplay loops, scope, and fixed decisions.
2. Read [02_GAME_DESIGN.md](02_GAME_DESIGN.md) — match rules, tactics, visibility, squads, and advanced gameplay vision.
3. Read [03_ENGINE_SPEC.md](03_ENGINE_SPEC.md) — simulation contract, state, zone model, determinism, action resolver, and tests.
4. Read [04_BUILD_PLAN.md](04_BUILD_PLAN.md) — four-week spike, tickets, acceptance criteria, and decision gates.
5. Run the verified starter and then give [05_CLAUDE_CODE_KICKOFF.md](05_CLAUDE_CODE_KICKOFF.md) to Claude Code in the project folder.

## What we are **not** building at the beginning
- No transfer market, paid packs, real-world licensed clubs, player upgrades affecting ranked power, native apps, or tournament platform.
- No full 22-agent physics engine in the spike; **11v11 is still represented** using 22 independent footballer records operating within tactical zones.
- No form, consistency, captaincy boosts, traits, Analyst Focus, or conditional tactics **in the first spike**. They remain in the target design and are deliberately gated.
- No asynchronous match mode before synchronous PvP proves engaging. Architecture must not preclude async later.

## Important distinctions
- **Final product** vs **spike**: the spike's five tactical controls are a measurement instrument, **not** the final product's strategic ceiling.
- **Randomness** vs **determinism**: a seeded probability-driven engine is reproducible given identical inputs.
- **Explanation** vs **hidden information**: live feedback can describe observable play, never expose another manager's concealed orders; exact tactical history is revealed after full time.
- **Chance quality** vs **real-world xG**: prototype chance-quality scores are *not* empirically calibrated xG. Label as "chance quality" until validated against the game's observed shot data.

## Approved first development increment
**Week 1: source-of-truth rules, TypeScript data contracts, 11v11 fixtures, zone graph, seeded RNG, and determinism/validation tests.** Follow with the event-based engine, bot evaluations, and human playtests in weeks 2–4.

## Decision status legend
- **LOCKED:** Treat as source of truth until explicitly changed.
- **TEST:** Hypothesis whose value must be verified; configurable.
- **LATER:** Not part of four-week spike; do not silently implement it.

These files supersede any conflicting advice in the earlier feasibility studies while retaining the overall product vision.

## Runnable Week 1 starter (included)

The pack includes actual TypeScript code, not just planning documents:
- `packages/shared-types`: 11v11 and tactical contracts.
- `packages/tactics`: default tactics and validation.
- `packages/game-data`: three fictional archetypes and match fixtures.
- `packages/match-engine`: 20-zone formations, seeded deterministic RNG, match-state validation and public-safe projection.
- `apps/simulator/fixture.mjs`: prints 22 players and their starting positions.
- `tests/foundation.test.mjs`: seven baseline tests.

Run with Node.js 20+:

```bash
npm install
npm run typecheck
npm test
npm run fixture
```

**Verification in the artifact creation environment:** TypeScript typecheck passed; all **7 tests passed**; fixture CLI printed two distinct 11-player teams. The current project **does not simulate a match or have a UI yet**. Those are Week 2 and Week 4 deliverables.

**Next development task:** Have Claude Code inspect/audit the Week 1 starter, fix any gaps, then implement Week 2 event-based `simulateRound` under the contract.
