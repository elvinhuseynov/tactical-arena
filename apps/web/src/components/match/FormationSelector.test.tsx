import { ChakraProvider } from '@chakra-ui/react';
import type { FormationLabel, OutfieldAttributes, PublicPlayer } from '@tactical-arena/contracts';
import { cleanup, fireEvent, render, screen, within } from '@testing-library/react';
import { useState } from 'react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { FormationSelector } from '@/components/match/FormationSelector';
import { applyLineup, isNatural, lineupProblem, naturalLineup, pool, suitability, swapSlots } from '@/lib/lineup';
import { system } from '@/theme/system';
import { sampleView } from '@/test/fixtureView';

// Vitest runs without globals here, so Testing Library cannot clean up on its own.
afterEach(cleanup);

const RATINGS: Record<string, OutfieldAttributes> = {
  FB: { pace: 75, passing: 70, ballControl: 68, finishing: 40, defending: 74, stamina: 80, heading: 62 },
  CB: { pace: 60, passing: 60, ballControl: 60, finishing: 35, defending: 84, stamina: 75, heading: 80 },
  CM: { pace: 66, passing: 82, ballControl: 80, finishing: 58, defending: 64, stamina: 78, heading: 60 },
  W: { pace: 86, passing: 70, ballControl: 80, finishing: 70, defending: 40, stamina: 76, heading: 52 },
  ST: { pace: 80, passing: 62, ballControl: 76, finishing: 84, defending: 32, stamina: 72, heading: 74 },
};

/** Blue's 4-3-3 as the fixture demo returns it: ids BLUE-1..11 in slot order, keeper first. */
const squad: PublicPlayer[] = pool(sampleView().players.map((p) => (p.goalkeeper ? p : { ...p, attributes: RATINGS[p.position] })), 'BLUE');

describe('lineups', () => {
  it('keeps the keeper in goal and swaps only outfielders', () => {
    const natural = naturalLineup(squad);
    expect(swapSlots(natural, 0, 5)).toBe(natural);
    expect(swapSlots(natural, 1, 9)).toEqual(['BLUE-1', 'BLUE-10', ...natural.slice(2, 9), 'BLUE-2', 'BLUE-11']);
    expect(isNatural(squad, natural)).toBe(true);
    expect(isNatural(squad, swapSlots(natural, 1, 9))).toBe(false);
  });

  it('fields a moved player in the slot’s position with his own ratings and natural position', () => {
    const fielded = applyLineup(squad, swapSlots(naturalLineup(squad), 1, 9));
    expect(fielded[1]).toMatchObject({ id: 'BLUE-10', position: 'FB', naturalPosition: 'ST', x: squad[1].x, attributes: RATINGS.ST });
    expect(fielded[9]).toMatchObject({ id: 'BLUE-2', position: 'ST', naturalPosition: 'FB' });
  });

  it('applies the same rules as the server', () => {
    const natural = naturalLineup(squad);
    expect(lineupProblem(squad, undefined)).toBeNull();
    expect(lineupProblem(squad, natural.slice(0, 10))).toBe('The lineup must name all 11 players.');
    expect(lineupProblem(squad, [...natural.slice(0, 10), 'BLUE-2'])).toBe('A player is named twice.');
    expect(lineupProblem(squad, [...natural.slice(0, 10), 'RED-11'])).toBe('The lineup names a player who is not in this squad.');
    expect(lineupProblem(squad, ['BLUE-2', 'BLUE-1', ...natural.slice(2)])).toBe('The goalkeeper must stay in goal.');
  });

  it('measures suitability as real rating differences from the player picked for the slot', () => {
    const s = suitability({ ...squad[9], naturalPosition: 'ST' }, squad[2], 'CB');
    expect(s.map((r) => [r.short, r.value, r.natural, r.delta])).toEqual([
      ['DEF', 32, 84, -52], ['HEA', 74, 80, -6], ['PAC', 80, 60, 20], ['STA', 72, 75, -3],
    ]);
  });
});

const bench: PublicPlayer[] = [
  { ...squad[9], id: 'BLUE-18', name: 'BLUE 18', slot: -1, attributes: { ...RATINGS.ST, finishing: 90 } },
  { ...squad[0], id: 'BLUE-12', name: 'BLUE 12', slot: -1 },
];

function Harness({ onLineup }: { onLineup: (l: string[] | undefined) => void }) {
  const [lineup, setLineup] = useState<string[] | undefined>(undefined);
  const [formation, setFormation] = useState<FormationLabel>('4-3-3');
  return (
    <FormationSelector team="BLUE" formation={formation} slots={squad} lineup={lineup} onFormation={setFormation}
      bench={bench.filter((p) => !lineup?.includes(p.id))} players={bench}
      onLineup={(l) => {
        setLineup(l);
        onLineup(l);
      }} />
  );
}

const slotButtons = () => screen.getByRole('list', { name: 'Lineup by slot' }).querySelectorAll('button');

describe('formation selector', () => {
  it('offers every formation the engine plays, the diamond by name', () => {
    render(<ChakraProvider value={system}><Harness onLineup={() => undefined} /></ChakraProvider>);
    for (const f of ['4-3-3', '4-2-3-1', '4-4-2', '4-1-4-1', '3-5-2', '3-4-3', '5-3-2', '5-4-1', '4-4-2 diamond']) {
      expect((screen.getByRole('button', { name: f }) as HTMLButtonElement).disabled).toBe(false);
    }
  });

  it('opens a player card on tap without moving him, with every rating as a bar', () => {
    const onLineup = vi.fn();
    render(<ChakraProvider value={system}><Harness onLineup={onLineup} /></ChakraProvider>);
    fireEvent.click(slotButtons()[9]);
    fireEvent.click(slotButtons()[1]);
    expect(onLineup).not.toHaveBeenCalled();
    const card = screen.getByRole('group', { name: 'Player card' });
    expect(card.textContent).toContain('#2 BLUE 2');
    const bars = within(card).getAllByRole('meter');
    expect(bars.map((b) => b.getAttribute('aria-label'))).toEqual(['Pace', 'Passing', 'Ball control', 'Finishing', 'Defending', 'Stamina', 'Heading']);
    expect(bars[0].getAttribute('aria-valuenow')).toBe('75');
  });

  it('moves a player only from his card, warns when he is out of position, and restores', () => {
    const onLineup = vi.fn();
    const { rerender } = render(<ChakraProvider value={system}><Harness onLineup={onLineup} /></ChakraProvider>);
    fireEvent.click(slotButtons()[1]);
    fireEvent.click(screen.getByRole('button', { name: 'Move to another slot' }));
    expect(screen.getByText(/Tap the slot to move BLUE 2 to/)).toBeTruthy();
    fireEvent.click(slotButtons()[9]);
    expect(onLineup).toHaveBeenLastCalledWith(swapSlots(naturalLineup(squad), 1, 9));
    expect(screen.getAllByRole('status').at(-1)!.textContent).toContain('#10 BLUE 10 plays FB (natural ST)');
    rerender(<ChakraProvider value={system}><Harness onLineup={onLineup} /></ChakraProvider>);
    expect(screen.getAllByRole('status').at(-1)!.textContent).toContain('weakest for the slot: Defending 32 vs 74');
    fireEvent.click(screen.getByRole('button', { name: 'Restore the natural lineup' }));
    expect(onLineup).toHaveBeenLastCalledWith(undefined);
  });

  it('starts a bench player before kick-off, keeper for keeper only', () => {
    const onLineup = vi.fn();
    render(<ChakraProvider value={system}><Harness onLineup={onLineup} /></ChakraProvider>);
    fireEvent.click(slotButtons()[9]);
    fireEvent.click(screen.getByRole('button', { name: 'Start a bench player instead' }));
    fireEvent.click(screen.getByRole('button', { name: /#12 12/ }));
    expect(onLineup).not.toHaveBeenCalled();
    fireEvent.click(slotButtons()[9]);
    fireEvent.click(screen.getByRole('button', { name: 'Start a bench player instead' }));
    fireEvent.click(screen.getByRole('button', { name: /#18 18/ }));
    expect(onLineup).toHaveBeenLastCalledWith([...naturalLineup(squad).slice(0, 9), 'BLUE-18', 'BLUE-11']);
    // He now stands in the slot, the player he replaced is on the bench, and the lineup is valid as shown.
    expect(slotButtons()[9].textContent).toContain('BLUE 18');
    expect(screen.queryByText('The lineup names a player who is not in this squad.')).toBeNull();
    fireEvent.click(slotButtons()[0]);
    fireEvent.click(screen.getByRole('button', { name: 'Start a bench player instead' }));
    fireEvent.click(screen.getByRole('button', { name: /#12 12/ }));
    expect(slotButtons()[0].textContent).toContain('BLUE 12');
    expect(screen.queryByText('The lineup names a player who is not in this squad.')).toBeNull();
    expect(lineupProblem(squad, [...naturalLineup(squad).slice(0, 9), 'BLUE-18', 'BLUE-11'], bench)).toBeNull();
    expect(lineupProblem(squad, ['BLUE-12', ...naturalLineup(squad).slice(1)], bench)).toBeNull();
    expect(lineupProblem(squad, ['BLUE-1', 'BLUE-12', ...naturalLineup(squad).slice(2)], bench)).toBe('The goalkeeper must stay in goal.');
  });
});
