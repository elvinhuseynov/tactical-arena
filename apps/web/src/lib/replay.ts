import type {
  BallState, Broadcast, BroadcastPhase, MatchEvent, MatchReplay, PerTeam, Point, RoundSummary, TeamId,
} from '@tactical-arena/contracts';

type BroadcastFrame = Broadcast['frames'][number];
export type Flight = Broadcast['flights'][number];

/** An event and the moment it becomes visible on the broadcast track (seconds). */
export type Cue = { at: number; event: MatchEvent };

/** The whole match on one clock, in seconds. */
export type Timeline = {
  /** Players in kick-off order (the first round's track). */
  playerIds: string[];
  /**
   * Order of each frame's `xy` pairs: its round's track. Substitutions and moves between slots change it between rounds
   * (D-093, D-094); rounds with the same players share one array, so a frame can be interpolated into the next.
   */
  frameIds: string[][];
  times: number[];
  frames: BroadcastFrame[];
  flights: Flight[];
  cues: Cue[];
  cueTimes: number[];
  end: number;
};

export type Sample = {
  players: Map<string, Point>;
  ball: Point;
  ballState: BallState;
  holderId: string | null;
  phase: BroadcastPhase;
  phaseTeam: TeamId | null;
};

/** Flattens every round's broadcast track onto one clock. */
export function buildTimeline(replay: MatchReplay): Timeline {
  const frames = replay.rounds.flatMap((r) => r.broadcast.frames);
  const frameIds: string[][] = [];
  let ids: string[] = [];
  for (const r of replay.rounds) {
    if (r.broadcast.playerIds.join() !== ids.join()) ids = r.broadcast.playerIds;
    for (let i = 0; i < r.broadcast.frames.length; i++) frameIds.push(ids);
  }
  const events = new Map(replay.rounds.flatMap((r) => r.events).map((e) => [e.id, e]));
  const cues: Cue[] = [];
  for (const c of replay.rounds.flatMap((r) => r.broadcast.cues)) {
    const event = events.get(c.eventId);
    if (event) cues.push({ at: c.ds / 10, event });
  }
  const last = replay.rounds.at(-1);
  return {
    playerIds: replay.rounds[0]?.broadcast.playerIds ?? [],
    frameIds,
    times: frames.map((f) => f.ds / 10),
    frames,
    flights: replay.rounds.flatMap((r) => r.broadcast.flights),
    cues,
    cueTimes: cues.map((c) => c.at),
    end: last ? last.summary.toSecond : 0,
  };
}

/** Index of the last entry at or before {@code t} (binary search), or -1 before the first. */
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

/**
 * The broadcast at clock time {@code t}: positions linear between the two recorded frames around it, never
 * extrapolated. Frames recorded at the same instant are a cut (a dead ball placed), so nothing slides across them.
 * With {@code interpolate} false it shows the latest recorded frame as it was recorded.
 */
export function sampleAt(timeline: Timeline, t: number, interpolate = true): Sample {
  const { times, frames } = timeline;
  const i = Math.max(0, frameIndexAt(times, t));
  const a = frames[i];
  const playerIds = timeline.frameIds[i] ?? timeline.playerIds;
  // Across a substitution the players differ, so the next frame is a cut.
  const b = interpolate && timeline.frameIds[i + 1] === timeline.frameIds[i] ? frames[i + 1] : undefined;
  const span = b ? times[i + 1] - times[i] : 0;
  const f = span > 0 ? Math.min(1, Math.max(0, (t - times[i]) / span)) : 0;
  const players = new Map<string, Point>();
  playerIds.forEach((id, k) => {
    const x = a.xy[2 * k];
    const y = a.xy[2 * k + 1];
    players.set(id, b ? { x: lerp(x, b.xy[2 * k], f), y: lerp(y, b.xy[2 * k + 1], f) } : { x, y });
  });
  const ball = b ? { x: lerp(a.ball.x, b.ball.x, f), y: lerp(a.ball.y, b.ball.y, f) } : a.ball;
  return { players, ball, ballState: a.ballState, holderId: a.holderId, phase: a.phase, phaseTeam: a.phaseTeam };
}

/** Events whose caption a tiring report must not cut short. */
const HEADLINE = new Set<MatchEvent['type']>(['GOAL', 'SHOT', 'SAVE']);

/** Seconds a headline keeps the caption before a tiring report may replace it. */
export const HEADLINE_HOLD = 5;

/**
 * The latest narrated event visible at {@code t}, or null before kick-off. A player starting to tire is narrated,
 * except while a goal, shot or save from the last {@link HEADLINE_HOLD} seconds is still the story.
 */
export function latestCue(timeline: Timeline, t: number): Cue | null {
  for (let i = frameIndexAt(timeline.cueTimes, t); i >= 0; i--) {
    const cue = timeline.cues[i];
    if (cue.event.type === 'MOVE') continue;
    if (cue.event.type === 'FATIGUE' && headlineBefore(timeline, i)) continue;
    return cue;
  }
  return null;
}

function headlineBefore(timeline: Timeline, index: number): boolean {
  const at = timeline.cues[index].at;
  for (let i = index - 1; i >= 0 && at - timeline.cues[i].at <= HEADLINE_HOLD; i--) {
    if (HEADLINE.has(timeline.cues[i].event.type)) return true;
  }
  return false;
}

/** Score from the goals the broadcast has shown by {@code t}. */
export function scoreAt(cues: Cue[], t: number): PerTeam<number> {
  const score = { blue: 0, red: 0 };
  for (const c of cues) {
    if (c.at > t) break;
    if (c.event.type === 'GOAL' && c.event.teamId) score[c.event.teamId === 'BLUE' ? 'blue' : 'red']++;
  }
  return score;
}

/** Zero-based round index the clock is in; the final second belongs to the last round. */
export function roundIndexAt(replay: MatchReplay, t: number): number {
  const i = replay.rounds.findIndex((r) => t < r.summary.toSecond);
  return i === -1 ? replay.rounds.length - 1 : i;
}

/** Ball movements in progress or ended within the last {@code fade} seconds, for drawing their lines. */
export function flightsAt(flights: Flight[], t: number, fade = 1.5): Flight[] {
  const out: Flight[] = [];
  for (const f of flights) {
    if (f.fromDs / 10 > t) break;
    if (t <= f.toDs / 10 + fade) out.push(f);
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
