import type { Broadcast, MatchReplay } from '@tactical-arena/contracts';
import { describe, expect, it } from 'vitest';
import { buildTimeline, sampleAt } from '@/lib/replay';
import { fullRoster, latestView, onPitchByRound } from '@/lib/roster';
import { minutesPlayed } from '@/lib/analysis';
import { orderChanges } from '@/lib/insights';
import { sampleView } from '@/test/fixtureView';

type Frame = Broadcast['frames'][number];
const frame = (ds: number, x: number): Frame => ({
  ds, ball: { x, y: 5000 }, ballState: 'HELD', holderId: null, phase: 'PLAY', phaseTeam: null, xy: [x, 5000],
});

/** Round 1 is played by BLUE-10; at the start of round 2 BLUE-18 comes on in his place (D-094). */
function replayWithSubstitution(): MatchReplay {
  const kickoff = sampleView();
  const striker = kickoff.players.find((p) => p.id === 'BLUE-10')!;
  kickoff.benches.blue = { players: [{ id: 'BLUE-18', name: 'BLUE 18', position: 'ST', attributes: striker.attributes }], used: 0, windows: 0 };
  const after2 = sampleView();
  after2.players = after2.players.map((p) => (p.id === 'BLUE-10' ? { ...p, id: 'BLUE-18', name: 'BLUE 18' } : p));
  after2.benches.blue = { players: [], used: 1, windows: 1 };
  const sub: MatchReplay['rounds'][number]['events'][number] = {
    id: 'r1-e0', second: 540, sequence: 0, type: 'SUBSTITUTION', teamId: 'BLUE', actorId: 'BLUE-18', targetId: null,
    from: null, to: null, causeEventId: null, evidence: { outId: 'BLUE-10', slot: 9, position: 'ST' }, reasonCodes: ['SUBSTITUTION'],
  };
  const round = (i: number, id: string, frames: Frame[], after = sampleView()) => ({
    summary: { fromSecond: i * 540, toSecond: (i + 1) * 540 } as MatchReplay['rounds'][number]['summary'],
    events: i === 1 ? [sub] : [], broadcast: { playerIds: [id], frames, flights: [], cues: [] }, after,
  });
  return {
    engineVersion: 'e', balanceVersion: 'b', seed: 1, kickoff,
    rounds: [round(0, 'BLUE-10', [frame(0, 1000), frame(5390, 2000)]), round(1, 'BLUE-18', [frame(5400, 8000), frame(10790, 9000)], after2)],
  };
}

describe('players over time', () => {
  it('knows every substitute by name and number before he comes on', () => {
    const roster = fullRoster(replayWithSubstitution());
    expect(roster.map((p) => p.id)).toContain('BLUE-18');
    expect(roster.find((p) => p.id === 'BLUE-18')).toMatchObject({ name: 'BLUE 18', position: 'ST', energy: 10000 });
  });

  it('draws each round with its own players and never slides one player into another across a substitution', () => {
    const replay = replayWithSubstitution();
    const timeline = buildTimeline(replay);
    const late = sampleAt(timeline, 539.5);
    expect([...late.players.keys()]).toEqual(['BLUE-10']);
    expect(late.players.get('BLUE-10')!.x).toBe(2000);
    expect([...sampleAt(timeline, 540).players.keys()]).toEqual(['BLUE-18']);
    expect(onPitchByRound(replay)[1].some((p) => p.id === 'BLUE-18')).toBe(true);
    expect(latestView(replay).benches.blue.used).toBe(1);
  });

  it('counts minutes from kick-off or coming on, to coming off or the end', () => {
    const spells = minutesPlayed(replayWithSubstitution());
    expect(spells.get('BLUE-10')).toEqual({ on: 0, off: 540, minutes: 9 });
    expect(spells.get('BLUE-18')).toEqual({ on: 540, off: 1080, minutes: 9 });
    expect(spells.get('BLUE-2')!.minutes).toBe(18);
  });

  it('lists a substitution among the changes of orders', () => {
    const plan = { formation: '4-3-3' as const, tactics: { buildUp: 'MIXED' as const, defensivePosture: 'MID' as const,
      attackFocus: 'BALANCED' as const, defensiveWidth: 'BALANCED' as const, afterRegain: 'SECURE' as const },
    targeted: { kind: 'NONE' as const, playerId: null } };
    const names = new Map([['BLUE-10', { name: 'A. Leone', teamId: 'BLUE' as const, number: 10 }], ['BLUE-18', { name: 'J. Weber', teamId: 'BLUE' as const, number: 18 }]]);
    expect(orderChanges(plan, { ...plan, substitutions: [{ outId: 'BLUE-10', inId: 'BLUE-18' }] }, names))
      .toEqual([{ control: 'Substitution', from: 'A. Leone', to: 'J. Weber' }]);
  });
});
