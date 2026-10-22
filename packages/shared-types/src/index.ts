export const TEAM_IDS = ['BLUE', 'RED'] as const;
export type TeamId = (typeof TEAM_IDS)[number];
export const LANES = ['LEFT_WIDE', 'LEFT_HALF', 'CENTER', 'RIGHT_HALF', 'RIGHT_WIDE'] as const;
export type Lane = (typeof LANES)[number];
export const BANDS = ['DEFENSIVE', 'BUILDUP', 'ATTACKING', 'FINAL_THIRD'] as const;
export type Band = (typeof BANDS)[number];
export type Zone = { lane: Lane; band: Band };
export const FORMATIONS = ['4-3-3', '4-4-2', '4-2-3-1'] as const;
export type FormationId = (typeof FORMATIONS)[number];
export const POSITIONS = ['GK', 'CB', 'FB', 'DM', 'CM', 'AM', 'W', 'ST'] as const;
export type PlayerPosition = (typeof POSITIONS)[number];

export type OutfieldAttributes = {
  pace: number;
  passing: number;
  ballControl: number;
  finishing: number;
  defending: number;
  stamina: number;
};
export type KeeperAttributes = {
  shotStopping: number;
  distribution: number;
  handling: number;
};
export type PlayerState = {
  id: string;
  name: string;
  teamId: TeamId;
  position: PlayerPosition;
  role: string;
  zone: Zone;
  x: number;
  y: number;
  energy: number;
} & (
  | { isGoalkeeper: true; attributes: KeeperAttributes }
  | { isGoalkeeper: false; attributes: OutfieldAttributes }
);

export type TeamTactics = {
  buildUp: 'SHORT' | 'MIXED' | 'DIRECT';
  defensivePosture: 'LOW' | 'MID' | 'HIGH';
  attackFocus: 'LEFT' | 'CENTER' | 'RIGHT' | 'BALANCED';
  defensiveWidth: 'NARROW' | 'BALANCED' | 'WIDE';
  afterRegain: 'COUNTER' | 'SECURE';
};
export type TargetedOrder =
  | { type: 'MARK_PLAYER'; targetOpponentPlayerId: string }
  | { type: 'TARGET_DEFENDER'; targetOpponentPlayerId: string }
  | { type: 'NONE' };
export type ManagerOrders = {
  formation: FormationId;
  tactics: TeamTactics;
  targetedOrder: TargetedOrder;
};
export type MatchState = {
  engineVersion: string;
  balanceVersion: string;
  roundIndex: number;
  simulatedSecond: number;
  score: Record<TeamId, number>;
  ball: { x: number; y: number; holderId: string | null };
  possessionTeamId: TeamId | null;
  players: PlayerState[];
  activeOrders: Record<TeamId, ManagerOrders>;
  rngState: number;
};
export const ROUND_SECONDS = 540;
export const HALF_TIME_SECONDS = 2700;
export const FULL_TIME_SECONDS = 5400;
