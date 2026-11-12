import type { RoomView } from '@tactical-arena/contracts';
import { describe, expect, it } from 'vitest';
import { inviteLink, mergeRoom, resumableSeat, waitingOnOpponent } from '@/components/match/FriendMatch';
import { parseRoomView, PrivatePayloadError } from '@/lib/api';
import { sampleView } from '@/test/fixtureView';

const round = (i: number) => ({ summary: { fromSecond: i * 540, toSecond: (i + 1) * 540 } }) as RoomView['rounds'][number];

function view(extra: Partial<RoomView> = {}): RoomView {
  return {
    code: 'K7QX2M', phase: 'ORDERS', you: 'RED', names: { blue: 'Elvin', red: 'Aysel' }, squads: { blue: 'POSSESSION', red: 'COUNTER' },
    formations: { blue: '4-3-3', red: '4-4-2' }, kickoff: sampleView(), rounds: [], nextRound: 0, sealed: { blue: false, red: false },
    yourOrders: [], engineVersion: 'e', balanceVersion: 'b', seed: 1, ...extra,
  };
}

describe('two-manager rooms', () => {
  it('resumes a stored seat, except when an invite link names another room', () => {
    const stored = JSON.stringify({ code: 'K7QX2M', token: 't', team: 'RED' });
    expect(resumableSeat(stored, '')?.code).toBe('K7QX2M');
    expect(resumableSeat(stored, 'K7QX2M')?.code).toBe('K7QX2M');
    expect(resumableSeat(stored, 'ZZ9P4A')).toBeNull();
    expect(resumableSeat(null, 'ZZ9P4A')).toBeNull();
    expect(resumableSeat('{not json', '')).toBeNull();
  });

  it('keeps the rounds it holds and appends only the ones a poll returns', () => {
    const held = view({ rounds: [round(0), round(1)] });
    const polled = view({ rounds: [round(2)], nextRound: 3 });
    expect(mergeRoom(held, polled, 2).rounds.map((r) => r.summary.fromSecond)).toEqual([0, 540, 1080]);
    expect(mergeRoom(null, view({ rounds: [round(0)] }), 0).rounds).toHaveLength(1);
  });

  it('polls only while waiting on the other manager: to join, or to seal after you have', () => {
    expect(waitingOnOpponent(null)).toBe(true);
    expect(waitingOnOpponent(view({ phase: 'WAITING_FOR_OPPONENT' }))).toBe(true);
    expect(waitingOnOpponent(view())).toBe(false);
    expect(waitingOnOpponent(view({ sealed: { blue: false, red: true } }))).toBe(true);
    expect(waitingOnOpponent(view({ sealed: { blue: true, red: false } }))).toBe(false);
    expect(waitingOnOpponent(view({ phase: 'FULL_TIME' }))).toBe(false);
  });

  it('invites with this computer’s network address when the page was opened as localhost', () => {
    expect(inviteLink('http://localhost:3000', 'K7QX2M', ['192.168.1.20'])).toBe('http://192.168.1.20:3000/match?room=K7QX2M');
    expect(inviteLink('http://192.168.1.20:3000', 'K7QX2M', ['10.0.0.5'])).toBe('http://192.168.1.20:3000/match?room=K7QX2M');
    expect(inviteLink('http://localhost:3000', 'K7QX2M', [])).toBe('http://localhost:3000/match?room=K7QX2M');
  });

  it('accepts your own orders in a room view but refuses anything order-shaped elsewhere', () => {
    const own = view({ yourOrders: [{ formation: '4-4-2', targeted: { kind: 'NONE', playerId: null },
      tactics: { buildUp: 'SHORT', defensivePosture: 'LOW', attackFocus: 'RIGHT', defensiveWidth: 'WIDE', afterRegain: 'SECURE' } }] });
    expect(parseRoomView(own).yourOrders).toHaveLength(1);
    const leaked = { ...view(), opponentOrders: [{ tactics: {} }] };
    expect(() => parseRoomView(leaked)).toThrow(PrivatePayloadError);
  });
});
