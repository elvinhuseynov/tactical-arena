import { FORMATIONS, type ManagerOrders, type MatchState, type TeamId, type TeamTactics } from '../../shared-types/src/index.js';

export const DEFAULT_TACTICS: TeamTactics = {
  buildUp: 'MIXED',
  defensivePosture: 'MID',
  attackFocus: 'BALANCED',
  defensiveWidth: 'BALANCED',
  afterRegain: 'SECURE'
};
export function defaultOrders(formation: ManagerOrders['formation'] = '4-3-3'): ManagerOrders {
  return { formation, tactics: { ...DEFAULT_TACTICS }, targetedOrder: { type: 'NONE' } };
}
function isOneOf<T extends string>(value: unknown, allowed: readonly T[]): value is T {
  return typeof value === 'string' && allowed.includes(value as T);
}
export function validateOrders(input: unknown, teamId: TeamId, state: MatchState): asserts input is ManagerOrders {
  if (!input || typeof input !== 'object') throw new Error('Orders must be an object');
  const order = input as Partial<ManagerOrders>;
  if (!isOneOf(order.formation, FORMATIONS)) throw new Error('Invalid formation');
  const t = order.tactics;
  if (!t || !isOneOf(t.buildUp, ['SHORT','MIXED','DIRECT'])) throw new Error('Invalid buildup');
  if (!isOneOf(t.defensivePosture, ['LOW','MID','HIGH'])) throw new Error('Invalid defensive posture');
  if (!isOneOf(t.attackFocus, ['LEFT','CENTER','RIGHT','BALANCED'])) throw new Error('Invalid attack focus');
  if (!isOneOf(t.defensiveWidth, ['NARROW','BALANCED','WIDE'])) throw new Error('Invalid defensive width');
  if (!isOneOf(t.afterRegain, ['COUNTER','SECURE'])) throw new Error('Invalid regain tactic');
  const targeted = order.targetedOrder;
  if (!targeted || !isOneOf(targeted.type, ['NONE','MARK_PLAYER','TARGET_DEFENDER'])) throw new Error('Invalid targeted order');
  if (targeted.type === 'NONE') return;
  const target = state.players.find(p => p.id === targeted.targetOpponentPlayerId);
  if (!target || target.teamId === teamId) throw new Error('Target must be an opponent on pitch');
  if (targeted.type === 'TARGET_DEFENDER' && !['CB','FB'].includes(target.position)) {
    throw new Error('Target of TARGET_DEFENDER must play as a defender');
  }
}
