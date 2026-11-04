import type { PublicMatchView, PublicPlayer, TeamId } from '@tactical-arena/contracts';

const ORDER: PublicPlayer['position'][] = ['GK', 'FB', 'CB', 'CB', 'FB', 'CM', 'CM', 'CM', 'W', 'ST', 'W'];
/** BLUE 4-3-3 anchors from Formations.java; RED is the engine's 180° rotation of the same shape. */
const BLUE_XY: [number, number][] = [
  [550, 5000], [1800, 900], [1800, 3000], [1800, 7000], [1800, 9100],
  [3850, 3000], [3850, 5000], [3850, 7000], [6300, 900], [8400, 5000], [6300, 9100],
];

function team(teamId: TeamId): PublicPlayer[] {
  return BLUE_XY.map(([x, y], i) => ({
    id: `${teamId}-${i + 1}`,
    name: `${teamId} ${i + 1}`,
    teamId,
    position: ORDER[i],
    role: 'DEFAULT',
    zone: { lane: 'CENTER', band: 'DEFENSIVE' },
    x: teamId === 'BLUE' ? x : 10000 - x,
    y: teamId === 'BLUE' ? y : 10000 - y,
    energy: 10000,
    goalkeeper: i === 0,
    attributes: { shotStopping: 80, distribution: 72, handling: 79 },
    naturalPosition: ORDER[i],
    slot: i,
  }));
}

export function sampleView(): PublicMatchView {
  return {
    engineVersion: '0.2.0-zone-v0',
    balanceVersion: 'balance-0.2.0-unvalidated',
    roundIndex: 0,
    simulatedSecond: 0,
    phase: 'FIRST_HALF',
    score: { blue: 0, red: 0 },
    ball: { x: 5000, y: 5000, holderId: null },
    possessionTeamId: null,
    players: [...team('BLUE'), ...team('RED')],
    benches: { blue: { players: [], used: 0, windows: 0 }, red: { players: [], used: 0, windows: 0 } },
  };
}
