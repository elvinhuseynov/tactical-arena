'use client';

import type { UserMessage } from '@/i18n/core';

import { errorMessage } from '@/lib/api';
import { useT } from '@/i18n/provider';
import { Box, Stack, Text } from '@chakra-ui/react';
import type { MatchReplay, MatchSetup, PublicMatchView, RoundOrders, SideSetup } from '@tactical-arena/contracts';
import { useCallback, useEffect, useState } from 'react';
import { FriendMatch } from '@/components/match/FriendMatch';
import { useDeveloperMode, useInviteCode } from '@/lib/browserState';
import { MatchViewer } from '@/components/match/MatchViewer';
import { SetupPanel, type MatchMode } from '@/components/match/SetupPanel';
import { Pitch } from '@/components/pitch/Pitch';
import { PitchLoading } from '@/components/pitch/PitchLoading';
import { browserLocale, parsePublicMatchView, playReveal, playRound, revealMatch, simulateMatch } from '@/lib/api';
import { benchOf } from '@/lib/roster';

const DEFAULT_TACTICS: SideSetup['tactics'] = {
  buildUp: 'MIXED', defensivePosture: 'MID', attackFocus: 'BALANCED', defensiveWidth: 'BALANCED', afterRegain: 'SECURE',
};

const DEFAULT_SETUP: MatchSetup = {
  seed: 42,
  // Watching shows two bots; in play mode you manage Blue whatever is chosen here (see forPlay).
  blue: { squad: 'POSSESSION', formation: '4-3-3', controller: 'REACTIVE', tactics: DEFAULT_TACTICS, targeted: { kind: 'NONE', playerId: null } },
  red: { squad: 'COUNTER', formation: '4-4-2', controller: 'COUNTER', tactics: DEFAULT_TACTICS, targeted: { kind: 'NONE', playerId: null } },
};

/**
 * A lineup names a side's own players, so it resets when its squad or formation changes (the players are different).
 * A targeted order names an opposing player, so it no longer applies once that side's players or lineup change.
 */
function withValidTargets(prev: MatchSetup, next: MatchSetup): MatchSetup {
  const squadChanged = (a: SideSetup, b: SideSetup) => a.squad !== b.squad || a.formation !== b.formation;
  const changed = (a: SideSetup, b: SideSetup) => squadChanged(a, b) || JSON.stringify(a.lineup) !== JSON.stringify(b.lineup);
  const none = { kind: 'NONE', playerId: null } as const;
  const side = (own: [SideSetup, SideSetup], other: [SideSetup, SideSetup]): SideSetup => ({
    ...own[1],
    lineup: squadChanged(own[0], own[1]) ? undefined : own[1].lineup,
    targeted: changed(other[0], other[1]) ? none : own[1].targeted,
  });
  return { ...next, blue: side([prev.blue, next.blue], [prev.red, next.red]), red: side([prev.red, next.red], [prev.blue, next.blue]) };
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
  const trn = useT();
  const [setup, setSetup] = useState<MatchSetup>(DEFAULT_SETUP);
  const invite = useInviteCode();
  const [chosenMode, setMode] = useState<MatchMode | null>(null);
  /** An invite link (`?room=`) opens the two-manager lobby. */
  const mode: MatchMode = chosenMode ?? (invite ? 'friend' : 'play');
  const [developer] = useDeveloperMode();
  const [lineup, setLineup] = useState<PublicMatchView | null>(null);
  const [match, setMatch] = useState<Match | null>(null);
  const [pending, setPending] = useState(false);
  const [error, setError] = useState<UserMessage | null>(null);

  const { blue, red } = setup;
  useEffect(() => {
    let cancelled = false;
    const params = new URLSearchParams({
      blueSquad: blue.squad, redSquad: red.squad, blueFormation: blue.formation, redFormation: red.formation,
    });
    fetch(`/api/fixtures/demo?${params}`, { headers: { 'Accept-Language': browserLocale() } })
      .then(async (res) => {
        if (!res.ok) throw new Error(`API responded ${res.status}`);
        const view = parsePublicMatchView(await res.json());
        if (!cancelled) setLineup(view);
      })
      .catch(() => !cancelled && setError("The match API is not reachable. Start it with `npm run api`."));
    return () => {
      cancelled = true;
    };
  }, [blue.squad, blue.formation, red.squad, red.formation]);

  async function kickOff() {
    setPending(true);
    setError(null);
    try {
      // The seed field is a developer control; otherwise each match draws its own seed, kept in the replay and the report.
      const seeded = developer ? setup : { ...setup, seed: Math.floor(Math.random() * 1_000_000_000) };
      const snapshot = mode === 'play' ? forPlay(seeded) : seeded;
      if (mode === 'watch') {
        setMatch({ mode, setup: snapshot, replay: await simulateMatch(snapshot) });
      } else if (mode === 'play') {
        const first: RoundOrders = { formation: snapshot.blue.formation, tactics: snapshot.blue.tactics, targeted: snapshot.blue.targeted };
        const r = await playRound({ setup: snapshot, orders: [first] });
        const replay: MatchReplay = {
          engineVersion: r.engineVersion, balanceVersion: r.balanceVersion, seed: r.seed, kickoff: r.kickoff, rounds: [r.round],
        };
        setMatch({ mode, setup: snapshot, replay, orders: [first] });
      }
    } catch (e) {
      setError(errorMessage(e, 'Simulation failed'));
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
      setError(errorMessage(e, 'The round could not be played'));
      return false;
    } finally {
      setPending(false);
    }
  }

  const reveal = useCallback(
    () => (match?.mode === 'play' ? playReveal({ setup: match.setup, orders: match.orders }) : revealMatch(match!.setup)),
    [match],
  );

  if (mode === 'friend' && !match) return <FriendMatch mode={mode} onModeChange={setMode} />;

  if (match) {
    return (
      <MatchViewer
        key={`${match.mode}:${JSON.stringify(match.setup)}`}
        replay={match.replay}
        reveal={reveal}
        reportMode={match.mode === 'play'
          ? `Play vs a bot: you are BLUE (MANUAL), RED is ${match.setup.red.controller}`
          : `Watch a match: BLUE ${match.setup.blue.controller}, RED ${match.setup.red.controller}`}
        play={
          match.mode === 'play'
            ? {
                orders: match.orders,
                squad: match.setup.blue.squad,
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
    <SetupPanel
      setup={mode === 'play' ? forPlay(setup) : setup}
      mode={mode}
      lineup={lineup?.players ?? []}
      benches={{ BLUE: lineup ? benchOf(lineup, 'BLUE') : [], RED: lineup ? benchOf(lineup, 'RED') : [] }}
      pending={pending}
      error={error}
      below={(lineup || !error) && (
        <Stack gap="2">
          <Text textStyle="caption" color="ink.secondary">{trn("Line-ups at their formation positions")}</Text>
          {lineup ? (
            <Box rounded="card" overflow="hidden">
              <Pitch view={lineup} />
            </Box>
          ) : <PitchLoading label={trn("Loading line-up…")} />}
        </Stack>
      )}
      onChange={(next) => {
        setError(null);
        // In play mode Blue shows as "You"; keep the manager chosen for watching.
        setSetup((prev) => withValidTargets(prev, mode === 'play' ? { ...next, blue: { ...next.blue, controller: prev.blue.controller } } : next));
      }}
      onModeChange={setMode}
      onKickOff={kickOff}
    />
  );
}
