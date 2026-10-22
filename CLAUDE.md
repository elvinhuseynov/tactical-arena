# Tactical Arena — Instructions for AI coding agents

Before doing any implementation, read `README.md`, `01_PRODUCT_CHARTER.md`, `02_GAME_DESIGN.md`, `03_ENGINE_SPEC.md`, `04_BUILD_PLAN.md`, and `DECISIONS.md`.

## Immutable commitments unless the project owner explicitly revises them
- Web-first and 11v11: **22 individual footballers** even in a zone-based spike.
- Simultaneous confidential orders; dynamically changing possession, not alternate attacking and defending turns.
- 10 × 9 simulated-minute rounds, halftime at 45 minutes.
- Server-authoritative seeded deterministic engine; no fake tactical outcomes or arbitrary animation.
- Explainable observed events and tactical reveal after full time; do not leak secret plans early.
- Fair competitive access; no permanent ranked stat advantages.
- First four-week stage focuses on measurement, not shipping the entire product.

## Workflow
- A Week 1 foundation is already present. First audit it and run its tests; then implement **Week 2 tickets TA-008 to TA-013 only**. Do not start Week 3 without project-owner review.
- Any conflicting interpretation or new mechanic must be entered into `DECISIONS.md` with status `PROPOSED` rather than silently implemented.
- Never use hidden opponent state to power a bot policy that purports to mimic human tactical skill.
- No direct `strategy A > strategy B` probability bonuses.
- All core gameplay math must be adjustable, documented, seeded, testable and versioned.
- Report actual commands and test results; never claim gameplay is validated from a passing compiler alone.

## Documentation precedence
`DECISIONS.md` → `03_ENGINE_SPEC.md` for technical invariants → `02_GAME_DESIGN.md` for rules → `04_BUILD_PLAN.md` for stage scope → `01_PRODUCT_CHARTER.md` for vision. If in doubt, surface the discrepancy.
