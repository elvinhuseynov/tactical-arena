'use client';

import { Box, Stack, Text } from '@chakra-ui/react';
import type { MatchReplay, MatchSetup, PublicMatchView, RoundOrders, SideSetup } from '@tactical-arena/contracts';
import { useCallback, useEffect, useState } from 'react';
import { MatchViewer } from '@/components/match/MatchViewer';
import { SetupPanel, type MatchMode } from '@/components/match/SetupPanel';
import { Pitch } from '@/components/pitch/Pitch';
import { parsePublicMatchView, playReveal, playRound, revealMatch, simulateMatch } from '@/lib/api';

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

/** Play mode: you are Blue, Red is a bot. */
function forPlay(setup: MatchSetup): MatchSetup {
  return {
    ...setup,
    blue: { ...setup.blue, controller: 'MANUAL' },
    red: setup.red.controller === 'MANUAL' ? { ...setup.red, controller: 'COUNTER' } : setup.red,
  };
}

type Match =
  | { mode: 'watch'; setup: MatchSetup; replay: MatchReplay }
  | { mode: 'play'; setup: MatchSetup; replay: MatchReplay; orders: RoundOrders[] };

/** Match setup, then the replay of the simulated match, or round-by-round play against a bot. */
export function MatchLab() {
  const [setup, setSetup] = useState<MatchSetup>(DEFAULT_SETUP);
  const [mode, setMode] = useState<MatchMode>('watch');
  const [lineup, setLineup] = useState<PublicMatchView | null>(null);
  const [match, setMatch] = useState<Match | null>(null);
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
      const snapshot = mode === 'play' ? forPlay(setup) : setup;
      if (mode === 'watch') {
        setMatch({ mode, setup: snapshot, replay: await simulateMatch(snapshot) });
      } else {
        const first: RoundOrders = { formation: snapshot.blue.formation, tactics: snapshot.blue.tactics, targeted: snapshot.blue.targeted };
        const r = await playRound({ setup: snapshot, orders: [first] });
        const replay: MatchReplay = {
          engineVersion: r.engineVersion, balanceVersion: r.balanceVersion, seed: r.seed, kickoff: r.kickoff, rounds: [r.round],
        };
        setMatch({ mode, setup: snapshot, replay, orders: [first] });
      }
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Simulation failed');
    } finally {
      setPending(false);
    }
  }

  /** Plays the next round with these orders; true when it arrived. */
  async function nextRound(orders: RoundOrders): Promise<boolean> {
    if (match?.mode !== 'play') return false;
    setPending(true);
    setError(null);
    try {
      const all = [...match.orders, orders];
      const r = await playRound({ setup: match.setup, orders: all });
      setMatch({ ...match, orders: all, replay: { ...match.replay, rounds: [...match.replay.rounds, r.round] } });
      return true;
    } catch (e) {
      setError(e instanceof Error ? e.message : 'The round could not be played');
      return false;
    } finally {
      setPending(false);
    }
  }

  const reveal = useCallback(
    () => (match?.mode === 'play' ? playReveal({ setup: match.setup, orders: match.orders }) : revealMatch(match!.setup)),
    [match],
  );

  if (match) {
    return (
      <MatchViewer
        key={`${match.mode}:${JSON.stringify(match.setup)}`}
        replay={match.replay}
        reveal={reveal}
        play={
          match.mode === 'play'
            ? {
                orders: match.orders,
                opponents: match.replay.kickoff.players.filter((p) => p.teamId === 'RED'),
                pending,
                error,
                submit: nextRound,
              }
            : undefined
        }
        onNewMatch={() => {
          setMatch(null);
          setError(null);
        }}
      />
    );
  }

  return (
    <Stack gap="6">
      <SetupPanel
        setup={mode === 'play' ? forPlay(setup) : setup}
        mode={mode}
        lineup={lineup?.players ?? []}
        pending={pending}
        error={error}
        onChange={(next) => {
          setError(null);
          setSetup((prev) => withValidTargets(prev, next));
        }}
        onModeChange={setMode}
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
