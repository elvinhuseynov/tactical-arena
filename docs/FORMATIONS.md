# Formations, wing-backs, lineups and substitutions

## The nine formations (D-092)

| Label | Name | Back line | In front of it |
|---|---|---|---|
| `4-3-3` | 4-3-3 | four | three CMs; two wingers and a striker |
| `4-2-3-1` | 4-2-3-1 | four | two DMs; two wingers and an AM; a striker |
| `4-4-2` | 4-4-2 | four | four CMs (the wide two are wide midfielders, D-068); two strikers |
| `4-1-2-1-2` | 4-4-2 diamond | four | a DM (x 3200) behind two CMs (x 4300) and an AM (x 6000); two strikers; no width ahead of the full-backs |
| `4-1-4-1` | 4-1-4-1 | four | a DM (x 3300); two CMs (x 4500) level with two wingers (x 4800); a striker |
| `3-5-2` | 3-5-2 | three + two WBs | WBs wide in midfield; CM, DM (x 3300), CM; two strikers |
| `3-4-3` | 3-4-3 | three + two WBs | WBs wide in midfield; two CMs; two wingers and a striker |
| `5-3-2` | 5-3-2 | five (WBs at x 2300) | three CMs; two strikers |
| `5-4-1` | 5-4-1 | five (WBs at x 2300) | two CMs and two wingers (x 4600); a striker |

Coordinates are in the team's own frame: x 0 is its own goal line, 10000 the opponent's.

- **Slot data.** Each slot has a position, a lane, a band and an anchor. By default the anchor's x is the band's x.
  - `at(x)` sets another depth inside the band, for example a holding midfielder behind his central midfielders.
  - `drops(x)` gives a slot another anchor out of possession (`outX`). Only wing-backs use it.
- **Zones.** Outfield slots each own a zone. The keeper shares his with a central centre-back.
- **Slot order.**
  - Every formation keeps the back four's order in slots 1 to 4: left wide, left centre, right centre, right wide.
  - A third centre-back is slot 5.
  - This way a change of shape between rounds moves as few players as possible.
- **What reads the slot.** Positioning, press roles, marking, set pieces and offside all read the slot's position and anchors. None of them assumes a number of defenders: offside, the defensive line and pressing work with three, four or five.

## Wing-backs
**WB** is a position of its own.
- **Defending.** He counts as a defender for:
  - the man-marking leash;
  - attack-a-defender targets;
  - SECURE's rest-defence cap;
  - recovery urgency (`roleDefender`).
- **On the counter.** He pushes on like a full-back.
- **Never.** He does not slide along the line (only centre-backs do), and he gets no attack-focus shift.
- **Shape.**
  - In a back three he stands in midfield with the ball and drops to x 1900 without it, which makes a line of five.
  - In a back five he starts at x 2300 and holds the line without the ball.
- **Set pieces.** At attacking corners and crossed free kicks the two wing-backs stay back, as full-backs do.
- **Ratings.** His base ratings sit between a full-back's and a winger's: pace 82, passing 70, control 72, finishing 48, defending 66, stamina 84, heading 56.

## Lineups and moves (D-089, D-093)
- **Before kick-off.** A lineup is any 11 of the side's 18 (the eleven and the bench), in slot order, keeper first.
- **Between rounds.** Orders may carry a `lineup` to move players between slots. It applies once.
- **Position follows the slot.** A player plays the position and role of the slot he stands in, with his own ratings, energy and natural position. This also holds after a change of formation.
- **Targeted orders.** An order follows the substitute who replaces its target. An attack-a-defender order lapses if its target no longer plays in defence.
- **Changing formation between rounds** (web). The orders panel re-arranges the eleven so they keep their jobs where they can, and sends the result as the round's `lineup`. The engine itself keeps players in their slot numbers, so the re-arranging happens before the orders are sent.
  - The re-arranging (`remapToFormation`, `apps/web/src/lib/lineup.ts`) picks the placement with the fewest changes of job:
    - same position first;
    - then a neighbouring one: full-back ↔ wing-back, central ↔ holding midfielder, wide midfielder ↔ winger;
    - left kept left.
  - "Keep slot numbers" undoes it.

## Substitutions (D-094)
- **Bench.** Each side has 7 on the bench: GK, CB, FB, WB, CM, W, ST.
  - They are rated like starters in those positions, with the squad's modifiers.
  - Ids run from `-12` to `-18`.
  - The bench is public.
- **Limits.** From round 2: at most 5 per match, at no more than 3 round breaks. Half-time does not count as one (`EngineBalanceConfig.Substitutions`).
- **Rules.** Keeper for keeper only. A player taken off does not return.
- **What happens.** The substitute takes the slot and its position, with a full tank. If the player he replaces had the ball or a restart, it passes to him.
- **What the opponent sees.** Planned substitutions are hidden orders. Each one is announced as a public `SUBSTITUTION` event at the start of its round.
- **Bots** (D-095).
  - COUNTER and REACTIVE substitute when you watch or play them: tired players first, like for like, within the limits.
  - Lab bots do not, so balance numbers stay comparable.

## Balance
- **Status.** Nothing is tuned for the new shapes; they are measured.
- **Results.** The formations suite (`npm run lab -- formations --pairs 1000`, PASSIVE vs PASSIVE, BALANCED squads) is in `reports/week4/balance-0.7.3/formations/summary.md`.
- **Analysis.** It is in `reports/week4/FORMATIONS_0.7.3.md`.
- **Gate.** The D-084 gate still uses 4-3-3 only, so no new shape is signed off.
- **Probes.** `npm run lab -- formation-probes` replays five matchups with one control switched off at a time. The results are in the same report.
- **Balance-0.8.0** (D-096, P3 alone). The spread narrows to 0.376–0.611, and 3-5-2 is no longer weakly dominant. Lanes per formation (`npm run lab -- lanes`) are in `reports/week4/LANES_0.8.0.md`: 86% of shots come from the centre, and a wide reception is valued only for its metres. The delivery lookahead (D-097, balance-0.8.1) values a pass by the cross or cut-back the receiver would have, but at 0.5 it changes the shares by less than 0.01.
