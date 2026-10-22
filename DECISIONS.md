# Tactical Arena — Decision Register

**Last updated:** 2026-10-21. This register is the explicit source of truth for project decisions. Any change requires rationale and project-owner approval.

| ID | Decision | Status | Rationale |
|---|---|---|---|
| D-001 | Browser-first, desktop and responsive mobile | LOCKED | Faster access and one codebase |
| D-002 | 11v11 starting immediately, represented by 22 independent entities | LOCKED | Full football formations and roles are foundational |
| D-003 | Simultaneous, concealed orders; continuous possession resolution | LOCKED | Central PvP mind-game identity |
| D-004 | 10 tactical rounds × 9 simulated minutes | LOCKED | Gives proper 45' halftime and sufficient decisions |
| D-005 | Starting XI and ratings public; exact orders concealed until full time | LOCKED | Tactical inference without blind play |
| D-006 | Tactical effects arise from positions/actions, not canned counter bonus | LOCKED | Preserves genuine football intelligence |
| D-007 | Zone-based engine v0 with 20 zones | LOCKED FOR SPIKE | Affordable tactical proof before detailed spatial modeling |
| D-008 | Five team controls plus formation/role defaults for spike | LOCKED FOR SPIKE | Deliberately limited experiment, NOT full design ceiling |
| D-009 | Ten-ish advanced team controls, targeted roles and conditional plan | TARGET | Competitive depth after Gate A |
| D-010 | Three fictional balanced squad archetypes | LOCKED FOR SPIKE | Testing without roster-economy complexity |
| D-011 | Reproducible seeded engine and audited event/replay traces | LOCKED | Debugging, fairness, learning and balance testing |
| D-012 | 1–100 player attributes, no literal rating=probability interpretation | LOCKED | Footballer identity and transparency |
| D-013 | Explain observations during play; reveal exact tactics afterward | LOCKED | Preserve secrecy and comprehension |
| D-014 | Match-only form, consistency, leadership, captaincy, traits | DEFERRED | Add after core tactics show measurable value |
| D-015 | Analyst Focus as optional historical report | EXPERIMENT LATER | Avoid mandatory informational advantage |
| D-016 | No permanent ranked power progression | LOCKED | Competitive fairness |
| D-017 | Live PvP prioritized; async compatible design, async delivery deferred | LOCKED FOR SPIKE | Protect primary experience and development focus |
| D-018 | Results decide winning/rank; chance quality is diagnostic | LOCKED | Prevent optimizing rating via xG |
| D-019 | 30 s planning, 15–20 s highlights | TEST | Target 8–10 real minutes, subject to usability |
| D-020 | Full spatial engine and PixiJS visuals after zone prototype | DEFERRED | Do not pre-commit expensive geometry before fun validated |
| D-021 | No paid packs, stat advantages, or paid scouting | LOCKED | Fairness and product positioning |
| D-022 | Conditional plans respond only to observed match situations | TARGET | Mind games without cheating |

## Product-design questions intentionally open
- Should the eventual game have 10 or 12 tactical phases? Start 10, test and compare.
- Which of the five tactical settings most meaningfully drives real football counterplay?
- How many simultaneous major tactic changes are manageable without coordination restrictions?
- When do shot chance-quality calculations become calibrated enough to use the label xG?
- Which role/target/conditional controls justify their cognitive cost?
- Does live gameplay retain attention better than asynchronous play in this audience?

## Change protocol
For each decision change, append date, owner approval, affected files, reason, expected gameplay impact, and migration/testing steps. An agent's implementation preference is not approval.
