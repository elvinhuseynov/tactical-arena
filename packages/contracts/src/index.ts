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
/** WB: a wing-back (D-092). */
export type Position = 'GK' | 'CB' | 'FB' | 'WB' | 'DM' | 'CM' | 'AM' | 'W' | 'ST';
/** `4-1-2-1-2` is the 4-4-2 diamond (D-092). */
export type FormationLabel =
  | '4-3-3' | '4-4-2' | '4-2-3-1' | '4-1-2-1-2' | '4-1-4-1' | '3-5-2' | '3-4-3' | '5-3-2' | '5-4-1';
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
  /** Winning and directing the ball in the air (D-081). */
  heading: number;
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
  /** The position he was picked for; differs from `position` when a lineup moved him to another slot (D-089). */
  naturalPosition: Position;
  /** His slot in the side's formation, 0 the keeper (D-093). */
  slot: number;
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
  /** Each side's substitutes and substitutions made (D-094); public, like the benches announced before kick-off. */
  benches: PerTeam<Bench>;
};

/** A substitute: his own position and ratings, and a full tank when he comes on. */
export type BenchPlayer = { id: string; name: string; position: Position; attributes: OutfieldAttributes | KeeperAttributes };
/** `windows`: round breaks at which the side has substituted, half-time not counted. */
export type Bench = { players: BenchPlayer[]; used: number; windows: number };

export type EventType =
  | 'MOVE' | 'PASS' | 'DRIBBLE' | 'INTERCEPTION' | 'TURNOVER'
  | 'SHOT' | 'SAVE' | 'GOAL' | 'RESTART' | 'FATIGUE' | 'SUBSTITUTION';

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
    /** API presentation metadata. Keys and arguments allow language changes without rerunning the match. */
    explanationMessages?: { key: string; values: string[] }[];
  }[];
};

export type ReplayFrame = {
  eventId: string;
  second: number;
  ball: Point;
  possessionTeamId: TeamId | null;
  players: { id: string; x: number; y: number }[];
};

/* ---------- Match viewer (POST /api/matches and /api/matches/reveal) ---------- */

export type BuildUp = 'SHORT' | 'MIXED' | 'DIRECT';
export type DefensivePosture = 'LOW' | 'MID' | 'HIGH';
export type AttackFocus = 'LEFT' | 'CENTER' | 'RIGHT' | 'BALANCED';
export type DefensiveWidth = 'NARROW' | 'BALANCED' | 'WIDE';
export type AfterRegain = 'COUNTER' | 'SECURE';
export type TeamTactics = {
  buildUp: BuildUp;
  defensivePosture: DefensivePosture;
  attackFocus: AttackFocus;
  defensiveWidth: DefensiveWidth;
  afterRegain: AfterRegain;
};
export type TargetedKind = 'NONE' | 'MARK_PLAYER' | 'TARGET_DEFENDER';
export type TargetedInput = { kind: TargetedKind; playerId: string | null };

/** `MANUAL` plays the side's tactics all match; the others are bot policies that may change them. */
export type Controller = 'MANUAL' | 'PASSIVE' | 'REACTIVE' | 'COUNTER' | 'RANDOM';

export type SideSetup = {
  squad: Archetype;
  formation: FormationLabel;
  controller: Controller;
  tactics: TeamTactics;
  targeted: TargetedInput;
  policySeed?: number;
  /** Eleven ids of the squad or bench in formation-slot order, keeper first (D-089, D-094); omitted keeps everyone in his own slot. */
  lineup?: string[];
};
export type MatchSetup = { seed: number; blue: SideSetup; red: SideSetup };

export type BallState = 'HELD' | 'IN_FLIGHT' | 'OUT_OF_PLAY' | 'PLACED';
/** What the match is doing; anything but PLAY is a stoppage or a set piece being prepared. */
export type BroadcastPhase =
  | 'PLAY' | 'BALL_OUT' | 'GOAL' | 'FOUL' | 'OFFSIDE' | 'KICKOFF' | 'CORNER' | 'THROW_IN' | 'GOAL_KICK'
  | 'FREE_KICK' | 'PENALTY' | 'KEEPER_BALL';
export type FlightKind = 'PASS' | 'LONG_BALL' | 'THROUGH_BALL' | 'CROSS' | 'CLEARANCE' | 'SHOT' | 'CARRY' | 'LOOSE';

/**
 * Viewer-only staging of a round (D-076), recorded by the engine from its own movement model. `ds` is match time
 * in tenths of a second; consecutive frames are interpolated, frames with equal `ds` are a cut.
 */
export type Broadcast = {
  /** Order of the x, y pairs in every frame's `xy`. */
  playerIds: string[];
  frames: {
    ds: number;
    ball: Point;
    ballState: BallState;
    holderId: string | null;
    phase: BroadcastPhase;
    phaseTeam: TeamId | null;
    xy: number[];
  }[];
  flights: {
    eventId: string | null;
    kind: FlightKind;
    fromDs: number;
    toDs: number;
    from: Point;
    to: Point;
    completed: boolean;
  }[];
  /** When each event becomes visible on the track. */
  cues: { ds: number; eventId: string }[];
};

/** Public shapes only; the orders behind them come from {@link TacticalReveal} after full time. */
export type MatchReplay = {
  engineVersion: string;
  balanceVersion: string;
  seed: number;
  kickoff: PublicMatchView;
  rounds: {
    summary: RoundSummary;
    events: MatchEvent[];
    broadcast: Broadcast;
    after: PublicMatchView;
  }[];
};

export type RoundPlan = {
  roundIndex: number;
  formation: FormationLabel;
  tactics: TeamTactics;
  targeted: TargetedInput;
  /** Made at the start of the round (D-094). */
  substitutions?: Substitution[];
  /** The eleven in slot order when the side moved players between slots that round (D-093). */
  lineup?: string[] | null;
};
export type TacticalReveal = { finalScore: PerTeam<number>; plans: PerTeam<RoundPlan[]> };

/* ---------- Round-by-round play vs a bot (POST /api/matches/play, D-078) ---------- */

/** `outId` leaves the pitch for good and `inId` takes his slot at the start of the round (D-094). */
export type Substitution = { outId: string; inId: string };
/**
 * Your orders for one nine-minute round. `substitutions` are made at its start; `lineup` (the eleven on the pitch in
 * slot order after them, keeper first) moves players between slots (D-093).
 */
export type RoundOrders = {
  formation: FormationLabel;
  tactics: TeamTactics;
  targeted: TargetedInput;
  substitutions?: Substitution[];
  lineup?: string[];
};
/** The side whose controller is MANUAL is you; `orders` are yours for rounds 1..k. */
export type PlayRequest = { setup: MatchSetup; orders: RoundOrders[] };
/** Round k only (public shapes); the bot's orders stay hidden until the full-time reveal. */
export type PlayRound = {
  engineVersion: string;
  balanceVersion: string;
  seed: number;
  kickoff: PublicMatchView;
  roundIndex: number;
  round: MatchReplay['rounds'][number];
};

/* ---------- Planning preview (POST /api/tactics/preview, D-090) ---------- */

/** Sample situations: your centre-back on the ball, the opponent on the ball in your half, or the ball just won in midfield. */
export type ShapeScenario = 'BUILD_UP' | 'DEFENDING' | 'JUST_WON';
export type ShapePreviewRequest = { squad: Archetype; formation: FormationLabel; tactics: TeamTactics; scenario: ShapeScenario };
/** The engine's target spot for each of the 22 players (you are Blue; the opponent is a Balanced 4-3-3 on default orders). */
export type ShapePreview = { scenario: ShapeScenario; ball: Point; players: { playerId: string; x: number; y: number }[] };

/* ---------- Two managers, one match (/api/rooms, D-091) ---------- */

/** Your side of a room: a display name and the squad, formation and lineup picked before kick-off. */
export type RoomSide = { name: string; squad: Archetype; formation: FormationLabel; lineup?: string[] };
/** Your place in a room. Keep the token secret: it is the only proof the seat is yours. */
export type RoomSeat = { code: string; team: TeamId; token: string };
export type RoomPhase = 'WAITING_FOR_OPPONENT' | 'ORDERS' | 'FULL_TIME';
/**
 * What you may see of a room: public shapes plus your own orders. The opponent's orders never appear here; both plans
 * come from the reveal at full time. `sealed` only says whether each side has locked orders for `nextRound`.
 */
export type RoomView = {
  code: string;
  phase: RoomPhase;
  you: TeamId;
  names: PerTeam<string | null>;
  /** Each side's squad and formation (public, like the line-ups); null for a side not yet joined. */
  squads: PerTeam<Archetype | null>;
  formations: PerTeam<FormationLabel | null>;
  kickoff: PublicMatchView | null;
  rounds: MatchReplay['rounds'];
  nextRound: number;
  sealed: PerTeam<boolean>;
  yourOrders: RoundOrders[];
  engineVersion: string;
  balanceVersion: string | null;
  seed: number;
};
