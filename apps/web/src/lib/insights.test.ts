import type { MatchEvent, MatchReplay, RoundPlan, RoundSummary, TacticalReveal, TeamTactics } from '@tactical-arena/contracts';
import { describe, expect, it } from 'vitest';
import { keyframeAt, localNumbers, playerMatchStats, teamStats } from '@/lib/analysis';
import { adjustmentReading, adjustments, matchInsights } from '@/lib/insights';
import type { PlayerLookup } from '@/lib/matchText';
import { buildTimeline } from '@/lib/replay';
import { sampleView } from '@/test/fixtureView';

const ev = (id: string, second: number, type: MatchEvent['type'], teamId: MatchEvent['teamId'], actorId: string,
  extra: Partial<MatchEvent> = {}): MatchEvent => ({
  id, second, sequence: 0, type, teamId, actorId, targetId: null, from: null, to: null, causeEventId: null,
  evidence: {}, reasonCodes: [], ...extra,
});

const per = (blue: number, red: number) => ({ blue, red });

function summary(i: number, s: Partial<RoundSummary> = {}): RoundSummary {
  return {
    roundIndex: i, fromSecond: i * 540, toSecond: (i + 1) * 540, goals: per(0, 0), shots: per(1, 1), shotsOnTarget: per(0, 0),
    chanceQuality: per(0.1, 0.1), possessionSeconds: per(270, 270), secondsInOpponentHalf: per(200, 200),
    passesAttempted: per(50, 50), passesCompleted: per(40, 45), corners: per(0, 0), foulsCommitted: per(1, 1),
    turnoversLostByBand: { blue: { defensive: 1, buildup: 2, attacking: 3, finalThird: 4 }, red: { defensive: 0, buildup: 1, attacking: 1, finalThird: 1 } },
    keyEvents: [], ...s,
  };
}

function replayOf(events: MatchEvent[], summaries: RoundSummary[] = Array.from({ length: 10 }, (_, i) => summary(i))): MatchReplay {
  return {
    engineVersion: 'e', balanceVersion: 'b', seed: 1, kickoff: sampleView(),
    rounds: summaries.map((s, i) => ({
      summary: s, events: events.filter((e) => Math.floor(e.second / 540) === i),
      broadcast: { playerIds: [], frames: [], flights: [], cues: [] }, after: sampleView(),
    })),
  };
}

const TACTICS: TeamTactics = { buildUp: 'MIXED', defensivePosture: 'MID', attackFocus: 'BALANCED', defensiveWidth: 'BALANCED', afterRegain: 'SECURE' };
const plan = (i: number, t: Partial<TeamTactics> = {}): RoundPlan => ({
  roundIndex: i, formation: '4-3-3', tactics: { ...TACTICS, ...t }, targeted: { kind: 'NONE', playerId: null },
});
const players: PlayerLookup = new Map([['BLUE-10', { name: 'B. Striker', teamId: 'BLUE', number: 10 }]]);

describe('match analysis', () => {
  it('counts each player’s recorded actions, including balls lost and fouls', () => {
    const events = [
      ev('p1', 10, 'PASS', 'BLUE', 'BLUE-6', { evidence: { completed: true } }),
      ev('p2', 14, 'PASS', 'BLUE', 'BLUE-6', { evidence: { completed: false } }),
      ev('i', 14, 'INTERCEPTION', 'RED', 'RED-4', { causeEventId: 'p2' }),
      ev('d', 20, 'DRIBBLE', 'RED', 'RED-9', { targetId: 'BLUE-3', evidence: { foul: true } }),
      ev('s', 30, 'SHOT', 'BLUE', 'BLUE-10'),
      ev('g', 30, 'GOAL', 'BLUE', 'BLUE-10', { causeEventId: 's' }),
    ];
    const stats = playerMatchStats(events);
    expect(stats.get('BLUE-6')).toMatchObject({ passes: 2, passesCompleted: 1, ballsLost: 1 });
    expect(stats.get('RED-4')).toMatchObject({ ballsWon: 1 });
    expect(stats.get('RED-9')).toMatchObject({ foulsWon: 1 });
    expect(stats.get('BLUE-3')).toMatchObject({ foulsCommitted: 1 });
    expect(stats.get('BLUE-10')).toMatchObject({ shots: 1, goals: 1 });
  });

  it('turns round summaries into shares and accuracy', () => {
    const s = teamStats([summary(0), summary(1, { possessionSeconds: per(360, 180) })]);
    expect(s.possession.blue).toBeCloseTo(58.33, 1);
    expect(s.passAccuracy).toEqual({ blue: 80, red: 90 });
    expect(s.territory.blue).toBeCloseTo((400 / 1080) * 100);
    expect(s.lostByBand.blue.finalThird).toBe(8);
  });

  it('knows whether the clock sits on a recorded keyframe or between two', () => {
    const replay = replayOf([]);
    replay.rounds[0].broadcast = {
      playerIds: ['BLUE-10'], flights: [], cues: [],
      frames: [0, 30, 60].map((ds) => ({ ds, ball: { x: 0, y: 0 }, ballState: 'HELD', holderId: null, phase: 'PLAY', phaseTeam: null, xy: [0, 0] })),
    };
    const timeline = buildTimeline(replay);
    expect(keyframeAt(timeline, 3)).toMatchObject({ index: 1, between: false });
    expect(keyframeAt(timeline, 4.5)).toMatchObject({ index: 1, between: true });
    expect(keyframeAt(timeline, 4.5).since).toBeCloseTo(1.5);
  });

  it('counts players near the ball from recorded positions, and which defenders are goal-side', () => {
    const team = (id: string) => (id.startsWith('BLUE') ? 'BLUE' as const : 'RED' as const);
    const positions = new Map([
      ['BLUE-9', { x: 7000, y: 5000 }], ['BLUE-10', { x: 7300, y: 5500 }], ['BLUE-8', { x: 6800, y: 4500 }],
      ['RED-4', { x: 7600, y: 5000 }], ['RED-6', { x: 6500, y: 5000 }], ['RED-1', { x: 7100, y: 5000 }],
    ]);
    const n = localNumbers(positions, team, (id) => id === 'RED-1', { x: 7000, y: 5000 }, 'BLUE');
    expect(n).toEqual({ attackers: 3, defenders: 2, defendersGoalSide: 1 });
  });
});

describe('insights', () => {
  const goalEvents = [
    ev('s1', 100, 'SHOT', 'BLUE', 'BLUE-10', { evidence: { secondsSinceRegain: 8 } }),
    ev('g1', 100, 'GOAL', 'BLUE', 'BLUE-10', { causeEventId: 's1' }),
    ev('s2', 800, 'SHOT', 'BLUE', 'BLUE-10', { evidence: { secondsSinceRegain: 6, header: true } }),
    ev('g2', 800, 'GOAL', 'BLUE', 'BLUE-10', { causeEventId: 's2' }),
    ev('s3', 1500, 'SHOT', 'BLUE', 'BLUE-10', { evidence: { setPiece: 'CORNER', secondsSinceRegain: 999 } }),
    ev('g3', 1500, 'GOAL', 'BLUE', 'BLUE-10', { causeEventId: 's3' }),
  ];

  it('describes how goals came about from the shot evidence', () => {
    const goals = matchInsights(replayOf(goalEvents), null, players, []).find((i) => i.id === 'goals-BLUE')!;
    expect(goals.observed[0]).toBe('Blue scored 3: 2 within 15 s of winning the ball, 1 from a set piece.');
    expect(goals.observed[1]).toBe('1 goal was headed.');
    expect(goals.reading).toMatch(/quick attacks/);
  });

  it('keeps findings that need the hidden orders out until the orders are revealed', () => {
    const before = matchInsights(replayOf(goalEvents), null, players, []);
    expect(before.some((i) => i.needsOrders)).toBe(false);
    const reveal: TacticalReveal = { finalScore: per(3, 0), plans: { blue: Array.from({ length: 10 }, (_, i) => plan(i)), red: Array.from({ length: 10 }, (_, i) => plan(i)) } };
    expect(matchInsights(replayOf(goalEvents), reveal, players, []).some((i) => i.needsOrders)).toBe(true);
  });

  it('compares a side’s rounds before and after it changed orders, and notes when the opponent changed too', () => {
    const summaries = Array.from({ length: 10 }, (_, i) => summary(i, { shots: per(i < 4 ? 1 : 3, 1) }));
    const blue = Array.from({ length: 10 }, (_, i) => plan(i, i >= 4 ? { buildUp: 'DIRECT' } : {}));
    const red = Array.from({ length: 10 }, (_, i) => plan(i, i >= 6 ? { defensivePosture: 'LOW' } : {}));
    const [a, b] = adjustments({ finalScore: per(0, 0), plans: { blue, red } }, summaries, players);
    expect(a).toMatchObject({ teamId: 'BLUE', round: 4, changes: [{ control: 'Build-up', from: 'Mixed', to: 'Direct' }], opponentChanged: true });
    expect(a.before).toMatchObject({ from: 0, to: 3, shots: 1 });
    expect(a.after).toMatchObject({ from: 4, to: 9, shots: 3 });
    expect(adjustmentReading(a)).toMatch(/^After this change Blue had more shots per round \(1\.0 → 3\.0\)/);
    expect(b).toMatchObject({ teamId: 'RED', round: 6 });
  });

  it('never words a finding as a cause', () => {
    const events = [
      ...goalEvents,
      ev('p', 2000, 'PASS', 'RED', 'RED-4', { evidence: { completed: false } }),
      ev('t', 2000, 'TURNOVER', 'BLUE', 'BLUE-9', { causeEventId: 'p', evidence: { lostBand: 'DEFENSIVE' } }),
      ev('s4', 2010, 'SHOT', 'BLUE', 'BLUE-9'),
      ev('g4', 2010, 'GOAL', 'BLUE', 'BLUE-9', { causeEventId: 's4' }),
      ev('f', 3000, 'FATIGUE', 'RED', 'RED-4', { evidence: { energy: 3900 } }),
    ];
    const summaries = Array.from({ length: 10 }, (_, i) => summary(i, { goals: per(i === 0 ? 4 : 0, 0), shots: per(1, 2), possessionSeconds: per(400, 140) }));
    const blue = Array.from({ length: 10 }, (_, i) => plan(i, { afterRegain: 'COUNTER', ...(i >= 5 ? { buildUp: 'DIRECT' } : {}) }));
    const reveal: TacticalReveal = { finalScore: per(4, 0), plans: { blue, red: Array.from({ length: 10 }, (_, i) => plan(i)) } };
    const all = matchInsights(replayOf(events, summaries), reveal, players, []);
    const text = [...all.flatMap((i) => [i.title, ...i.observed, i.reading ?? '']),
      ...adjustments(reveal, summaries, players).map((a) => adjustmentReading(a) ?? '')].join(' ');
    expect(all.length).toBeGreaterThan(3);
    expect(text).not.toMatch(/\b(because|caused|causes|led to|due to|resulted in|thanks to)\b/i);
  });
});
