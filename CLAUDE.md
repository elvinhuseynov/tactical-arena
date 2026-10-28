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

## Stack (D-023 – D-026, approved 2026-10-22)
- `backend/engine`: pure Java 17 engine (no Spring/IO/clock/`Math.random`; `StrictMath` for maths). All coefficients live in `EngineBalanceConfig`; bump its `version` on any change.
- `backend/api`: Spring Boot 4. Only ever serialize `PublicMatchView`/public records — never `MatchState`, `ManagerOrders` or `PrivateAudit` before full time.
- `apps/web`: Next.js 16 App Router + Chakra UI v3, Apple-inspired theme in `src/theme/system.ts`. Read `node_modules/next/dist/docs` before using Next APIs (see `apps/web/AGENTS.md`).
- `backend/lab`: batch experiments (`npm run lab -- <suite> --pairs N`). Never tune engine coefficients against bot-vs-bot results; judge on mirrored PASSIVE games and single-control sweeps.
- Tests: JUnit 5 (`cd backend && ./gradlew build`) and Vitest (`npm run test:web`). Only crucial business cases.

## Workflow
- Weeks 1–3 are implemented (Week 1 ported to Java; Week 2 TA-008 to TA-013; Week 3 TA-014 to TA-019) and awaiting owner review, including defects D1–D8 in `reports/week3/WEEK3_REPORT.md`. Week 4 is approved to start with the match viewer only (D-074, `/match`); the two-manager playable client needs a further owner decision.
- Any conflicting interpretation or new mechanic must be entered into `DECISIONS.md` with status `PROPOSED` rather than silently implemented.
- Never use hidden opponent state to power a bot policy that purports to mimic human tactical skill.
- No direct `strategy A > strategy B` probability bonuses.
- All core gameplay math must be adjustable, documented, seeded, testable and versioned.
- Report actual commands and test results; never claim gameplay is validated from a passing compiler alone.

## Documentation precedence
`DECISIONS.md` → `03_ENGINE_SPEC.md` for technical invariants → `02_GAME_DESIGN.md` for rules → `04_BUILD_PLAN.md` for stage scope → `01_PRODUCT_CHARTER.md` for vision. If in doubt, surface the discrepancy.
