import type { PublicMatchView } from '@tactical-arena/contracts';

/** Keys that only exist on server-private shapes. Their presence means a server bug, so refuse the payload. */
const PRIVATE_KEYS = new Set(['activeOrders', 'rngState', 'privateAudit', 'ordersUsed', 'decisions']);

export class PrivatePayloadError extends Error {}

function findPrivateKey(value: unknown, path: string): string | null {
  if (Array.isArray(value)) {
    for (let i = 0; i < value.length; i++) {
      const hit = findPrivateKey(value[i], `${path}[${i}]`);
      if (hit) return hit;
    }
  } else if (value !== null && typeof value === 'object') {
    for (const [key, child] of Object.entries(value)) {
      if (PRIVATE_KEYS.has(key)) return `${path}.${key}`;
      const hit = findPrivateKey(child, `${path}.${key}`);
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
