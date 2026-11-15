import { ChakraProvider } from '@chakra-ui/react';
import type { RoundSummary } from '@tactical-arena/contracts';
import { cleanup, fireEvent, render, screen } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { KeyMoments } from '@/components/match/KeyMoments';
import { system } from '@/theme/system';

afterEach(cleanup);

type KeyEvent = RoundSummary['keyEvents'][number];
const event = (eventId: string, type: KeyEvent['type'], second: number): KeyEvent => ({
  eventId, type, second, teamId: 'BLUE', actorId: 'BLUE-9', reasonCodes: [], explanations: [],
});
const players = new Map([['BLUE-9', { name: 'A. Smith', teamId: 'BLUE' as const, number: 9 }]]);

describe('key moments', () => {
  it('list goals, saves, substitutions and turning-point events by default, and everything recorded on request', () => {
    const events = [event('s1', 'SHOT', 60), event('s2', 'SHOT', 120), event('g1', 'GOAL', 125), event('sv', 'SAVE', 300),
      event('sub', 'SUBSTITUTION', 540), event('t1', 'TURNOVER', 600), event('s3', 'SHOT', 610)];
    render(<ChakraProvider value={system}>
      <KeyMoments events={events} players={players} turningEventIds={new Set(['t1', 's3'])} onSeek={vi.fn()} />
    </ChakraProvider>);
    const labels = () => screen.getAllByRole('listitem').map((li) => li.textContent);
    // Newest first: the turnover and shot behind a turning point, the substitution, the save and the goal; not the plain shots.
    expect(labels()).toHaveLength(5);
    expect(labels().filter((t) => t?.includes('Shot'))).toHaveLength(1);
    const toggle = screen.getByRole('button', { name: 'Show all (7)' });
    expect(toggle.getAttribute('aria-pressed')).toBe('false');
    fireEvent.click(toggle);
    expect(labels()).toHaveLength(7);
    fireEvent.click(screen.getByRole('button', { name: 'Show highlights only' }));
    expect(labels()).toHaveLength(5);
  });
});
