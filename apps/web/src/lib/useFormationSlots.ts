'use client';

import type { Archetype, FormationLabel, PublicPlayer, TeamId } from '@tactical-arena/contracts';
import { useEffect, useState } from 'react';
import { browserLocale, parsePublicMatchView } from '@/lib/api';
import { pool } from '@/lib/lineup';

const cache = new Map<string, PublicPlayer[]>();

/**
 * The players a formation picks for its slots, for one side: each slot's spot and position, and the ratings a player
 * there is compared with. Read from the engine's own fixture (GET /api/fixtures/demo), so a formation chosen between
 * rounds shows the positions the engine will use. Empty while loading.
 */
export function useFormationSlots(squad: Archetype, formation: FormationLabel, team: TeamId): PublicPlayer[] {
  const key = `${squad}:${formation}:${team}`;
  const [loaded, setLoaded] = useState<{ key: string; slots: PublicPlayer[] } | null>(null);
  useEffect(() => {
    if (cache.has(key)) return;
    let cancelled = false;
    const params = new URLSearchParams({ blueSquad: squad, redSquad: squad, blueFormation: formation, redFormation: formation });
    fetch(`/api/fixtures/demo?${params}`, { headers: { 'Accept-Language': browserLocale() } })
      .then(async (res) => {
        if (!res.ok) return;
        const slots = pool(parsePublicMatchView(await res.json()).players, team);
        cache.set(key, slots);
        if (!cancelled) setLoaded({ key, slots });
      })
      .catch(() => undefined);
    return () => {
      cancelled = true;
    };
  }, [key, squad, formation, team]);
  return cache.get(key) ?? (loaded?.key === key ? loaded.slots : []);
}
