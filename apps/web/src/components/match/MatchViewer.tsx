'use client';

import { Box, Button, Grid, HStack, SegmentGroup, Stack, Tabs, Text, chakra } from '@chakra-ui/react';
import type { MatchReplay, PublicPlayer, RoundOrders, TacticalReveal } from '@tactical-arena/contracts';
import { memo, useEffect, useMemo, useState, type ComponentProps } from 'react';
import { KeyMoments } from '@/components/match/KeyMoments';
import { OrdersPanel } from '@/components/match/OrdersPanel';
import { MatchPitch } from '@/components/match/MatchPitch';
import { RevealPanel } from '@/components/match/RevealPanel';
import { StatsTable } from '@/components/match/StatsTable';
import { shirtNumbers } from '@/components/pitch/Pitch';
import { CAPTION_SECONDS, liveCaption, phaseLabel, TEAM_NAME, type PlayerLookup } from '@/lib/matchText';
import {
  buildTimeline, clock, flightsAt, frameIndexAt, latestCue, roundIndexAt, sampleAt, scoreAt, sumStats,
  type Cue, type Sample,
} from '@/lib/replay';

/** Simulated seconds per real second. 10× plays a nine-minute round in 54 s; 3× is for following single moves. */
const SPEEDS = [3, 10, 30, 60, 120] as const;
const HALF_TIME = 2700;

const MemoKeyMoments = memo(KeyMoments);
const MemoStatsTable = memo(StatsTable);

const Range = chakra('input');

function Card({ children, ...rest }: ComponentProps<typeof Stack>) {
  return (
    <Stack gap="4" p={{ base: 4, md: 5 }} bg="surface.card" rounded="card" borderWidth="1px" borderColor="hairline" {...rest}>
      {children}
    </Stack>
  );
}

function PlayIcon({ playing }: { playing: boolean }) {
  return (
    <svg width="14" height="14" viewBox="0 0 14 14" aria-hidden="true">
      {playing ? (
        <path d="M3 1.5h3v11H3zM8 1.5h3v11H8z" fill="currentColor" />
      ) : (
        <path d="M3 1.2v11.6L12.5 7z" fill="currentColor" />
      )}
    </svg>
  );
}

/**
 * Debug overlay (toggle in the controls): what the broadcast track says at this instant. To reproduce a report,
 * note the seed and setup, then scrub to the clock shown here.
 */
function DebugOverlay({ t, frame, sample, cue }: { t: number; frame: number; sample: Sample; cue: Cue | null }) {
  const rows = [
    `t ${clock(t)}.${Math.floor((t % 1) * 10)} · frame #${frame}`,
    `phase ${sample.phase}${sample.phaseTeam ? ` (${sample.phaseTeam})` : ''}`,
    `ball ${sample.ballState} at ${Math.round(sample.ball.x)}, ${Math.round(sample.ball.y)}`,
    `holder ${sample.holderId ?? '—'}`,
    `last event ${cue ? `${cue.event.id} ${cue.event.type} @ ${clock(cue.at)}` : '—'}`,
  ];
  return (
    <Box px="3" py="2" rounded="lg" bg="blackAlpha.800" color="white" fontFamily="mono" fontSize="11px" lineHeight="1.5">
      {rows.map((r) => (
        <Text key={r}>{r}</Text>
      ))}
    </Box>
  );
}

function prefersReducedMotion(): boolean {
  return typeof window !== 'undefined' && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
}

/** Round-by-round play (D-078): your orders so far, and how to play the next round. */
export type PlayControls = {
  orders: RoundOrders[];
  opponents: PublicPlayer[];
  pending: boolean;
  error: string | null;
  submit: (orders: RoundOrders) => Promise<boolean>;
};

/**
 * Plays a match back on a clock. Everything shown before full time comes from the public replay; both tactical
 * plans are requested only once the clock reaches full time. In play mode the replay holds the rounds played so
 * far and pauses after each one for your next orders.
 */
export function MatchViewer({ replay, reveal: fetchReveal, play, onNewMatch }: {
  replay: MatchReplay;
  reveal: () => Promise<TacticalReveal>;
  play?: PlayControls;
  onNewMatch: () => void;
}) {
  const timeline = useMemo(() => buildTimeline(replay), [replay]);
  const players = replay.kickoff.players;
  const numbers = useMemo(() => shirtNumbers(players), [players]);
  const lookup: PlayerLookup = useMemo(
    () => new Map(players.map((p) => [p.id, { name: p.name, teamId: p.teamId, number: numbers.get(p.id) ?? 0 }])),
    [players, numbers],
  );
  const keyEvents = useMemo(() => replay.rounds.flatMap((r) => r.summary.keyEvents), [replay]);
  /** Key moments appear when the broadcast shows them, not when the engine resolved them. */
  const cueTime = useMemo(() => new Map(timeline.cues.map((c) => [c.event.id, c.at])), [timeline]);

  const [t, setT] = useState(0);
  const [playing, setPlaying] = useState(() => !prefersReducedMotion());
  const [speed, setSpeed] = useState<(typeof SPEEDS)[number]>(10);
  const [reveal, setReveal] = useState<TacticalReveal | null>(null);
  const [revealError, setRevealError] = useState<string | null>(null);
  const [debug, setDebug] = useState(false);

  const end = timeline.end;
  const atEnd = t >= end;
  const running = playing && !atEnd;
  const complete = replay.rounds.length === 10;
  const awaitingOrders = play !== undefined && atEnd && !complete;
  const fullTime = atEnd && complete;

  useEffect(() => {
    if (!running) return;
    let frame = 0;
    let last = performance.now();
    const tick = (now: number) => {
      const dt = Math.min(0.1, (now - last) / 1000);
      last = now;
      setT((prev) => Math.min(end, prev + dt * speed));
      frame = requestAnimationFrame(tick);
    };
    frame = requestAnimationFrame(tick);
    return () => cancelAnimationFrame(frame);
  }, [running, speed, end]);

  useEffect(() => {
    if (!fullTime || reveal) return;
    let cancelled = false;
    fetchReveal()
      .then((r) => !cancelled && setReveal(r))
      .catch((e: unknown) => !cancelled && setRevealError(e instanceof Error ? e.message : 'Reveal failed'));
    return () => {
      cancelled = true;
    };
  }, [fullTime, reveal, fetchReveal]);

  async function lockOrders(orders: RoundOrders) {
    if (await play?.submit(orders)) setPlaying(true);
  }

  const sample = sampleAt(timeline, t);
  const flights = flightsAt(timeline.flights, t);
  const cue = latestCue(timeline, t);
  const caption = liveCaption(cue, sample, t, lookup);
  const fresh = cue !== null && t - cue.at <= CAPTION_SECONDS;
  const score = scoreAt(timeline.cues, t);
  const stoppage = phaseLabel(sample.phase);
  const roundIndex = roundIndexAt(replay, t);
  const round = replay.rounds[roundIndex].summary;
  const completed = replay.rounds.filter((r) => r.summary.toSecond <= t).length;
  const stats = useMemo(() => sumStats(replay.rounds.slice(0, completed).map((r) => r.summary)), [replay, completed]);
  const visibleKeyCount = keyEvents.filter((k) => (cueTime.get(k.eventId) ?? k.second) <= t).length;
  const visibleKeyEvents = useMemo(() => keyEvents.slice(0, visibleKeyCount), [keyEvents, visibleKeyCount]);
  const phase = fullTime ? 'Full time' : t < HALF_TIME ? 'First half' : t === HALF_TIME && awaitingOrders ? 'Half time' : 'Second half';

  const seek = (second: number) => setT(Math.max(0, Math.min(end, second)));

  return (
    <Stack gap="5">
      <Card gap="1" align="center" py={{ base: 4, md: 5 }}>
        <HStack gap={{ base: 4, md: 8 }} justify="center" w="full">
          <HStack gap="2" flex="1" justify="end">
            <Box w="3" h="3" rounded="full" bg="team.blue" />
            <Text textStyle="title">{TEAM_NAME.BLUE}</Text>
          </HStack>
          <Text
            fontSize={{ base: '2.5rem', md: '3.25rem' }}
            fontWeight="700"
            lineHeight="1"
            letterSpacing="-0.03em"
            fontVariantNumeric="tabular-nums"
            aria-live="polite"
          >
            {score.blue} : {score.red}
          </Text>
          <HStack gap="2" flex="1">
            <Text textStyle="title">{TEAM_NAME.RED}</Text>
            <Box w="3" h="3" rounded="full" bg="team.red" />
          </HStack>
        </HStack>
        <Text textStyle="caption" color="ink.secondary" fontVariantNumeric="tabular-nums">
          {clock(t)} · {phase} · Round {roundIndex + 1} of 10 ({round.fromSecond / 60}′–{round.toSecond / 60}′)
        </Text>
      </Card>

      <Grid templateColumns={{ base: '1fr', lg: 'minmax(0, 2fr) minmax(0, 1fr)' }} gap="5" alignItems="start">
        <Stack gap="3" minW="0">
          <Box rounded="card" overflow="hidden" position="relative">
            <MatchPitch players={players} numbers={numbers} sample={sample} flights={flights} t={t} />
            {stoppage && sample.phaseTeam && (
              <HStack
                position="absolute"
                top="2"
                left="2"
                gap="1.5"
                px="2.5"
                py="1"
                rounded="full"
                bg="blackAlpha.600"
                color="white"
                textStyle="caption"
                fontWeight="600"
                pointerEvents="none"
              >
                <Box w="2" h="2" rounded="full" bg={sample.phaseTeam === 'BLUE' ? 'team.blue' : 'team.red'} />
                <Text>{stoppage}</Text>
              </HStack>
            )}
          </Box>
          {debug && <DebugOverlay t={t} frame={frameIndexAt(timeline.times, t)} sample={sample} cue={cue} />}
          <Text textStyle="caption" color="ink.secondary" minH="5" truncate aria-live="off">
            {fresh && cue ? `${clock(cue.at)}  ${caption}` : caption}
          </Text>

          {awaitingOrders && play && (
            <OrdersPanel
              key={replay.rounds.length}
              nextRound={replay.rounds.length}
              lastOrders={play.orders[play.orders.length - 1]}
              opponents={play.opponents}
              pending={play.pending}
              error={play.error}
              onLock={lockOrders}
            />
          )}

          <Card gap="3">
            <HStack gap="3">
              <Button
                aria-label={running ? 'Pause' : atEnd ? 'Replay from kick-off' : 'Play'}
                size="sm"
                rounded="full"
                bg="accent"
                color="white"
                className="pressable"
                minW="20"
                onClick={() => {
                  if (atEnd) {
                    setT(0);
                    setPlaying(true);
                  } else {
                    setPlaying(!running);
                  }
                }}
              >
                <PlayIcon playing={running} />
                {running ? 'Pause' : atEnd ? 'Replay' : 'Play'}
              </Button>
              <Range
                type="range"
                aria-label="Match clock"
                min={0}
                max={end}
                step={1}
                value={Math.floor(t)}
                onChange={(e) => seek(Number(e.currentTarget.value))}
                flex="1"
                minW="0"
                style={{ accentColor: 'var(--chakra-colors-accent)' }}
              />
              <Text textStyle="caption" fontFamily="mono" color="ink.secondary" display={{ base: 'none', sm: 'block' }}>
                {clock(t)}
              </Text>
            </HStack>
            <HStack gap="1" wrap="wrap">
              {replay.rounds.map((r, i) => (
                <Button
                  key={i}
                  size="xs"
                  rounded="full"
                  variant={i === roundIndex ? 'solid' : 'ghost'}
                  className="pressable"
                  onClick={() => seek(r.summary.fromSecond)}
                  aria-label={`Round ${i + 1}, from ${r.summary.fromSecond / 60} minutes`}
                  fontVariantNumeric="tabular-nums"
                >
                  {r.summary.fromSecond / 60}′
                </Button>
              ))}
            </HStack>
            <HStack justify="space-between" gap="3" wrap="wrap">
              <SegmentGroup.Root
                size="xs"
                value={`${speed}×`}
                onValueChange={(e) => {
                  const next = SPEEDS.find((s) => `${s}×` === e.value);
                  if (next) setSpeed(next);
                }}
              >
                <SegmentGroup.Indicator />
                <SegmentGroup.Items items={SPEEDS.map((s) => `${s}×`)} />
              </SegmentGroup.Root>
              <HStack gap="2">
                {!atEnd && (
                  <Button size="xs" variant="outline" rounded="full" className="pressable" onClick={() => seek(end)}>
                    {complete ? 'Skip to full time' : 'Skip to end of round'}
                  </Button>
                )}
                <Button
                  size="xs"
                  variant={debug ? 'subtle' : 'ghost'}
                  rounded="full"
                  className="pressable"
                  aria-pressed={debug}
                  onClick={() => setDebug(!debug)}
                >
                  Debug
                </Button>
                <Button size="xs" variant="ghost" rounded="full" className="pressable" onClick={onNewMatch}>
                  New match
                </Button>
              </HStack>
            </HStack>
          </Card>
        </Stack>

        <Card minW="0">
          <Tabs.Root defaultValue="moments" variant="enclosed" size="sm" fitted>
            <Tabs.List rounded="full">
              <Tabs.Trigger value="moments" rounded="full">
                Key moments
              </Tabs.Trigger>
              <Tabs.Trigger value="stats" rounded="full">
                Stats
              </Tabs.Trigger>
            </Tabs.List>
            <Tabs.Content value="moments" maxH={{ base: '360px', lg: '560px' }} overflowY="auto" overscrollBehavior="contain">
              <MemoKeyMoments events={visibleKeyEvents} players={lookup} onSeek={seek} />
            </Tabs.Content>
            <Tabs.Content value="stats">
              <MemoStatsTable stats={stats} rounds={completed} />
            </Tabs.Content>
          </Tabs.Root>
        </Card>
      </Grid>

      <Card>
        <Stack gap="1">
          <Text textStyle="title">Tactical reveal</Text>
          <Text textStyle="caption" color="ink.secondary">
            {fullTime
              ? 'Both managers’ orders for every round. Changes from the previous round are highlighted.'
              : 'Both plans stay sealed until full time.'}
          </Text>
        </Stack>
        {fullTime && reveal && <RevealPanel reveal={reveal} players={lookup} />}
        {fullTime && !reveal && !revealError && (
          <Text textStyle="caption" color="ink.secondary">
            Opening the envelopes…
          </Text>
        )}
        {revealError && (
          <Text textStyle="caption" color="red.500" role="alert">
            {revealError}
          </Text>
        )}
      </Card>

      <Text textStyle="caption" color="ink.secondary" textAlign="center">
        Seed {replay.seed} · engine {replay.engineVersion} · {replay.balanceVersion}. Movement comes from the engine’s
        broadcast track; every line is a recorded pass, carry or shot. Tokens are nudged apart only to stay readable.
      </Text>
    </Stack>
  );
}
