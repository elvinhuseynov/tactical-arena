import { english, type Translator } from '@/i18n/core';
import type { MatchEvent, MatchReplay, TeamId } from '@tactical-arena/contracts';
import type { PlayerLookup } from '@/lib/matchText';

/** The engine's energy scale: a full tank. */
export const FULL_ENERGY = 10000;

/** Seconds after a lost ball within which an opponent shot or goal is linked to it. */
export const CONSEQUENCE_SECONDS = 30;

/** One recorded energy value; {@code tiring} marks the engine's FATIGUE event (the player crossed its tiring threshold). */
type Reading = { at: number; energy: number; tiring: boolean };

/** Every recorded energy reading per player, in clock order. */
export type EnergyTrack = Map<string, Reading[]>;

/** A player's energy at a moment of the replay, from the latest reading at or before it. */
export type PlayerEnergy = {
  /** Engine scale, 0..{@link FULL_ENERGY}. */
  energy: number;
  /** 0..100 */
  percent: number;
  /** Clock second the engine reported him tiring, or null. */
  tiringSince: number | null;
  /** Clock second of the reading shown. */
  asOf: number;
};

/** A lost ball by a player the engine had already reported tiring, followed by an opponent shot. */
export type FatigueNote = {
  /** Clock second the note becomes visible: when the broadcast shows the shot or goal. */
  at: number;
  /** Second of the lost ball, to rewind to. */
  lostAt: number;
  teamId: TeamId;
  actorId: string;
  text: string;
};
const localizedCache = new WeakMap<Translator, ReturnType<typeof createLocalized>>();
function localized(trn: Translator) {
  let value = localizedCache.get(trn);
  if (!value) { value = createLocalized(trn); localizedCache.set(trn, value); }
  return value;
}
function createLocalized(trn: Translator) {
  /**
   * Readings come only from what the engine recorded: kick-off, each FATIGUE event (at the moment the broadcast shows
   * it) and the end of each round. Nothing is estimated between readings, and nothing past the clock is ever used, so a
   * watched replay cannot reveal energy from rounds the viewer has not reached.
   */
  function energyTrack(replay: MatchReplay, cueTime: Map<string, number>): EnergyTrack {
    const track: EnergyTrack = new Map();
    const add = (id: string, r: Reading) => {
      const list = track.get(id);
      if (list) list.push(r);
      else track.set(id, [r]);
    };
    for (const p of replay.kickoff.players) add(p.id, { at: 0, energy: p.energy, tiring: false });
    for (const round of replay.rounds) {
      for (const e of round.events) {
        if (e.type === 'FATIGUE' && e.actorId && typeof e.evidence.energy === 'number') {
          add(e.actorId, { at: cueTime.get(e.id) ?? e.second, energy: e.evidence.energy, tiring: true });
        }
      }
      for (const p of round.after.players) add(p.id, { at: round.summary.toSecond, energy: p.energy, tiring: false });
    }
    for (const list of track.values()) list.sort((a, b) => a.at - b.at);
    return track;
  }

  /** Clock seconds at which any reading exists, ascending: energy shown can only change at these instants. */
  function readingTimes(track: EnergyTrack): number[] {
    return [...new Set([...track.values()].flatMap((list) => list.map((r) => r.at)))].sort((a, b) => a - b);
  }

  function energyAt(track: EnergyTrack, id: string, t: number): PlayerEnergy {
    let energy = FULL_ENERGY;
    let asOf = 0;
    let tiringSince: number | null = null;
    for (const r of track.get(id) ?? []) {
      if (r.at > t) break;
      energy = r.energy;
      asOf = r.at;
      if (r.tiring && tiringSince === null) tiringSince = r.at;
    }
    return { energy, percent: Math.round((100 * energy) / FULL_ENERGY), tiringSince, asOf };
  }

  const LOST_ON = new Set<MatchEvent['type']>(['PASS', 'DRIBBLE']);

  const CHANGES = new Set<MatchEvent['type']>(['INTERCEPTION', 'TURNOVER']);

  /**
   * Fatigue only becomes a story when the recorded events support it: the player had already been reported tiring,
   * lost the ball on his own pass or dribble, and the opponent shot within {@link CONSEQUENCE_SECONDS} without losing
   * it back. The note states that sequence; it does not claim tiredness caused it. Notes come in the order they
   * become visible.
   */
  function fatigueNotes(replay: MatchReplay, cueTime: Map<string, number>, players: PlayerLookup): FatigueNote[] {
    const events = replay.rounds.flatMap((r) => r.events);
    const byId = new Map(events.map((e) => [e.id, e]));
    const tiringAt = new Map<string, number>();
    const notes: FatigueNote[] = [];
    const name = (id: string) => {
      const p = players.get(id);
      return p ? `#${p.number} ${p.name}` : trn("A player");
    };
    events.forEach((e, i) => {
      if (e.type === 'FATIGUE' && e.actorId && !tiringAt.has(e.actorId)) tiringAt.set(e.actorId, e.second);
      if (!CHANGES.has(e.type) || !e.teamId || !e.causeEventId) return;
      const cause = byId.get(e.causeEventId);
      if (!cause || !LOST_ON.has(cause.type) || !cause.actorId) return;
      const since = tiringAt.get(cause.actorId);
      if (since === undefined || since > cause.second) return;
      const winner = e.teamId;
      for (let k = i + 1; k < events.length; k++) {
        const n = events[k];
        if (n.second > e.second + CONSEQUENCE_SECONDS) break;
        if (CHANGES.has(n.type) && n.teamId !== winner) break;
        if (n.type === 'RESTART' && n.teamId !== winner) break;
        if (n.type !== 'SHOT' || n.teamId !== winner) continue;
        const goal = events.find((g) => g.type === 'GOAL' && g.causeEventId === n.id);
        const shown = cueTime.get(goal?.id ?? n.id) ?? (goal ?? n).second;
        const gap = Math.round((goal ?? n).second - cause.second);
        const side = winner === 'BLUE' ? trn("Blue") : trn("Red");
        const outcome = goal ? trn("{0} scored {1} s later", [side, gap]) : trn("{0} had a shot {1} s later", [side, gap]);
        notes.push({
          at: shown,
          lostAt: cause.second,
          teamId: cause.teamId ?? (winner === 'BLUE' ? 'RED' : 'BLUE'),
          actorId: cause.actorId,
          text: trn("{0}, already tiring, lost the ball; {1}.", [name(cause.actorId), outcome]),
        });
        break;
      }
    });
    return notes.sort((a, b) => a.at - b.at);
  }
  return { energyTrack, readingTimes, energyAt, fatigueNotes };
}
export function energyTrack(replay: MatchReplay, cueTime: Map<string, number>, trn: Translator = english): EnergyTrack { return localized(trn).energyTrack(replay, cueTime); }

export function readingTimes(track: EnergyTrack, trn: Translator = english): number[] { return localized(trn).readingTimes(track); }

export function energyAt(track: EnergyTrack, id: string, t: number, trn: Translator = english): PlayerEnergy { return localized(trn).energyAt(track, id, t); }

export function fatigueNotes(replay: MatchReplay, cueTime: Map<string, number>, players: PlayerLookup, trn: Translator = english): FatigueNote[] { return localized(trn).fatigueNotes(replay, cueTime, players); }
