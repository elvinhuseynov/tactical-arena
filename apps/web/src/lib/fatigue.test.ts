import type { MatchEvent, MatchReplay, PublicMatchView } from '@tactical-arena/contracts';
import { describe, expect, it } from 'vitest';
import { energyAt, energyTrack, fatigueNotes } from '@/lib/fatigue';
import type { PlayerLookup } from '@/lib/matchText';
import { sampleView } from '@/test/fixtureView';

const TIRED = 'BLUE-4';
const FRESH = 'BLUE-5';
const RED = 'RED-10';

function withEnergy(energy: Record<string, number>): PublicMatchView {
  const view = sampleView();
  return { ...view, players: view.players.map((p) => (p.id in energy ? { ...p, energy: energy[p.id] } : p)) };
}

const ev = (id: string, second: number, type: MatchEvent['type'], teamId: MatchEvent['teamId'], actorId: string,
  extra: Partial<MatchEvent> = {}): MatchEvent => ({
  id, second, sequence: 0, type, teamId, actorId, targetId: null, from: null, to: null, causeEventId: null,
  evidence: {}, reasonCodes: [], ...extra,
});

/** Two rounds: BLUE-4 tires at 300 s (shown at 302 s); round ends record his energy. */
function replayWith(events: MatchEvent[]): MatchReplay {
  const round = (i: number, energy: number) => ({
    summary: { fromSecond: i * 540, toSecond: (i + 1) * 540 } as MatchReplay['rounds'][number]['summary'],
    events: i === 0 ? events : [],
    broadcast: { playerIds: [], frames: [], flights: [], cues: [] },
    after: withEnergy({ [TIRED]: energy, [FRESH]: 8000 }),
  });
  return { engineVersion: 'e', balanceVersion: 'b', seed: 1, kickoff: sampleView(), rounds: [round(0, 3700), round(1, 3200)] };
}

const fatigue = ev('f', 300, 'FATIGUE', 'BLUE', TIRED, { evidence: { energy: 3990 } });
const players: PlayerLookup = new Map([
  [TIRED, { name: 'D. Back', teamId: 'BLUE', number: 4 }],
  [FRESH, { name: 'E. Back', teamId: 'BLUE', number: 5 }],
  [RED, { name: 'R. Forward', teamId: 'RED', number: 10 }],
]);
const cueTime = new Map([['f', 302]]);

describe('energy readings', () => {
  const track = energyTrack(replayWith([fatigue]), cueTime);

  it('shows only readings at or before the clock, never estimating between them', () => {
    expect(energyAt(track, TIRED, 0).percent).toBe(100);
    expect(energyAt(track, TIRED, 301.9).percent).toBe(100);
    expect(energyAt(track, TIRED, 302).percent).toBe(40);
    expect(energyAt(track, TIRED, 539).percent).toBe(40);
    expect(energyAt(track, TIRED, 540).percent).toBe(37);
    expect(energyAt(track, TIRED, 1080).percent).toBe(32);
  });

  it('marks a player tiring from the moment the broadcast shows the engine’s fatigue event, and keeps it', () => {
    expect(energyAt(track, TIRED, 301).tiringSince).toBeNull();
    expect(energyAt(track, TIRED, 302).tiringSince).toBe(302);
    expect(energyAt(track, TIRED, 1080).tiringSince).toBe(302);
    expect(energyAt(track, FRESH, 1080)).toMatchObject({ percent: 80, tiringSince: null });
  });
});

describe('fatigue notes', () => {
  /** {@code loser} loses the ball on a pass at {@code at}; Red shoots {@code shotAfter} s later and scores. */
  const sequence = (loser: string, at: number, shotAfter: number, between: MatchEvent[] = []) => [
    fatigue,
    ev('p', at, 'PASS', 'BLUE', loser, { evidence: { completed: false } }),
    ev('i', at, 'INTERCEPTION', 'RED', RED, { causeEventId: 'p' }),
    ...between,
    ev('s', at + shotAfter, 'SHOT', 'RED', RED),
    ev('g', at + shotAfter, 'GOAL', 'RED', RED, { causeEventId: 's' }),
  ];
  const notesFor = (events: MatchEvent[]) => fatigueNotes(replayWith(events), new Map([...cueTime, ['g', events.at(-1)!.second + 1]]), players);

  it('links a tiring player’s lost ball to the goal that followed, shown when the goal is', () => {
    const notes = notesFor(sequence(TIRED, 400, 12));
    expect(notes).toHaveLength(1);
    expect(notes[0]).toMatchObject({ actorId: TIRED, teamId: 'BLUE', lostAt: 400, at: 413 });
    expect(notes[0].text).toBe('#4 D. Back, already tiring, lost the ball; Red scored 12 s later.');
  });

  it('says nothing about players who were not tiring yet', () => {
    expect(notesFor(sequence(FRESH, 400, 12))).toEqual([]);
    expect(notesFor(sequence(TIRED, 250, 12))).toEqual([]);
  });

  it('says nothing when the shot is not a consequence: too late, or after the ball changed hands again', () => {
    expect(notesFor(sequence(TIRED, 400, 45))).toEqual([]);
    const wonBack = [ev('t', 405, 'TURNOVER', 'BLUE', FRESH), ev('t2', 406, 'TURNOVER', 'RED', RED)];
    expect(notesFor(sequence(TIRED, 400, 12, wonBack))).toEqual([]);
  });
});
