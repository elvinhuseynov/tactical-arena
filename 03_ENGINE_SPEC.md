# 03 — Tactical Mechanics and Engine Contract

**Status:** Architecture baseline for Week 1, with deliberately open balance coefficients. This is a technical specification for a prototype, not a claim that the simulation is already calibrated.

## 1. Design principles (non-negotiable)
1. **Pure deterministic core:** same complete starting state, engine version, validated orders, and RNG state → byte-equivalent canonical outcome.
2. **Individual identity:** 22 independently represented footballers on the field from the first prototype.
3. **Spatial causality:** tactics alter positions and action selection. They never inject arbitrary goal/win bonuses just for choosing a "counter" label.
4. **Continuous possession:** an attack may turn into a counterattack at any moment; action chains need not alternate sides.
5. **True replay data:** browser animation comes from resolved zone movements/events, not from unrelated fabricated animations.
6. **Evidence before interpretation:** explanation labels are derived from recorded event circumstances; public text cannot expose current or future concealed orders.
7. **Headless execution:** thousands of matches run without a UI, database, network, or wall clock.
8. **Versioned tuning:** engine revision, data-set revision, and balance-config hash attached to each completed match.

## 2. Zone geometry — Engine v0
Use a **20-zone logical pitch**, plus normalized coordinates for display and approximate offside calculations:

- Five lateral lanes: `LEFT_WIDE`, `LEFT_HALF`, `CENTER`, `RIGHT_HALF`, `RIGHT_WIDE`.
- Four longitudinal bands from the team's perspective: `DEFENSIVE`, `BUILDUP`, `ATTACKING`, `FINAL_THIRD`.
- Physical dimensions as display reference: 105 m × 68 m, but prefer normalized integer coordinates (`0..10000` x and y) inside the deterministic engine.
- Each player has an anchor zone and an approximate coordinate or offset within it. A defender, central midfielder, and winger can occupy the same zone but remain distinct agents.
- Team orientation is normalized for strategy; output positions are transformed for each display direction.
- Players move between connected/nearby zones at rates constrained by role, tactic and pace. They do **not** instantaneously teleport on every pass.
- Zone capacity is not hard limited, but congestion and numerical superiority affect action options.
- A pass can reach nonadjacent zones if there is a physically plausible lane/distance and pass type.

### Why zones, not hard-coded counter matrices?
A press alters forward defender locations and available pressure. A direct instruction makes longer passes more likely **when feasible**. The resulting opportunity arises from the available space, footballer ability, defensive recovery and chance quality. No tactic has a guaranteed win against another.

## 3. Canonical contract (suggested)

> **2026-10-22 (D-023):** the engine is now Java. The canonical contract is the record set in `backend/engine/src/main/java/com/tacticalarena/engine/model`; `simulateRound(MatchState, Map<TeamId, ManagerOrders>, EngineBalanceConfig)` lives in `sim/RoundSimulator`. `packages/contracts` mirrors only the public shapes for the web client. The TypeScript below is kept as the original design sketch.
```ts
type TeamId = 'BLUE' | 'RED';
type Lane = 'LEFT_WIDE' | 'LEFT_HALF' | 'CENTER' | 'RIGHT_HALF' | 'RIGHT_WIDE';
type Band = 'DEFENSIVE' | 'BUILDUP' | 'ATTACKING' | 'FINAL_THIRD';
type FormationId = '4-3-3' | '4-4-2' | '4-2-3-1' | '4-1-2-1-2' | '4-1-4-1' | '3-5-2' | '3-4-3' | '5-3-2' | '5-4-1'; // D-092

type OutfieldAttributes = {
  pace: number; passing: number; ballControl: number;
  finishing: number; defending: number; stamina: number;
};
type KeeperAttributes = {
  shotStopping: number; distribution: number; handling: number;
};

type PlayerState = {
  id: string; teamId: TeamId;
  position: 'GK' | 'CB' | 'FB' | 'DM' | 'CM' | 'AM' | 'W' | 'ST';
  role: string;
  zone: { lane: Lane; band: Band };
  x: number; y: number;                  // normalized integer coordinates
  energy: number;                       // bounded 0..10000
  attributes: OutfieldAttributes | KeeperAttributes;
  isGoalkeeper: boolean;
};

type TeamTactics = {
  buildUp: 'SHORT' | 'MIXED' | 'DIRECT';
  defensivePosture: 'LOW' | 'MID' | 'HIGH';
  attackFocus: 'LEFT' | 'CENTER' | 'RIGHT' | 'BALANCED';
  defensiveWidth: 'NARROW' | 'BALANCED' | 'WIDE';
  afterRegain: 'COUNTER' | 'SECURE';
};

type TargetedOrder =
  | { type: 'MARK_PLAYER'; targetOpponentPlayerId: string }
  | { type: 'TARGET_DEFENDER'; targetOpponentPlayerId: string }
  | { type: 'NONE' };

type ManagerOrders = {
  formation: FormationId;
  tactics: TeamTactics;
  targetedOrder: TargetedOrder;
  substitutions?: { outId: string; inId: string }[]; // D-094: made at the start of the round, then cleared
  lineup?: string[]; // D-093: the eleven in slot order after substitutions; applies once
  // Do not add private conditional plans here until an actual engine rule exists.
};

type MatchState = {
  engineVersion: string;
  balanceVersion: string;
  roundIndex: number;                    // 0..9
  simulatedSecond: number;               // 0..5400
  score: Record<TeamId, number>;
  ball: { x: number; y: number; holderId: string | null };
  possessionTeamId: TeamId | null;
  players: PlayerState[];                // always 22 during spike
  activeOrders: Record<TeamId, ManagerOrders>; // SERVER-PRIVATE: persistent tactics
  rngState: number;                      // PRNG state, not hidden in client public view
  // additional event/state fields are versioned and explicitly tested
};

type MatchEvent = {
  id: string; second: number; sequence: number;
  type: 'MOVE' | 'PASS' | 'DRIBBLE' | 'INTERCEPTION' |
        'TURNOVER' | 'SHOT' | 'SAVE' | 'GOAL' |
        'RESTART' | 'FATIGUE';
  teamId: TeamId | null;
  actorId?: string;
  targetId?: string;
  from?: { x: number; y: number };
  to?: { x: number; y: number };
  evidence: Record<string, string | number | boolean>;
  reasonCodes: string[];                 // evidence-backed, not the cause by itself
};

type RoundResult = {
  nextState: MatchState;
  events: MatchEvent[];
  publicSummary: Record<string, unknown>; // sanitized; no opponents' secret orders
  privateAudit: Record<string, unknown>;  // server/debug only
  replay: Record<string, unknown>;        // deterministic movement/keyframes
};

function simulateRound(
  state: MatchState,
  orders: Partial<Record<TeamId, ManagerOrders>>, // omitted side retains its last active plan
  config: Readonly<EngineBalanceConfig>
): RoundResult;
```

The exact types may evolve, but the guarantees (purity, seed, 22 records, information security, and reproducible events) must be tested.

## 4. State/invariants
- Exactly 11 on-pitch players per side; 1 GK and 10 outfield per side.
- Player IDs unique; targeted IDs must exist, belong to the opponent, and be legal targets.
- `roundIndex` and simulation time advance monotonically. Halftime at simulation 2700 s; full time at 5400 s.
- No negative stamina; no goals without corresponding shot/goal event; no player actions at unreachable coordinates.
- Valid formations have exactly 10 outfield slots, each in its own zone. Tactical plans may persist unchanged between rounds; substitutions and moves apply once (D-093, D-094).
- Every event logged once in increasing `(second, sequence)` order (add sequence index if multiple events share a second).
- All randomness comes from `rngState`; never `Math.random()` inside simulation. Never use `Date.now()` in the pure core.
- Avoid nondeterministic iteration order, non-versioned configs, floating point cross-platform surprises where they matter.

## 5. Resolution cycle for one 9-minute round
1. Validate state, commands, player references, tactical values and formation constraints.
2. Apply tactical orders; recompute 11 anchors and tactical responsibilities per team. Track adaptation delays if validated by tests, not hard-coded penalty just for changing a field.
3. Iterate through gameplay events until 540 simulated seconds have advanced:
   a. Update relevant players' nearby zone/coordinate intentions based on team tactics, role, ball location, player position and fatigue.
   b. Identify feasible possession actions: safe pass, progressive pass, switch, carry, contested ball, clearance, shot (when plausible).
   c. Estimate option quality and choose an **intention** with stochastic variation and role/tactic preferences.
   d. Resolve **execution** using player and opponent capabilities plus actual context (distance, pressure, lane availability, congestion, energy, keeper position, approximate offside).
   e. Advance simulated time based on action; apply positions, possession, goal/restart and stamina changes; emit traceable events.
4. Aggregate segment stats: ball control, territory, dangerous turnovers, chance quality, shots, goals, key events.
5. Produce sanitized public feedback from recorded events and the prior *observed* state; never send current hidden orders to opposing client.
6. Return immutable updated state, event list, summary, replay positions and private audit record.

### Minimum viable action categories
- Pass (short/progressive/long/switch). No arbitrary success percentage equal to Passing rating.
- Carry (advance or retain), including pressure and ball-control risk.
- Tackle/interception/contested ball; transitions can reverse possession immediately.
- Run/support/mark actions that update available outlets and pressure (may be combined with movement stage).
- Shot / save / miss / goal; shot eligibility depends on zone, lane, pressure, goalkeeper.
- Restart after scored goal, goal kick or out-of-play (simplified in spike).
- Simplified offside on through passes (important when testing high defensive lines).

## 6. Probabilities — principles, not fixed coefficients
Pass choice and pass completion must be separate:

`P(choose option_i) = softmax(utility(option_i | tactics, roles, spatial context, expected risk))`

`P(pass completed) = sigmoid(f(passer passing, pressure, length, lane openness, receiver position/control, opponent coverage, energy))`

A pass option's danger term in its utility is the larger of the shot quality at the receiver's spot and `crossing.lookahead` × the best delivery the receiver would have from there: a cross (accuracy × aerial duel × header quality) or a cut-back (pass success × shot quality). This is D-097: it changes what is tried, never whether it succeeds, and 0 switches it off.

A numerical formula must be implemented as **configurable, bounded parameters**, instrumented and tuned against reasonable distributions. No arbitrary magic multiplier that assigns tactic labels direct goal success.

Similarly, chance quality is conditional on location, shot angle, pressure, body context, goalkeeper and finishing; goal resolution samples from the appropriate estimated scoring probability. For the uncalibrated spike, use only the label **chance quality**.

## 7. Explanation / reason-code design
Reason codes are **derived from actual event evidence**, not from comparing tactic labels after the result.

Example supporting fields for `TURNOVER`:
- actor zone, pass category, defender distance, pressure score, channel, interception actor.

Possible public reason:
- `PRESSURE_CAUSED_RISKY_PASS`: "Heavy local pressure forced an ambitious pass that was intercepted."

Example supporting fields for `CHANCE`:
- receiving runner position, defensive line x, passing lane openness, retreating defender distance.

Possible public reason:
- `SPACE_BEHIND_LINE_EXPLOITED`: "The receiver got behind the back line and received a dangerous pass."

**Security rule:** a reason code publicly reveals only derived observable circumstances. Avoid codes such as `OPPONENT_SELECTED_HIGH_PRESS` mid-match. Full tactical selection timeline is revealed only at full time.

**Causality caution:** an event being associated with pressure doesn't establish that pressure alone caused a goal. Explain uncertainty and multiple contributing factors; record enough evidence to audit an attribution.

## 8. Replay contract
Store stable event IDs, timestamps, acting footballer, ball origin/destination, affected players, and keyframe coordinates generated from the exact simulated state.

Spike UI: pitch schematic, zone markers, player dots, ball paths, curated highlights, event/round summary.

Later UI: PixiJS interpolates authoritative player positions. It never recalculates event outcomes. If gameplay is still zone-based, display approximate schematic movement clearly, not physics-grade realism.

## 9. Testing: invariant + statistical + human
### A. Invariant tests (automated; must pass)
- Same state/orders/seed/config → identical canonical results across repeated executions.
- Side mirror test: swapped squad/side and symmetric input conditions do not produce a systematic home/side advantage across seeds.
- 22 players present, legal coordinates/zones, finite values, bounded energy, monotonic time, consistent score/event log.
- Invalid orders rejected; opponent IDs validated.
- Public summary and replay never contain opponent's unrevealed orders or private RNG internals.
- Every goal has an eligible chance/shot event, and each shot has a plausible ball context.
- Each tactical control has a documented, directly tested change in **behaviour or opportunities**, not necessarily in goals for one seed.

### B. Statistical sweeps (automated; exploratory)
- Use **paired seeds and side swaps**, equal scenarios, and many independent seeds; count W/D/L, goals, chance quality, turnovers, possession, side bias, tactic mix.
- Static, random, reactive, and counter-observation bots are separate policies. **Reactive/counter bots must use only information that a human manager could legitimately observe.**
- Avoid testing only a canned "counter bot" that knows the opponent's hidden controls or the engine's lookup table.
- Report sample size, uncertainty intervals, draw rates, and effects by squad matchup. Do not treat an arbitrary 60% matchup threshold as universal proof of imbalance.
- Test robustness on holdout seeds and previously unseen policy combinations, not just tuned training scenarios.

### C. Human tests (Week 4; exploratory)
- 8–12 football-aware testers sufficient for qualitative feedback, not a defensible market retention estimate.
- Record a spontaneous rematch request, whether a player could identify *an actual tactical cause*, where uncertainty was confusing, and desired missing controls.
- Ideally match the same testers more than once; record each session separately from participant count.

## 10. Development/adaptor boundaries
- Pure engine package has **zero React, DOM, WebSocket, DB, or clock dependencies**.
- An engine adapter can eventually swap zone v0 for spatial v1 without rewriting room/round contracts.
- Network layer keeps all hidden orders server-side until full time.
- UI presents the public projection of state only; the database/server stores audit and private data separately.
- Match history stores engine version and config ID. A balance patch must not silently rewrite past results.

## 11. Non-goals in first spike
Persistent user auth, purchases, XP, seasonal ranked, production matchmaking, full 3D or physics, detailed injuries, weather, referee personalities, salary-cap economy, live Analyst Focus, traits, captaincy buffs, dynamic form, asynchronous notifications, many formations, and tournament logic.
