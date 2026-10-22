# 01 — Product Charter and User Journeys

## 1. Executive decision
Proceed with a four-week, stage-gated technical and gameplay experiment. No full-platform commitment until we see evidence of understandable, skill-influenced, repeatable human play.

## 2. Product thesis
Tactical Arena is a browser-first 11v11 football strategy game. Two people play **at the same time** by submitting concealed tactical orders for the same upcoming match segment. Players do **not** manually dribble or move footballers like a board game; they coach a team whose members respond according to their attributes, positions, roles, and match context.

**Core loop:** Observe → hypothesize → secretly commit → watch the football consequences → learn → adapt.

**Competitive promise:** Better understanding and decisions increase *expected* success across multiple matches; they do not guarantee an individual win.

## 3. Intended audience
1. **Primary:** Football-aware strategy fans who understand formations, pressing, width, buildup, transitions, and substitutions.
2. **Secondary:** Competitive strategy players who enjoy prediction, hidden orders, and counterplay.
3. **Secondary:** Casual football fans who want a quick match against a friend and rely on tactical presets.

Design for the primary audience's depth while making the interface accessible to the other two groups.

## 4. Player value
- Every opponent presents a different tactical problem.
- Squad composition changes the tools available to solve it.
- Choices visibly affect space, pressure, chance creation, and fatigue.
- Wins, losses, and tactical explanations motivate rematches.
- Accounts provide identity and achievement, **not ranked stat superiority**.

## 5. New user journey — target experience, not spike scope
1. Visit web landing page. Understand the promise within seconds.
2. Make one tactical decision in an ungated scenario within 30 seconds.
3. Choose one of three readily understandable squads and a tactical preset.
4. Play a clearly labeled guided AI match; contextual guidance is optional.
5. Challenge a friend or enter the single casual queue; don't disguise AI opponents as people.
6. Create account to save match history, manager identity, unlock cosmetics, and later join ranked.
7. Review one useful tactical insight and invite a rematch.

**Spike simplification:** Manual local/hotseat two-manager interface or simple private match is acceptable. Full onboarding, matchmaking, and profiles are not necessary.

## 6. Returning user loop — target experience
Dashboard (record, saved plan, recent match) → choose squad or saved plan → opponent reveal → plan → play live duel → review tactical timeline → tweak and rematch. Account levels, achievements, and cosmetics reinforce but must not replace the match loop.

## 7. Game modes and priority
| Mode | Role | When |
|---|---|---|
| Local/hotseat or private two-manager testing | Validate football tactics | Four-week spike |
| Guided AI practice | Safe onboarding | After spike |
| Live friend challenge | Core social PvP | First online alpha |
| Casual online matchmaking | Broad replayable PvP | Beta after liquidity test |
| Ranked | Competitive ladder | After engine is balanced, anti-abuse exists |
| Async simultaneous-order matches | Cold-start mitigation | Later experiment; shared engine architecture only now |
| Tournaments, custom squad draft | Expansion | After core retention |

## 8. Locked decisions
- **Web first** (React/TypeScript; phone browser must remain usable).
- **11v11** from the beginning: 22 distinct players with stats and roles; the spike may model positions as zones.
- **1v1 simultaneous secret orders**; changes resolve for both teams together.
- **90 simulated minutes**, **10 rounds of 9 minutes**, with a halftime between rounds 5 and 6. This replaces the earlier 9×10 structure to align with 45'.
- Starting XI, player attributes, visible captain/traits (when implemented), and *observed* formation are public.
- Current/future exact instructions and conditional plans are hidden until the match ends.
- Draws are allowed in regular matches; knockout resolution comes later.
- Ratings 1–100 represent ability, **not literal action-success percentages**.
- Ranked squads must have equal access and resource constraints. No purchased or earned performance advantages.
- Post-match tactical timeline and understandable observed-event explanations are core requirements.
- Reproducible seeded simulation and server ownership of authoritative outcomes.

## 9. Hypotheses to test
- Nine simulated minutes per round produce sufficient feedback and allow responsive adjustments.
- A 30-second planning timer and approximately 15–20-second highlight playback create an 8–10-minute match including setup and halftime.
- Five tactical controls in the spike are enough to demonstrate *potential* for counterplay, but **not necessarily enough for the eventual game**.
- A zone-first engine can reveal meaningful tactical differences without continuous player movement.
- Well-designed contextual prompts may help novices without revealing secret strategies.

## 10. Explicit later systems
- Extend from five team controls to approximately 8–10 plus formation, roles, targeted assignments, conditional plans, and substitutions.
- Move from zone-based decisions to continuous 2D positions for each player; same public engine interface.
- Add one meaningful signature trait per footballer, captain/leadership, capped match form, and consistency variance **after core balance**.
- Analyst Focus may provide optional reports based on historical observations; test whether it adds value before adopting.
- Full replay, ranked, XP/cosmetics, tournament support, salary-cap drafting.

## 11. Business risk statement
The highest risk is a game with beautiful systems but no desire to rematch. The next highest are players not understanding why events happened, too little strategic depth, and insufficient people online for live play. Validate gameplay before building broad platform features.

## 12. Decision gate
Only advance beyond the spike when (a) the engine is internally sound, (b) policies capable of observing and adapting exhibit a genuine edge under fair test conditions, and (c) early human matches produce understandable outcomes and evidence of replay interest. Small-sample findings guide iteration; they do not prove market demand.
