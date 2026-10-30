# Backend instrumentation needed for richer match analysis

The post-match analysis, replay overlays and turning points (Features 2 and 5, 2026-10-30) use only data the API already returns:
- round summaries;
- every event, with its evidence and reason codes;
- the broadcast track of recorded keyframes;
- energy at kick-off and at each round's end;
- the orders revealed at full time.

Everything below is **not shown** because that data does not contain it. Each entry says what is missing and what the backend would have to record. None of it may be estimated in the frontend.

| Metric | Why it is missing today | What the backend would need |
|---|---|---|
| **Calibrated xG** | `chanceQuality` is the engine's uncalibrated shot estimate (README; labelled "not xG" in the UI) | A shot model fitted to real shot outcomes, versioned in `EngineBalanceConfig`, plus its own field on SHOT evidence |
| **Player match rating (1–10)** | Owner decision 2026-10-30: no invented score | An agreed, documented formula over recorded actions, computed and versioned server-side so every client shows the same number |
| **Distance covered, sprints per player** | The engine moves bodies every step but publishes positions only at broadcast keyframes | Per-player metres jogged and sprinted per round in the public round summary (the `Body` movement step already knows both) |
| **Pressing actions, PPDA** | Only completed regains (INTERCEPTION, TURNOVER) and fouls are events; a press that did not win the ball leaves no trace | A public PRESSURE or CHALLENGE event (presser, target, outcome) whenever a presser engages a carrier |
| **Duels won or lost per player** | Aerial duels appear only in pass/cross evidence (`headerWinProbability`, `headerWon`); ground duels only as turnovers | A DUEL event with both players, the type (aerial or ground) and the winner |
| **Possession sequences** | Possession has to be inferred from consecutive events | A `possessionId` on every event, and per-sequence start and end reasons |
| **Regain window and order mode** | Whether a side was "in its counter" is known only after the orders are revealed, and then only approximately | After full time, an audit flag on events saying whether the side's after-regain mode was active (it can't be public earlier: it would leak orders) |
| **Continuous tracking, speed, facing** | Broadcast frames are keyframes at action steps (about every 3–5 s); the viewer interpolates linearly between them and says so | Per-second frames with velocity and facing, or the movement targets each step, published with the broadcast track |
| **Pressure on the ball per frame** | Pressure is computed for decisions but published only on some events (`pressure`, `passerPressure`, `receiverPressure`) | Pressure on the carrier in each broadcast frame |
| **Expected threat / value of possession** | No pitch-value model exists (see `MATCH_ENGINE_ARCHITECTURE_REVIEW.md`, P4) | A documented zone-value grid in the config, then per-action value added |
| **Off-ball runs** | Runs are movement targets, not events | A RUN event when a player's target jumps beyond the line, such as a run in behind, an overlap or a late run |
| **Substitutions, injuries** | Not simulated | Engine support first |

## What the frontend measures from recorded data, and how

| Shown | Source | Caveat |
|---|---|---|
| Per-player passes, completion, shots, goals, balls won and lost, fouls | Events: PASS actor and `completed`; GOAL actor; INTERCEPTION/TURNOVER actor and the actor of its cause event; DRIBBLE `foul` | Set-piece deliveries count as passes |
| Block height without the ball | Broadcast keyframes in which the opponent holds the ball | Keyframe sampling; mean over outfielders |
| Numbers near the ball (overlays, overload turning points) | One recorded keyframe at or before the clock | Never interpolated positions |
| Failed counters | Losses within 12 s of the side's own regain while its revealed order for that round was Counter | Full time only; mirrors the engine's regain bookkeeping from public events |
| Tactical adjustments | Revealed orders, round by round, with that side's per-round summary numbers before and after | Correlation within one match, worded as such |
