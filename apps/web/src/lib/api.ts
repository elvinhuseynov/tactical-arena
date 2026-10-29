import type { MatchReplay, MatchSetup, PlayRequest, PlayRound, PublicMatchView, TacticalReveal } from '@tactical-arena/contracts';

/** Keys that only exist on server-private shapes. Their presence means a server bug, so refuse the payload. */
const PRIVATE_KEYS = new Set(['activeOrders', 'rngState', 'privateAudit', 'ordersUsed', 'decisions']);

export class PrivatePayloadError extends Error {}

/** A replay is watched before full time, so it must not carry plans either; those arrive via the reveal. */
const REPLAY_PRIVATE_KEYS = new Set([...PRIVATE_KEYS, 'tactics', 'targeted', 'targetedOrder', 'plans']);

function findPrivateKey(value: unknown, path: string, keys: ReadonlySet<string> = PRIVATE_KEYS): string | null {
  if (Array.isArray(value)) {
    for (let i = 0; i < value.length; i++) {
      const hit = findPrivateKey(value[i], `${path}[${i}]`, keys);
      if (hit) return hit;
    }
  } else if (value !== null && typeof value === 'object') {
    for (const [key, child] of Object.entries(value)) {
      if (keys.has(key)) return `${path}.${key}`;
      const hit = findPrivateKey(child, `${path}.${key}`, keys);
      if (hit) return hit;
    }
  }
  return null;
}

/**
 * Second line of defence for order confidentiality: the server already projects state, and the client
 * additionally refuses anything carrying private fields rather than rendering it.
 */
export function parsePublicMatchView(json: unknown): PublicMatchView {
  const leak = findPrivateKey(json, '$');
  if (leak) throw new PrivatePayloadError(`Refusing payload containing private field ${leak}`);
  const view = json as PublicMatchView;
  if (!view || !Array.isArray(view.players) || view.players.length !== 22) {
    throw new Error('Expected a public match view with 22 players');
  }
  return view;
}

const API_BASE_URL = process.env.API_BASE_URL ?? 'http://localhost:8080';

export type FixtureQuery = { blueFormation: string; redFormation: string; blueSquad: string; redSquad: string };

export async function fetchDemoFixture(query: FixtureQuery): Promise<PublicMatchView> {
  const params = new URLSearchParams(query);
  const res = await fetch(`${API_BASE_URL}/api/fixtures/demo?${params}`);
  if (!res.ok) throw new Error(`API responded ${res.status}`);
  return parsePublicMatchView(await res.json());
}

/** Refuses a replay that carries any private or plan field, or that does not cover all ten rounds. */
export function parseMatchReplay(json: unknown): MatchReplay {
  const leak = findPrivateKey(json, '$', REPLAY_PRIVATE_KEYS);
  if (leak) throw new PrivatePayloadError(`Refusing replay containing private field ${leak}`);
  const replay = json as MatchReplay;
  if (!replay || !Array.isArray(replay.rounds) || replay.rounds.length !== 10) {
    throw new Error('Expected a replay of all ten rounds');
  }
  parsePublicMatchView(replay.kickoff);
  return replay;
}

async function postJson(path: string, body: unknown): Promise<unknown> {
  const res = await fetch(path, { method: 'POST', headers: { 'content-type': 'application/json' }, body: JSON.stringify(body) });
  if (!res.ok) {
    const problem = (await res.json().catch(() => null)) as { detail?: string } | null;
    throw new Error(problem?.detail ?? `API responded ${res.status}`);
  }
  return res.json();
}

/** Browser-side: `/api/*` is proxied to Spring by the rewrite in next.config.ts. */
export async function simulateMatch(setup: MatchSetup): Promise<MatchReplay> {
  return parseMatchReplay(await postJson('/api/matches', setup));
}

/** Call only once the replay has reached full time. */
export async function revealMatch(setup: MatchSetup): Promise<TacticalReveal> {
  return (await postJson('/api/matches/reveal', setup)) as TacticalReveal;
}

/** Round-by-round play: replays your orders for rounds 1..k and returns round k only (D-078). */
export async function playRound(request: PlayRequest): Promise<PlayRound> {
  const json = await postJson('/api/matches/play', request);
  const leak = findPrivateKey(json, '$', REPLAY_PRIVATE_KEYS);
  if (leak) throw new PrivatePayloadError(`Refusing round containing private field ${leak}`);
  return json as PlayRound;
}

/** Both plans of a round-by-round match; the server refuses before all ten rounds are played. */
export async function playReveal(request: PlayRequest): Promise<TacticalReveal> {
  return (await postJson('/api/matches/play/reveal', request)) as TacticalReveal;
}
