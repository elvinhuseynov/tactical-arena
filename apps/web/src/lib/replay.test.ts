import type { MatchEvent, MatchReplay, ReplayFrame } from '@tactical-arena/contracts';
import { describe, expect, it } from 'vitest';
import { parseMatchReplay, PrivatePayloadError } from '@/lib/api';
import { buildTimeline, sampleAt, scoreAt } from '@/lib/replay';
import { sampleView } from '@/test/fixtureView';

const frame = (eventId: string, second: number, x: number): ReplayFrame => ({
  eventId,
  second,
  ball: { x, y: 5000 },
  possessionTeamId: 'BLUE',
  players: [{ id: 'BLUE-BALANCED-9', x, y: 5000 }],
});

const event = (id: string, second: number, type: MatchEvent['type'], teamId: MatchEvent['teamId']): MatchEvent => ({
  id, second, sequence: 0, type, teamId, actorId: null, targetId: null, from: null, to: null, causeEventId: null,
  evidence: {}, reasonCodes: [],
});

function replayOf(frames: ReplayFrame[], events: MatchEvent[] = []): MatchReplay {
  const round = (i: number) => ({
    summary: { fromSecond: i * 540, toSecond: (i + 1) * 540 } as MatchReplay['rounds'][number]['summary'],
    events: i === 0 ? events : [],
    frames: i === 0 ? frames : [],
    after: sampleView(),
  });
  return { engineVersion: 'e', balanceVersion: 'b', seed: 1, kickoff: sampleView(), rounds: Array.from({ length: 10 }, (_, i) => round(i)) };
}

describe('replay timeline', () => {
  const timeline = buildTimeline(replayOf([frame('start', 0, 1000), frame('e0', 0, 2000), frame('e1', 4, 4000)]));

  it('shows every recorded frame exactly at its own time and only interpolates between frames', () => {
    expect(timeline.times).toEqual([0, 0.5, 4]);
    for (const [i, t] of timeline.times.entries()) {
      expect(sampleAt(timeline, t).players.get('BLUE-BALANCED-9')).toMatchObject({ x: timeline.frames[i].players[0].x, y: 5000 });
    }
    expect(sampleAt(timeline, 2.25).players.get('BLUE-BALANCED-9')?.x).toBeCloseTo(3000);
  });

  it('holds the last recorded positions instead of extrapolating past them', () => {
    expect(sampleAt(timeline, 30).ball).toEqual({ x: 4000, y: 5000 });
  });

  it('counts only goals the replay has already reached', () => {
    const events = [event('g1', 100, 'GOAL', 'RED'), event('s', 200, 'SHOT', 'BLUE'), event('g2', 300, 'GOAL', 'BLUE')];
    expect(scoreAt(events, 99)).toEqual({ blue: 0, red: 0 });
    expect(scoreAt(events, 250)).toEqual({ blue: 0, red: 1 });
    expect(scoreAt(events, 300)).toEqual({ blue: 1, red: 1 });
  });
});

describe('parseMatchReplay', () => {
  it('refuses a replay that carries a tactical plan before full time', () => {
    const leaked = { ...replayOf([frame('a', 0, 0)]), plans: { blue: [], red: [] } };
    expect(() => parseMatchReplay(leaked)).toThrow(PrivatePayloadError);
    const nested = replayOf([frame('a', 0, 0)]);
    (nested.rounds[3] as unknown as Record<string, unknown>).tactics = {};
    expect(() => parseMatchReplay(nested)).toThrow(PrivatePayloadError);
  });
});
