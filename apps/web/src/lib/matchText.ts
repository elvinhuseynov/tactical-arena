import { english, type Translator } from '@/i18n/core';
import type {
  AfterRegain, Archetype, AttackFocus, BroadcastPhase, BuildUp, Controller, DefensivePosture, DefensiveWidth, EventType,
  MatchEvent, PublicPlayer, RoundSummary, TargetedKind, TeamId,
} from '@tactical-arena/contracts';
import type { Cue, Sample } from '@/lib/replay';

export const TEAM_NAME: Record<TeamId, string> = { BLUE: 'Blue', RED: 'Red' };

export const SQUADS: { value: Archetype; label: string }[] = [
  { value: 'BALANCED', label: 'Balanced' },
  { value: 'POSSESSION', label: 'Possession' },
  { value: 'COUNTER', label: 'Counter-attack' },
];

export { FORMATIONS } from '@/lib/formations';

export const CONTROLLERS: { value: Controller; label: string; hint: string }[] = [
  { value: 'MANUAL', label: 'You', hint: 'Plays your plan below for all ten rounds.' },
  { value: 'COUNTER', label: 'Counter bot', hint: 'Reads the opponent from public evidence and adapts each round.' },
  { value: 'REACTIVE', label: 'Reactive bot', hint: 'Reacts to the score and its own chances.' },
  { value: 'PASSIVE', label: 'Passive bot', hint: 'Keeps the default plan all match.' },
  { value: 'RANDOM', label: 'Random bot', hint: 'Picks a random legal plan every round.' },
];

export const BUILD_UP: Record<BuildUp, string> = { SHORT: 'Short', MIXED: 'Mixed', DIRECT: 'Direct' };

export const POSTURE: Record<DefensivePosture, string> = { LOW: 'Low block', MID: 'Mid block', HIGH: 'High press' };

export const FOCUS: Record<AttackFocus, string> = { LEFT: 'Left', CENTER: 'Centre', RIGHT: 'Right', BALANCED: 'Balanced' };

export const WIDTH: Record<DefensiveWidth, string> = { NARROW: 'Narrow', BALANCED: 'Balanced', WIDE: 'Wide' };

export const REGAIN: Record<AfterRegain, string> = { COUNTER: 'Counter', SECURE: 'Secure' };

export const TARGETED: Record<TargetedKind, string> = {
  NONE: 'None',
  MARK_PLAYER: 'Man-mark a player',
  TARGET_DEFENDER: 'Attack a defender',
};


export const EVENT_LABEL: Record<EventType, string> = {
  MOVE: 'Movement', PASS: 'Pass', DRIBBLE: 'Dribble', SHOT: 'Shot', SAVE: 'Save', GOAL: 'Goal',
  TURNOVER: 'Ball won', INTERCEPTION: 'Interception', RESTART: 'Restart', FATIGUE: 'Fatigue', SUBSTITUTION: 'Substitution',
};

export type PlayerLookup = Map<string, Pick<PublicPlayer, 'name' | 'teamId'> & { number: number }>;

/** Seconds an event stays as the caption before it gives way to what is happening now. */
export const CAPTION_SECONDS = 5;
const localizedCache = new WeakMap<Translator, ReturnType<typeof createLocalized>>();
function localized(trn: Translator) {
  let value = localizedCache.get(trn);
  if (!value) { value = createLocalized(trn); localizedCache.set(trn, value); }
  return value;
}
function createLocalized(trn: Translator) {
  const PASS_TYPE: Record<string, string> = {
    SHORT: trn("short pass"), PROGRESSIVE: trn("forward pass"), SWITCH: trn("switch of play"), LONG: trn("long ball"), THROUGH: trn("through ball"),
    CLEARANCE: trn("clearance"), CROSS: trn("cross"), CUTBACK: trn("cut-back"), TOUCH: trn("loose touch"),
  };

  const RESTART: Record<string, string> = {
    KICKOFF: trn('Kick-off'), FREE_KICK: trn("Free kick"), CORNER: trn("Corner"), GOAL_KICK: trn("Goal kick"), THROW_IN: trn('Throw-in'),
    OFFSIDE_FREE_KICK: trn("Offside: free kick"), PENALTY: trn("Penalty"),
  };

  const SHOT_OUTCOME: Record<string, string> = { GOAL: trn("scores"), SAVED: trn("saved"), MISSED: trn("off target"), BLOCKED: trn("blocked") };

  /** One plain sentence for a recorded event, built only from its public fields and evidence. */
  function describeEvent(e: MatchEvent, players: PlayerLookup): string {
    const who = (id: string | null) => {
      const p = id ? players.get(id) : undefined;
      return p ? `#${p.number} ${p.name}` : trn("A player");
    };
    const ev = e.evidence;
    switch (e.type) {
      case 'PASS': {
        const kind = PASS_TYPE[String(ev.passType)] ?? trn("pass");
        const length = typeof ev.lengthMeters === 'number' ? trn(" ({0} m)", [Math.round(ev.lengthMeters)]) : '';
        if (ev.completed === false) return trn("{0}: {1}{2} doesn’t find its man", [who(e.actorId), kind, length]);
        return trn("{0}: {1}{2} to {3}", [who(e.actorId), kind, length, who(e.targetId)]);
      }
      case 'DRIBBLE':
        return ev.carryType === 'ADVANCE' ? trn("{0} carries the ball forward", [who(e.actorId)]) : trn("{0} shields the ball", [who(e.actorId)]);
      case 'SHOT': {
        const distance = typeof ev.distanceMeters === 'number' ? trn(" from {0} m", [Math.round(ev.distanceMeters)]) : '';
        const verb = ev.header ? trn("heads at goal") : trn("shoots");
        return `${who(e.actorId)} ${verb}${distance}: ${SHOT_OUTCOME[String(ev.outcome)] ?? String(ev.outcome).toLowerCase()}`;
      }
      case 'SAVE':
        return ev.held ? trn("{0} holds the shot", [who(e.actorId)]) : trn("{0} parries it away", [who(e.actorId)]);
      case 'GOAL':
        return trn("Goal! {0} scores for {1}", [who(e.actorId), e.teamId ? trn(TEAM_NAME[e.teamId]) : '']);
      case 'TURNOVER':
        return trn("{0} wins the ball", [who(e.actorId)]);
      case 'INTERCEPTION':
        return trn("{0} intercepts", [who(e.actorId)]);
      case 'RESTART':
        return trn("{0} to {1}", [RESTART[String(ev.restart)] ?? trn("Restart"), e.teamId ? trn(TEAM_NAME[e.teamId]) : '—']);
      case 'SUBSTITUTION':
        return trn("Substitution for {0}: {1} comes on for {2}", [e.teamId ? trn(TEAM_NAME[e.teamId]) : '', who(e.actorId), who(String(ev.outId ?? ''))]);
      case 'FATIGUE':
        return typeof ev.energy === 'number'
          ? trn("{0} is tiring ({1}% energy)", [who(e.actorId), Math.round(ev.energy / 100)])
          : trn("{0} is tiring", [who(e.actorId)]);
      default:
        return `${who(e.actorId)}: ${trn(EVENT_LABEL[e.type])}`;
    }
  }

  /** What a stoppage looks like in words; {@code team} is the side taking it (or the scorer). */
  const PHASE_TEXT: Record<Exclude<BroadcastPhase, 'PLAY'>, (team: string) => string> = {
    BALL_OUT: () => trn("Ball out of play"),
    GOAL: (team) => trn("Goal for {0}", [team]),
    FOUL: (team) => trn("Foul: free kick to {0}", [team]),
    OFFSIDE: (team) => trn("Offside: free kick to {0}", [team]),
    KICKOFF: (team) => trn("Kick-off to {0}: players walk back into shape", [team]),
    CORNER: (team) => trn("Corner to {0}: players take up positions", [team]),
    THROW_IN: (team) => trn("Throw-in to {0}", [team]),
    GOAL_KICK: (team) => trn("Goal kick to {0}", [team]),
    FREE_KICK: (team) => trn("Free kick to {0}", [team]),
    PENALTY: (team) => trn("Penalty to {0}", [team]),
    KEEPER_BALL: (team) => trn("{0}’s keeper has the ball", [team]),
  };

  /**
   * The line under the pitch: the latest event while it is fresh, otherwise the current phase (a stoppage, or who
   * is on the ball), so it never shows a stale action.
   */
  function liveCaption(cue: Cue | null, sample: Sample, t: number, players: PlayerLookup): string {
    if (cue && t - cue.at <= CAPTION_SECONDS) return describeEvent(cue.event, players);
    if (sample.phase !== 'PLAY') return PHASE_TEXT[sample.phase](sample.phaseTeam ? trn(TEAM_NAME[sample.phaseTeam]) : '—');
    const holder = sample.holderId ? players.get(sample.holderId) : undefined;
    if (holder) return trn("On the ball: #{0} {1} ({2})", [holder.number, holder.name, trn(TEAM_NAME[holder.teamId])]);
    return cue ? '' : trn('Kick-off');
  }

  function phaseLabel(phase: BroadcastPhase): string | null {
    if (phase === 'PLAY') return null;
    return trn(phase.charAt(0) + phase.slice(1).toLowerCase().replaceAll('_', ' '));
  }
  return { describeEvent, liveCaption, phaseLabel };
}
export function describeEvent(e: MatchEvent, players: PlayerLookup, trn: Translator = english): string { return localized(trn).describeEvent(e, players); }

export function liveCaption(cue: Cue | null, sample: Sample, t: number, players: PlayerLookup, trn: Translator = english): string { return localized(trn).liveCaption(cue, sample, t, players); }

export function phaseLabel(phase: BroadcastPhase, trn: Translator = english): string | null { return localized(trn).phaseLabel(phase); }

/** Render API explanations from stable descriptors, including replays loaded in a different language. */
export function eventExplanations(event: RoundSummary['keyEvents'][number], t: Translator = english): string {
  return event.explanationMessages?.map((message) => t(message)).join(' ') ?? event.explanations.map((line) => t(line)).join(' ');
}
