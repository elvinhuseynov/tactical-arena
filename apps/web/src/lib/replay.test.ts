import type { Broadcast, MatchEvent, MatchReplay } from '@tactical-arena/contracts';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { parseMatchReplay, playRound, PrivatePayloadError } from '@/lib/api';
import { liveCaption, type PlayerLookup } from '@/lib/matchText';
import { buildTimeline, latestCue, sampleAt, scoreAt } from '@/lib/replay';
import { MAX_NUDGE, MIN_GAP, separate } from '@/lib/tokenLayout';
import { sampleView } from '@/test/fixtureView';

type Frame = Broadcast['frames'][number];

const PLAYER = 'BLUE-BALANCED-9';

const frame = (ds: number, x: number, extra: Partial<Frame> = {}): Frame => ({
  ds,
  ball: { x, y: 5000 },
  ballState: 'HELD',
  holderId: PLAYER,
  phase: 'PLAY',
  phaseTeam: null,
  xy: [x, 5000],
  ...extra,
});

const event = (id: string, second: number, type: MatchEvent['type'], teamId: MatchEvent['teamId']): MatchEvent => ({
  id, second, sequence: 0, type, teamId, actorId: PLAYER, targetId: null, from: null, to: null, causeEventId: null,
  evidence: {}, reasonCodes: [],
});

function replayOf(frames: Frame[], events: MatchEvent[] = [], cues: Broadcast['cues'] = []): MatchReplay {
  const round = (i: number) => ({
    summary: { fromSecond: i * 540, toSecond: (i + 1) * 540 } as MatchReplay['rounds'][number]['summary'],
    events: i === 0 ? events : [],
    broadcast: { playerIds: [PLAYER], frames: i === 0 ? frames : [], flights: [], cues: i === 0 ? cues : [] },
    after: sampleView(),
  });
  return { engineVersion: 'e', balanceVersion: 'b', seed: 1, kickoff: sampleView(), rounds: Array.from({ length: 10 }, (_, i) => round(i)) };
}

describe('broadcast timeline', () => {
  // Ball goes out at 9.0 s, is placed at the corner flag in the same tenth (a cut), play waits there.
  const timeline = buildTimeline(replayOf([
    frame(0, 1000),
    frame(40, 3000),
    frame(90, 9000, { ballState: 'OUT_OF_PLAY', holderId: null, phase: 'BALL_OUT' }),
    frame(90, 9950, { ballState: 'PLACED', holderId: null, phase: 'CORNER', phaseTeam: 'BLUE', ball: { x: 9950, y: 9950 } }),
    frame(120, 9950, { ballState: 'PLACED', holderId: null, phase: 'CORNER', phaseTeam: 'BLUE', ball: { x: 9950, y: 9950 } }),
  ]));

  it('shows each recorded frame at its own time and only interpolates between frames', () => {
    expect(sampleAt(timeline, 0).players.get(PLAYER)).toEqual({ x: 1000, y: 5000 });
    expect(sampleAt(timeline, 2).players.get(PLAYER)?.x).toBeCloseTo(2000);
    expect(sampleAt(timeline, 30).ball).toEqual({ x: 9950, y: 9950 });
  });

  it('never slides a dead ball across a cut: it is out until the instant it is placed', () => {
    const justBefore = sampleAt(timeline, 8.99);
    expect(justBefore.ball.y).toBe(5000);
    expect(justBefore.phase).toBe('PLAY');
    const placed = sampleAt(timeline, 9);
    expect(placed.ball).toEqual({ x: 9950, y: 9950 });
    expect(placed.phase).toBe('CORNER');
    expect(sampleAt(timeline, 10.5).ball).toEqual({ x: 9950, y: 9950 });
  });
});

describe('cues and captions', () => {
  const events = [event('g1', 100, 'GOAL', 'RED'), event('f', 101, 'FATIGUE', 'BLUE'), event('g2', 300, 'GOAL', 'BLUE')];
  const timeline = buildTimeline(replayOf([frame(0, 5000), frame(4000, 5000)], events, [
    { ds: 1003, eventId: 'g1' }, { ds: 1010, eventId: 'f' }, { ds: 3002, eventId: 'g2' },
  ]));
  const players: PlayerLookup = new Map([[PLAYER, { name: 'A. Striker', teamId: 'BLUE', number: 9 }]]);

  it('counts a goal when the broadcast shows it', () => {
    expect(scoreAt(timeline.cues, 100.2)).toEqual({ blue: 0, red: 0 });
    expect(scoreAt(timeline.cues, 100.3)).toEqual({ blue: 0, red: 1 });
    expect(scoreAt(timeline.cues, 400)).toEqual({ blue: 1, red: 1 });
  });

  it('narrates the latest event briefly, then what is happening now instead of a stale action', () => {
    const cue = latestCue(timeline, 102);
    expect(cue?.event.id).toBe('g1');
    const play = sampleAt(timeline, 102);
    expect(liveCaption(cue, play, 102, players)).toMatch(/^Goal!/);
    expect(liveCaption(cue, play, 120, players)).toBe('On the ball: #9 A. Striker (Blue)');
    expect(liveCaption(cue, { ...play, phase: 'GOAL_KICK', phaseTeam: 'RED' }, 120, players)).toBe('Goal kick to Red');
  });

  it('narrates a player starting to tire, but never over a goal still on screen', () => {
    // The fatigue cue at 101.0 s comes 0.7 s after the goal is shown, so the goal keeps the caption.
    expect(latestCue(timeline, 102)?.event.id).toBe('g1');
    const alone = buildTimeline(replayOf([frame(0, 5000), frame(4000, 5000)],
      [{ ...event('f2', 200, 'FATIGUE', 'BLUE'), evidence: { energy: 3820 } }], [{ ds: 2000, eventId: 'f2' }]));
    const cue = latestCue(alone, 201);
    expect(cue?.event.id).toBe('f2');
    expect(liveCaption(cue, sampleAt(alone, 201), 201, players)).toBe('#9 A. Striker is tiring (38% energy)');
  });
});

describe('token layout', () => {
  it('pulls a pile-up apart for legibility but never moves the ball carrier', () => {
    const pile = ['carrier', 'a', 'b', 'c', 'd'].map((id) => ({ id, cx: 500, cy: 300 }));
    const out = separate(pile, 'carrier');
    expect(out.get('carrier')).toEqual({ cx: 500, cy: 300 });
    const pos = [...out.values()];
    for (let i = 0; i < pos.length; i++) {
      for (let j = i + 1; j < pos.length; j++) {
        expect(Math.hypot(pos[i].cx - pos[j].cx, pos[i].cy - pos[j].cy)).toBeGreaterThan(MIN_GAP * 0.95);
      }
    }
    for (const p of pos) expect(Math.hypot(p.cx - 500, p.cy - 300)).toBeLessThanOrEqual(MAX_NUDGE + 0.001);
  });
});

describe('parseMatchReplay', () => {
  it('refuses a replay that carries a tactical plan before full time', () => {
    const leaked = { ...replayOf([frame(0, 0)]), plans: { blue: [], red: [] } };
    expect(() => parseMatchReplay(leaked)).toThrow(PrivatePayloadError);
    const nested = replayOf([frame(0, 0)]);
    (nested.rounds[3] as unknown as Record<string, unknown>).tactics = {};
    expect(() => parseMatchReplay(nested)).toThrow(PrivatePayloadError);
  });
});

describe('playRound', () => {
  afterEach(() => vi.unstubAllGlobals());

  it('refuses a round that carries the bot’s plan before full time', async () => {
    const leaked = { roundIndex: 0, round: { summary: {}, events: [], broadcast: {}, after: {} }, tactics: { buildUp: 'DIRECT' } };
    vi.stubGlobal('fetch', vi.fn(async () => new Response(JSON.stringify(leaked), { status: 200 })));
    await expect(playRound({ setup: {} as never, orders: [] })).rejects.toThrow(PrivatePayloadError);
  });
});
