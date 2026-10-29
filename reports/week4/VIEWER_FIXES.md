# Match viewer: visual bug fixes (2026-10-28)

Bugs 1–9 were reported from a screen recording of the default setup. **To reproduce any of them:** open `/match` with the defaults (Blue: Possession 4-3-3, You, default plan; Red: Counter-attack 4-4-2, Counter bot; seed 42), press **Kick off**, then **Pause** and **Debug**. The debug panel shows the clock, frame, phase, ball state, holder and last event. Drag the clock to the times below.

## The common root cause (bugs 3, 4, 5, 6, 7)
The engine resolves an action instantly at the event's second: the ball jumps to the receiver and a tackler snaps onto it. It then moves every player for the action's duration (3–4 s), or for a 25–28 s walk at a corner or goal kick. It recorded one keyframe at the end of each of those windows. The browser drew straight lines between those sparse keyframes. As a result:
- the ball crawled for 28 s from the shooter to the corner flag;
- a 40 m corner cross, the headed clearance and the next carry all played out inside one simulated second;
- a 25 m pass took the 3–4 s of the window that followed it.

**Fix (D-076):** the engine now also records a viewer-only *broadcast track*. The ball flies at a ball's speed, a dead ball goes out and is then placed, set pieces have their own phase, and positions come from the engine's own movement model. It never feeds the simulation, bots or lab. 40 matches fingerprinted before and after are identical.

| # | Bug | Root cause | Fix | Check at |
|---|---|---|---|---|
| 3 | Ball crawls to the corner flag; ring and players swarm a stale spot | Only one keyframe from the shot to the corner being taken; the ball and all 22 players were interpolated over 28 s | The shot flies to the goal line (0.7 s), the phase becomes *Ball out*, then the ball is placed at the flag (a cut). The phase becomes *Corner* while players walk into shape | 9:04–9:32, 10:21–10:49 |
| 5 | Corner: possession changes before the cross; two balls | The cross, header and loose-ball collection resolve in zero time, so the browser squeezed them into one simulated second. The filled arrowhead also looked like a second ball | The chain is staged in order (cross 1.5 s → clearance → #2 collects → carry). Arrowheads are open chevrons | 10:49–10:53 |
| 4 | Restarts not staged or narrated | No frames or captions during set-up walks; the corner's RESTART event is emitted when the corner is taken | Phases CORNER, THROW_IN, GOAL_KICK, FREE_KICK, PENALTY, KICKOFF, KEEPER_BALL, BALL_OUT, GOAL, FOUL and OFFSIDE are drawn as a pill on the pitch and used in the caption | 9:07–9:32, 9:46–10:11 |
| 6 | Passer slides along his pass line; slow passes | Ball and passer were interpolated across the whole 3–4 s window | The pass flies at 16–22 m/s from the release point. The passer follows his own engine path | 0:00–0:30 |
| 7 | Stale caption | The caption showed the latest *resolved* event, and nothing new is resolved while a carrier stands still or a set piece is prepared | The caption shows an event for 5 s after it appears on the track, then the current phase or "On the ball: …" | 3:26 |
| 8 | Shot line overruns the pitch and passes through the keeper | Shots were drawn to the event's `to` (goal centre) with a marker extending beyond it | Shot flights end on the goal line wide of the post (misses), at the keeper (saves) or in the goal. Lines are clipped to the pitch | 9:04, 10:21 |
| 1 | Tokens stack | The engine puts pressers and tacklers on the carrier's coordinate (by design of the model). The 3 m-wide tokens are much bigger than footballers | Display-only nudge: overlap ≤ 30%, at most 4 m from the recorded spot, the ball carrier never moves. Engine-side spacing is **proposed, not done** (D-077), because it changes outcomes | 3:45, 9:46, 10:50 |
| 2 | Red always drawn over Blue | Tokens were drawn in roster order | Off-ball players first, then the ball carrier, the ball and the possession ring | 3:38, 11:37 |
| 9 | "Won back high up the pitch. Possession was lost close to the team's own goal." on every card | Key moments list only turnovers in the loser's defensive third, where both codes always fire together, and "the team" is ambiguous | One sentence from the real location: "Blue won the ball 23 m from Red's goal, inside Red's defensive third." | any *Ball won* card |

## Engine rules (D-077): done in balance-0.6.1
Approved by the owner on 2026-10-28 and implemented; see [ITERATION_4_BALANCE_0.6.1.md](ITERATION_4_BALANCE_0.6.1.md). The original note follows.

### Original note
- Defenders stand on the ball during free-kick set-up, and attackers stay in the box at goal kicks. These are engine positioning rules: opponents 9.15 m away; outside the area at goal kicks.
- Engine-side minimum distance between a presser and the carrier.

Each of these changes match outcomes, so it needs a balance bump and re-validation.

## Tests
- `BroadcastTrackTest` (JUnit):
  - the ball and players move continuously, and only dead balls are cut;
  - every event is cued once, in order, never before it happens;
  - a corner ball waits at a flag and a throw-in ball on a touchline;
  - shots end on the goal line or at the keeper.
- `replay.test.ts` (Vitest):
  - frames are exact at their times;
  - a dead ball never slides across a cut;
  - a goal counts when it is shown;
  - captions fall back to the phase;
  - pile-ups are separated without moving the carrier.
