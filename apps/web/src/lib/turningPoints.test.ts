import type { Broadcast, MatchEvent, MatchReplay, RoundPlan, TacticalReveal } from '@tactical-arena/contracts';
import { describe, expect, it } from 'vitest';
import { overlayGeometry } from '@/components/match/ReplayOverlays';
import { framePositions } from '@/lib/analysis';
import type { PlayerLookup } from '@/lib/matchText';
import { buildTimeline, sampleAt } from '@/lib/replay';
import { turningPoints } from '@/lib/turningPoints';
import { sampleView } from '@/test/fixtureView';

const ev = (id: string, second: number, type: MatchEvent['type'], teamId: MatchEvent['teamId'], actorId: string,
  extra: Partial<MatchEvent> = {}): MatchEvent => ({
  id, second, sequence: 0, type, teamId, actorId, targetId: null, from: null, to: null, causeEventId: null,
  evidence: {}, reasonCodes: [], ...extra,
});

const IDS = ['BLUE-9', 'BLUE-10', 'BLUE-11', 'BLUE-8', 'BLUE-3', 'RED-3', 'RED-6', 'RED-1'];
/** A recorded keyframe: each listed player at (x, y), everyone else far away on his own goal line. */
function frame(ds: number, at: Record<string, [number, number]>, ball: [number, number] = [5000, 5000]): Broadcast['frames'][number] {
  return {
    ds, ball: { x: ball[0], y: ball[1] }, ballState: 'HELD', holderId: null, phase: 'PLAY', phaseTeam: null,
    xy: IDS.flatMap((id) => at[id] ?? (id.startsWith('BLUE') ? [100, 9000] : [9900, 9000])),
  };
}

function replayOf(events: MatchEvent[], frames: Broadcast['frames'], cues: Broadcast['cues']): MatchReplay {
  return {
    engineVersion: 'e', balanceVersion: 'b', seed: 1, kickoff: sampleView(),
    rounds: Array.from({ length: 10 }, (_, i) => ({
      summary: { fromSecond: i * 540, toSecond: (i + 1) * 540, shots: { blue: 0, red: 0 }, chanceQuality: { blue: 0, red: 0 },
        possessionSeconds: { blue: 1, red: 1 }, secondsInOpponentHalf: { blue: 0, red: 0 } } as MatchReplay['rounds'][number]['summary'],
      events: i === 0 ? events : [],
      broadcast: { playerIds: IDS, frames: i === 0 ? frames : [], flights: [], cues: i === 0 ? cues : [] },
      after: sampleView(),
    })),
  };
}

const players = sampleView().players;
const lookup: PlayerLookup = new Map(players.map((p) => [p.id, { name: p.name, teamId: p.teamId, number: Number(p.id.split('-')[1]) }]));
const plan = (i: number, counter: boolean): RoundPlan => ({
  roundIndex: i, formation: '4-3-3', targeted: { kind: 'NONE', playerId: null },
  tactics: { buildUp: 'MIXED', defensivePosture: 'MID', attackFocus: 'BALANCED', defensiveWidth: 'BALANCED', afterRegain: counter ? 'COUNTER' : 'SECURE' },
});
const reveal: TacticalReveal = {
  finalScore: { blue: 1, red: 0 },
  plans: { blue: Array.from({ length: 10 }, (_, i) => plan(i, true)), red: Array.from({ length: 10 }, (_, i) => plan(i, false)) },
};

// Blue wins the ball in Red's half at 100 s, completes two passes and scores at 110 s with three attackers near the
// ball against one goal-side defender. At 200 s Blue wins it, loses it 5 s later in its own third, and Red shoots.
const events = [
  ev('w', 100, 'TURNOVER', 'BLUE', 'BLUE-8', { evidence: { regainBand: 'ATTACKING', lostBand: 'BUILDUP' } }),
  ev('p1', 103, 'PASS', 'BLUE', 'BLUE-8', { evidence: { completed: true } }),
  ev('p2', 106, 'PASS', 'BLUE', 'BLUE-10', { evidence: { completed: true } }),
  ev('s', 110, 'SHOT', 'BLUE', 'BLUE-9', { from: { x: 8500, y: 5000 }, evidence: { outcome: 'GOAL' } }),
  ev('g', 110, 'GOAL', 'BLUE', 'BLUE-9', { causeEventId: 's' }),
  ev('w2', 200, 'INTERCEPTION', 'BLUE', 'BLUE-3', { evidence: { regainBand: 'DEFENSIVE', lostBand: 'FINAL_THIRD' } }),
  ev('p3', 205, 'PASS', 'BLUE', 'BLUE-3', { evidence: { completed: false } }),
  ev('t', 205, 'TURNOVER', 'RED', 'RED-6', { causeEventId: 'p3', evidence: { regainBand: 'FINAL_THIRD', lostBand: 'DEFENSIVE' } }),
  ev('s2', 212, 'SHOT', 'RED', 'RED-3', { from: { x: 1500, y: 5000 }, evidence: { outcome: 'SAVED' } }),
];
const frames = [
  frame(1100, { 'BLUE-9': [8500, 5000], 'BLUE-10': [8700, 5600], 'BLUE-11': [8300, 4300], 'RED-3': [9200, 5000], 'RED-6': [8000, 5000] }),
  frame(2050, { 'BLUE-3': [3000, 5000], 'BLUE-8': [6000, 5000], 'BLUE-9': [7000, 5000], 'BLUE-10': [7000, 3000], 'BLUE-11': [6500, 7000] }, [2500, 5000]),
  frame(2120, { 'RED-3': [1500, 5000] }),
];
const cues = [{ ds: 1100, eventId: 's' }, { ds: 1101, eventId: 'g' }, { ds: 2050, eventId: 't' }, { ds: 2120, eventId: 's2' }];

describe('turning points', () => {
  const replay = replayOf(events, frames, cues);
  const timeline = buildTimeline(replay);
  const cueTime = new Map(timeline.cues.map((c) => [c.event.id, c.at]));

  it('traces a goal back to the regain and counts the numbers near the ball on the recorded keyframe', () => {
    const goal = turningPoints(replay, timeline, cueTime, players, lookup, null).find((p) => p.kind === 'GOAL')!;
    expect(goal.observed).toEqual([
      'Blue won the ball in the opponent’s half 10 s before the shot, then completed 2 passes.',
      'Within 15 m of the ball: 3 Blue v 1 goal-side Red (2 in all), on the recorded keyframe at 1:50.',
    ]);
    expect(goal.at).toBeCloseTo(110.1);
  });

  it('flags a loss in the own third that the opponent shot from', () => {
    const t = turningPoints(replay, timeline, cueTime, players, lookup, null).find((p) => p.kind === 'DANGEROUS_TURNOVER')!;
    expect(t).toMatchObject({ teamId: 'BLUE', title: 'Blue lost the ball in its own defensive third' });
    expect(t.observed[0]).toBe('#6 RED 6 won it; Red shot (saved) 7 s later.');
  });

  it('shows broken-down counters only once the orders are revealed, with the shape at the moment of the loss', () => {
    expect(turningPoints(replay, timeline, cueTime, players, lookup, null).some((p) => p.needsOrders)).toBe(false);
    const counter = turningPoints(replay, timeline, cueTime, players, lookup, reveal).find((p) => p.kind === 'FAILED_COUNTER')!;
    expect(counter.observed[0]).toBe('Blue (on Counter this round) won the ball and lost it again 5 s later; Red shot 7 s after that.');
    expect(counter.observed[1]).toBe('0 of 5 Blue outfielders were goal-side of the ball when it was lost (recorded keyframe at 3:25).');
  });
});

describe('replay foundations', () => {
  const timeline = buildTimeline(replayOf([], [frame(0, { 'BLUE-9': [1000, 5000] }), frame(40, { 'BLUE-9': [3000, 5000] })], []));

  it('in keyframes-only mode shows the recorded frame and never an interpolated position', () => {
    expect(sampleAt(timeline, 2).players.get('BLUE-9')?.x).toBeCloseTo(2000);
    expect(sampleAt(timeline, 2, false).players.get('BLUE-9')?.x).toBe(1000);
  });

  it('draws the back lines and the offside line of the side without the ball from one recorded frame', () => {
    const view = sampleView();
    const positions = new Map(view.players.map((p) => [p.id, { x: p.x, y: p.y }]));
    const geo = overlayGeometry(positions, view.players, { x: 5000, y: 5000 }, 'BLUE');
    expect(geo.backLine.BLUE).toBe(1800);
    expect(geo.backLine.RED).toBe(8200);
    expect(geo.offside).toEqual({ team: 'RED', x: 8200 });
    expect(geo.shape.BLUE).toMatchObject({ minX: 1800, maxX: 8400 });
    expect(framePositions(timeline, 1).get('BLUE-9')).toEqual({ x: 3000, y: 5000 });
  });
});
