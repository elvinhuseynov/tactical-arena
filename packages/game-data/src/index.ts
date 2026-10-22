import type { FormationId, KeeperAttributes, MatchState, OutfieldAttributes, PlayerPosition, PlayerState, TeamId } from '../../shared-types/src/index.js';
import { defaultOrders } from '../../tactics/src/index.js';
import { FORMATION_SLOTS, orientSlot } from '../../match-engine/src/zones.js';

export const ARCHETYPES = ['BALANCED', 'POSSESSION', 'COUNTER'] as const;
export type Archetype = (typeof ARCHETYPES)[number];
const NAMES: Record<Archetype, string[]> = {
  BALANCED: ['N. Grant','A. Keller','S. Mendes','D. Fischer','M. Duarte','I. Rahman','L. Novak','F. Costa','P. Hale','C. Moreno','R. Vale'],
  POSSESSION: ['L. Rami','A. Meier','D. Kovac','R. Santos','T. Moreau','Y. Silva','M. Fischer','K. Park','S. Almeida','A. Leone','O. Reyes'],
  COUNTER: ['J. Hayes','E. Brooks','M. Iqbal','N. Mensah','P. Han','D. Grant','V. Cole','A. Vega','C. Ortiz','R. Novak','F. Bello']
};
const BASE: Record<Exclude<PlayerPosition,'GK'>, OutfieldAttributes> = {
  CB: { pace: 60, passing: 65, ballControl: 61, finishing: 35, defending: 83, stamina: 75 },
  FB: { pace: 77, passing: 69, ballControl: 68, finishing: 46, defending: 73, stamina: 81 },
  DM: { pace: 67, passing: 81, ballControl: 78, finishing: 53, defending: 79, stamina: 79 },
  CM: { pace: 68, passing: 81, ballControl: 79, finishing: 65, defending: 64, stamina: 77 },
  AM: { pace: 73, passing: 82, ballControl: 85, finishing: 72, defending: 40, stamina: 73 },
  W:  { pace: 85, passing: 67, ballControl: 79, finishing: 73, defending: 39, stamina: 79 },
  ST: { pace: 79, passing: 59, ballControl: 76, finishing: 84, defending: 31, stamina: 75 }
};
const KEEPERS: Record<Archetype, KeeperAttributes> = {
  BALANCED: { shotStopping: 80, distribution: 72, handling: 79 },
  POSSESSION: { shotStopping: 75, distribution: 84, handling: 78 },
  COUNTER: { shotStopping: 83, distribution: 64, handling: 80 }
};
const MODIFIERS: Record<Archetype, Partial<OutfieldAttributes>> = {
  BALANCED: {},
  POSSESSION: { pace: -4, passing: 7, ballControl: 7, defending: -2, finishing: -3 },
  COUNTER: { pace: 8, passing: -5, ballControl: -4, stamina: 4, defending: 0, finishing: 1 }
};
const bounded = (x:number) => Math.max(1, Math.min(100, Math.round(x)));
function outfieldAttributes(position: Exclude<PlayerPosition,'GK'>, archetype: Archetype): OutfieldAttributes {
  const base = BASE[position];
  const mod = MODIFIERS[archetype];
  return {
    pace: bounded(base.pace + (mod.pace ?? 0)),
    passing: bounded(base.passing + (mod.passing ?? 0)),
    ballControl: bounded(base.ballControl + (mod.ballControl ?? 0)),
    finishing: bounded(base.finishing + (mod.finishing ?? 0)),
    defending: bounded(base.defending + (mod.defending ?? 0)),
    stamina: bounded(base.stamina + (mod.stamina ?? 0))
  };
}
/** Fixture players only. Relative squad strength has NOT been validated. */
export function createTeam(teamId: TeamId, archetype: Archetype, formation: FormationId = '4-3-3'): PlayerState[] {
  const slots = FORMATION_SLOTS[formation];
  return slots.map((s, i): PlayerState => {
    const oriented = orientSlot(s, teamId);
    const common = {
      id: `${teamId}-${archetype}-${i + 1}`,
      name: NAMES[archetype][i] ?? `Player ${i + 1}`,
      teamId,
      position: s.position,
      role: s.role,
      zone: oriented.zone,
      x: oriented.x,
      y: oriented.y,
      energy: 10000
    };
    return s.position === 'GK'
      ? { ...common, isGoalkeeper: true, attributes: { ...KEEPERS[archetype] } }
      : { ...common, isGoalkeeper: false, attributes: outfieldAttributes(s.position, archetype) };
  });
}
export function createFixture({
  blueSquad = 'POSSESSION', redSquad = 'COUNTER',
  blueFormation = '4-3-3', redFormation = '4-4-2', seed = 12345
}: {
  blueSquad?: Archetype; redSquad?: Archetype;
  blueFormation?: FormationId; redFormation?: FormationId; seed?: number;
} = {}): MatchState {
  const players = [...createTeam('BLUE', blueSquad, blueFormation), ...createTeam('RED', redSquad, redFormation)];
  return {
    engineVersion: '0.1.0-fixtures-only',
    balanceVersion: 'unvalidated-001',
    roundIndex: 0,
    simulatedSecond: 0,
    score: { BLUE: 0, RED: 0 },
    ball: { x: 5000, y: 5000, holderId: null },
    possessionTeamId: null,
    players,
    activeOrders: { BLUE: defaultOrders(blueFormation), RED: defaultOrders(redFormation) },
    rngState: seed >>> 0
  };
}
