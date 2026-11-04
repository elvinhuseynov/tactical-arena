import type { MatchReplay, TacticalReveal } from '@tactical-arena/contracts';
import { describe, expect, it } from 'vitest';
import { matchReportText } from '@/components/match/MatchReport';
import { sampleView } from '@/test/fixtureView';

const TACTICS = { buildUp: 'MIXED', defensivePosture: 'MID', attackFocus: 'BALANCED', defensiveWidth: 'BALANCED', afterRegain: 'SECURE' } as const;

describe('playtest match report', () => {
  it('holds what is needed to replay the match: versions, seed, line-ups and both sides’ orders, plus the notes', () => {
    const replay: MatchReplay = {
      engineVersion: '0.8.0-zone-v0', balanceVersion: 'balance-0.7.4-unvalidated', seed: 777, kickoff: sampleView(),
      rounds: [{ summary: { fromSecond: 0, toSecond: 540 } as MatchReplay['rounds'][number]['summary'], events: [],
        broadcast: { playerIds: [], frames: [], flights: [], cues: [] }, after: sampleView() }],
    };
    const reveal: TacticalReveal = {
      finalScore: { blue: 1, red: 0 },
      plans: {
        blue: [{ roundIndex: 0, formation: '3-5-2', tactics: TACTICS, targeted: { kind: 'NONE', playerId: null }, substitutions: [] }],
        red: [{ roundIndex: 0, formation: '4-1-2-1-2', tactics: TACTICS, targeted: { kind: 'MARK_PLAYER', playerId: 'BLUE-10' },
          substitutions: [{ outId: 'RED-9', inId: 'RED-18' }] }],
      },
    };
    const text = matchReportText(replay, reveal, new Map(), 'Play vs a bot, you are BLUE', 'The diamond felt too strong', new Date('2026-11-04'));
    expect(text).toContain('seed 777');
    expect(text).toContain('balance-0.7.4-unvalidated');
    expect(text).toContain('BLUE: ');
    expect(text).toContain('3-5-2');
    expect(text).toContain('RED: ');
    expect(text).toContain('4-1-2-1-2 MIXED/MID/BALANCED/BALANCED/SECURE · targeted MARK_PLAYER');
    expect(text).toContain('subs RED-9 (RED-9) off, RED-18 (RED-18) on');
    expect(text).toContain('lineup BLUE-1,BLUE-2');
    expect(text.trim().endsWith('The diamond felt too strong')).toBe(true);
  });
});
