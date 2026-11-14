# Tactical Arena — Development Pack v2.1

**Status:** Approved for a **timeboxed discovery/engine spike**, not approved for full production spend. Week 1 is ported to Java; Week 2 (headless engine) and Week 3 (bots, batch experiments) are implemented and awaiting owner review.  
**Date:** 2026-10-22  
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

## Repository layout (stack: D-023 – D-026)

| Path | What it is |
|---|---|
| `backend/engine` | Pure Java 17 engine: model, Mulberry32 RNG, 20-zone pitch, squads, order/state validation, public projection, `RoundSimulator.simulateRound`, headless CLI. No Spring, IO, clock or `Math.random`. |
| `backend/engine` … `policy` | Bot managers (PASSIVE, RANDOM, REACTIVE, COUNTER, STATIC) that see only public information, plus `MatchRunner`. |
| `backend/lab` | Batch runner: paired side-swapped seeds, CIs, control sweep, payoff matrices, realism (incl. restart laws), `marking` and `scales` suites → `reports/week3/`, `reports/week4/`. |
| `backend/api` | Spring Boot 4 app. Serves `GET /api/fixtures/demo` (public projection), `POST /api/matches` (full public replay) and `POST /api/matches/reveal` (orders per round, after full time; D-075), `POST /api/matches/play` and `/play/reveal` (round-by-round play against a bot; D-078), plus `/actuator/health`. |
| `apps/web` | Next.js 16 (App Router) + Chakra UI v3. Spike-status page, the match viewer at `/match`: watch a fully simulated match, or play one against a bot and change your orders before every round; replayed from the engine's broadcast track with a Debug panel and the full-time tactical reveal and a read-only fixture pitch at `/dev/pitch`. |
| `packages/contracts` | TypeScript mirror of the **public** API shapes; the Java records are canonical. |

The Week 1 TypeScript starter was retired after the Java port reproduced its RNG sequences and fixtures bit-for-bit (`backend/engine/src/test/resources/week1-golden.json`).

## Running it

Requires JDK 17+ and Node.js 20.9+. Gradle is provided by the wrapper.

```bash
npm install                                 # web + contracts workspaces
npm test                                    # Vitest (web) + ./gradlew build (engine + API tests)
npm run match -- --seed 42 --trace 15       # 90-minute headless AI-vs-AI match with event trace
npm run lab -- all --pairs 1000             # Week 3 suites → reports/week3/ (see WEEK3_REPORT.md)
npm run lab -- lanes --pairs 500 --out reports/week4/balance-0.8.0   # where each formation has the ball, by lane
npm run api                                 # Spring API on :8080
npm run dev                                 # Next.js on :3000 → open /match (needs the API)
```

CLI options: `--seed`, `--blue-squad`/`--red-squad` (`BALANCED|POSSESSION|COUNTER`), `--blue-formation`/`--red-formation` (`4-3-3|4-4-2|4-2-3-1|4-1-2-1-2|4-1-4-1|3-5-2|3-4-3|5-3-2|5-4-1`; `4-1-2-1-2` is the 4-4-2 diamond), `--blue-tactics`/`--red-tactics` as `buildUp,posture,focus,width,regain` (e.g. `DIRECT,HIGH,LEFT,NARROW,COUNTER`), `--blue-policy`/`--red-policy` (`PASSIVE|RANDOM|REACTIVE|COUNTER|STATIC:<tactics>`), `--blue-policy-seed`/`--red-policy-seed`, `--trace N`. Any row of a batch `games.csv` can be replayed exactly with these options.

The engine's behaviour, calibration snapshot, simplifications and proposed mechanics are recorded in [DECISIONS.md](DECISIONS.md). Week 3 findings are in [reports/week3/WEEK3_REPORT.md](reports/week3/WEEK3_REPORT.md); the current balance candidate is balance-0.8.0 ("P3 alone", D-096), with the lane measurement per formation in [reports/week4/LANES_0.8.0.md](reports/week4/LANES_0.8.0.md). The match output is **not** validated football realism.

## Playing a friend on the same Wi-Fi

No deployment needed: one computer runs the game, and anyone on the same network plays from a browser (laptop or phone). For the hosted public beta (Vercel + Render free tiers), see [docs/DEPLOYMENT.md](docs/DEPLOYMENT.md).

1. On the host computer, start both servers: `npm run api` in one terminal and `npm run dev` in another. Only port 3000 has to be reachable: the browser talks to the API through the web server.
2. Open `http://localhost:3000/match` and choose **Play a friend → Open a room**. You manage Blue.
3. Send the invite link shown with the room code. It uses this computer's Wi-Fi address (for example `http://192.168.1.20:3000/match?room=K7QX2M`) even if you opened the page as localhost. If it does not open, try the other addresses listed under it.
4. Your friend opens the link, enters a name and joins as Red. Each round is played once both of you have sealed orders; neither sees the other's orders until full time.

If the other device cannot connect:
- check that both devices are on the same network, not a guest network that isolates devices;
- when macOS asks whether Node may accept incoming connections, allow it. Otherwise check System Settings → Network → Firewall.

Rooms live in the API's memory: restarting `npm run api` ends them.

## Languages

Use the header selector for English, Azerbaijani, Turkish or Russian. The choice persists and applies to setup, tactical guidance, replays, analysis and backend messages. See [the i18n guide](docs/I18N.md) for catalogs, API negotiation and adding new messages. Verify translation coverage with `npm run check:i18n`.
