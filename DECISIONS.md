# Tactical Arena — Decision Register

**Last updated:** 2026-10-22. This register is the explicit source of truth for project decisions. Any change requires rationale and project-owner approval.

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
| D-023 | Server is Java 17 + Spring Boot 4; the engine is ported to a pure Java module (`backend/engine`) and the TypeScript engine is retired | APPROVED (owner, 2026-10-22) | Single authoritative implementation; port verified bit-identical (RNG + fixtures) against Week 1 golden vectors |
| D-024 | Web client is Next.js (App Router) + TypeScript + Chakra UI v3 with an Apple-inspired theme | APPROVED (owner, 2026-10-22) | Owner stack choice; consistent with D-001 |
| D-025 | Tests: JUnit 5 for engine/API, Vitest for web; only crucial business cases | APPROVED (owner, 2026-10-22) | Owner preference; engine invariants live next to the engine |
| D-026 | Web and API skeletons built ahead of Week 4: read-only fixture preview, no gameplay UI, rooms, DB or auth | APPROVED (owner, 2026-10-22) | Scaffolding only; Week 4 scope unchanged |
| D-027 | Coordinate frames: absolute pitch with RED stored as a 180° rotation; zones in the owning team's frame; `PlayerState.slot` binds each player to a formation slot (slot 0 = GK) | PROPOSED | Makes Week 1's implicit convention explicit; fixes unchecked order-formation/slot consistency |
| D-028 | Coarse offside: line = second-last defender (and ball); 1 m tolerance; ±3.5 m run-timing jitter on through balls only; offside → free kick to nearest defender | PROPOSED | High lines need a cost (02 §9); deliberately approximate |
| D-029 | Restarts: kickoff resets both sides to formation anchors in their own half (after goals, at 0' and 45'); goal kick after a miss; keeper holds after a save; offside free kick. Durations in `Timing` | PROPOSED | Minimal restart set for continuous play |
| D-030 | Turnovers: a failed pass is intercepted by the opponent nearest the pass line if within 7 m; otherwise the loose ball goes to whichever side arrives first (logistic on arrival-time gap) | PROPOSED | Possession can flip repeatedly within a round from spatial context |
| D-031 | Fatigue: drain per second + per metre moved, scaled by stamina; no performance effect above 60% energy, linear to −25% at 0; no halftime recovery; keepers drain at 30% | PROPOSED | Pressing/sprinting cost energy proportionally (02 §9) |
| D-032 | Choice vs execution: softmax over utility picks the intention; logistic models resolve success. Tactics only move targets and preferences (see note below), never success probabilities | PROPOSED | Implements D-006 and 03 §6 |
| D-033 | Role tendencies: strikers converge centrally in possession; carries in the attacking half head toward goal | PROPOSED | Without them 4-4-2 strikers only shot from wide angles (lost ~53/60 vs 4-3-3) |
| D-034 | Possession, positions and energy persist across round boundaries; the last action of a round is clamped to 540 s; the after-regain window resets at a round boundary | PROPOSED | Continuous match context across rounds |
| D-035 | Chance quality is conditional on distance, lateral angle, pressure, finishing and the keeper's shot-stopping; 40% of non-goals are on target; keeper hold chance depends on handling | PROPOSED | Uncalibrated; labelled "chance quality", not xG |
| D-036 | Week 3 (TA-014 – TA-019) authorised; stop again before Week 4 | APPROVED (owner said "Continue" after the Week 2 report, 2026-10-22) | Stage gate in 04_BUILD_PLAN |
| D-037 | `ReplayFrame` carries `possessionTeamId` | PROPOSED | Who has the ball is visible on the pitch; bots and the replay UI need it |
| D-038 | Bots: `Policy` + `PolicyContext` (public view, own orders, public history only), each with its own seeded stream; PASSIVE, RANDOM, REACTIVE, COUNTER, STATIC | PROPOSED | Same information and permissions as a human (TA-014/015); reflection test guards the barrier |
| D-039 | COUNTER's perception thresholds are set at midpoints of observable scales measured against passive opponents | PROPOSED | A human learns these by watching; never set from bot-vs-bot results |
| D-040 | Batch methodology: paired side-swapped seeds, pair = unit, 95% normal CIs, holdout seeds ≥ 1,000,001 with unseen squad pairings, reproducible rows | PROPOSED | TA-016/017; avoids side and seed confounding |
| D-041 | Posture is a defensive setting: full shift out of possession, ×0.3 in possession | PROPOSED | 0.2.0 kept LOW teams deep while attacking (2 shots/game) |
| D-042 | Defending block: base shift +9.4 m, ball-follow 0.5, 6.3 m depth floor, vertical compactness ×0.6/0.8/0.95 by posture → lines ≈ 17/27/35 m | PROPOSED | 0.2.0 lines were 6/19/29 m; LOW sat on its goal line |
| D-043 | Defending the own third: at least 3 players engage the ball; others mark goal-side of attackers within 15 m; lateral squeeze up to 50% | PROPOSED | Pure zones left the centre empty; strikers walked in from 4 m |
| D-044 | Through balls only when ≥ 19 m lies behind the line | PROPOSED | A deep line has no space in behind; the keeper claims it |
| D-045 | Shot blocking: each outfield defender within 2 m of the shooter→goal line costs −0.4 logit chance quality; count is public evidence (`blockers`) | PROPOSED | Packed defences must matter spatially, not via a posture bonus |
| D-046 | Sprinting metres (pressing, marking) cost 2× energy | PROPOSED | HIGH pressing cost almost nothing in 0.2.0 |
| D-047 | 2 s reaction delay for the side that has just lost the ball | PROPOSED | Instant counter-pressing over-rewarded pressing near goal |
| D-048 | Role tendencies: strikers ignore attack focus; CM/AM support 8 m behind the ball in the attacking half; wingers move 40% toward the box when the ball is in the final third | PROPOSED | Focus dragged strikers wide; shots were ~95% strikers |
| D-049 | Passing/offside retune: long passes −0.55 logit per 10 m (bias raised), run-timing jitter 2.5 m, DIRECT runners 1.2 m short of the line | PROPOSED | DIRECT was nearly free; 17 offsides/game under DIRECT |
| D-050 | First-half kickoff is a coin toss from the fixture seed (MurmurHash3 finaliser), not always BLUE | PROPOSED | Removes a fixed side asymmetry (Week 3 D7); Mulberry32's first output was correlated across nearby seeds |
| D-051 | After-regain changes shape for 12 s: COUNTER pushes full-backs and CM/DM 12.6 m forward; SECURE keeps the back line ≤ 31 m and CM/DM ≤ 47 m (rest defence) | PROPOSED (owner chose this direction, 2026-10-22) | SECURE previously bought no defensive security (Week 3 D2) |
| D-052 | Outlets: strikers hold ≥ 48 m out of possession; clearances aim at the most advanced forward within 60 m with a ball-control vs defending duel; under pressure in the own third a team may clear into touch (throw-in, 12 s); clearances are scored with the same progress/risk terms as passes | PROPOSED (owner chose this direction, 2026-10-22) | Deep regains had no way out (Week 3 D1) |
| D-053 | Defending block follows the ball forward only by posture (LOW 0, MID 0.4, HIGH 1.0); outside the own third, free defenders lean 60% toward goal-side of the nearest attacker *in front of them* within 10 m | PROPOSED | MID blocks pushed into the opponent's box; receivers between the lines were never engaged |
| D-054 | Choice model adds a loss cost: −3.0 × (1 − success) × closeness of the likely loss point to the own goal (within 37 m) | PROPOSED | Players treated an interception at their own box like one at midfield |
| D-055 | Squad modifiers rebalanced: POSSESSION pace −4, passing +5, control +5, finishing −3, defending −2; COUNTER pace +8, passing −2, control −1, finishing +2, defending +3, stamina +4 | PROPOSED | Measured equal within ±0.013 points share (600 pairs); Week 3 D3. Week 1 golden test now checks attributes for BALANCED players and keepers only |
| D-056 | Late runs: with the ball in the final third the nearest CM/AM runs to 12.6 m from goal | PROPOSED | Shots were ~89% strikers (Week 3 D6) |
| D-057 | Offside retune: runners up to 1 m beyond the line can still be played in behind (they check the run); timing jitter 2 m | PROPOSED | Without it DIRECT's runners on the line were filtered out and DIRECT played fewer through balls than SHORT |
| D-058 | The 2 s reaction delay applies only to players caught ahead of the ball; those already goal-side recover at once | PROPOSED | Goals from own-third turnovers were 65% of all goals |
| D-059 | Set pieces: corners from deflected misses (60%) and parries behind (50%); deliveries are an aerial duel (best finisher vs best defender) → header; 20% of challenges are fouls (×0.25 inside the area) → free kick or penalty; central free kicks within 28 m are 50% shot over a wall, else crossed; players walk into set-piece positions (no teleport). Summary gains `corners` and `foulsCommitted` | PROPOSED (owner chose to add set pieces, 2026-10-22) | Goals had no set-piece source |
| D-060 | Pass completion weights receiver pressure ×6.0 (was 0.5), base raised to keep completion ≈ 87% | PROPOSED | A crowded receiver area barely mattered, so dense blocks did not make entries harder |
| D-061 | Hold the line: out of possession outfielders do not drop deeper than 19.4 m unless the ball is within 5.2 m of that depth | PROPOSED | Ball-follow pulled back lines onto the six-yard line with the ball 20 m out; main fix for LOW |
| D-062 | After-regain retune: COUNTER progress boost ×1.4 (was ×1.8); COUNTER commits full-backs and CM/DM 18.9 m forward (was 12.6 m) | PROPOSED | COUNTER was a free win; its risk now comes from the exposed shape |
| D-063 | Through balls need ≥ 23 m of space behind the line (was 19 m) | PROPOSED | Stronger receiver-pressure term made free runners too attractive |
| D-064 | No fabricated movement: restart takers walk to the spot (corner flag, touchline, penalty spot, centre spot) and the restart event fires when it is taken; after a goal both sides walk back into kickoff shape; goal kicks are taken where the keeper stands; players winning or collecting a loose ball move at most 2 s of top speed, beyond that the ball travels to them; a replay keyframe is recorded at every restart. Only the 0'/45' kickoff line-ups are placed | PROPOSED (owner chose "fix all teleports", 2026-10-22) | Replays must show only real movement; corner takers previously jumped ~40 m. Guarded by a no-teleport invariant test (verified to fail on the old engine) |
| D-065 | Attacking role tendencies: with the ball wide in the final third the far-side winger attacks the far post; the second-nearest CM/AM arrives at the edge of the box | PROPOSED | Striker dependence (Week 3 D6) |
| D-066 | Defending the striker: outside the own third free centre-backs slide sideways (70%) toward a level attacker within 12 m while holding their line; receiver pressure counts only above 0.15 | PROPOSED | Strikers received ~65 final-third passes per game unchallenged |
| D-067 | Outlet balls aim at the forward with the best depth + space (400 units per metre of space, up to 10 m) instead of always the most advanced | PROPOSED | A marked striker was always the outlet |
| D-068 | 4-4-2 wide players are wide midfielders (CM category, support runs) instead of wingers; 4-3-3 stays the exact Week 1 port reference in the golden test | PROPOSED (owner allowed 4-4-2 / 4-2-3-1 anchor tuning, 2026-10-22) | 4-4-2 beat 4-2-3-1 0.579; now ≈ 0.5 |
| D-069 | Open-play aerial duels: a LONG or SWITCH pass whose receiver has an outfield defender within 3.5 m is a header contest (receiver control vs defending, bias +0.4); a lost duel gives a contested second ball. Evidence `aerialDuel` / `headerWon` | PROPOSED | DIRECT had no counter in the air |
| D-070 | A striker with an opponent within 3.5 m drifts ≈ 13.6 m sideways away from him, dragging the marker and opening the centre | PROPOSED | Man-marking the striker scored 0.77; now ≈ 0.48 and still cuts the striker's chance quality by ~27% |
| D-071 | COUNTER bot: changes a setting only when both of the last two rounds agree; scoreline overrides late (chase: DIRECT + COUNTER; protect: SECURE + NARROW); thresholds re-derived per D-039 | PROPOSED | It chased noise against RANDOM |
| D-072 | Balancing method: coordinate-descent search over documented coefficients, objective = every single-control option vs PASSIVE defaults near 0.5 (LOW, HIGH, DIRECT, SHORT, COUNTER regain, mark striker) + goals ≈ 2.6 + pass completion ≤ 86%, common seeds; squads, formations, matrices, policies and holdout are held out. Resulting balance-0.6.0 values: receiver pressure ×10.5, pass bias 4.1, long-pass −0.5/10 m, hold line 20.5 m, LOW compactness 0.34, COUNTER progress ×1.23 and 25 m commit, shot bias 2.3, offside jitter 2.6 m, aerial radius 3.5 m | PROPOSED | Hand-tuning six coupled numbers did not converge |
| D-073 | Squad modifiers re-balanced again: POSSESSION pace −2, passing +7, control +6, finishing −2; COUNTER pace +5, passing −3, control −3, finishing +1, stamina +3 | PROPOSED | COUNTER squad had become strongest after the movement fixes |
| D-074 | Week 4 starts with a match viewer (`/match`): pick squads, formations and a fixed plan or bot per side; the server simulates all 90 minutes; the client replays it round by round with arrows, key events, per-round stats, and both plans revealed at full time. Two-manager hotseat planning comes later | APPROVED by owner 2026-10-28 ("Match viewer first") | Lets people watch and judge real matches before the playable client |
| D-075 | Viewer contract: `POST /api/matches` returns only public shapes (fixture projection, per-round summaries, events, the D-076 broadcast track, end-of-round projection); `POST /api/matches/reveal` re-simulates the same setup (deterministic) and returns the orders per round. Both run to full time before responding, so nothing is stored and the reveal never precedes full time. The client requests the reveal only when its replay clock reaches 90′ and refuses a replay carrying plan fields. `MANUAL` = one fixed plan for all ten rounds. Players move only by linear interpolation between recorded frames (frames sharing a second are spread across it) | APPROVED by owner 2026-10-28 | Keeps the information barrier and "no fabricated movement" in the UI |
| D-076 | Viewer broadcast track: the engine also records, per round, a viewer-only `Broadcast` (frames every ≤1 s at 0.1 s resolution, ball flights, phases, holder, event cues). Each action's instant resolution is staged over the start of the movement window that follows it: the ball travels along the events' points at display speeds (pass 16, long 21, through 18, cross 20, clearance 22, shot 28, header 14, carry 6.5, loose 12 m/s; compressed to fit the window), and players repositioned by a resolution ease onto their engine path at ≤ 7.5 m/s. Dead balls go out (shots that miss end wide of the post on the goal line, a display-only point) and are placed at the restart spot as a cut; stoppages and set pieces have explicit phases. It only reads the simulation (no RNG, no state writes) and never feeds policies or the lab; `ReplayFrame` keyframes are unchanged. Verified outcome-neutral: 40 fingerprinted matches identical before/after. Key-moment text for ball wins now states the real location ("Blue won the ball 23 m from Red's goal…") instead of two generic, seemingly contradictory sentences. The client draws tokens nudged apart by at most 4 m for legibility (display only) | APPROVED by owner 2026-10-28 | Fixes viewer bugs 1–9 reported 2026-10-28 (reports/week4/VIEWER_FIXES.md) without changing any match |
| D-077 | Laws at restarts and space around the ball (balance-0.6.1): opponents keep 9.15 m from the ball at free kicks, corners and offside free kicks and 2 m at throw-ins, and stay outside the penalty area at goal kicks (targets pushed out; anyone already inside backs off from where he stands); the referee waits up to 10 s more while players walk out; direct free kicks now walk (the wall forms) instead of freezing. Pressers aim 1.5 m goal-side of the ball and markers 2.1 m (`Pressing.standOffMeters`, `markGapMeters`); right after an action and after every move, an opponent inside 1 m of the ball carrier steps out to 1 m (`Movement.minCarrierGapMeters`). Man-marking: one fixed defender per round (formation slot nearest the target's), active only while the target is in the own half within 25 m of his zone (`markLeashMeters`), and never deeper than the rest of his back line, so marking no longer breaks the offside line. Measured: encroachments 2 in 10,544 restarts, 3 attackers in the box in 1,592 goal kicks, 0 opponents within 1 m of the carrier at keyframes; marking a 4-4-2 striker vs PASSIVE 0.21 → ≈0.43, the owner's 2026-10-28 plan with marking 0.07 → 0.33 | APPROVED by owner 2026-10-28; implemented in balance-0.6.1 | Players stood on the ball at free kicks and in the box at goal kicks; marking a striker conceded 5 goals a game |
| D-078 | Round-by-round play against a bot: `POST /api/matches/play` takes the setup (one side `MANUAL`) and that side's orders for rounds 1..k, replays them deterministically (`ScriptedPolicy`) and returns round k only (public shapes); `POST /api/matches/play/reveal` returns both plans once all ten rounds are submitted. The bot sees only public history, so earlier rounds never change when a round is added. Caveat: the server is stateless and the engine deterministic, so someone scripting the API could preview the bot's next decision; acceptable for a single-player test client, not for competitive play (that needs server-held match state) | Feature APPROVED by owner 2026-10-28; contract PROPOSED | You can react: change orders at every round and at half time |
| D-079 | Lab additions: `marking` (cost of man-marking each opposing striker against 4-3-3 / 4-4-2 / 4-2-3-1, PASSIVE and COUNTER, plus the owner's plan) and `scales` (D-039 perception scales and their midpoints, reproducible); `realism` reports the restart laws. COUNTER thresholds re-derived for 0.6.1 with `lab scales` (they moved by < 0.03) | PROPOSED | Re-validation needs these measured, not remembered |
| D-080 | Press roles and spacing (balance-0.6.2): the nearest presser engages 1.5 m from the ball on its line to his own goal centre; in the own third the second doubles up 3 m from the ball across that line on the inside, elsewhere he blocks the pass to the carrier's most advanced teammate (40% of the way); the third covers 5 m from the ball on the line to goal (`Pressing.doubleMeters`, `coverDepthMeters`, `laneBlockShare`). Pressure is full within 3 m and falls linearly to 0 at 8 m (`engagedMeters`; was linear from 0 m). In open play outfield teammates' targets keep ≥ 2 m apart (`Movement.minTeammateGapMeters`; carrier, engaging presser and man-marker keep theirs); a forward waiting on the line steps sideways to 1.5 m from a defender, and a tracking centre-back stands 1.5 m inside the striker's shoulder (`shoulderGapMeters`, replaces `lineTrackPull`). Re-tuned per D-072: `Shooting.bias` 2.3 → 2.15; squad modifiers COUNTER pace +5 → +1, POSSESSION passing +7 → +13 (supersedes D-073 for those two). Measured: teammates within 1.5 m 50.1% → 1.7% of open-play keyframes, 3+ defenders within 4 m of the ball 21.1% → 1.0%, goals 2.62 | PROPOSED (owner asked for the fix, 2026-10-29) | Three pressers stood on one spot (the pile was the tackle); defenders stood on top of forwards |

### D-032 note — exactly how each control acts (balance `balance-0.6.2-unvalidated`)
| Control | Movement / positioning effect | Choice-preference effect |
|---|---|---|
| Buildup | Runners hold 9.5 / 4.2 / 1.3 m short of the opponent line (SHORT / MIXED / DIRECT) | Preferred pass length 10 / 16 / 28 m |
| Defensive posture | Out of possession: block shifted −9.4 / 0 / +9.4 m from the D-042 base, compacted ×0.6 / 0.8 / 0.95, follows the ball into the opponent half ×0 / 0.4 / 1.0; ×0.3 of the shift in possession; pressers 1-0 / 2-1 / 2-2 (own half – opponent half), at least 3 in the own third, in roles (engage, double up or block a pass, cover; D-080) | — |
| Attacking focus | Off-ball midfielders/wingers shift ±7.5 m laterally, or squeeze toward the centre (×0.75); strikers unaffected | +0.4 utility for receivers in the focus lanes |
| Defensive width | Out-of-possession lateral spread ×0.65 / 0.8 / 0.95 | — |
| After regain | For 12 s: COUNTER pushes full-backs and CM/DM 25 m forward; SECURE holds the back line ≤ 31 m and CM/DM ≤ 47 m | For 12 s after winning the ball: progress ×1.23 (COUNTER) or safety ×1.8 (SECURE) |
| Mark player | One fixed defender (formation slot nearest the target's) shadows him 2.1 m goal-side and sprints, only in the own half within 25 m of his zone and never deeper than the rest of his back line (D-077) | — |
| Target defender | Runners drift halfway toward the target's channel | +0.35 utility for passes into his area |

Each effect is checked by a controlled experiment in `TacticalBehaviourTest` (neutralising the effects makes those tests fail, verified 2026-10-22) and measured at scale in `reports/week3/balance-0.3.0/sweep`.

### Week 2 simplifications (explicit, per 04 §2)
- Zone-level spatial model with straight-line movement; no physics, no ball flight time, no aerial duels or headers.
- Set pieces are approximate (D-059): no cards, injuries, substitutions, aerial ratings (finishing/defending stand in), indirect free kicks or advantage.
- Kickoff line-ups at 0' and 45' are placed (pre-play); every other restart is walked (D-064).
- A restart whose set-up walk is cut short by the end of a round is taken where the taker stands (about one in three matches); fixing it needs the pending restart carried across rounds in `MatchState`.
- A player who recovers a loose ball moves at most 2 s of top speed toward it; the ball covers the rest (D-064).
- Offside is only judged for through balls; ordinary passes to players clearly beyond the line are simply not chosen.
- Shots: one probability per attempt; no blocks, deflections or set-piece shots; rebounds go to whoever arrives first.
- Keepers have no outfield ratings; fixed proxies (pace 50, finishing 20, stamina 70) are in the config.
- Carries are ~9.5 m steps (≈ 380 per match in 0.3.0); possession changes ≈ 280 per match.
- Outlets are approximate (D-052): one-step long ball to the most advanced forward, clearance into touch; no corners, free kicks other than offside, or aerial-specific ratings.

### Calibration snapshots — exploratory, NOT validation

**balance-0.6.2** (current): 900 mirrored matches → 2.62 goals, 26.2 shots, 0.102 chance quality per shot, 86.6% pass completion, 9.8 corners, 29.0 fouls, 0.07 penalties, 2.76 offsides; 20.9% of goals from possessions won in the opponent's defensive third, 32.7% from set pieces; strikers take 69.8% of shots; teammates within 1.5 m in 1.7% of open-play keyframes. No plan has a minimum ≥ 0.50 in the 18-plan matrix (best 0.49; DIRECT in every top plan); BALANCED-NARROW weakly dominant in the focus matrix. See [reports/week4/ITERATION_5_BALANCE_0.6.2.md](reports/week4/ITERATION_5_BALANCE_0.6.2.md).

**balance-0.6.1** (superseded): 900 mirrored matches → 2.68 goals, 23.8 shots, 87.9% pass completion, 8.4 corners, 26.7 fouls, 0.12 penalties, 3.15 offsides; 30.7% of goals from possessions won in the opponent's defensive third, 35.0% from set pieces; strikers take 72.9% of shots; restart laws: 4 encroachments in 31,930 restarts, 13 attackers in the box in 4,897 goal kicks. DIRECT-HIGH-COUNTER weakly dominant in the 18-plan matrix. See [reports/week4/ITERATION_4_BALANCE_0.6.1.md](reports/week4/ITERATION_4_BALANCE_0.6.1.md).

**balance-0.6.0** (superseded): 900 mirrored matches → 2.84 goals, 23.8 shots, 88% pass completion, 8.6 corners, 27.5 fouls, 0.11 penalties, 3.0 offsides; 33.9% of goals from possessions won in the opponent's defensive third, 33.2% from set pieces; strikers take 73.6% of shots. See [reports/week3/ITERATION_3_BALANCE_0.6.0.md](reports/week3/ITERATION_3_BALANCE_0.6.0.md).

**balance-0.5.0** (superseded): 900 mirrored matches → 2.50 goals, 24.6 shots, 0.099 chance quality/shot, 88% pass completion, 9.2 corners, 26 fouls, 0.28 penalties; 23.9% of goals from possessions won in the opponent's defensive third, 35.8% from set pieces. See [reports/week3/ITERATION_2_BALANCE_0.5.0.md](reports/week3/ITERATION_2_BALANCE_0.5.0.md).

**balance-0.4.0** (superseded): mirrored BALANCED 4-3-3 → 2.2 goals, ~25 shots, 83% pass completion, 3.6 offsides per match; 65% of goals come from possessions won in the opponent's defensive third (main open defect). See [reports/week3/ITERATION_1_BALANCE_0.4.0.md](reports/week3/ITERATION_1_BALANCE_0.4.0.md).

**balance-0.3.0** (superseded): mirrored BALANCED 4-3-3, 200 matches → 2.13 goals, 21.4 shots, 0.099 chance quality/shot, 83.5% pass completion, 4.0 offsides per match. Full Week 3 results, defects D1–D8 and reproduction steps: [reports/week3/WEEK3_REPORT.md](reports/week3/WEEK3_REPORT.md).

**balance-0.2.0** (Week 2, superseded):
100 headless matches per row, static default orders, `balance-0.2.0-unvalidated` (W/D/L is from BLUE's side):

| Matchup | Goals/match | Shots/match | Pass completion | W/D/L |
|---|---:|---:|---:|---|
| BALANCED 4-3-3 vs BALANCED 4-3-3 (mirror) | 1.69 | 21.3 | 81.0% | 31/37/32 |
| BALANCED 4-3-3 vs BALANCED 4-4-2 | 1.74 | 21.2 | 79.5% | 32/34/34 |
| BALANCED 4-4-2 vs BALANCED 4-3-3 | 1.86 | 21.1 | 79.3% | 42/25/33 |
| POSSESSION 4-3-3 vs COUNTER 4-4-2 | 1.87 | 21.3 | 79.3% | 42/36/22 |

No uncertainty intervals or paired side swaps yet (Week 3, TA-016/017). The POSSESSION–COUNTER gap is a candidate squad imbalance to investigate, not a finding.

## Product-design questions intentionally open
- Should the eventual game have 10 or 12 tactical phases? Start 10, test and compare.
- Which of the five tactical settings most meaningfully drives real football counterplay?
- How many simultaneous major tactic changes are manageable without coordination restrictions?
- When do shot chance-quality calculations become calibrated enough to use the label xG?
- Which role/target/conditional controls justify their cognitive cost?
- Does live gameplay retain attention better than asynchronous play in this audience?

## Change protocol
For each decision change, append date, owner approval, affected files, reason, expected gameplay impact, and migration/testing steps. An agent's implementation preference is not approval.
