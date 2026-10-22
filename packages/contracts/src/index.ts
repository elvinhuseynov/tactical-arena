/**
 * TypeScript mirror of the PUBLIC shapes served by the Spring API.
 * Canonical definitions are the Java records in backend/engine (com.tacticalarena.engine.model).
 * Private shapes (MatchState, ManagerOrders, PrivateAudit) are deliberately absent.
 */

export const PITCH_SIZE = 10000;
export const PITCH_LENGTH_M = 105;
export const PITCH_WIDTH_M = 68;

export type TeamId = 'BLUE' | 'RED';
export type Lane = 'LEFT_WIDE' | 'LEFT_HALF' | 'CENTER' | 'RIGHT_HALF' | 'RIGHT_WIDE';
export type Band = 'DEFENSIVE' | 'BUILDUP' | 'ATTACKING' | 'FINAL_THIRD';
export type Position = 'GK' | 'CB' | 'FB' | 'DM' | 'CM' | 'AM' | 'W' | 'ST';
export type FormationLabel = '4-3-3' | '4-4-2' | '4-2-3-1';
export type Archetype = 'BALANCED' | 'POSSESSION' | 'COUNTER';
export type MatchPhase = 'FIRST_HALF' | 'HALF_TIME' | 'SECOND_HALF' | 'FULL_TIME';

export type PerTeam<T> = { blue: T; red: T };
export type Point = { x: number; y: number };
/** Zones are expressed in the owning team's own frame. */
export type Zone = { lane: Lane; band: Band };

export type OutfieldAttributes = {
  pace: number;
  passing: number;
  ballControl: number;
  finishing: number;
  defending: number;
  stamina: number;
};
export type KeeperAttributes = { shotStopping: number; distribution: number; handling: number };

/** Absolute coordinates 0..10000; BLUE defends x = 0 and attacks toward x = 10000. */
export type PublicPlayer = {
  id: string;
  name: string;
  teamId: TeamId;
  position: Position;
  role: string;
  zone: Zone;
  x: number;
  y: number;
  energy: number;
  goalkeeper: boolean;
  attributes: OutfieldAttributes | KeeperAttributes;
};

export type PublicMatchView = {
  engineVersion: string;
  balanceVersion: string;
  roundIndex: number;
  simulatedSecond: number;
  phase: MatchPhase;
  score: PerTeam<number>;
  ball: { x: number; y: number; holderId: string | null };
  possessionTeamId: TeamId | null;
  players: PublicPlayer[];
};

export type EventType =
  | 'MOVE' | 'PASS' | 'DRIBBLE' | 'INTERCEPTION' | 'TURNOVER'
  | 'SHOT' | 'SAVE' | 'GOAL' | 'RESTART' | 'FATIGUE';

/** Evidence describes observable circumstances only. */
export type MatchEvent = {
  id: string;
  second: number;
  sequence: number;
  type: EventType;
  teamId: TeamId | null;
  actorId: string | null;
  targetId: string | null;
  from: Point | null;
  to: Point | null;
  causeEventId: string | null;
  evidence: Record<string, string | number | boolean>;
  reasonCodes: string[];
};

export type BandCounts = { defensive: number; buildup: number; attacking: number; finalThird: number };

export type RoundSummary = {
  roundIndex: number;
  fromSecond: number;
  toSecond: number;
  goals: PerTeam<number>;
  shots: PerTeam<number>;
  shotsOnTarget: PerTeam<number>;
  /** Uncalibrated "chance quality", not xG. */
  chanceQuality: PerTeam<number>;
  possessionSeconds: PerTeam<number>;
  secondsInOpponentHalf: PerTeam<number>;
  passesAttempted: PerTeam<number>;
  passesCompleted: PerTeam<number>;
  turnoversLostByBand: PerTeam<BandCounts>;
  corners: PerTeam<number>;
  foulsCommitted: PerTeam<number>;
  keyEvents: {
    eventId: string;
    second: number;
    type: EventType;
    teamId: TeamId;
    actorId: string;
    reasonCodes: string[];
    explanations: string[];
  }[];
};

export type ReplayFrame = {
  eventId: string;
  second: number;
  ball: Point;
  possessionTeamId: TeamId | null;
  players: { id: string; x: number; y: number }[];
};
