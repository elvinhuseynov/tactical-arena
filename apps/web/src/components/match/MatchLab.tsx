'use client';

import { Box, Stack, Text } from '@chakra-ui/react';
import type { MatchReplay, MatchSetup, PublicMatchView, SideSetup } from '@tactical-arena/contracts';
import { useEffect, useState } from 'react';
import { MatchViewer } from '@/components/match/MatchViewer';
import { SetupPanel } from '@/components/match/SetupPanel';
import { Pitch } from '@/components/pitch/Pitch';
import { parsePublicMatchView, simulateMatch } from '@/lib/api';

const DEFAULT_TACTICS: SideSetup['tactics'] = {
  buildUp: 'MIXED', defensivePosture: 'MID', attackFocus: 'BALANCED', defensiveWidth: 'BALANCED', afterRegain: 'SECURE',
};

const DEFAULT_SETUP: MatchSetup = {
  seed: 42,
  blue: { squad: 'POSSESSION', formation: '4-3-3', controller: 'MANUAL', tactics: DEFAULT_TACTICS, targeted: { kind: 'NONE', playerId: null } },
  red: { squad: 'COUNTER', formation: '4-4-2', controller: 'COUNTER', tactics: DEFAULT_TACTICS, targeted: { kind: 'NONE', playerId: null } },
};

/** A targeted order names an opposing player, so it no longer applies once that line-up changes. */
function withValidTargets(prev: MatchSetup, next: MatchSetup): MatchSetup {
  const changed = (a: SideSetup, b: SideSetup) => a.squad !== b.squad || a.formation !== b.formation;
  const none = { kind: 'NONE', playerId: null } as const;
  return {
    ...next,
    blue: changed(prev.red, next.red) ? { ...next.blue, targeted: none } : next.blue,
    red: changed(prev.blue, next.blue) ? { ...next.red, targeted: none } : next.red,
  };
}

/** Match setup, then the replay of the simulated match. */
export function MatchLab() {
  const [setup, setSetup] = useState<MatchSetup>(DEFAULT_SETUP);
  const [lineup, setLineup] = useState<PublicMatchView | null>(null);
  const [match, setMatch] = useState<{ replay: MatchReplay; setup: MatchSetup } | null>(null);
  const [pending, setPending] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const { blue, red } = setup;
  useEffect(() => {
    let cancelled = false;
    const params = new URLSearchParams({
      blueSquad: blue.squad, redSquad: red.squad, blueFormation: blue.formation, redFormation: red.formation,
    });
    fetch(`/api/fixtures/demo?${params}`)
      .then(async (res) => {
        if (!res.ok) throw new Error(`API responded ${res.status}`);
        const view = parsePublicMatchView(await res.json());
        if (!cancelled) setLineup(view);
      })
      .catch(() => !cancelled && setError('The match API is not reachable. Start it with `npm run api`.'));
    return () => {
      cancelled = true;
    };
  }, [blue.squad, blue.formation, red.squad, red.formation]);

  async function kickOff() {
    setPending(true);
    setError(null);
    try {
      const snapshot = setup;
      setMatch({ replay: await simulateMatch(snapshot), setup: snapshot });
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Simulation failed');
    } finally {
      setPending(false);
    }
  }

  if (match) {
    return <MatchViewer key={JSON.stringify(match.setup)} replay={match.replay} setup={match.setup} onNewMatch={() => setMatch(null)} />;
  }

  return (
    <Stack gap="6">
      <SetupPanel
        setup={setup}
        lineup={lineup?.players ?? []}
        pending={pending}
        error={error}
        onChange={(next) => {
          setError(null);
          setSetup((prev) => withValidTargets(prev, next));
        }}
        onKickOff={kickOff}
      />
      {lineup && (
        <Stack gap="2">
          <Text textStyle="caption" color="ink.secondary">
            Line-ups at their formation positions
          </Text>
          <Box rounded="card" overflow="hidden">
            <Pitch view={lineup} />
          </Box>
        </Stack>
      )}
    </Stack>
  );
}
