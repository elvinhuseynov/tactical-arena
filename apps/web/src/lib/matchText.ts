import type {
  AfterRegain, Archetype, AttackFocus, BuildUp, Controller, DefensivePosture, DefensiveWidth, FormationLabel, MatchEvent,
  PublicPlayer, TargetedKind, TeamId,
} from '@tactical-arena/contracts';

export const TEAM_NAME: Record<TeamId, string> = { BLUE: 'Blue', RED: 'Red' };

export const SQUADS: { value: Archetype; label: string }[] = [
  { value: 'BALANCED', label: 'Balanced' },
  { value: 'POSSESSION', label: 'Possession' },
  { value: 'COUNTER', label: 'Counter-attack' },
];

export const FORMATIONS: FormationLabel[] = ['4-3-3', '4-4-2', '4-2-3-1'];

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

const PASS_TYPE: Record<string, string> = {
  SHORT: 'short pass', PROGRESSIVE: 'forward pass', SWITCH: 'switch of play', LONG: 'long ball', THROUGH: 'through ball',
  CLEARANCE: 'clearance', CROSS: 'cross', TOUCH: 'loose touch',
};

const RESTART: Record<string, string> = {
  KICKOFF: 'Kick-off', FREE_KICK: 'Free kick', CORNER: 'Corner', GOAL_KICK: 'Goal kick', THROW_IN: 'Throw-in',
  OFFSIDE_FREE_KICK: 'Offside: free kick', PENALTY: 'Penalty',
};

const SHOT_OUTCOME: Record<string, string> = { GOAL: 'scores', SAVED: 'saved', MISSED: 'off target', BLOCKED: 'blocked' };

export type PlayerLookup = Map<string, Pick<PublicPlayer, 'name' | 'teamId'> & { number: number }>;

/** One plain sentence for a recorded event, built only from its public fields and evidence. */
export function describeEvent(e: MatchEvent, players: PlayerLookup): string {
  const who = (id: string | null) => {
    const p = id ? players.get(id) : undefined;
    return p ? `#${p.number} ${p.name}` : 'A player';
  };
  const ev = e.evidence;
  switch (e.type) {
    case 'PASS': {
      const kind = PASS_TYPE[String(ev.passType)] ?? 'pass';
      const length = typeof ev.lengthMeters === 'number' ? ` (${Math.round(ev.lengthMeters)} m)` : '';
      if (ev.completed === false) return `${who(e.actorId)}: ${kind}${length} doesn’t find its man`;
      return `${who(e.actorId)}: ${kind}${length} to ${who(e.targetId)}`;
    }
    case 'DRIBBLE':
      return ev.carryType === 'ADVANCE' ? `${who(e.actorId)} carries the ball forward` : `${who(e.actorId)} shields the ball`;
    case 'SHOT': {
      const distance = typeof ev.distanceMeters === 'number' ? ` from ${Math.round(ev.distanceMeters)} m` : '';
      return `${who(e.actorId)} shoots${distance}: ${SHOT_OUTCOME[String(ev.outcome)] ?? String(ev.outcome).toLowerCase()}`;
    }
    case 'SAVE':
      return ev.held ? `${who(e.actorId)} holds the shot` : `${who(e.actorId)} parries it away`;
    case 'GOAL':
      return `Goal! ${who(e.actorId)} scores for ${e.teamId ? TEAM_NAME[e.teamId] : ''}`;
    case 'TURNOVER':
      return `${who(e.actorId)} wins the ball`;
    case 'INTERCEPTION':
      return `${who(e.actorId)} intercepts`;
    case 'RESTART':
      return `${RESTART[String(ev.restart)] ?? 'Restart'} to ${e.teamId ? TEAM_NAME[e.teamId] : '—'}`;
    default:
      return `${who(e.actorId)}: ${e.type.toLowerCase()}`;
  }
}
