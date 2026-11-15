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
import { substitutionBlock } from '@/lib/formations';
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

describe('order rows', () => {
  it('offer each option as a radio, name the group, and describe the chosen one to screen readers', async () => {
    const guide = ORDER_GUIDE[0] as OrderGuide;
    const { rerender } = wrap(<OrderChoice guide={guide} value="MIXED" onChange={() => undefined} />);
    const radios = () => screen.getAllByRole('radio') as HTMLInputElement[];
    expect(radios().map((r) => r.value)).toEqual(['SHORT', 'MIXED', 'DIRECT']);
    expect(radios().map((r) => r.checked)).toEqual([false, true, false]);
    expect(screen.getByRole('radiogroup', { name: 'Build-up' })).toBeTruthy();
    const described = () => screen.getByRole('radiogroup').getAttribute('aria-describedby')!.split(' ')
      .map((id) => document.getElementById(id)!.textContent).join(' ');
    // Only the chosen option is described in one line; engine and trade-offs sit behind a closed disclosure.
    expect(described()).toContain('A balance of short combinations and passes into space.');
    expect(screen.queryByText('Get the ball forward early, often over the press.')).toBeNull();
    expect(described()).toContain('Mixed: in the engine');
    expect(described()).toContain('Players prefer passes of about 16 m.');
    const details = screen.getByRole('button', { name: 'Details' });
    expect(details.getAttribute('aria-expanded')).toBe('false');
    fireEvent.click(details);
    await waitFor(() => expect(details.getAttribute('aria-expanded')).toBe('true'));
    rerender(<ChakraProvider value={system}><OrderChoice guide={guide} value="DIRECT" onChange={() => undefined} /></ChakraProvider>);
    expect(radios().map((r) => r.checked)).toEqual([false, false, true]);
    expect(described()).toContain('Runners stay on the opponent’s last line');
  });
});

/** The fixture demo answers with the sample view; the shape preview with a preview. */
function stubApi() {
  vi.stubGlobal('fetch', vi.fn(async (url: string) => new Response(JSON.stringify(String(url).includes('/fixtures/demo') ? sampleView() : previewWith(4000)))));
}

/** The view after round 3: Blue has a striker and a keeper on the bench and has used one substitution. */
function viewWithBench() {
  const view = sampleView();
  const striker = view.players.find((p) => p.id === 'BLUE-10')!;
  const keeper = view.players.find((p) => p.id === 'BLUE-1')!;
  view.benches.blue = {
    players: [{ id: 'BLUE-18', name: 'BLUE 18', position: 'ST', attributes: striker.attributes },
      { id: 'BLUE-12', name: 'BLUE 12', position: 'GK', attributes: keeper.attributes }],
    used: 1, windows: 1,
  };
  return view;
}

describe('sealed orders between rounds', () => {
  const last: RoundOrders = { formation: '4-3-3', tactics: TACTICS, targeted: { kind: 'NONE', playerId: null } };
  const energy = (): PlayerEnergy => ({ energy: 9000, percent: 90, tiringSince: null, asOf: 540 });

  it('opens on a summary that keeps the last plan in one click', () => {
    stubApi();
    const onLock = vi.fn();
    wrap(<OrdersPanel nextRound={3} lastOrders={{ ...last, substitutions: [{ outId: 'BLUE-10', inId: 'BLUE-18' }] }} squad="BALANCED"
      view={sampleView()} numbers={new Map()} energy={energy} pending={false} error={null} onLock={onLock} score={{ blue: 1, red: 0 }} />);
    expect(screen.queryByRole('button', { name: 'Seal orders and play' })).toBeNull();
    expect(screen.getByText('Fatigue check after 27′: no one is tiring yet.')).toBeTruthy();
    expect(screen.getByText(/never sees them/)).toBeTruthy();
    fireEvent.click(screen.getByRole('button', { name: 'Keep plan and play' }));
    // The same orders as an untouched form: last round's substitutions are not made again.
    expect(onLock).toHaveBeenCalledWith(last);
  });

  it('flags only the players who are actually tiring', () => {
    stubApi();
    const tiringIds = new Set(['BLUE-7', 'RED-9']);
    const mixed = (id: string): PlayerEnergy => tiringIds.has(id)
      ? { energy: 5200, percent: 52, tiringSince: 400, asOf: 540 } : { energy: 8000, percent: 80, tiringSince: null, asOf: 540 };
    wrap(<OrdersPanel nextRound={3} lastOrders={last} squad="BALANCED" view={sampleView()}
      numbers={new Map()} energy={mixed} pending={false} error={null} onLock={vi.fn()} />);
    expect(screen.getAllByText('Tiring')).toHaveLength(2);
    expect(screen.getAllByText('52%')).toHaveLength(2);
    expect(screen.queryByText('80%')).toBeNull();
  });

  it('lists exactly what changes from the last round before the orders are sealed', () => {
    stubApi();
    const onLock = vi.fn();
    wrap(<OrdersPanel nextRound={3} lastOrders={last} squad="BALANCED" view={sampleView()}
      numbers={new Map()} energy={energy} pending={false} error={null} onLock={onLock} />);
    fireEvent.click(screen.getByRole('button', { name: 'Change orders' }));
    expect(screen.getByTestId('order-changes').textContent).toBe('Same as the last round.');
    fireEvent.click(screen.getByRole('button', { name: '4-4-2' }));
    expect(screen.getByTestId('order-changes').textContent).toBe('Changed: Formation 4-3-3 → 4-4-2');
    fireEvent.click(screen.getByRole('button', { name: 'Seal orders and play' }));
    expect(onLock).toHaveBeenCalledWith({ ...last, formation: '4-4-2' });
  });

  it('makes a substitution from the player card and sends it with the orders', async () => {
    stubApi();
    const onLock = vi.fn();
    wrap(<OrdersPanel nextRound={3} lastOrders={last} squad="BALANCED" view={viewWithBench()}
      numbers={new Map()} energy={energy} pending={false} error={null} onLock={onLock} />);
    fireEvent.click(screen.getByRole('button', { name: 'Change orders' }));
    expect(screen.getByText(/Substitutions left: 4 of 5/)).toBeTruthy();
    const slots = await waitFor(() => screen.getByRole('list', { name: 'Lineup by slot' }).querySelectorAll('button'));
    fireEvent.click(slots[9]);
    fireEvent.click(screen.getByRole('button', { name: 'Substitute' }));
    fireEvent.click(screen.getByRole('button', { name: /#18 18/ }));
    expect(screen.getByText('Substitution: BLUE 10 off, BLUE 18 on')).toBeTruthy();
    expect(screen.getByRole('list', { name: 'Lineup by slot' }).querySelectorAll('button')[9].textContent).toContain('#18 BLUE 18');
    expect(screen.getByText(/Substitutions left: 3 of 5/)).toBeTruthy();
    fireEvent.click(screen.getByRole('button', { name: 'Seal orders and play' }));
    expect(onLock).toHaveBeenCalledWith({ ...last, substitutions: [{ outId: 'BLUE-10', inId: 'BLUE-18' }] });
  });

  it('aims a man-marking order by tapping the opponent on the pitch', () => {
    stubApi();
    const onLock = vi.fn();
    wrap(<OrdersPanel nextRound={3} lastOrders={last} squad="BALANCED" view={sampleView()}
      numbers={new Map()} energy={energy} pending={false} error={null} onLock={onLock} />);
    fireEvent.click(screen.getByRole('button', { name: 'Change orders' }));
    fireEvent.change(screen.getByRole('combobox', { name: 'Targeted order' }), { target: { value: 'MARK_PLAYER' } });
    fireEvent.click(screen.getAllByRole('button', { name: '#10 RED 10, ST' })[0]);
    fireEvent.click(screen.getByRole('button', { name: 'Seal orders and play' }));
    expect(onLock).toHaveBeenCalledWith({ ...last, targeted: { kind: 'MARK_PLAYER', playerId: 'RED-10' } });
  });

  it('re-arranges players for a new formation, sends that lineup, and can keep slot numbers instead', async () => {
    // The demo fixture answers 4-2-3-1 with its own positions for slots 5 to 10; everything else as 4-3-3.
    const as4231 = () => {
      const v = sampleView();
      const pos = ['DM', 'DM', 'W', 'AM', 'W', 'ST'] as const;
      v.players = v.players.map((p) => (p.teamId === 'BLUE' && p.slot >= 5 ? { ...p, position: pos[p.slot - 5] } : p));
      return v;
    };
    vi.stubGlobal('fetch', vi.fn(async (url: string) => new Response(JSON.stringify(
      String(url).includes('/fixtures/demo') ? (String(url).includes('4-2-3-1') ? as4231() : sampleView()) : previewWith(4000)))));
    const onLock = vi.fn();
    wrap(<OrdersPanel nextRound={3} lastOrders={last} squad="BALANCED" view={sampleView()}
      numbers={new Map()} energy={energy} pending={false} error={null} onLock={onLock} />);
    fireEvent.click(screen.getByRole('button', { name: 'Change orders' }));
    fireEvent.click(screen.getByRole('button', { name: '4-2-3-1' }));
    await waitFor(() => expect(screen.getByText(/Players re-arranged for 4-2-3-1/)).toBeTruthy());
    fireEvent.click(screen.getByRole('button', { name: 'Seal orders and play' }));
    const sent = onLock.mock.calls[0][0] as RoundOrders;
    expect(sent.formation).toBe('4-2-3-1');
    expect(sent.lineup).toHaveLength(11);
    expect(sent.lineup![0]).toBe('BLUE-1');
    fireEvent.click(screen.getByRole('button', { name: 'Keep slot numbers' }));
    fireEvent.click(screen.getByRole('button', { name: 'Seal orders and play' }));
    expect(onLock.mock.calls[1][0]).toEqual({ ...last, formation: '4-2-3-1' });
  });

  it('allows no substitution before kick-off or once the windows are used', () => {
    expect(substitutionBlock(0, 0, 0)).toBe('Substitutions start after kick-off.');
    expect(substitutionBlock(6, 3, 3)).toBe('All three substitution windows are used; half-time is still free.');
    expect(substitutionBlock(5, 3, 3)).toBeNull();
    expect(substitutionBlock(7, 5, 2)).toBe('All five substitutions are used.');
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
    // Until the engine answers, the pitch says it is loading rather than showing an empty pitch.
    expect(screen.getByText('Loading the preview…')).toBeTruthy();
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
    expect(screen.queryByText('Loading the preview…')).toBeNull();
  });
});
