import type { BandCounts, MatchEvent, MatchReplay, PerTeam, Point, RoundSummary, TeamId } from '@tactical-arena/contracts';
import { frameIndexAt, type Timeline } from '@/lib/replay';

/** Everything here is computed from recorded public data only: round summaries, events and broadcast keyframes. */

export const side = (t: TeamId): keyof PerTeam<number> => (t === 'BLUE' ? 'blue' : 'red');
export const opponent = (t: TeamId): TeamId => (t === 'BLUE' ? 'RED' : 'BLUE');

const zero = () => ({ blue: 0, red: 0 });
const pct = (part: number, whole: number) => (whole > 0 ? (100 * part) / whole : 0);

export type TeamStats = {
  goals: PerTeam<number>;
  shots: PerTeam<number>;
  shotsOnTarget: PerTeam<number>;
  chanceQuality: PerTeam<number>;
  /** Share of possession time, 0..100. */
  possession: PerTeam<number>;
  /** Share of the side's time spent in the opponent half, 0..100 of the period. */
  territory: PerTeam<number>;
  passesAttempted: PerTeam<number>;
  passesCompleted: PerTeam<number>;
  /** Completed / attempted, 0..100. */
  passAccuracy: PerTeam<number>;
  corners: PerTeam<number>;
  fouls: PerTeam<number>;
  lostByBand: PerTeam<BandCounts>;
};

/** Totals over the given round summaries. */
export function teamStats(summaries: RoundSummary[]): TeamStats {
  const sum = (f: (s: RoundSummary) => PerTeam<number>) => {
    const out = zero();
    for (const s of summaries) {
      out.blue += f(s).blue;
      out.red += f(s).red;
    }
    return out;
  };
  const possessionSeconds = sum((s) => s.possessionSeconds);
  const opponentHalf = sum((s) => s.secondsInOpponentHalf);
  const seconds = summaries.reduce((a, s) => a + (s.toSecond - s.fromSecond), 0);
  const attempted = sum((s) => s.passesAttempted);
  const completed = sum((s) => s.passesCompleted);
  const bands = (team: keyof PerTeam<number>): BandCounts => {
    const b = { defensive: 0, buildup: 0, attacking: 0, finalThird: 0 };
    for (const s of summaries) {
      const c = s.turnoversLostByBand[team];
      b.defensive += c.defensive;
      b.buildup += c.buildup;
      b.attacking += c.attacking;
      b.finalThird += c.finalThird;
    }
    return b;
  };
  const possessionTotal = possessionSeconds.blue + possessionSeconds.red;
  return {
    goals: sum((s) => s.goals),
    shots: sum((s) => s.shots),
    shotsOnTarget: sum((s) => s.shotsOnTarget),
    chanceQuality: sum((s) => s.chanceQuality),
    possession: { blue: pct(possessionSeconds.blue, possessionTotal), red: pct(possessionSeconds.red, possessionTotal) },
    territory: { blue: pct(opponentHalf.blue, seconds), red: pct(opponentHalf.red, seconds) },
    passesAttempted: attempted,
    passesCompleted: completed,
    passAccuracy: { blue: pct(completed.blue, attempted.blue), red: pct(completed.red, attempted.red) },
    corners: sum((s) => s.corners),
    fouls: sum((s) => s.foulsCommitted),
    lostByBand: { blue: bands('blue'), red: bands('red') },
  };
}

export type PlayerLine = {
  passes: number;
  passesCompleted: number;
  shots: number;
  goals: number;
  ballsWon: number;
  ballsLost: number;
  foulsCommitted: number;
  foulsWon: number;
};

const TURNOVER_TYPES = new Set<MatchEvent['type']>(['INTERCEPTION', 'TURNOVER']);

/**
 * Per-player match stats, each counted from a recorded event: passes (PASS actor and `completed`), shots, goals,
 * balls won (actor of an interception or turnover), balls lost (actor of the pass or dribble it came from) and fouls
 * (a dribble with `foul`: the carrier won it, the challenger committed it).
 */
export function playerMatchStats(events: MatchEvent[]): Map<string, PlayerLine> {
  const out = new Map<string, PlayerLine>();
  const line = (id: string) => {
    let l = out.get(id);
    if (!l) {
      l = { passes: 0, passesCompleted: 0, shots: 0, goals: 0, ballsWon: 0, ballsLost: 0, foulsCommitted: 0, foulsWon: 0 };
      out.set(id, l);
    }
    return l;
  };
  const byId = new Map(events.map((e) => [e.id, e]));
  for (const e of events) {
    if (!e.actorId) continue;
    switch (e.type) {
      case 'PASS':
        line(e.actorId).passes++;
        if (e.evidence.completed === true) line(e.actorId).passesCompleted++;
        break;
      case 'SHOT':
        line(e.actorId).shots++;
        break;
      case 'GOAL':
        line(e.actorId).goals++;
        break;
      case 'DRIBBLE':
        if (e.evidence.foul === true) {
          line(e.actorId).foulsWon++;
          if (e.targetId) line(e.targetId).foulsCommitted++;
        }
        break;
      default:
        if (TURNOVER_TYPES.has(e.type)) {
          line(e.actorId).ballsWon++;
          const cause = e.causeEventId ? byId.get(e.causeEventId) : undefined;
          if (cause?.actorId && (cause.type === 'PASS' || cause.type === 'DRIBBLE') && cause.teamId !== e.teamId) {
            line(cause.actorId).ballsLost++;
          }
        }
    }
  }
  return out;
}

/** A side winning the ball: an interception or turnover, or its keeper holding a shot. */
export type Regain = { teamId: TeamId; second: number; eventId: string; regainBand: string | null; lostBand: string | null };

export function regains(events: MatchEvent[]): Regain[] {
  const out: Regain[] = [];
  for (const e of events) {
    if (!e.teamId) continue;
    if (TURNOVER_TYPES.has(e.type)) {
      out.push({
        teamId: e.teamId, second: e.second, eventId: e.id,
        regainBand: typeof e.evidence.regainBand === 'string' ? e.evidence.regainBand : null,
        lostBand: typeof e.evidence.lostBand === 'string' ? e.evidence.lostBand : null,
      });
    } else if (e.type === 'SAVE' && e.evidence.held === true) {
      out.push({ teamId: e.teamId, second: e.second, eventId: e.id, regainBand: 'DEFENSIVE', lostBand: null });
    }
  }
  return out;
}

/**
 * Whether a shot by {@code shooter} followed within {@code seconds} of event index {@code from}, before the other side
 * won the ball back or restarted play. Returns the shot and, if it was scored, its goal.
 */
export function shotWithin(events: MatchEvent[], from: number, shooter: TeamId, seconds: number):
  { shot: MatchEvent; goal: MatchEvent | null } | null {
  const start = events[from].second;
  for (let k = from + 1; k < events.length; k++) {
    const n = events[k];
    if (n.second > start + seconds) return null;
    if ((TURNOVER_TYPES.has(n.type) || n.type === 'RESTART') && n.teamId && n.teamId !== shooter) return null;
    if (n.type === 'SAVE' && n.evidence.held === true && n.teamId !== shooter) return null;
    if (n.type === 'SHOT' && n.teamId === shooter) {
      return { shot: n, goal: events.find((g) => g.type === 'GOAL' && g.causeEventId === n.id) ?? null };
    }
  }
  return null;
}

export type Keyframe = {
  index: number;
  /** Clock second of the recorded frame shown or interpolated from. */
  at: number;
  /** True when the clock sits between two recorded frames (positions on screen are interpolated). */
  between: boolean;
  /** Seconds since the recorded frame. */
  since: number;
};

/** The latest recorded broadcast keyframe at or before {@code t}. */
export function keyframeAt(timeline: Timeline, t: number): Keyframe {
  const index = Math.max(0, frameIndexAt(timeline.times, t));
  const at = timeline.times[index] ?? 0;
  const next = timeline.times[index + 1];
  const since = Math.max(0, t - at);
  return { index, at, since, between: since > 0.05 && next !== undefined && next > at };
}

export const METERS_PER_UNIT_X = 105 / 10000;
const METERS_PER_UNIT_Y = 68 / 10000;

export function meters(a: Point, b: Point): number {
  return Math.hypot((a.x - b.x) * METERS_PER_UNIT_X, (a.y - b.y) * METERS_PER_UNIT_Y);
}

export type LocalNumbers = { attackers: number; defenders: number; defendersGoalSide: number };

/**
 * Outfielders of each side within {@code radiusM} of {@code point}, from one recorded keyframe. Goal-side defenders
 * stand between the point and the goal {@code attacking} is attacking (Blue attacks toward x = 10000).
 */
export function localNumbers(positions: Map<string, Point>, teamOf: (id: string) => TeamId | undefined,
  isKeeper: (id: string) => boolean, point: Point, attacking: TeamId, radiusM = 15): LocalNumbers {
  const out = { attackers: 0, defenders: 0, defendersGoalSide: 0 };
  for (const [id, p] of positions) {
    if (isKeeper(id) || meters(p, point) > radiusM) continue;
    const team = teamOf(id);
    if (team === attacking) out.attackers++;
    else if (team) {
      out.defenders++;
      if (attacking === 'BLUE' ? p.x > point.x : p.x < point.x) out.defendersGoalSide++;
    }
  }
  return out;
}

/** Recorded positions of every player at broadcast frame {@code index}. */
export function framePositions(timeline: Timeline, index: number): Map<string, Point> {
  const frame = timeline.frames[index];
  const out = new Map<string, Point>();
  if (!frame) return out;
  (timeline.frameIds[index] ?? timeline.playerIds).forEach((id, k) => out.set(id, { x: frame.xy[2 * k], y: frame.xy[2 * k + 1] }));
  return out;
}

/**
 * Average distance from its own goal line (m) of a side's outfielders while the opponent has the ball, per round:
 * over the recorded keyframes in which an opponent holds it.
 */
export function blockHeightByRound(replay: MatchReplay, teamOf: (id: string) => TeamId | undefined,
  isKeeper: (id: string) => boolean): PerTeam<number | null>[] {
  return replay.rounds.map((r) => {
    const sums = { blue: 0, red: 0 };
    const counts = { blue: 0, red: 0 };
    for (const f of r.broadcast.frames) {
      const holderTeam = f.holderId ? teamOf(f.holderId) : undefined;
      if (!holderTeam || f.phase !== 'PLAY') continue;
      const defending = opponent(holderTeam);
      r.broadcast.playerIds.forEach((id, k) => {
        if (teamOf(id) !== defending || isKeeper(id)) return;
        const x = f.xy[2 * k];
        sums[side(defending)] += (defending === 'BLUE' ? x : 10000 - x) * METERS_PER_UNIT_X;
        counts[side(defending)]++;
      });
    }
    return {
      blue: counts.blue ? sums.blue / counts.blue : null,
      red: counts.red ? sums.red / counts.red : null,
    };
  });
}

/** When a player was on the pitch, in match seconds; {@code on} 0 for a starter, {@code off} 5400 if he finished. */
export type Spell = { on: number; off: number; minutes: number };

/**
 * Who played and for how long (D-094): starters from kick-off, each substitute from his SUBSTITUTION event, everyone
 * until he came off or full time. Players who never came on are absent.
 */
export function minutesPlayed(replay: MatchReplay): Map<string, Spell> {
  const end = replay.rounds.at(-1)?.summary.toSecond ?? 0;
  const spells = new Map<string, { on: number; off: number }>();
  for (const p of replay.kickoff.players) spells.set(p.id, { on: 0, off: end });
  for (const e of replay.rounds.flatMap((r) => r.events)) {
    if (e.type !== 'SUBSTITUTION' || !e.actorId) continue;
    const out = spells.get(String(e.evidence.outId ?? ''));
    if (out) out.off = e.second;
    spells.set(e.actorId, { on: e.second, off: end });
  }
  return new Map([...spells].map(([id, s]) => [id, { ...s, minutes: Math.round((s.off - s.on) / 60) }]));
}
