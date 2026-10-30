# Formations: what the engine plays and what future shapes need

## Supported today
**4-3-3, 4-2-3-1 and 4-4-2.**
- All three share one back four (`Formations.BACK_FOUR`: two centre-backs and two full-backs).
- Their front six come from the existing positions: DM, CM, AM, W, ST.
- Each slot has a position, a role, a lane and a band. Positioning, press roles, marking, set-piece shapes and offside logic all read the slot.
- Squads are generated per slot (`Squads.createTeam`), one player built for each slot's position.

## Lineups (D-089, built 2026-10-30)
- **What a lineup is:** the side's own eleven, in slot order, keeper first.
- **How a move plays out:** a player put in another slot plays that slot's position and role with his own ratings, and keeps his `naturalPosition`. The positional simulation is unchanged: roles follow slots.
- **Validation:** the lineup must be the side's eleven, each once, with the keeper in goal. The server checks this (`Squads.createTeam`), and the UI checks the same rules first.
- **Not supported:** changes mid-match (swaps or substitutions between rounds).

## Planned shapes and what each needs before it can be enabled
The UI shows these as disabled. None may be added without the steps below and an owner decision.

### 4-1-4-1
Uses only existing positions: one DM, CMs, two Ws and one ST.
1. Slot data in `Formations.java` (positions, roles, lanes, bands) and a `FormationId` value.
2. `FormationId.fromLabel` and contract `FormationLabel` entries.
3. Squad generation already works per slot; check that the single-DM screen is covered by `assignDefensiveDuties` (cover role) and `assignSetPiece`.
4. Balance: add it to the `formations` lab suite and to the D-084 gate (each pairing at 1000 pairs; plan matrix on tuning and holdout seeds).

### 3-5-2 and 5-3-2
These need more than slot data:
1. **A back three or five.** `BACK_FOUR` is shared by every formation today. The defensive line, `trackAlongLine`, offside line and press roles all assume four defenders.
2. **Wing-backs.** There is no WB position. Either add one (base ratings, heading, stamina) or give FB a wing-back role that pushes high in possession and drops into the line out of it, with documented coefficients.
3. **Set pieces:** `assignSetPiece` sends full-backs back and centre-backs up. Three or five centre-backs need a rule.
4. **Squads:** base attributes for the new position or role, and squad-modifier checks so the squads suite stays level.
5. **Contracts and UI:** `FormationLabel`, the formation selector, and the shape preview (D-090), which works automatically once slots exist.
6. **Balance:** `formations` suite, D-084 gate, realism ranges. A shape that is never worse than the others can't be signed off.
