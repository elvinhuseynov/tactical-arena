import { ChakraProvider } from '@chakra-ui/react';
import type { MatchEvent, MatchReplay, RoundPlan, RoundSummary, TacticalReveal } from '@tactical-arena/contracts';
import { render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { MatchAnalysis } from '@/components/match/MatchAnalysis';
import type { PlayerEnergy } from '@/lib/fatigue';
import type { PlayerLookup } from '@/lib/matchText';
import { system } from '@/theme/system';
import { sampleView } from '@/test/fixtureView';

const per = (blue: number, red: number) => ({ blue, red });

function summary(i: number): RoundSummary {
  return {
    roundIndex: i, fromSecond: i * 540, toSecond: (i + 1) * 540, goals: per(i === 2 ? 1 : 0, 0), shots: per(2, 1),
    shotsOnTarget: per(1, 0), chanceQuality: per(0.2, 0.1), possessionSeconds: per(300, 240), secondsInOpponentHalf: per(250, 150),
    passesAttempted: per(50, 40), passesCompleted: per(42, 30), corners: per(1, 0), foulsCommitted: per(1, 2),
    turnoversLostByBand: { blue: { defensive: 0, buildup: 1, attacking: 2, finalThird: 3 }, red: { defensive: 1, buildup: 1, attacking: 1, finalThird: 0 } },
    keyEvents: [],
  };
}

const goal: MatchEvent[] = [
  { id: 's', second: 1200, sequence: 0, type: 'SHOT', teamId: 'BLUE', actorId: 'BLUE-10', targetId: null, from: null, to: null,
    causeEventId: null, evidence: { secondsSinceRegain: 7, outcome: 'GOAL' }, reasonCodes: [] },
  { id: 'g', second: 1200, sequence: 1, type: 'GOAL', teamId: 'BLUE', actorId: 'BLUE-10', targetId: null, from: null, to: null,
    causeEventId: 's', evidence: {}, reasonCodes: [] },
];

const replay: MatchReplay = {
  engineVersion: 'e', balanceVersion: 'b', seed: 1, kickoff: sampleView(),
  rounds: Array.from({ length: 10 }, (_, i) => ({
    summary: summary(i), events: i === 2 ? goal : [], broadcast: { playerIds: [], frames: [], flights: [], cues: [] }, after: sampleView(),
  })),
};
const plan = (i: number): RoundPlan => ({
  roundIndex: i, formation: '4-3-3', targeted: { kind: 'NONE', playerId: null },
  tactics: { buildUp: i >= 5 ? 'DIRECT' : 'MIXED', defensivePosture: 'MID', attackFocus: 'BALANCED', defensiveWidth: 'BALANCED', afterRegain: 'SECURE' },
});
const reveal: TacticalReveal = { finalScore: per(1, 0), plans: { blue: Array.from({ length: 10 }, (_, i) => plan(i)), red: Array.from({ length: 10 }, (_, i) => ({ ...plan(0), roundIndex: i })) } };
const players = sampleView().players;
const lookup: PlayerLookup = new Map(players.map((p, i) => [p.id, { name: p.name, teamId: p.teamId, number: (i % 11) + 1 }]));
const energy = (): PlayerEnergy => ({ energy: 7000, percent: 70, tiringSince: null, asOf: 5400 });

describe('match analysis', () => {
  it('opens on a concise overview with recorded facts kept apart from interpretation', () => {
    render(
      <ChakraProvider value={system}>
        <MatchAnalysis replay={replay} reveal={reveal} players={players} lookup={lookup} numbers={new Map()} energy={energy}
          notes={[]} cueTime={new Map()} onSeek={() => undefined} />
      </ChakraProvider>,
    );
    expect(screen.getByRole('tab', { name: 'Overview', selected: true })).toBeTruthy();
    expect(screen.getByText(/^Blue won 1–0\. Blue had 56% of the ball and 20 shots \(10 on target\)/)).toBeTruthy();
    expect(screen.getByText('Blue scored 1: 1 within 15 s of winning the ball.')).toBeTruthy();
    expect(screen.getAllByText('Observed').length).toBeGreaterThan(0);
    for (const tab of ['Players', 'Timeline', 'Tactics', 'Compare']) expect(screen.getByRole('tab', { name: tab })).toBeTruthy();
  });
});
