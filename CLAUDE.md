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
- Weeks 1–3 are signed off by the owner (2026-10-28) with known balance issues accepted: strikers take most shots, 4-3-3 is weak, DIRECT-MID-COUNTER is weakly dominant, the REACTIVE bot is strongest (`reports/week3/ITERATION_3_BALANCE_0.6.0.md`). Week 4 approved scope: match viewer (D-074), then set-piece rules, carrier spacing and the man-marking fix (D-077, balance-0.6.1), then play vs bot (round-by-round orders against a bot), all done. Current iteration (owner, 2026-10-29): press roles and spacing (D-080, balance-0.6.2, done), then a heading rating, open-play crosses and cut-backs, risk and stamina costs, restarts carried across rounds, and a blocking combination gate in the plan matrix (no 0.7.0 sign-off until it passes). Two managers on one match over the same network (D-091, owner 2026-10-30): rooms with server-held orders in memory; no accounts or persistence yet. Formations, wing-backs, position-follows-slot and substitutions (D-092 – D-094), bot substitutions (D-095), balance-0.7.4 (owner 2026-11-04): measured, not tuned; 3-5-2 and the diamond dominate (reports/week4/FORMATIONS_0.7.3.md) and await an owner decision. Balance candidate "P3 alone" adopted as balance-0.8.0 (D-096, owner 2026-11-04): overload, P1 and P2 off in the defaults (`D085Variants.legacy` restores them for the old suites). Lane measurement (`lab -- lanes`, reports/week4/LANES_0.8.0.md): width produces almost no chances; option A, the delivery lookahead (D-097, balance-0.8.1), was picked but barely moves anything at its first value 0.5; the next design question is how play reaches the wing near the box (P4 value grid). The D-084 gate FAILED on 0.8.1 (DIRECT/MID/COUNTER still on top; WIDE block and HIGH press about 0.34; realism in range); `validate216` on fresh seeds: 208 of 216 plans have an answer (reports/week4/ITERATION_9_BALANCE_0.8.1.md). Awaiting the owner: P4 value grid, sign-off with known issues, or another lever.
- Public beta hosting (D-099, owner 2026-11-14): Vercel Hobby for `apps/web`, Render Free for the API (`render.yaml`, `backend/Dockerfile`); see `docs/DEPLOYMENT.md`. Rooms live in one process's memory: never run more than one API instance, never add paid resources without the owner's approval.
- Any conflicting interpretation or new mechanic must be entered into `DECISIONS.md` with status `PROPOSED` rather than silently implemented.
- Never use hidden opponent state to power a bot policy that purports to mimic human tactical skill.
- No direct `strategy A > strategy B` probability bonuses.
- All core gameplay math must be adjustable, documented, seeded, testable and versioned.
- Report actual commands and test results; never claim gameplay is validated from a passing compiler alone.

## Documentation precedence
`DECISIONS.md` → `03_ENGINE_SPEC.md` for technical invariants → `02_GAME_DESIGN.md` for rules → `04_BUILD_PLAN.md` for stage scope → `01_PRODUCT_CHARTER.md` for vision. If in doubt, surface the discrepancy.
