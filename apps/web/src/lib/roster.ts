import type { BenchPlayer, MatchReplay, PublicMatchView, PublicPlayer, TeamId } from '@tactical-arena/contracts';

/**
 * A substitute as a player record, for lookups and pickers: he has no spot on the pitch until he comes on, so his
 * coordinates are placeholders and never drawn.
 */
export function benchAsPlayer(p: BenchPlayer, teamId: TeamId): PublicPlayer {
  return {
    id: p.id, name: p.name, teamId, position: p.position, role: 'BENCH', zone: { lane: 'CENTER', band: 'DEFENSIVE' },
    x: 0, y: 0, energy: 10000, goalkeeper: p.position === 'GK', attributes: p.attributes, naturalPosition: p.position, slot: -1,
  };
}

/** A side's substitutes in this view (D-094). */
export function benchOf(view: PublicMatchView, team: TeamId): PublicPlayer[] {
  const bench = team === 'BLUE' ? view.benches?.blue : view.benches?.red;
  return (bench?.players ?? []).map((p) => benchAsPlayer(p, team));
}

/**
 * Everyone who may appear in the match: the 22 at kick-off, then both benches. Names and shirt numbers come from this
 * list, so a substitute keeps the number he had on the bench (12 to 18).
 */
export function fullRoster(replay: MatchReplay): PublicPlayer[] {
  const k = replay.kickoff;
  const ids = new Set(k.players.map((p) => p.id));
  const bench = [...benchOf(k, 'BLUE'), ...benchOf(k, 'RED')].filter((p) => !ids.has(p.id));
  return [...k.players, ...bench];
}

/**
 * The 22 on the pitch during each round, with the position each played: the eleven a round ends with are the eleven
 * who started it, since substitutions and moves are made only at the start of a round. Index i is round i; the last
 * entry is who stands on the pitch now.
 */
export function onPitchByRound(replay: MatchReplay): PublicPlayer[][] {
  return replay.rounds.length ? replay.rounds.map((r) => r.after.players) : [replay.kickoff.players];
}

/** The view the next round starts from: the end of the last round played, or the kick-off. */
export function latestView(replay: MatchReplay): PublicMatchView {
  return replay.rounds.at(-1)?.after ?? replay.kickoff;
}
