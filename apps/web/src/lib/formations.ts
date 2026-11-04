import type { FormationLabel, Position } from '@tactical-arena/contracts';

/** Every formation the engine plays (Formations.java, D-092), grouped by back line. */
export const FORMATIONS: FormationLabel[] = ['4-3-3', '4-2-3-1', '4-4-2', '4-1-2-1-2', '4-1-4-1', '3-5-2', '3-4-3', '5-3-2', '5-4-1'];

/** The name shown for a formation; the engine's label otherwise. */
export const FORMATION_NAME: Partial<Record<FormationLabel, string>> = { '4-1-2-1-2': '4-4-2 diamond' };

/** Defenders for marking, targeting and the back line: centre-backs, full-backs and wing-backs. */
export function isDefender(position: Position): boolean {
  return position === 'CB' || position === 'FB' || position === 'WB';
}

/**
 * Substitution rules, as the engine applies them (EngineBalanceConfig.Substitutions, D-094): at most five per match,
 * made at no more than three round breaks; half-time (before round 6) does not count.
 */
export const SUBSTITUTIONS = { max: 5, windows: 3, halfTimeRound: 5 } as const;

/** Why this side cannot substitute before round {@code nextRound} (zero-based), or null when it can. */
export function substitutionBlock(nextRound: number, used: number, windows: number): string | null {
  if (nextRound === 0) return 'Substitutions start after kick-off.';
  if (used >= SUBSTITUTIONS.max) return 'All five substitutions are used.';
  if (nextRound !== SUBSTITUTIONS.halfTimeRound && windows >= SUBSTITUTIONS.windows) {
    return 'All three substitution windows are used; half-time is still free.';
  }
  return null;
}
