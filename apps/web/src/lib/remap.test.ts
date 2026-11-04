import type { Position, PublicPlayer } from '@tactical-arena/contracts';
import { describe, expect, it } from 'vitest';
import { remapToFormation, roleChanges } from '@/lib/lineup';
import { sampleView } from '@/test/fixtureView';

const Y = { LW: 900, LH: 3000, C: 5000, RH: 7000, RW: 9100 } as const;
type Lane = keyof typeof Y;
const template = sampleView().players[0];
/** A formation's slots as the fixture returns them (positions and spots; ids do not matter here). */
const formation = (spec: [Position, Lane][]): PublicPlayer[] =>
  [['GK', 'C'] as [Position, Lane], ...spec].map(([position, lane], slot) => ({ ...template, id: `S-${slot}`, position, y: Y[lane], slot }));
const BACK_FOUR: [Position, Lane][] = [['FB', 'LW'], ['CB', 'LH'], ['CB', 'RH'], ['FB', 'RW']];
const BACK_FIVE: [Position, Lane][] = [['WB', 'LW'], ['CB', 'LH'], ['CB', 'RH'], ['WB', 'RW'], ['CB', 'C']];
const F442 = formation([...BACK_FOUR, ['CM', 'LW'], ['CM', 'LH'], ['CM', 'RH'], ['CM', 'RW'], ['ST', 'LH'], ['ST', 'RH']]);
const F4231 = formation([...BACK_FOUR, ['DM', 'LH'], ['DM', 'RH'], ['W', 'LW'], ['AM', 'C'], ['W', 'RW'], ['ST', 'C']]);
const F352 = formation([...BACK_FIVE, ['CM', 'LH'], ['DM', 'C'], ['CM', 'RH'], ['ST', 'LH'], ['ST', 'RH']]);
const F541 = formation([...BACK_FIVE, ['CM', 'LH'], ['CM', 'RH'], ['W', 'LW'], ['ST', 'C'], ['W', 'RW']]);
const ids = Array.from({ length: 11 }, (_, i) => `P${i}`);
const playerIn = (lineup: string[], newSlots: PublicPlayer[], position: Position) =>
  lineup.filter((_, k) => newSlots[k].position === position);

describe('re-arranging players for a new formation', () => {
  it('keeps everyone in place when the formation does not change', () => {
    expect(remapToFormation(ids, F442, F442)).toEqual(ids);
  });

  it('4-4-2 → 4-2-3-1: wide midfielders go to the wings, central ones hold, the strikers stay forward', () => {
    const next = remapToFormation(ids, F442, F4231);
    expect(next[0]).toBe('P0');
    expect(next.slice(1, 5)).toEqual(['P1', 'P2', 'P3', 'P4']);
    expect(next[7]).toBe('P5');
    expect(next[9]).toBe('P8');
    expect(new Set(playerIn(next, F4231, 'DM'))).toEqual(new Set(['P6', 'P7']));
    expect(['P9', 'P10']).toContain(next[10]);
    expect(['P9', 'P10']).toContain(next[8]);
    // Only the two wide men and one striker change position: CM → W twice, ST → AM once, CM → DM twice.
    expect(roleChanges(ids, F442, next, F4231)).toBe(5);
  });

  it('3-5-2 → 5-4-1: one striker leads the line, the other goes wide; the holding midfielder moves up, not out', () => {
    const next = remapToFormation(ids, F352, F541);
    expect(next.slice(0, 6)).toEqual(ids.slice(0, 6));
    expect(['P9', 'P10']).toContain(next[9]);
    const wingers = playerIn(next, F541, 'W');
    expect(wingers.filter((id) => id === 'P9' || id === 'P10')).toHaveLength(1);
    expect(playerIn(next, F541, 'CM')).toContain('P7');
  });
});
