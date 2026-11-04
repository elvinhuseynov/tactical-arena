'use client';

import type { Archetype, FormationLabel, PublicPlayer, TeamId } from '@tactical-arena/contracts';
import { useEffect, useState } from 'react';
import { browserLocale, parsePublicMatchView } from '@/lib/api';
import { pool } from '@/lib/lineup';

const cache = new Map<string, PublicPlayer[]>();
const inFlight = new Map<string, Promise<PublicPlayer[]>>();

/**
 * The players a formation picks for its slots, for one side: each slot's spot and position, and the ratings a player
 * there is compared with. Read from the engine's own fixture (GET /api/fixtures/demo), so a formation chosen between
 * rounds shows the positions the engine will use. Cached; rejects when the API cannot be reached.
 */
export function loadFormationSlots(squad: Archetype, formation: FormationLabel, team: TeamId): Promise<PublicPlayer[]> {
  const key = `${squad}:${formation}:${team}`;
  const cached = cache.get(key);
  if (cached) return Promise.resolve(cached);
  let request = inFlight.get(key);
  if (!request) {
    const params = new URLSearchParams({ blueSquad: squad, redSquad: squad, blueFormation: formation, redFormation: formation });
    request = fetch(`/api/fixtures/demo?${params}`, { headers: { 'Accept-Language': browserLocale() } })
      .then(async (res) => {
        if (!res.ok) throw new Error(`API responded ${res.status}`);
        const slots = pool(parsePublicMatchView(await res.json()).players, team);
        cache.set(key, slots);
        return slots;
      })
      .finally(() => inFlight.delete(key));
    inFlight.set(key, request);
  }
  return request;
}

/** {@link loadFormationSlots} as a hook: empty while loading or when the API cannot be reached. */
export function useFormationSlots(squad: Archetype, formation: FormationLabel, team: TeamId): PublicPlayer[] {
  const key = `${squad}:${formation}:${team}`;
  const [loaded, setLoaded] = useState<{ key: string; slots: PublicPlayer[] } | null>(null);
  useEffect(() => {
    if (cache.has(key)) return;
    let cancelled = false;
    loadFormationSlots(squad, formation, team)
      .then((slots) => !cancelled && setLoaded({ key, slots }))
      .catch(() => undefined);
    return () => {
      cancelled = true;
    };
  }, [key, squad, formation, team]);
  return cache.get(key) ?? (loaded?.key === key ? loaded.slots : []);
}
