import { english, type Translator } from '@/i18n/core';
import type { MatchEvent, MatchReplay, Point, PublicPlayer, TacticalReveal, TeamId } from '@tactical-arena/contracts';
import { framePositions, localNumbers, opponent, regains, shotWithin, side, type LocalNumbers } from '@/lib/analysis';
import { adjustments } from '@/lib/insights';
import { TEAM_NAME, type PlayerLookup } from '@/lib/matchText';
import { clock, frameIndexAt, type Timeline } from '@/lib/replay';

export type TurningKind = 'GOAL' | 'DANGEROUS_TURNOVER' | 'OVERLOAD' | 'FAILED_COUNTER' | 'ADJUSTMENT';

export const TURNING_LABEL: Record<TurningKind, string> = {
  GOAL: 'Goal', DANGEROUS_TURNOVER: 'Dangerous turnover', OVERLOAD: 'Overload', FAILED_COUNTER: 'Counter broke down',
  ADJUSTMENT: 'Tactical change',
};

/** A moment worth replaying: recorded facts, an optional hedged reading, and where to rewind to. */
export type TurningPoint = {
  id: string;
  kind: TurningKind;
  /** Clock second the broadcast shows it; it is listed only once the clock gets there. */
  at: number;
  seekTo: number;
  teamId: TeamId;
  title: string;
  observed: string[];
  reading?: string;
  needsOrders: boolean;
  /** The recorded events this point is built from (none for a tactical change), so lists of events can mark them. */
  eventIds: string[];
};

type Context = {
  events: MatchEvent[];
  timeline: Timeline;
  cueTime: Map<string, number>;
  players: PlayerLookup;
  teamOf: (id: string) => TeamId | undefined;
  isKeeper: (id: string) => boolean;
};
const localizedCache = new WeakMap<Translator, ReturnType<typeof createLocalized>>();
function localized(trn: Translator) {
  let value = localizedCache.get(trn);
  if (!value) { value = createLocalized(trn); localizedCache.set(trn, value); }
  return value;
}
function createLocalized(trn: Translator) {
  const ROUND_SECONDS = 540;

  const RADIUS_M = 15;

  const FAILED_COUNTER_SECONDS = 12;

  const PUNISH_SECONDS = 30;

  const BAND: Record<string, string> = {
    DEFENSIVE: trn("its own defensive third"), BUILDUP: trn("its own half"), ATTACKING: trn("the opponent’s half"), FINAL_THIRD: trn("the final third"),
  };

  const who = (players: PlayerLookup, id: string | null) => {
    const p = id ? players.get(id) : undefined;
    return p ? `#${p.number} ${p.name}` : trn("a player");
  };

  /** Numbers within 15 m of {@code point} on the recorded keyframe shown at clock time {@code at}. */
  function numbersAt(ctx: Context, at: number, point: Point, attacking: TeamId): { n: LocalNumbers; frameAt: number } | null {
    const index = frameIndexAt(ctx.timeline.times, at);
    if (index < 0) return null;
    const n = localNumbers(framePositions(ctx.timeline, index), ctx.teamOf, ctx.isKeeper, point, attacking, RADIUS_M);
    return { n, frameAt: ctx.timeline.times[index] };
  }

  const numbersLine = (team: TeamId, n: LocalNumbers, frameAt: number) =>
    trn("Within {0} m of the ball: {1} {2} v {3} goal-side {4} ", [RADIUS_M, n.attackers, trn(TEAM_NAME[team]), n.defendersGoalSide, trn(TEAM_NAME[opponent(team)])])
    + trn("({0} in all), on the recorded keyframe at {1}.", [n.defenders, clock(frameAt)]);

  function goals(ctx: Context): TurningPoint[] {
    const byId = new Map(ctx.events.map((e) => [e.id, e]));
    const won = regains(ctx.events);
    return ctx.events.filter((e) => e.type === 'GOAL' && e.teamId).map((g) => {
      const team = g.teamId!;
      const shot = g.causeEventId ? byId.get(g.causeEventId) : undefined;
      const at = ctx.cueTime.get(g.id) ?? g.second;
      const observed: string[] = [];
      if (shot) {
        if (typeof shot.evidence.setPiece === 'string') {
          observed.push(trn("Scored from a {0}.", [trn(String(shot.evidence.setPiece).charAt(0) + String(shot.evidence.setPiece).slice(1).toLowerCase().replaceAll('_', ' '))]));
        } else {
          const round = Math.floor(shot.second / ROUND_SECONDS);
          const regain = won.filter((r) => r.teamId === team && r.second <= shot.second && Math.floor(r.second / ROUND_SECONDS) === round).at(-1);
          if (regain) {
            const passes = ctx.events.filter((e) => e.type === 'PASS' && e.teamId === team && e.evidence.completed === true
              && e.second >= regain.second && e.second <= shot.second).length;
            const where = regain.regainBand ? BAND[regain.regainBand] ?? trn('midfield') : trn("its own half");
            observed.push(trn("{0} won the ball in {1} {2} s before the shot, then completed {3} {4}.", [trn(TEAM_NAME[team]), where, Math.round(shot.second - regain.second), passes, passes === 1 ? trn('pass') : trn('passes')]));
          }
        }
        const shotAt = ctx.cueTime.get(shot.id) ?? shot.second;
        const near = shot.from ? numbersAt(ctx, shotAt, shot.from, team) : null;
        if (near) observed.push(numbersLine(team, near.n, near.frameAt));
      }
      return {
        id: `goal-${g.id}`, kind: 'GOAL' as const, at, seekTo: Math.max(0, (shot ? ctx.cueTime.get(shot.id) ?? shot.second : at) - 8), teamId: team,
        title: trn("{0} scores for {1}", [who(ctx.players, g.actorId), trn(TEAM_NAME[team])]), observed, needsOrders: false,
        eventIds: shot ? [g.id, shot.id] : [g.id],
      };
    });
  }

  function dangerousTurnovers(ctx: Context): TurningPoint[] {
    const out: TurningPoint[] = [];
    ctx.events.forEach((e, i) => {
      if ((e.type !== 'INTERCEPTION' && e.type !== 'TURNOVER') || !e.teamId || e.evidence.lostBand !== 'DEFENSIVE') return;
      const next = shotWithin(ctx.events, i, e.teamId, PUNISH_SECONDS);
      if (!next) return;
      const loser = opponent(e.teamId);
      const outcome = next.goal ? trn('scored') : trn("shot ({0})", [trn(String(next.shot.evidence.outcome ?? '').toLowerCase()) || trn('recorded')]);
      out.push({
        id: `turnover-${e.id}`, kind: 'DANGEROUS_TURNOVER', at: ctx.cueTime.get(next.shot.id) ?? next.shot.second,
        seekTo: Math.max(0, (ctx.cueTime.get(e.id) ?? e.second) - 4), teamId: loser,
        title: trn("{0} lost the ball in its own defensive third", [trn(TEAM_NAME[loser])]),
        observed: [trn("{0} won it; {1} {2} {3} s later.", [who(ctx.players, e.actorId), trn(TEAM_NAME[e.teamId]), outcome, Math.round(next.shot.second - e.second)])],
        needsOrders: false, eventIds: [e.id, next.shot.id],
      });
    });
    return out;
  }

  /** Open-play shots taken with at least two more attackers than goal-side defenders near the ball (goals are listed as goals). */
  function overloads(ctx: Context): TurningPoint[] {
    const scored = new Set(ctx.events.filter((e) => e.type === 'GOAL').map((e) => e.causeEventId));
    return ctx.events.flatMap((s) => {
      if (s.type !== 'SHOT' || !s.teamId || !s.from || scored.has(s.id) || typeof s.evidence.setPiece === 'string') return [];
      const at = ctx.cueTime.get(s.id) ?? s.second;
      const near = numbersAt(ctx, at, s.from, s.teamId);
      if (!near || near.n.attackers - near.n.defendersGoalSide < 2) return [];
      return [{
        id: `overload-${s.id}`, kind: 'OVERLOAD' as const, at, seekTo: Math.max(0, at - 6), teamId: s.teamId,
        title: trn("{0} outnumbered the defence at a shot", [trn(TEAM_NAME[s.teamId])]),
        observed: [numbersLine(s.teamId, near.n, near.frameAt), trn("{0} shot: {1}.", [who(ctx.players, s.actorId), trn(String(s.evidence.outcome ?? '').toLowerCase()) || trn('recorded')])],
        needsOrders: false, eventIds: [s.id],
      }];
    });
  }

  /** With the revealed orders: a side on COUNTER losing the ball within 12 s of winning it, followed by an opponent shot. */
  function failedCounters(ctx: Context, reveal: TacticalReveal): TurningPoint[] {
    const won = regains(ctx.events);
    const out: TurningPoint[] = [];
    ctx.events.forEach((e, i) => {
      if ((e.type !== 'INTERCEPTION' && e.type !== 'TURNOVER') || !e.teamId) return;
      const loser = opponent(e.teamId);
      const round = Math.floor(e.second / ROUND_SECONDS);
      const plan = reveal.plans[side(loser)][round];
      if (!plan || plan.tactics.afterRegain !== 'COUNTER') return;
      const own = won.filter((r) => r.teamId === loser && r.second <= e.second && Math.floor(r.second / ROUND_SECONDS) === round).at(-1);
      if (!own || e.second - own.second > FAILED_COUNTER_SECONDS) return;
      const next = shotWithin(ctx.events, i, e.teamId, PUNISH_SECONDS);
      if (!next) return;
      const lossAt = ctx.cueTime.get(e.id) ?? e.second;
      const index = frameIndexAt(ctx.timeline.times, lossAt);
      const observed = [trn("{0} (on Counter this round) won the ball and lost it again {1} s later; {2} {3} {4} s after that.", [trn(TEAM_NAME[loser]), Math.round(e.second - own.second), trn(TEAM_NAME[e.teamId]), next.goal ? trn('scored') : trn("shot"), Math.round(next.shot.second - e.second)])];
      if (index >= 0) {
        const positions = framePositions(ctx.timeline, index);
        const frame = ctx.timeline.frames[index];
        let goalSide = 0;
        let outfield = 0;
        for (const [id, p] of positions) {
          if (ctx.teamOf(id) !== loser || ctx.isKeeper(id)) continue;
          outfield++;
          if (loser === 'BLUE' ? p.x < frame.ball.x : p.x > frame.ball.x) goalSide++;
        }
        observed.push(trn("{0} of {1} {2} outfielders were goal-side of the ball when it was lost (recorded keyframe at {3}).", [goalSide, outfield, trn(TEAM_NAME[loser]), clock(ctx.timeline.times[index])]));
      }
      out.push({
        id: `counter-${e.id}`, kind: 'FAILED_COUNTER', at: ctx.cueTime.get(next.shot.id) ?? next.shot.second, seekTo: Math.max(0, lossAt - 6),
        teamId: loser, title: trn("{0}’s counter broke down", [trn(TEAM_NAME[loser])]), observed, needsOrders: true,
        eventIds: [e.id, next.shot.id],
      });
    });
    return out;
  }

  /**
   * Turning points of the match in clock order. Those that rely on the hidden orders (broken-down counters, tactical
   * changes) are produced only when {@code reveal} is given, i.e. after full time.
   */
  function turningPoints(replay: MatchReplay, timeline: Timeline, cueTime: Map<string, number>, players: PublicPlayer[],
    lookup: PlayerLookup, reveal: TacticalReveal | null): TurningPoint[] {
    const byId = new Map(players.map((p) => [p.id, p]));
    const ctx: Context = {
      events: replay.rounds.flatMap((r) => r.events), timeline, cueTime, players: lookup,
      teamOf: (id) => byId.get(id)?.teamId, isKeeper: (id) => byId.get(id)?.goalkeeper ?? false,
    };
    const list = [...goals(ctx), ...dangerousTurnovers(ctx), ...overloads(ctx)];
    if (reveal) {
      list.push(...failedCounters(ctx, reveal));
      for (const a of adjustments(reveal, replay.rounds.map((r) => r.summary), lookup, trn)) {
        const at = a.round * ROUND_SECONDS;
        list.push({
          id: `adjust-${a.teamId}-${a.round}`, kind: 'ADJUSTMENT', at, seekTo: at, teamId: a.teamId,
          title: trn("{0} changed orders at {1}′", [trn(TEAM_NAME[a.teamId]), a.round * 9]),
          observed: [a.changes.map((c) => `${c.control}: ${c.from} → ${c.to}`).join('; ') + '.'],
          needsOrders: true, eventIds: [],
        });
      }
    }
    return list.sort((a, b) => a.at - b.at);
  }
  return { turningPoints };
}
export function turningPoints(replay: MatchReplay, timeline: Timeline, cueTime: Map<string, number>, players: PublicPlayer[], lookup: PlayerLookup, reveal: TacticalReveal | null, trn: Translator = english): TurningPoint[] { return localized(trn).turningPoints(replay, timeline, cueTime, players, lookup, reveal); }
