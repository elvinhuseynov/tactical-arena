import { LOCALE_COOKIE, resolveLocale, type Locale, type UserMessage, english } from '@/i18n/core';
import type {
  MatchReplay, MatchSetup, PlayRequest, PlayRound, PublicMatchView, RoomSeat, RoomSide, RoomView, RoundOrders, ShapePreview,
  ShapePreviewRequest, TacticalReveal,
} from '@tactical-arena/contracts';

/** Keys that only exist on server-private shapes. Their presence means a server bug, so refuse the payload. */
const PRIVATE_KEYS = new Set(['activeOrders', 'rngState', 'privateAudit', 'ordersUsed', 'decisions']);

export class ApiError extends Error {
  constructor(readonly userMessage: UserMessage) { super(english(userMessage)); }
}
export class PrivatePayloadError extends ApiError {}
export function errorMessage(error: unknown, fallback: string): UserMessage {
  return error instanceof ApiError ? error.userMessage : fallback;
}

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
  if (leak) throw new PrivatePayloadError({ key: 'Refusing payload containing private field {0}', values: [leak] });
  const view = json as PublicMatchView;
  if (!view || !Array.isArray(view.players) || view.players.length !== 22) {
    throw new ApiError('Expected a public match view with 22 players');
  }
  return view;
}

/** Server-side calls only (the fixture page); the same variable that next.config.ts proxies /api to. */
const API_BASE_URL = (process.env.API_BASE_URL?.trim() || 'http://localhost:8080').replace(/\/+$/, '');

export type FixtureQuery = { blueFormation: string; redFormation: string; blueSquad: string; redSquad: string };

export async function fetchDemoFixture(query: FixtureQuery, locale: Locale = 'en'): Promise<PublicMatchView> {
  const params = new URLSearchParams(query);
  const res = await fetch(`${API_BASE_URL}/api/fixtures/demo?${params}`, { headers: { 'Accept-Language': locale } });
  if (!res.ok) throw new Error(`API responded ${res.status}`);
  return parsePublicMatchView(await res.json());
}

/** Refuses a replay that carries any private or plan field, or that does not cover all ten rounds. */
export function parseMatchReplay(json: unknown): MatchReplay {
  const leak = findPrivateKey(json, '$', REPLAY_PRIVATE_KEYS);
  if (leak) throw new PrivatePayloadError({ key: 'Refusing replay containing private field {0}', values: [leak] });
  const replay = json as MatchReplay;
  if (!replay || !Array.isArray(replay.rounds) || replay.rounds.length !== 10) {
    throw new ApiError('Expected a replay of all ten rounds');
  }
  parsePublicMatchView(replay.kickoff);
  return replay;
}

async function postJson(path: string, body: unknown, signal?: AbortSignal, headers: Record<string, string> = {}): Promise<unknown> {
  return requestJson(path, { method: 'POST', headers: { 'content-type': 'application/json', ...headers }, body: JSON.stringify(body), signal });
}

async function requestJson(path: string, init: RequestInit): Promise<unknown> {
  const res = await fetch(path, { ...init, headers: { ...init.headers, 'Accept-Language': browserLocale() } });
  if (!res.ok) {
    const problem = (await res.json().catch(() => null)) as { detail?: string; messageKey?: string; messageValues?: string[] } | null;
    throw new ApiError(problem?.messageKey ? { key: problem.messageKey, values: problem.messageValues } : { key: 'API responded {0}', values: [res.status] });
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
  if (leak) throw new PrivatePayloadError({ key: 'Refusing round containing private field {0}', values: [leak] });
  return json as PlayRound;
}

/** Both plans of a round-by-round match; the server refuses before all ten rounds are played. */
export async function playReveal(request: PlayRequest): Promise<TacticalReveal> {
  return (await postJson('/api/matches/play/reveal', request)) as TacticalReveal;
}

/** The engine's positioning for your own orders in a sample situation (D-090). Takes nothing about the opponent. */
export async function previewShape(request: ShapePreviewRequest, signal?: AbortSignal): Promise<ShapePreview> {
  return (await postJson('/api/tactics/preview', request, signal)) as ShapePreview;
}

/** Cookies are read at request time so every endpoint uses the current selection. */
export function browserLocale(): Locale {
  if (typeof document === 'undefined') return 'en';
  const value = document.cookie.split('; ').find((cookie) => cookie.startsWith(LOCALE_COOKIE + '='))?.split('=')[1];
  return resolveLocale(value ?? document.documentElement.lang);
}

/* ---------- Two managers, one match (D-091) ---------- */

const SEAT_HEADER = 'X-Seat-Token';

/**
 * A room view carries your own orders (`yourOrders`) and nothing else private: anything order-shaped elsewhere means a
 * server bug, so the view is refused.
 */
export function parseRoomView(json: unknown): RoomView {
  const view = json as RoomView;
  const leak = findPrivateKey({ ...view, yourOrders: [] }, '$', REPLAY_PRIVATE_KEYS);
  if (leak) throw new PrivatePayloadError({ key: 'Refusing room containing private field {0}', values: [leak] });
  return view;
}

/** Opens a room; you play Blue. */
export async function createRoom(side: RoomSide): Promise<RoomSeat> {
  return (await postJson('/api/rooms', side)) as RoomSeat;
}

/** Takes the other seat of a room; you play Red. */
export async function joinRoom(code: string, side: RoomSide): Promise<RoomSeat> {
  return (await postJson(`/api/rooms/${encodeURIComponent(code.trim().toUpperCase())}/join`, side)) as RoomSeat;
}

/** @param from first round to include; pass the number of rounds you already hold so polling stays light */
export async function getRoom(seat: RoomSeat, from = 0, signal?: AbortSignal): Promise<RoomView> {
  return parseRoomView(await requestJson(`/api/rooms/${encodeURIComponent(seat.code)}?from=${from}`, { headers: { [SEAT_HEADER]: seat.token }, signal }));
}

/** Seals your orders for the next round; the round is played once the other manager has sealed too. */
export async function sealRoomOrders(seat: RoomSeat, orders: RoundOrders): Promise<RoomView> {
  return parseRoomView(await postJson(`/api/rooms/${encodeURIComponent(seat.code)}/orders`, orders, undefined, { [SEAT_HEADER]: seat.token }));
}

/** The host computer's private-network addresses, for invite links that work on other devices. */
export async function lanAddresses(): Promise<string[]> {
  return (await requestJson('/api/rooms/addresses', {})) as string[];
}

/** Both plans; the server refuses before full time. */
export async function roomReveal(seat: RoomSeat): Promise<TacticalReveal> {
  return (await requestJson(`/api/rooms/${encodeURIComponent(seat.code)}/reveal`, { headers: { [SEAT_HEADER]: seat.token } })) as TacticalReveal;
}
