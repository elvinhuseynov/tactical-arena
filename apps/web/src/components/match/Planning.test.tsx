import { ChakraProvider } from '@chakra-ui/react';
import type { RoundOrders, ShapePreview, TeamTactics } from '@tactical-arena/contracts';
import { act, cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import type { ReactNode } from 'react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { OrderChoice } from '@/components/match/OrderChoice';
import { OrdersPanel } from '@/components/match/OrdersPanel';
import { ShapePreviewPitch } from '@/components/match/ShapePreviewPitch';
import type { PlayerEnergy } from '@/lib/fatigue';
import { ORDER_GUIDE, type OrderGuide } from '@/lib/orderGuide';
import { system } from '@/theme/system';
import { sampleView } from '@/test/fixtureView';

const TACTICS: TeamTactics = { buildUp: 'MIXED', defensivePosture: 'MID', attackFocus: 'BALANCED', defensiveWidth: 'BALANCED', afterRegain: 'SECURE' };
/** jsdom has no ResizeObserver; the segmented control measures its indicator with one. */
beforeEach(() => vi.stubGlobal('ResizeObserver', class { observe() {} unobserve() {} disconnect() {} }));
afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
});

const wrap = (ui: ReactNode) => render(<ChakraProvider value={system}>{ui}</ChakraProvider>);

/** A preview response whose Blue #9 stands at {@code x}, so tests can tell responses apart. */
const previewWith = (x: number): ShapePreview => ({
  scenario: 'DEFENDING', ball: { x: 3600, y: 6200 },
  players: [{ playerId: 'BLUE-BALANCED-9', x, y: 5000 }, { playerId: 'RED-BALANCED-9', x: 3000, y: 5000 }],
});

describe('order choice cards', () => {
  it('offer each option as a radio and describe the chosen one to screen readers', () => {
    const guide = ORDER_GUIDE[0] as OrderGuide;
    const { rerender } = wrap(<OrderChoice guide={guide} value="MIXED" onChange={() => undefined} />);
    const radios = () => screen.getAllByRole('radio') as HTMLInputElement[];
    expect(radios().map((r) => r.value)).toEqual(['SHORT', 'MIXED', 'DIRECT']);
    expect(radios().map((r) => r.checked)).toEqual([false, true, false]);
    const details = () => document.getElementById(screen.getByRole('radiogroup').getAttribute('aria-describedby')!)!;
    expect(details().textContent).toContain('Mixed: in the engine');
    expect(details().textContent).toContain('Players prefer passes of about 16 m.');
    rerender(<ChakraProvider value={system}><OrderChoice guide={guide} value="DIRECT" onChange={() => undefined} /></ChakraProvider>);
    expect(radios().map((r) => r.checked)).toEqual([false, false, true]);
    expect(details().textContent).toContain('Runners stay on the opponent’s last line');
  });
});

describe('sealed orders between rounds', () => {
  it('lists exactly what changes from the last round before the orders are sealed', () => {
    vi.stubGlobal('fetch', vi.fn(async () => new Response(JSON.stringify(previewWith(4000)))));
    const last: RoundOrders = { formation: '4-3-3', tactics: TACTICS, targeted: { kind: 'NONE', playerId: null } };
    const onLock = vi.fn();
    const players = sampleView().players;
    const energy = (): PlayerEnergy => ({ energy: 9000, percent: 90, tiringSince: null, asOf: 540 });
    wrap(<OrdersPanel nextRound={3} lastOrders={last} squad="BALANCED" opponents={players.filter((p) => p.teamId === 'RED')} players={players}
      numbers={new Map()} energy={energy} pending={false} error={null} onLock={onLock} />);
    expect(screen.getByText('Same as the last round.')).toBeTruthy();
    fireEvent.change(screen.getByRole('combobox', { name: 'Formation' }), { target: { value: '4-4-2' } });
    expect(screen.getByText(/^Formation:/).textContent).toBe('Formation: 4-3-3 → 4-4-2');
    fireEvent.click(screen.getByRole('button', { name: 'Seal orders and play' }));
    expect(onLock).toHaveBeenCalledWith({ ...last, formation: '4-4-2' });
  });
});

describe('shape preview', () => {
  it('asks the engine for your own orders only and never shows a response that arrived after a newer request', async () => {
    const resolvers: ((r: Response) => void)[] = [];
    const fetch = vi.fn((_url: string, init: RequestInit) => new Promise<Response>((resolve, reject) => {
      resolvers.push(resolve);
      init.signal?.addEventListener('abort', () => reject(new DOMException('Aborted', 'AbortError')));
    }));
    vi.stubGlobal('fetch', fetch);
    const { rerender, container } = wrap(<ShapePreviewPitch squad="BALANCED" formation="4-3-3" tactics={TACTICS} />);
    rerender(<ChakraProvider value={system}><ShapePreviewPitch squad="BALANCED" formation="4-3-3" tactics={{ ...TACTICS, defensivePosture: 'HIGH' }} /></ChakraProvider>);
    const body = JSON.parse(String((fetch.mock.calls.at(-1)![1] as RequestInit).body));
    expect(Object.keys(body).sort()).toEqual(['formation', 'scenario', 'squad', 'tactics']);
    expect(body.tactics.defensivePosture).toBe('HIGH');
    // The newest request answers first; every older one answers afterwards and must be ignored.
    await act(async () => {
      resolvers.at(-1)!(new Response(JSON.stringify(previewWith(6000))));
      resolvers.slice(0, -1).forEach((resolve) => resolve(new Response(JSON.stringify(previewWith(1000)))));
    });
    await waitFor(() => expect(container.querySelectorAll('g[transform]').length).toBeGreaterThan(0));
    const xs = [...container.querySelectorAll('title')].filter((t) => t.textContent === 'Your #9')
      .map((t) => t.parentElement!.getAttribute('transform'));
    expect(xs).toEqual(['translate(630 340)']);
  });
});
