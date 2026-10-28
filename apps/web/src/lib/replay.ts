import type { MatchEvent, MatchReplay, PerTeam, Point, ReplayFrame, RoundSummary, TeamId } from '@tactical-arena/contracts';

/** Every recorded frame of the match on one clock. */
export type Timeline = { times: number[]; frames: ReplayFrame[]; events: MatchEvent[]; end: number };

export type Sample = {
  players: Map<string, Point>;
  ball: Point;
  possessionTeamId: TeamId | null;
};

/**
 * Flattens all rounds onto one clock. The engine records several frames within the same simulated second
 * (e.g. a restart then its first pass), so frames sharing a second are spread evenly across that second.
 * Each frame keeps its exact recorded positions at its own time; only the moments between frames are interpolated.
 */
export function buildTimeline(replay: MatchReplay): Timeline {
  const frames = replay.rounds.flatMap((r) => r.frames);
  const times: number[] = [];
  let i = 0;
  while (i < frames.length) {
    let j = i;
    while (j < frames.length && frames[j].second === frames[i].second) j++;
    for (let k = i; k < j; k++) times.push(frames[i].second + (k - i) / (j - i));
    i = j;
  }
  const events = replay.rounds.flatMap((r) => r.events);
  const last = replay.rounds.at(-1);
  return { times, frames, events, end: last ? last.summary.toSecond : 0 };
}

/** Index of the last frame at or before {@code t} (binary search), or -1 before the first frame. */
export function frameIndexAt(times: number[], t: number): number {
  let lo = 0;
  let hi = times.length - 1;
  let found = -1;
  while (lo <= hi) {
    const mid = (lo + hi) >> 1;
    if (times[mid] <= t) {
      found = mid;
      lo = mid + 1;
    } else {
      hi = mid - 1;
    }
  }
  return found;
}

const lerp = (a: number, b: number, f: number) => a + (b - a) * f;

/** Positions at clock time {@code t}: linear between the two recorded frames around it, never extrapolated. */
export function sampleAt(timeline: Timeline, t: number): Sample {
  const { times, frames } = timeline;
  const i = Math.max(0, frameIndexAt(times, t));
  const a = frames[i];
  const b = frames[i + 1];
  const f = b && times[i + 1] > times[i] ? Math.min(1, Math.max(0, (t - times[i]) / (times[i + 1] - times[i]))) : 0;
  const players = new Map<string, Point>();
  const next = b ? new Map(b.players.map((p) => [p.id, p])) : null;
  for (const p of a.players) {
    const q = next?.get(p.id) ?? p;
    players.set(p.id, { x: lerp(p.x, q.x, f), y: lerp(p.y, q.y, f) });
  }
  const ball = b ? { x: lerp(a.ball.x, b.ball.x, f), y: lerp(a.ball.y, b.ball.y, f) } : a.ball;
  return { players, ball, possessionTeamId: a.possessionTeamId };
}

/** Score from the GOAL events that have happened by {@code t}. */
export function scoreAt(events: MatchEvent[], t: number): PerTeam<number> {
  const score = { blue: 0, red: 0 };
  for (const e of events) {
    if (e.second > t) break;
    if (e.type === 'GOAL' && e.teamId) score[e.teamId === 'BLUE' ? 'blue' : 'red']++;
  }
  return score;
}

/** Zero-based round index the clock is in; the final second belongs to the last round. */
export function roundIndexAt(replay: MatchReplay, t: number): number {
  const i = replay.rounds.findIndex((r) => t < r.summary.toSecond);
  return i === -1 ? replay.rounds.length - 1 : i;
}

/** The most recent event at or before {@code t}, or null before kick-off. Events are in clock order. */
export function lastEventAt(events: MatchEvent[], t: number): MatchEvent | null {
  let lo = 0;
  let hi = events.length - 1;
  let found: MatchEvent | null = null;
  while (lo <= hi) {
    const mid = (lo + hi) >> 1;
    if (events[mid].second <= t) {
      found = events[mid];
      lo = mid + 1;
    } else {
      hi = mid - 1;
    }
  }
  return found;
}

const DRAWN: ReadonlySet<MatchEvent['type']> = new Set(['PASS', 'DRIBBLE', 'SHOT']);

/** Passes, carries and shots to draw as arrows: those that started within the last {@code window} seconds. */
export function actionsAt(events: MatchEvent[], t: number, window = 3): MatchEvent[] {
  const out: MatchEvent[] = [];
  for (const e of events) {
    if (e.second > t) break;
    if (e.second > t - window && DRAWN.has(e.type) && e.from && e.to) out.push(e);
  }
  return out;
}

const STAT_KEYS = [
  'goals', 'shots', 'shotsOnTarget', 'chanceQuality', 'possessionSeconds', 'passesAttempted',
  'passesCompleted', 'corners', 'foulsCommitted',
] as const satisfies readonly (keyof RoundSummary)[];

export type StatKey = (typeof STAT_KEYS)[number];
export type MatchStats = Record<StatKey, PerTeam<number>>;

/** Sums the public round summaries; pass only rounds that have finished so stats never run ahead of the replay. */
export function sumStats(summaries: RoundSummary[]): MatchStats {
  const out = Object.fromEntries(STAT_KEYS.map((k) => [k, { blue: 0, red: 0 }])) as MatchStats;
  for (const s of summaries) {
    for (const k of STAT_KEYS) {
      out[k].blue += s[k].blue;
      out[k].red += s[k].red;
    }
  }
  return out;
}

export function clock(second: number): string {
  const s = Math.max(0, Math.floor(second));
  return `${Math.floor(s / 60)}:${String(s % 60).padStart(2, '0')}`;
}
