import { english, type Translator } from '@/i18n/core';
import type { MatchEvent, MatchReplay, PerTeam, RoundPlan, RoundSummary, TacticalReveal, TeamId } from '@tactical-arena/contracts';
import { opponent, regains, shotWithin, side, teamStats } from '@/lib/analysis';
import type { FatigueNote } from '@/lib/fatigue';
import { BUILD_UP, FOCUS, POSTURE, REGAIN, TARGETED, TEAM_NAME, WIDTH, type PlayerLookup } from '@/lib/matchText';

/**
 * One finding. {@code observed} lines only restate recorded numbers; {@code reading} is an optional interpretation,
 * always worded as an observation about this match ("after", "coincided with"), never as a cause.
 */
export type Insight = {
  id: string;
  title: string;
  teamId: TeamId | null;
  observed: string[];
  reading?: string;
  /** Clock second to rewind to, if the finding has one moment. */
  seekTo?: number;
  /** Uses the hidden orders, so it exists only after full time. */
  needsOrders: boolean;
};

// ---------------------------------------------------------------- with the revealed orders

export type OrderChange = { control: string; from: string; to: string };

/** Per-round averages for one side over a run of rounds (0-based, inclusive). */
export type Window = { from: number; to: number; shots: number; chanceQuality: number; possession: number; territory: number };

export type Adjustment = {
  teamId: TeamId;
  /** 0-based round the new orders start. */
  round: number;
  changes: OrderChange[];
  before: Window;
  after: Window;
  /** The other side also changed orders at the same round boundary, or within the after window. */
  opponentChanged: boolean;
};

type Orders = Pick<RoundPlan, 'formation' | 'tactics' | 'targeted' | 'substitutions'>;
const localizedCache = new WeakMap<Translator, ReturnType<typeof createLocalized>>();
function localized(trn: Translator) {
  let value = localizedCache.get(trn);
  if (!value) { value = createLocalized(trn); localizedCache.set(trn, value); }
  return value;
}
function createLocalized(trn: Translator) {
  const ROUND_SECONDS = 540;

  const QUICK_SECONDS = 15;

  const FAILED_COUNTER_SECONDS = 12;

  const PUNISH_SECONDS = 30;

  const plural = (n: number, one: string, many = `${one}s`) => trn(n === 1 ? '{0} '+one : '{0} '+many, [n]);

  const minute = (second: number) => `${Math.floor(second / 60)}′`;

  const share = (part: number, whole: number) => (whole > 0 ? Math.round((100 * part) / whole) : 0);

  /** Goals by how they came about, from the evidence on the shot that scored. */
  function goalOrigins(events: MatchEvent[], byId: Map<string, MatchEvent>, team: TeamId): Insight | null {
    const goals = events.filter((e) => e.type === 'GOAL' && e.teamId === team);
    if (goals.length === 0) return null;
    let quick = 0;
    let setPiece = 0;
    let headers = 0;
    for (const g of goals) {
      const shot = g.causeEventId ? byId.get(g.causeEventId) : undefined;
      if (!shot) continue;
      if (shot.evidence.header === true) headers++;
      if (typeof shot.evidence.setPiece === 'string') setPiece++;
      else if (typeof shot.evidence.secondsSinceRegain === 'number' && shot.evidence.secondsSinceRegain <= QUICK_SECONDS) quick++;
    }
    const other = goals.length - quick - setPiece;
    const parts = [
      quick && trn("{0} within {1} s of winning the ball", [quick, QUICK_SECONDS]),
      setPiece && trn("{0} from {1}", [setPiece, setPiece === 1 ? trn("a set piece") : trn("set pieces")]),
      other && trn("{0} from longer spells of possession", [other]),
    ].filter(Boolean);
    const observed = [trn("{0} scored {1}: {2}.", [trn(TEAM_NAME[team]), goals.length, parts.join(', ')])];
    if (headers) observed.push(trn("{0} headed.", [plural(headers, 'goal was', 'goals were')]));
    const reading = goals.length >= 2 && quick * 2 > goals.length
      ? trn("{0}’s goals came mostly from quick attacks after winning the ball.", [trn(TEAM_NAME[team])])
      : goals.length >= 2 && setPiece * 2 > goals.length ? trn("{0} relied on set pieces for most of its goals.", [trn(TEAM_NAME[team])]) : undefined;
    return { id: `goals-${team}`, title: trn("How {0} scored", [trn(TEAM_NAME[team])]), teamId: team, observed, reading, seekTo: goals[0].second - 6, needsOrders: false };
  }

  /** Balls lost in a side's own defensive third, and how many the opponent shot from within 30 s. */
  function dangerousTurnovers(events: MatchEvent[], loser: TeamId): Insight | null {
    const winner = opponent(loser);
    let count = 0;
    let shots = 0;
    let goals = 0;
    let firstGoal: number | undefined;
    events.forEach((e, i) => {
      if ((e.type !== 'INTERCEPTION' && e.type !== 'TURNOVER') || e.teamId !== winner || e.evidence.lostBand !== 'DEFENSIVE') return;
      count++;
      const next = shotWithin(events, i, winner, PUNISH_SECONDS);
      if (!next) return;
      shots++;
      if (next.goal) {
        goals++;
        firstGoal ??= e.second;
      }
    });
    if (count === 0 || (shots === 0 && count < 3)) return null;
    const followed = shots === 0 ? trn("none was followed by a shot within 30 s")
      : trn("{0} {1} followed by a {2} shot within {3} s{4}", [shots, shots === 1 ? trn("was") : trn("were"), trn(TEAM_NAME[winner]), PUNISH_SECONDS, goals ? ` (${plural(goals, 'goal')})` : '']);
    return {
      id: `own-third-${loser}`, title: trn("{0} losing the ball near its own goal", [trn(TEAM_NAME[loser])]), teamId: loser,
      observed: [trn("{0} lost the ball in its own defensive third {1}; {2}.", [trn(TEAM_NAME[loser]), plural(count, 'time'), followed])],
      seekTo: firstGoal !== undefined ? firstGoal - 4 : undefined, needsOrders: false,
    };
  }

  /** Goals against the engine's chance-quality total, when they differ clearly. */
  function finishing(summaries: RoundSummary[], team: TeamId): Insight | null {
    const s = teamStats(summaries);
    const k = side(team);
    const goals = s.goals[k];
    const cq = s.chanceQuality[k];
    if (s.shots[k] < 3 || Math.abs(goals - cq) < 1.5) return null;
    const more = goals > cq;
    return {
      id: `finishing-${team}`, title: trn("{0}’s goals against its chances", [trn(TEAM_NAME[team])]), teamId: team,
      observed: [trn("{0} scored {1} from {2} with a combined chance quality of {3} (the engine’s uncalibrated estimate, not xG).", [trn(TEAM_NAME[team]), goals, plural(s.shots[k], 'shot'), cq.toFixed(2)])],
      reading: trn("{0} goals than the chances were rated. Over a single match this often comes down to variance, so it is not evidence of a lasting edge.", [more ? trn("More") : trn("Fewer")]),
      needsOrders: false,
    };
  }

  /** A side with clearly more of the ball that did not have more shots. */
  function possessionVersusShots(summaries: RoundSummary[]): Insight | null {
    const s = teamStats(summaries);
    const more: TeamId = s.possession.blue >= s.possession.red ? 'BLUE' : 'RED';
    const less = opponent(more);
    if (s.possession[side(more)] - s.possession[side(less)] < 10 || s.shots[side(less)] < s.shots[side(more)]) return null;
    return {
      id: 'possession-shots', title: trn("Possession and shots"), teamId: more,
      observed: [trn("{0} had {1}% of possession; {2} had {3} shots to {4}’s {5}.", [trn(TEAM_NAME[more]), Math.round(s.possession[side(more)]), trn(TEAM_NAME[less]), s.shots[side(less)], trn(TEAM_NAME[more]), s.shots[side(more)]])],
      reading: trn("In this match, {0}’s possession did not turn into more shots.", [trn(TEAM_NAME[more])]),
      needsOrders: false,
    };
  }

  /** Players the engine reported tiring, and the evidence-backed fatigue notes. */
  function fatigue(events: MatchEvent[], notes: FatigueNote[]): Insight | null {
    const first: PerTeam<number | null> = { blue: null, red: null };
    const count = { blue: 0, red: 0 };
    for (const e of events) {
      if (e.type !== 'FATIGUE' || !e.teamId) continue;
      const k = side(e.teamId);
      count[k]++;
      first[k] ??= e.second;
    }
    if (count.blue + count.red === 0) return null;
    const line = (t: TeamId) => {
      const k = side(t);
      return count[k] ? trn("{0} reported tiring, the first at {1}", [trn("{0} players from {1}", [count[k], trn(TEAM_NAME[t])]), minute(first[k]!)]) : trn("no {0} player reported tiring", [trn(TEAM_NAME[t])]);
    };
    const observed = [`${line('BLUE')}; ${line('RED')}.`.replace(/^./, (c) => c.toUpperCase())];
    if (notes.length) observed.push(trn("{0}, a player already tiring lost the ball and the opponent shot within 30 s.", [plural(notes.length, 'time')]));
    return { id: 'fatigue', title: trn("Fatigue"), teamId: null, observed, needsOrders: false };
  }

  const CONTROLS: { label: string; value: (p: Pick<RoundPlan, 'formation' | 'tactics' | 'targeted'>, players: PlayerLookup) => string }[] = [
    { label: trn("Formation"), value: (p) => p.formation },
    { label: 'Build-up', value: (p) => trn(BUILD_UP[p.tactics.buildUp]) },
    { label: trn("Without the ball"), value: (p) => trn(POSTURE[p.tactics.defensivePosture]) },
    { label: trn("Attack"), value: (p) => trn(FOCUS[p.tactics.attackFocus]) },
    { label: trn("Defensive width"), value: (p) => trn(WIDTH[p.tactics.defensiveWidth]) },
    { label: trn("After winning it"), value: (p) => trn(REGAIN[p.tactics.afterRegain]) },
    {
      label: trn("Targeted order"),
      value: (p, players) => p.targeted.kind === 'NONE' ? 'None'
        : `${trn(TARGETED[p.targeted.kind])}${p.targeted.playerId && players.get(p.targeted.playerId) ? `: ${players.get(p.targeted.playerId)!.name}` : ''}`,
    },
  ];

  /** What changed in {@code next}: each control that differs, then each substitution made with it (D-094). */
  function orderChanges(prev: Orders, next: Orders, players: PlayerLookup): OrderChange[] {
    const name = (id: string) => players.get(id)?.name ?? id;
    return [
      ...CONTROLS.flatMap((c) => {
        const from = c.value(prev, players);
        const to = c.value(next, players);
        return from === to ? [] : [{ control: c.label, from, to }];
      }),
      ...(next.substitutions ?? []).map((s) => ({ control: trn("Substitution"), from: name(s.outId), to: name(s.inId) })),
    ];
  }

  function window(summaries: RoundSummary[], team: TeamId, from: number, to: number): Window {
    const k = side(team);
    const rounds = summaries.slice(from, to + 1);
    const n = Math.max(1, rounds.length);
    const avg = (f: (s: RoundSummary) => number) => rounds.reduce((a, s) => a + f(s), 0) / n;
    return {
      from, to,
      shots: avg((s) => s.shots[k]),
      chanceQuality: avg((s) => s.chanceQuality[k]),
      possession: avg((s) => share(s.possessionSeconds[k], s.possessionSeconds.blue + s.possessionSeconds.red)),
      territory: avg((s) => share(s.secondsInOpponentHalf[k], s.toSecond - s.fromSecond)),
    };
  }

  /** Every change of orders between rounds, with the side's per-round numbers while the old and new orders applied. */
  function adjustments(reveal: TacticalReveal, summaries: RoundSummary[], players: PlayerLookup): Adjustment[] {
    const out: Adjustment[] = [];
    for (const team of ['BLUE', 'RED'] as TeamId[]) {
      const plans = reveal.plans[side(team)];
      const changeRounds = plans.map((p, i) => (i > 0 && orderChanges(plans[i - 1], p, players).length ? i : -1)).filter((i) => i > 0);
      changeRounds.forEach((r, k) => {
        const prev = k === 0 ? 0 : changeRounds[k - 1];
        const next = k + 1 < changeRounds.length ? changeRounds[k + 1] - 1 : summaries.length - 1;
        const other = reveal.plans[side(opponent(team))];
        const opponentChanged = other.some((p, i) => i >= r && i <= next && i > 0 && orderChanges(other[i - 1], p, players).length > 0);
        out.push({
          teamId: team, round: r, changes: orderChanges(plans[r - 1], plans[r], players),
          before: window(summaries, team, prev, r - 1), after: window(summaries, team, r, next), opponentChanged,
        });
      });
    }
    return out.sort((a, b) => a.round - b.round);
  }

  /**
   * A hedged reading of one change: what differed in the side's per-round numbers, never why. Returns undefined when
   * nothing moved clearly (shots by at least 1 a round, or chance quality by at least 0.1).
   */
  function adjustmentReading(a: Adjustment): string | undefined {
    const shots = a.after.shots - a.before.shots;
    const cq = a.after.chanceQuality - a.before.chanceQuality;
    const parts = [
      Math.abs(shots) >= 1 && trn("{0} shots per round ({1} → {2})", [shots > 0 ? trn("more") : trn("fewer"), a.before.shots.toFixed(1), a.after.shots.toFixed(1)]),
      Math.abs(cq) >= 0.1 && trn("{0} chance quality per round ({1} → {2})", [cq > 0 ? trn("higher") : trn("lower"), a.before.chanceQuality.toFixed(2), a.after.chanceQuality.toFixed(2)]),
    ].filter(Boolean);
    if (parts.length === 0) return undefined;
    const also = a.opponentChanged ? trn(" {0} also changed orders in that period.", [trn(TEAM_NAME[opponent(a.teamId)])]) : '';
    return trn("After this change {0} had {1}. The score, fatigue and the opponent’s orders differ between these periods too, so the change alone may not explain it.{2}", [trn(TEAM_NAME[a.teamId]), parts.join(trn(' and ')), also]);
  }

  function adjustmentSummary(list: Adjustment[]): Insight | null {
    const line = (t: TeamId) => {
      const own = list.filter((a) => a.teamId === t);
      return own.length === 0 ? trn("{0} kept one plan all match", [trn(TEAM_NAME[t])])
        : trn("{0} changed orders {1} (at {2})", [trn(TEAM_NAME[t]), plural(own.length, 'time'), own.map((a) => minute(a.round * ROUND_SECONDS)).join(', ')]);
    };
    return {
      id: 'adjustments', title: trn("Tactical changes"), teamId: null,
      observed: [`${line('BLUE')}; ${line('RED')}.`], needsOrders: true,
    };
  }

  /** Losses by a side on COUNTER within 12 s of its own regain, against its other losses. */
  function failedCounters(events: MatchEvent[], reveal: TacticalReveal, team: TeamId): Insight | null {
    const plans = reveal.plans[side(team)];
    const counterRounds = plans.filter((p) => p.tactics.afterRegain === 'COUNTER').length;
    if (counterRounds === 0) return null;
    const own = regains(events).filter((r) => r.teamId === team);
    const winner = opponent(team);
    let failed = 0;
    let failedShots = 0;
    let other = 0;
    let otherShots = 0;
    let firstShot: number | undefined;
    events.forEach((e, i) => {
      if ((e.type !== 'INTERCEPTION' && e.type !== 'TURNOVER') || e.teamId !== winner) return;
      const round = Math.min(plans.length - 1, Math.floor(e.second / ROUND_SECONDS));
      const last = own.filter((r) => r.second <= e.second && Math.floor(r.second / ROUND_SECONDS) === round).at(-1);
      const shot = shotWithin(events, i, winner, PUNISH_SECONDS) !== null;
      if (plans[round].tactics.afterRegain === 'COUNTER' && last && e.second - last.second <= FAILED_COUNTER_SECONDS) {
        failed++;
        if (shot) {
          failedShots++;
          firstShot ??= e.second;
        }
      } else {
        other++;
        if (shot) otherShots++;
      }
    });
    if (failed === 0) return null;
    const rate = share(failedShots, failed);
    const otherRate = share(otherShots, other);
    const teamName = trn(TEAM_NAME[team]);
    return {
      id: `counters-${team}`, title: trn("{0}’s counter-attacks that broke down", [teamName]), teamId: team,
      observed: [
        trn("{0} played Counter in {1} and lost the ball within {2} s of winning it {3} in those rounds.", [teamName, plural(counterRounds, 'round'), FAILED_COUNTER_SECONDS, plural(failed, 'time')]),
        trn("{0} shot within {1} s after {2} of them ({3}%), against {4}% after {5}’s other losses.", [trn(TEAM_NAME[winner]), PUNISH_SECONDS, failedShots, rate, otherRate, teamName]),
      ],
      reading: Math.abs(rate - otherRate) <= 3
        ? trn("In this match, a broken-down counter was followed by a shot about as often as any other lost ball.")
        : trn("In this match, broken-down counters were followed by shots {0} often than {1}’s other lost balls.", [rate > otherRate ? trn("more") : trn("less"), teamName]),
      seekTo: firstShot !== undefined ? firstShot - 4 : undefined, needsOrders: true,
    };
  }

  /**
   * All findings for a finished match, most useful first. Findings that need orders appear only when {@code reveal}
   * is given; callers pass it only after full time.
   */
  function matchInsights(replay: MatchReplay, reveal: TacticalReveal | null, players: PlayerLookup, notes: FatigueNote[]): Insight[] {
    const events = replay.rounds.flatMap((r) => r.events);
    const byId = new Map(events.map((e) => [e.id, e]));
    const summaries = replay.rounds.map((r) => r.summary);
    const teams: TeamId[] = ['BLUE', 'RED'];
    const list: (Insight | null)[] = [
      ...teams.map((t) => goalOrigins(events, byId, t)),
      reveal ? adjustmentSummary(adjustments(reveal, summaries, players)) : null,
      ...(reveal ? teams.map((t) => failedCounters(events, reveal, t)) : []),
      ...teams.map((t) => dangerousTurnovers(events, t)),
      ...teams.map((t) => finishing(summaries, t)),
      possessionVersusShots(summaries),
      fatigue(events, notes),
    ];
    return list.filter((i): i is Insight => i !== null);
  }

  /** Minutes each side spent with each value of each control, from the revealed orders (9 minutes per round). */
  function minutesBySetting(plans: RoundPlan[], players: PlayerLookup): { control: string; minutes: Map<string, number> }[] {
    return CONTROLS.map((c) => {
      const minutes = new Map<string, number>();
      for (const p of plans) minutes.set(c.value(p, players), (minutes.get(c.value(p, players)) ?? 0) + 9);
      return { control: c.label, minutes };
    });
  }
  return { orderChanges, adjustments, adjustmentReading, matchInsights, minutesBySetting };
}
export function orderChanges(prev: Orders, next: Orders, players: PlayerLookup, trn: Translator = english): OrderChange[] { return localized(trn).orderChanges(prev, next, players); }

export function adjustments(reveal: TacticalReveal, summaries: RoundSummary[], players: PlayerLookup, trn: Translator = english): Adjustment[] { return localized(trn).adjustments(reveal, summaries, players); }

export function adjustmentReading(a: Adjustment, trn: Translator = english): string | undefined { return localized(trn).adjustmentReading(a); }

export function matchInsights(replay: MatchReplay, reveal: TacticalReveal | null, players: PlayerLookup, notes: FatigueNote[], trn: Translator = english): Insight[] { return localized(trn).matchInsights(replay, reveal, players, notes); }

export function minutesBySetting(plans: RoundPlan[], players: PlayerLookup, trn: Translator = english): { control: string; minutes: Map<string, number> }[] { return localized(trn).minutesBySetting(plans, players); }
