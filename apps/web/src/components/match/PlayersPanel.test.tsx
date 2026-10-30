import { ChakraProvider } from '@chakra-ui/react';
import type { PublicPlayer } from '@tactical-arena/contracts';
import { render, screen, within } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { PlayersPanel } from '@/components/match/PlayersPanel';
import type { PlayerEnergy } from '@/lib/fatigue';
import { system } from '@/theme/system';
import { sampleView } from '@/test/fixtureView';

const OUTFIELD = { pace: 71, passing: 64, ballControl: 66, finishing: 40, defending: 84, stamina: 77, heading: 81 };

describe('players panel', () => {
  const players: PublicPlayer[] = sampleView().players.map((p) => (p.goalkeeper ? p : { ...p, attributes: OUTFIELD }));
  const numbers = new Map(players.map((p, i) => [p.id, (i % 11) + 1]));
  const energy = (id: string): PlayerEnergy =>
    id === 'BLUE-3' ? { energy: 3800, percent: 38, tiringSince: 3120, asOf: 3120 } : { energy: 9100, percent: 91, tiringSince: null, asOf: 540 };

  it('shows every player’s energy as a meter and warns only for players the engine reported tiring', () => {
    render(
      <ChakraProvider value={system}>
        <PlayersPanel players={players} numbers={numbers} energy={energy} />
      </ChakraProvider>,
    );
    const meters = screen.getAllByRole('meter');
    expect(meters).toHaveLength(22);
    const tired = meters.find((m) => m.getAttribute('aria-valuenow') === '38')!;
    expect(tired.getAttribute('aria-valuetext')).toBe('38%, tiring');
    expect(screen.getAllByText('Tiring')).toHaveLength(1);
    expect(screen.getByText('1 tiring')).toBeTruthy();
    expect(screen.getByText('No one tiring')).toBeTruthy();
    const centreBack = screen.getByText('BLUE 3').closest('li')!;
    expect(within(centreBack).getByText('DEF 84 HEA 81 STA 77')).toBeTruthy();
  });
});
