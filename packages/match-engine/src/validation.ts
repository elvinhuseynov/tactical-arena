import { BANDS, FULL_TIME_SECONDS, LANES, type MatchState, type PlayerState, type TeamId } from '../../shared-types/src/index.js';
import { validateOrders } from '../../tactics/src/index.js';

function inRange(x: number, min: number, max: number): boolean {
  return Number.isFinite(x) && x >= min && x <= max;
}
function checkAttributes(p: PlayerState): void {
  for (const [name, value] of Object.entries(p.attributes)) {
    if (!inRange(value, 1, 100)) throw new Error(`Invalid ${name} for player ${p.id}`);
  }
}
export function validateMatchState(s: MatchState): void {
  if (s.players.length !== 22) throw new Error('Fixture must contain exactly 22 players');
  const ids = new Set<string>();
  for (const p of s.players) {
    if (ids.has(p.id)) throw new Error(`Duplicate player id: ${p.id}`);
    ids.add(p.id);
    if (!LANES.includes(p.zone.lane) || !BANDS.includes(p.zone.band)) throw new Error(`Invalid zone ${p.id}`);
    if (!inRange(p.x, 0, 10000) || !inRange(p.y, 0, 10000)) throw new Error(`Invalid coords ${p.id}`);
    if (!inRange(p.energy, 0, 10000)) throw new Error(`Invalid energy ${p.id}`);
    if (p.isGoalkeeper !== (p.position === 'GK')) throw new Error(`Keeper flag mismatch ${p.id}`);
    checkAttributes(p);
  }
  for (const id of ['BLUE','RED'] as TeamId[]) {
    const side = s.players.filter(p => p.teamId === id);
    if (side.length !== 11) throw new Error(`Expected 11 players on ${id}`);
    if (side.filter(p => p.isGoalkeeper).length !== 1) throw new Error(`Expected one keeper on ${id}`);
    validateOrders(s.activeOrders[id], id, s);
    if (!Number.isSafeInteger(s.score[id]) || s.score[id] < 0) throw new Error(`Invalid score for ${id}`);
  }
  if (!Number.isInteger(s.roundIndex) || !inRange(s.roundIndex, 0, 10)) throw new Error('Invalid round index');
  if (!Number.isInteger(s.simulatedSecond) || !inRange(s.simulatedSecond, 0, FULL_TIME_SECONDS)) throw new Error('Invalid simulated second');
  if (!inRange(s.ball.x, 0, 10000) || !inRange(s.ball.y, 0, 10000)) throw new Error('Invalid ball');
  if (s.ball.holderId !== null && !ids.has(s.ball.holderId)) throw new Error('Unknown ball carrier');
  if (!Number.isInteger(s.rngState) || !inRange(s.rngState, 0, 0xFFFFFFFF)) throw new Error('Invalid PRNG state');
}

/** Only deliberately public fields. Never spread the full private state into a network payload. */
export function publicMatchView(s: MatchState) {
  return {
    engineVersion: s.engineVersion,
    balanceVersion: s.balanceVersion,
    roundIndex: s.roundIndex,
    simulatedSecond: s.simulatedSecond,
    score: { ...s.score },
    ball: { ...s.ball },
    possessionTeamId: s.possessionTeamId,
    players: s.players.map(p => ({ ...p, zone: { ...p.zone }, attributes: { ...p.attributes } }))
  };
}
