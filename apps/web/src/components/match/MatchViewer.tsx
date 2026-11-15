'use client';

import type { UserMessage } from '@/i18n/core';

import { errorMessage } from '@/lib/api';
import { useT } from '@/i18n/provider';
import { Box, Button, Grid, HStack, NativeSelect, SegmentGroup, Stack, Tabs, Text, chakra } from '@chakra-ui/react';
import type { Archetype, MatchReplay, PerTeam, RoundOrders, TacticalReveal, TeamId } from '@tactical-arena/contracts';
import { memo, useEffect, useMemo, useRef, useState, type ComponentProps } from 'react';
import { KeyMoments } from '@/components/match/KeyMoments';
import { MatchAnalysis } from '@/components/match/MatchAnalysis';
import { MatchReport } from '@/components/match/MatchReport';
import { OrdersPanel } from '@/components/match/OrdersPanel';
import { PlayersPanel } from '@/components/match/PlayersPanel';
import { overlayGeometry, type OverlayToggles } from '@/components/match/ReplayOverlays';
import { TurningPoints } from '@/components/match/TurningPoints';
import { framePositions, keyframeAt } from '@/lib/analysis';
import { MatchPitch } from '@/components/match/MatchPitch';
import { StatsTable } from '@/components/match/StatsTable';
import { shirtNumbers } from '@/components/pitch/Pitch';
import { fullRoster, latestView, onPitchByRound } from '@/lib/roster';
import { energyAt, energyTrack, fatigueNotes, readingTimes, type PlayerEnergy } from '@/lib/fatigue';
import { CAPTION_SECONDS, liveCaption, phaseLabel, TEAM_NAME, type PlayerLookup } from '@/lib/matchText';
import {
  buildTimeline, clock, flightsAt, frameIndexAt, latestCue, roundIndexAt, sampleAt, scoreAt, sumStats,
  type Cue, type Sample,
} from '@/lib/replay';
import { turningPoints } from '@/lib/turningPoints';
import { useDeveloperMode } from '@/lib/browserState';

/** Simulated seconds per real second. 10× plays a nine-minute round in 54 s; 3× is for following single moves. */
const SPEEDS = [3, 10, 30, 60, 120] as const;
const HALF_TIME = 2700;

const MemoKeyMoments = memo(KeyMoments);
const MemoStatsTable = memo(StatsTable);
const MemoPlayersPanel = memo(PlayersPanel);
const MemoTurningPoints = memo(TurningPoints);

type JumpKind = 'goals' | 'shots' | 'turnovers' | 'turning';
const JUMPS: { value: JumpKind; label: string }[] = [
  { value: 'goals', label: 'Goals' }, { value: 'shots', label: 'Shots' }, { value: 'turnovers', label: 'Ball won' },
  { value: 'turning', label: 'Turning points' },
];
/** Seconds of lead-up shown before the moment jumped to. */
const LEAD = 3;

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
  const trn = useT();
  const rows = [
    trn("t {0}.{1} · frame #{2}", [clock(t), Math.floor((t % 1) * 10), frame]),
    trn("phase {0}{1}", [sample.phase, sample.phaseTeam ? ` (${sample.phaseTeam})` : '']),
    trn("ball {0} at {1}, {2}", [sample.ballState, Math.round(sample.ball.x), Math.round(sample.ball.y)]),
    trn("holder {0}", [sample.holderId ?? '—']),
    trn("last event {0}", [cue ? `${cue.event.id} ${cue.event.type} @ ${clock(cue.at)}` : '—']),
  ];
  return (
    <Box px="3" py="2" rounded="lg" bg="blackAlpha.800" color="white" fontFamily="mono" fontSize="11px" lineHeight="1.5">
      {rows.map((r) => (
        <Text key={r}>{trn(r)}</Text>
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
  /** Your squad, for the shape preview. */
  squad: Archetype;
  pending: boolean;
  error: UserMessage | null;
  submit: (orders: RoundOrders) => Promise<boolean>;
  /** The side you manage; Blue against a bot. */
  you?: TeamId;
  /** Both managers' names in a two-manager match (D-091). */
  names?: PerTeam<string | null>;
};

/**
 * Plays a match back on a clock. Everything shown before full time comes from the public replay; both tactical
 * plans are requested only once the clock reaches full time. In play mode the replay holds the rounds played so
 * far and pauses after each one for your next orders.
 */
export function MatchViewer({ replay, reveal: fetchReveal, play, onNewMatch, startAt = 0, reportMode }: {
  replay: MatchReplay;
  reveal: () => Promise<TacticalReveal>;
  play?: PlayControls;
  onNewMatch: () => void;
  /** Clock second to open at, paused (resuming a match already under way); 0 plays from kick-off. */
  startAt?: number;
  /** How the match was set up (mode and who controlled each side), for the playtest report. */
  reportMode?: string;
}) {
  const trn = useT();
  const timeline = useMemo(() => buildTimeline(replay), [replay]);
  /** Everyone who may appear (the 22 and both benches), for names and numbers; who is on the pitch changes by round. */
  const players = useMemo(() => fullRoster(replay), [replay]);
  const byRound = useMemo(() => onPitchByRound(replay), [replay]);
  const numbers = useMemo(() => shirtNumbers(players), [players]);
  const lookup: PlayerLookup = useMemo(
    () => new Map(players.map((p) => [p.id, { name: p.name, teamId: p.teamId, number: numbers.get(p.id) ?? 0 }])),
    [players, numbers],
  );
  const keyEvents = useMemo(() => replay.rounds.flatMap((r) => r.summary.keyEvents), [replay]);
  /** Key moments appear when the broadcast shows them, not when the engine resolved them. */
  const cueTime = useMemo(() => new Map(timeline.cues.map((c) => [c.event.id, c.at])), [timeline]);
  const track = useMemo(() => energyTrack(replay, cueTime, trn), [replay, cueTime, trn]);
  const readings = useMemo(() => readingTimes(track, trn), [track, trn]);
  const notes = useMemo(() => fatigueNotes(replay, cueTime, lookup, trn), [replay, cueTime, lookup, trn]);

  const [t, setT] = useState(startAt);
  const [playing, setPlaying] = useState(() => startAt === 0 && !prefersReducedMotion());
  const [speed, setSpeed] = useState<(typeof SPEEDS)[number]>(10);
  const [reveal, setReveal] = useState<TacticalReveal | null>(null);
  const [revealError, setRevealError] = useState<UserMessage | null>(null);
  const [developer] = useDeveloperMode();
  const [debugOn, setDebug] = useState(false);
  const [keyframesOnlyOn, setKeyframesOnly] = useState(false);
  /** Tester-only views count only while developer mode is on. */
  const debug = developer && debugOn;
  const keyframesOnly = developer && keyframesOnlyOn;
  const [toggles, setToggles] = useState<OverlayToggles>({ shape: false, lines: false, numbers: false });
  const [jump, setJump] = useState<JumpKind>('goals');

  const end = timeline.end;
  const atEnd = t >= end;
  const running = playing && !atEnd;
  const complete = replay.rounds.length === 10;
  const awaitingOrders = play !== undefined && atEnd && !complete;
  const fullTime = atEnd && complete;
  /** The reveal is fetched only once full time is reached; after that it stays open even when the replay is rewound. */
  const revealed = complete && reveal !== null;
  const allTurning = useMemo(
    () => turningPoints(replay, timeline, cueTime, players, lookup, revealed ? reveal : null, trn),
    [replay, timeline, cueTime, players, lookup, revealed, reveal, trn],
  );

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
      .catch((e: unknown) => !cancelled && setRevealError(errorMessage(e, 'Reveal failed')));
    return () => {
      cancelled = true;
    };
  }, [fullTime, reveal, fetchReveal]);

  async function lockOrders(orders: RoundOrders) {
    if (await play?.submit(orders)) setPlaying(true);
  }

  const sample = sampleAt(timeline, t, !keyframesOnly);
  const keyframe = keyframeAt(timeline, t);
  const flights = flightsAt(timeline.flights, t);
  const cue = latestCue(timeline, t);
  const caption = liveCaption(cue, sample, t, lookup, trn);
  const fresh = cue !== null && t - cue.at <= CAPTION_SECONDS;
  const score = scoreAt(timeline.cues, t);
  const stoppage = phaseLabel(sample.phase, trn);
  const roundIndex = roundIndexAt(replay, t);
  const round = replay.rounds[roundIndex].summary;
  const completed = replay.rounds.filter((r) => r.summary.toSecond <= t).length;
  const stats = useMemo(() => sumStats(replay.rounds.slice(0, completed).map((r) => r.summary)), [replay, completed]);
  const visibleKeyCount = keyEvents.filter((k) => (cueTime.get(k.eventId) ?? k.second) <= t).length;
  const visibleKeyEvents = useMemo(() => keyEvents.slice(0, visibleKeyCount), [keyEvents, visibleKeyCount]);
  const visibleNoteCount = notes.filter((n) => n.at <= t).length;
  const visibleNotes = useMemo(() => notes.slice(0, visibleNoteCount), [notes, visibleNoteCount]);
  /** Energy only changes at a recorded reading, so it is recomputed per reading rather than per animation frame. */
  const readingAt = readings[frameIndexAt(readings, t)] ?? 0;
  const energy = useMemo(() => {
    const map = new Map(players.map((p) => [p.id, energyAt(track, p.id, readingAt, trn)]));
    return (id: string): PlayerEnergy => map.get(id) ?? energyAt(track, id, readingAt, trn);
  }, [players, track, readingAt, trn]);
  /** The 22 playing the round on the clock, with the positions they play in it. */
  const onPitch = byRound[Math.min(roundIndex, byRound.length - 1)];
  const phase = fullTime ? trn("Full time") : t < HALF_TIME ? trn("First half") : t === HALF_TIME && awaitingOrders ? trn("Half time") : trn("Second half");

  const seek = (second: number) => setT(Math.max(0, Math.min(end, second)));
  const visibleTurningCount = allTurning.filter((p) => p.at <= t).length;
  const visibleTurning = useMemo(() => allTurning.slice(0, visibleTurningCount), [allTurning, visibleTurningCount]);
  const turningEventIds = useMemo(() => new Set(visibleTurning.flatMap((p) => p.eventIds)), [visibleTurning]);
  /** Overlays read the latest recorded keyframe, never interpolated positions. */
  const recorded = useMemo(() => framePositions(timeline, keyframe.index), [timeline, keyframe.index]);
  const anyOverlay = toggles.shape || toggles.lines || toggles.numbers;
  const recordedFrame = timeline.frames[keyframe.index];
  const holderTeam = recordedFrame?.holderId ? players.find((p) => p.id === recordedFrame.holderId)?.teamId ?? null : null;
  const geometry = useMemo(
    () => (anyOverlay && recordedFrame ? overlayGeometry(recorded, onPitch, recordedFrame.ball, holderTeam) : null),
    [anyOverlay, recorded, onPitch, recordedFrame, holderTeam],
  );
  /** Clock times worth jumping to, by kind. */
  const jumpTimes = useMemo(() => {
    const of = (types: string[]) => timeline.cues.filter((c) => types.includes(c.event.type)).map((c) => c.at);
    return {
      goals: of(['GOAL']), shots: of(['SHOT']), turnovers: of(['INTERCEPTION', 'TURNOVER']), turning: allTurning.map((p) => p.at),
    } satisfies Record<JumpKind, number[]>;
  }, [timeline, allTurning]);
  const nextTarget = jumpTimes[jump].find((at) => at - LEAD > t + 0.25);
  const prevTarget = [...jumpTimes[jump]].reverse().find((at) => at - LEAD < t - 0.25);
  const markers = useMemo(
    () => [...jumpTimes.goals.map((at) => ({ at, goal: true })), ...allTurning.filter((p) => p.kind !== 'GOAL').map((p) => ({ at: p.at, goal: false }))],
    [jumpTimes, allTurning],
  );
  const pitchRef = useRef<HTMLDivElement>(null);
  /** From the analysis: rewind and bring the pitch into view. */
  const watch = (second: number) => {
    seek(second);
    setPlaying(true);
    pitchRef.current?.scrollIntoView({ behavior: prefersReducedMotion() ? 'auto' : 'smooth', block: 'start' });
  };

  return (
    <Stack gap="5">
      <Card gap="1" align="center" py={{ base: 4, md: 5 }}>
        <HStack gap={{ base: 4, md: 8 }} justify="center" w="full">
          <HStack gap="2" flex="1" justify="end">
            <Box w="3" h="3" rounded="full" bg="team.blue" />
            <Stack gap="0" align="end">
              <Text textStyle="title">{trn(TEAM_NAME.BLUE)}</Text>
              {play?.names?.blue && <Text textStyle="caption" color="ink.secondary">{play.names.blue}</Text>}
            </Stack>
          </HStack>
          <Text
            fontSize={{ base: '2.5rem', md: '3.25rem' }}
            fontWeight="700"
            lineHeight="1"
            letterSpacing="-0.03em"
            fontVariantNumeric="tabular-nums"
            aria-live="polite"
          >
            {trn(score.blue)} : {trn(score.red)}
          </Text>
          <HStack gap="2" flex="1">
            <Stack gap="0">
              <Text textStyle="title">{trn(TEAM_NAME.RED)}</Text>
              {play?.names?.red && <Text textStyle="caption" color="ink.secondary">{play.names.red}</Text>}
            </Stack>
            <Box w="3" h="3" rounded="full" bg="team.red" />
          </HStack>
        </HStack>
        <Text textStyle="caption" color="ink.secondary" fontVariantNumeric="tabular-nums">{trn("{0} · {1} · Round {2} of 10 ({3}′–{4}′){5}", [clock(t), phase, roundIndex + 1, round.fromSecond / 60, round.toSecond / 60, play && !fullTime ? trn(" · both sides’ orders for this round were sealed before it kicked off") : ''])}</Text>
      </Card>

      <Grid templateColumns={{ base: '1fr', lg: 'minmax(0, 2fr) minmax(0, 1fr)' }} gap="5" alignItems="start">
        <Stack gap="3" minW="0">
          <Box ref={pitchRef} rounded="card" overflow="hidden" position="relative" scrollMarginTop="4">
            <MatchPitch
              players={onPitch}
              numbers={numbers}
              sample={sample}
              flights={flights}
              t={t}
              energy={energy}
              overlays={geometry && recordedFrame ? { geometry, ball: recordedFrame.ball, toggles } : undefined}
            />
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
                <Text>{trn(stoppage)}</Text>
              </HStack>
            )}
          </Box>
          {debug && <DebugOverlay t={t} frame={frameIndexAt(timeline.times, t)} sample={sample} cue={cue} />}
          <Text textStyle="caption" color="ink.secondary" minH="5" lineClamp={2} aria-live="off">
            {trn(fresh && cue ? `${clock(cue.at)}  ${caption}` : caption)}
          </Text>
          {developer && <Text textStyle="caption" color="ink.secondary" fontSize="11px" data-testid="keyframe-badge">
            {trn(keyframesOnly
              ? trn("Keyframes only: the frame recorded at {0}", [clock(keyframe.at)])
              : keyframe.between
                ? trn("Between recorded keyframes ({0} s after one); movement is interpolated", [keyframe.since.toFixed(1)])
                : trn("Recorded keyframe at {0}", [clock(keyframe.at)]))}
            {trn(anyOverlay ? trn(" · overlays from the keyframe at {0}", [clock(keyframe.at)]) : '')}
          </Text>}

          {awaitingOrders && play && (
            <OrdersPanel
              key={replay.rounds.length}
              nextRound={replay.rounds.length}
              lastOrders={play.orders[play.orders.length - 1]}
              squad={play.squad}
              view={latestView(replay)}
              numbers={numbers}
              energy={energy}
              pending={play.pending}
              error={play.error}
              onLock={lockOrders}
              you={play.you}
              opponentName={play.names ? play.names[play.you === 'RED' ? 'blue' : 'red'] ?? undefined : undefined}
              score={score}
            />
          )}

          <Card gap="3">
            <HStack gap="3">
              <Button
                aria-label={running ? trn("Pause") : atEnd ? trn("Replay from kick-off") : trn("Play")}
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
                {trn(running ? trn("Pause") : atEnd ? trn("Replay") : trn("Play"))}
              </Button>
              <Box position="relative" flex="1" minW="0">
              <Box position="absolute" left="0" right="0" top="-1.5" h="1.5" pointerEvents="none" aria-hidden="true">
                {markers.filter((m) => m.at <= t).map((m, i) => (
                  <Box key={`${i}-${m.at}`} position="absolute" top="0" w={m.goal ? '1.5' : '1'} h={m.goal ? '1.5' : '1'} rounded="full"
                    bg={m.goal ? 'accent' : 'orange.500'} style={{ left: `calc(${(100 * m.at) / Math.max(1, end)}% - 3px)` }} />
                ))}
              </Box>
              <Range
                type="range"
                aria-label={trn("Match clock")}
                min={0}
                max={end}
                step={1}
                value={Math.floor(t)}
                onChange={(e) => seek(Number(e.currentTarget.value))}
                w="full"
                style={{ accentColor: 'var(--chakra-colors-accent)' }}
              />
              </Box>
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
                  aria-label={trn("Round {0}, from {1} minutes", [i + 1, r.summary.fromSecond / 60])}
                  fontVariantNumeric="tabular-nums"
                >
                  {trn(r.summary.fromSecond / 60)}′
                </Button>
              ))}
            </HStack>
            <HStack gap="2" wrap="wrap">
              <NativeSelect.Root size="xs" width="auto">
                <NativeSelect.Field aria-label={trn("Jump between")} value={jump} onChange={(e) => setJump(e.currentTarget.value as JumpKind)} rounded="full">
                  {JUMPS.map((j) => <option key={j.value} value={j.value}>{trn(j.label)}</option>)}
                </NativeSelect.Field>
                <NativeSelect.Indicator />
              </NativeSelect.Root>
              <Button size="xs" variant="outline" rounded="full" className="pressable" disabled={prevTarget === undefined}
                onClick={() => prevTarget !== undefined && seek(prevTarget - LEAD)}>{trn("← Previous")}</Button>
              <Button size="xs" variant="outline" rounded="full" className="pressable" disabled={nextTarget === undefined}
                onClick={() => nextTarget !== undefined && seek(nextTarget - LEAD)}>{trn("Next →")}</Button>
              <HStack gap="1" wrap="wrap" role="group" aria-label={trn("Tactical overlays")} ml={{ base: 0, md: 'auto' }}>
                {([['shape', trn("Team shape")], ['lines', trn("Lines")], ['numbers', trn("Numbers near ball")]] as [keyof OverlayToggles, string][]).map(([k, label]) => (
                  <Button key={k} size="xs" rounded="full" variant={toggles[k] ? 'subtle' : 'ghost'} aria-pressed={toggles[k]} className="pressable"
                    onClick={() => setToggles({ ...toggles, [k]: !toggles[k] })}>
                    {trn(label)}
                  </Button>
                ))}
                {developer && (
                  <Button size="xs" rounded="full" variant={keyframesOnly ? 'subtle' : 'ghost'} aria-pressed={keyframesOnly} className="pressable"
                    onClick={() => setKeyframesOnly(!keyframesOnly)}>{trn("Keyframes only")}</Button>
                )}
              </HStack>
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
                    {trn(complete ? trn("Skip to full time") : trn("Skip to end of round"))}
                  </Button>
                )}
                {developer && (
                  <Button
                    size="xs"
                    variant={debug ? 'subtle' : 'ghost'}
                    rounded="full"
                    className="pressable"
                    aria-pressed={debug}
                    onClick={() => setDebug(!debug)}
                  >{trn("Debug")}</Button>
                )}
                <Button size="xs" variant="ghost" rounded="full" className="pressable" onClick={onNewMatch}>{trn("New match")}</Button>
              </HStack>
            </HStack>
          </Card>
        </Stack>

        <Card minW="0">
          <Tabs.Root defaultValue="moments" variant="enclosed" size="sm">
            {/* Translated labels can be twice as long as English: the tabs wrap onto a second row instead of overlapping. */}
            <Tabs.List rounded="2xl" flexWrap="wrap" maxW="full">
              <Tabs.Trigger value="moments" rounded="full" px="3" whiteSpace="nowrap" flex="1 0 auto">{trn("Key moments")}</Tabs.Trigger>
              <Tabs.Trigger value="turning" rounded="full" px="3" whiteSpace="nowrap" flex="1 0 auto">{trn("Turning points")}</Tabs.Trigger>
              <Tabs.Trigger value="stats" rounded="full" px="3" whiteSpace="nowrap" flex="1 0 auto">{trn("Stats")}</Tabs.Trigger>
              <Tabs.Trigger value="players" rounded="full" px="3" whiteSpace="nowrap" flex="1 0 auto">{trn("Players")}</Tabs.Trigger>
            </Tabs.List>
            <Tabs.Content value="moments" maxH={{ base: '360px', lg: '560px' }} overflowY="auto" overscrollBehavior="contain">
              <MemoKeyMoments events={visibleKeyEvents} notes={visibleNotes} players={lookup} turningEventIds={turningEventIds} onSeek={seek} />
            </Tabs.Content>
            <Tabs.Content value="turning" maxH={{ base: '420px', lg: '560px' }} overflowY="auto" overscrollBehavior="contain">
              <MemoTurningPoints points={visibleTurning} sealed={!revealed} onSeek={seek} />
            </Tabs.Content>
            <Tabs.Content value="stats">
              <MemoStatsTable stats={stats} rounds={completed} />
            </Tabs.Content>
            <Tabs.Content value="players" maxH={{ base: '420px', lg: '560px' }} overflowY="auto" overscrollBehavior="contain">
              <MemoPlayersPanel players={onPitch} numbers={numbers} energy={energy} />
            </Tabs.Content>
          </Tabs.Root>
        </Card>
      </Grid>

      <Card>
        <Stack gap="1">
          <Text textStyle="title">{trn(revealed ? trn("Match analysis") : trn("Tactical reveal"))}</Text>
          <Text textStyle="caption" color="ink.secondary">
            {trn(revealed
              ? 'Recorded facts first; any interpretation is labelled “Possible reading”. Both managers’ orders are now revealed.'
              : trn("Both plans stay sealed until full time."))}
          </Text>
        </Stack>
        {revealed && reveal && (
          <MatchAnalysis
            replay={replay}
            reveal={reveal}
            players={players}
            lookup={lookup}
            numbers={numbers}
            energy={energy}
            notes={notes}
            cueTime={cueTime}
            onSeek={watch}
          />
        )}
        {revealed && reveal && (
          <MatchReport replay={replay} reveal={reveal} players={lookup}
            mode={reportMode ?? (play?.names ? `Two managers: ${play.names.blue ?? 'Blue'} (Blue) v ${play.names.red ?? 'Red'} (Red)`
              : play ? `Play vs a bot, you are ${play.you ?? 'BLUE'}` : 'Watch a match')} />
        )}
        {fullTime && !reveal && !revealError && (
          <Text textStyle="caption" color="ink.secondary">{trn("Opening the envelopes…")}</Text>
        )}
        {revealError && (
          <Text textStyle="caption" color="red.500" role="alert">
            {trn(revealError)}
          </Text>
        )}
      </Card>

      {developer && <Text textStyle="caption" color="ink.secondary" textAlign="center">{trn('Seed {0} · engine {1} · {2}. Movement comes from the engine’s broadcast track; every line is a recorded pass, carry or shot. Tokens are nudged apart only to stay readable.', [replay.seed, replay.engineVersion, replay.balanceVersion])}</Text>}
    </Stack>
  );
}
