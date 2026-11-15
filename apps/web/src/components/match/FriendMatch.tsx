'use client';

import { Box, Button, Field, HStack, Input, SegmentGroup, SimpleGrid, Stack, Text } from '@chakra-ui/react';
import type {
  Archetype, FormationLabel, MatchReplay, PublicMatchView, RoomSeat, RoomView, RoundOrders, TeamId, TeamTactics,
} from '@tactical-arena/contracts';
import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import type { UserMessage } from '@/i18n/core';
import { useT } from '@/i18n/provider';
import { FormationSelector } from '@/components/match/FormationSelector';
import { MatchViewer } from '@/components/match/MatchViewer';
import { OrdersPanel } from '@/components/match/OrdersPanel';
import { ModeSwitch, Select, type MatchMode } from '@/components/match/SetupPanel';
import { shirtNumbers } from '@/components/pitch/Pitch';
import {
  browserLocale, createRoom, errorMessage, getRoom, joinRoom, lanAddresses, parsePublicMatchView, roomReveal, sealRoomOrders,
} from '@/lib/api';
import type { PlayerEnergy } from '@/lib/fatigue';
import { store, useInviteCode, useOnPrivateNetwork, useStored } from '@/lib/browserState';
import { pool } from '@/lib/lineup';
import { benchOf } from '@/lib/roster';
import { SQUADS, TEAM_NAME } from '@/lib/matchText';
import { fluidSegments } from '@/components/ui/fluidSegments';
import { useSlow } from '@/lib/useSlow';

const SEAT_KEY = 'ta-room-seat';
const NAME_KEY = 'ta-manager-name';
/** How often to ask the server while waiting for the other manager. */
export const POLL_MS = 1500;
const DEFAULT_TACTICS: TeamTactics = {
  buildUp: 'MIXED', defensivePosture: 'MID', attackFocus: 'BALANCED', defensiveWidth: 'BALANCED', afterRegain: 'SECURE',
};

/** Merges a polled view (rounds from {@code from} on) into what the page already holds. */
export function mergeRoom(prev: RoomView | null, next: RoomView, from: number): RoomView {
  const kept = prev ? prev.rounds.slice(0, from) : [];
  return { ...next, rounds: [...kept, ...next.rounds] };
}

/** True while this page is waiting on the other manager: to join, or to seal orders you have already sealed. */
export function waitingOnOpponent(room: RoomView | null): boolean {
  if (!room) return true;
  if (room.phase === 'WAITING_FOR_OPPONENT') return true;
  return room.phase === 'ORDERS' && room.sealed[room.you === 'BLUE' ? 'blue' : 'red'];
}

/**
 * The seat to resume from an earlier visit: the stored one, unless this page was opened from an invite link to a
 * different room, which then gets its join form instead of dropping the manager back into the old room.
 */
export function resumableSeat(stored: string | null, inviteCode: string): RoomSeat | null {
  try {
    const seat = stored ? (JSON.parse(stored) as RoomSeat) : null;
    return seat && (!inviteCode || seat.code === inviteCode) ? seat : null;
  } catch {
    return null;
  }
}

/** The invite link: this page's address, or the host computer's network address when the page was opened as localhost. */
export function inviteLink(origin: string, code: string, addresses: string[]): string {
  const url = new URL(origin);
  if ((url.hostname === 'localhost' || url.hostname === '127.0.0.1') && addresses.length) url.hostname = addresses[0];
  url.pathname = '/match';
  url.search = `?room=${code}`;
  return url.toString();
}

/** Mounted with a key of its initial values, so they are read once from the props rather than synced in effects. */
function Lobby({ mode, onModeChange, initialCode, initialName, onSeat }: {
  mode: MatchMode;
  onModeChange: (mode: MatchMode) => void;
  initialCode: string;
  initialName: string;
  onSeat: (seat: RoomSeat) => void;
}) {
  const trn = useT();
  const [role, setRole] = useState<'create' | 'join'>(initialCode ? 'join' : 'create');
  const [name, setName] = useState(initialName);
  const [code, setCode] = useState(initialCode);
  const [squad, setSquad] = useState<Archetype>('BALANCED');
  const [formation, setFormation] = useState<FormationLabel>('4-3-3');
  const [lineup, setLineup] = useState<string[] | undefined>(undefined);
  const [fixture, setFixture] = useState<PublicMatchView | null>(null);
  const [pending, setPending] = useState(false);
  const slow = useSlow(pending);
  const [error, setError] = useState<UserMessage | null>(null);
  const team: TeamId = role === 'create' ? 'BLUE' : 'RED';
  const slots = fixture ? pool(fixture.players, team) : [];

  useEffect(() => {
    let cancelled = false;
    const side = team === 'BLUE' ? 'blue' : 'red';
    const params = new URLSearchParams({ blueSquad: 'BALANCED', redSquad: 'BALANCED', blueFormation: '4-3-3', redFormation: '4-3-3' });
    params.set(`${side}Squad`, squad);
    params.set(`${side}Formation`, formation);
    fetch(`/api/fixtures/demo?${params}`, { headers: { 'Accept-Language': browserLocale() } })
      .then(async (res) => {
        if (!res.ok) throw new Error(`API responded ${res.status}`);
        if (!cancelled) setFixture(parsePublicMatchView(await res.json()));
      })
      .catch(() => !cancelled && setError('The match API is not reachable. Start it with `npm run api`.'));
    return () => {
      cancelled = true;
    };
  }, [squad, formation, team]);

  async function go() {
    setPending(true);
    setError(null);
    store(NAME_KEY, name.trim());
    try {
      const side = { name: name.trim(), squad, formation, lineup };
      onSeat(role === 'create' ? await createRoom(side) : await joinRoom(code, side));
    } catch (e) {
      setError(errorMessage(e, role === 'create' ? 'The room could not be created' : 'The room could not be joined'));
    } finally {
      setPending(false);
    }
  }

  const ready = name.trim().length > 0 && name.trim().length <= 24 && (role === 'create' || code.trim().length === 6);
  return (
    <Stack gap="5">
      <ModeSwitch mode={mode} onModeChange={onModeChange} />
      <Stack gap="4" p={{ base: 4, md: 5 }} bg="surface.card" rounded="card" borderWidth="1px" borderColor="hairline" maxW="2xl">
        <SegmentGroup.Root size="sm" alignSelf="start" value={role} {...fluidSegments('sm')} onValueChange={(e) => {
          setRole(e.value === 'join' ? 'join' : 'create');
          setLineup(undefined);
        }}>
          <SegmentGroup.Indicator />
          <SegmentGroup.Items items={[{ value: 'create', label: trn('Open a room') }, { value: 'join', label: trn('Join a room') }]} />
        </SegmentGroup.Root>
        <Text textStyle="caption" color="ink.secondary">
          {role === 'create'
            ? trn('You manage Blue. You get a code and a link to send to the other manager.')
            : trn('You manage Red. Enter the code the other manager sent you.')}
        </Text>
        <SimpleGrid columns={{ base: 1, sm: 2 }} gap="3">
          <Field.Root>
            <Field.Label textStyle="caption" color="ink.secondary">{trn('Your name')}</Field.Label>
            <Input size="sm" rounded="lg" value={name} maxLength={24} onChange={(e) => setName(e.currentTarget.value)} />
          </Field.Root>
          {role === 'join' && (
            <Field.Root>
              <Field.Label textStyle="caption" color="ink.secondary">{trn('Room code')}</Field.Label>
              <Input size="sm" rounded="lg" value={code} maxLength={6} fontFamily="mono" textTransform="uppercase" letterSpacing="0.2em"
                onChange={(e) => setCode(e.currentTarget.value.toUpperCase())} />
            </Field.Root>
          )}
          <Select label={trn('Squad')} value={squad} options={SQUADS} onChange={(value) => {
            setSquad(value);
            setLineup(undefined);
          }} />
        </SimpleGrid>
        <FormationSelector team={team} formation={formation} slots={slots} lineup={lineup} collapsibleLineup
          bench={fixture ? benchOf(fixture, team).filter((p) => !lineup?.includes(p.id)).concat(lineup ? slots.filter((p) => !lineup.includes(p.id)) : []) : []}
          players={fixture ? benchOf(fixture, team) : []}
          onFormation={(f) => {
            setFormation(f);
            setLineup(undefined);
          }}
          onLineup={setLineup} />
        <HStack justify="space-between" gap="3" wrap="wrap">
          {error ? <Text textStyle="caption" color="red.500" role="alert">{trn(error)}</Text> : <span />}
          <Button rounded="full" px="6" bg="accent" color="white" className="pressable" disabled={!ready} loading={pending}
            loadingText={slow ? trn("Waking the server up…") : undefined} onClick={go}>
            {role === 'create' ? trn('Open the room') : trn('Join the room')}
          </Button>
        </HStack>
        <Text textStyle="caption" color="ink.secondary" role="status" aria-live="polite" hidden={!slow}>
          {slow ? trn("The server sleeps when idle, so this can take up to a minute.") : ''}
        </Text>
      </Stack>
    </Stack>
  );
}

function WaitingRoom({ room, onLeave }: { room: RoomView; onLeave: () => void }) {
  const trn = useT();
  const [addresses, setAddresses] = useState<string[]>([]);
  const [copied, setCopied] = useState(false);
  // On the hosted site the invite link is simply this page's address; the same-network hints are for a LAN game only.
  const local = useOnPrivateNetwork() === true;
  useEffect(() => {
    if (local) lanAddresses().then(setAddresses).catch(() => setAddresses([]));
  }, [local]);
  const link = typeof window === 'undefined' ? '' : inviteLink(window.location.origin, room.code, addresses);
  async function copy() {
    try {
      await navigator.clipboard.writeText(link);
      setCopied(true);
    } catch {
      setCopied(false);
    }
  }
  return (
    <Stack gap="4" p={{ base: 4, md: 6 }} bg="surface.card" rounded="card" borderWidth="1px" borderColor="hairline" maxW="2xl" align="start">
      <Text textStyle="caption" color="ink.secondary">{trn('Room code')}</Text>
      <Text fontFamily="mono" fontSize={{ base: '2.5rem', md: '3.25rem' }} fontWeight="700" letterSpacing="0.15em" lineHeight="1" aria-live="polite">
        {room.code}
      </Text>
      <Text>{local
        ? trn('Send this link to the other manager. Their device must be on the same network as this computer.')
        : trn('Send this link to the other manager.')}</Text>
      <HStack gap="2" w="full" wrap="wrap">
        <Text as="code" fontFamily="mono" textStyle="caption" px="3" py="2" rounded="lg" bg="blackAlpha.50" _dark={{ bg: 'whiteAlpha.100' }}
          flex="1" minW="0" wordBreak="break-all" userSelect="all">
          {link}
        </Text>
        <Button size="sm" rounded="full" variant="outline" className="pressable" onClick={copy}>
          {copied ? trn('Copied') : trn('Copy link')}
        </Button>
      </HStack>
      {local && addresses.length > 1 && (
        <Text textStyle="caption" color="ink.secondary">
          {trn('If the link does not open on their device, try this computer’s other addresses: {0}', [addresses.slice(1).join(', ')])}
        </Text>
      )}
      <HStack gap="2" color="ink.secondary">
        <Box w="2" h="2" rounded="full" bg="team.red" />
        <Text textStyle="caption">{trn('Waiting for the other manager to join…')}</Text>
      </HStack>
      <Button size="xs" variant="ghost" rounded="full" className="pressable" onClick={onLeave}>{trn('Leave the room')}</Button>
    </Stack>
  );
}

/**
 * Two managers, one match (D-091). Either opens a room (Blue) or joins one by code (Red). The server holds both sides'
 * orders, plays each round once both have sealed theirs, and reveals both plans only at full time. While waiting on the
 * other manager this page polls the room every {@link POLL_MS}, fetching only rounds it does not hold yet.
 */
export function FriendMatch({ mode, onModeChange }: { mode: MatchMode; onModeChange: (mode: MatchMode) => void }) {
  const trn = useT();
  const inviteCode = useInviteCode() ?? '';
  const storedName = useStored(NAME_KEY) ?? '';
  const storedSeat = useStored(SEAT_KEY);
  /** undefined: use the seat stored by an earlier visit, if any. */
  const [chosenSeat, setChosenSeat] = useState<RoomSeat | null | undefined>(undefined);
  const seat = useMemo(
    () => (chosenSeat !== undefined ? chosenSeat : resumableSeat(storedSeat, inviteCode)),
    [chosenSeat, storedSeat, inviteCode],
  );
  const [room, setRoom] = useState<RoomView | null>(null);
  /** End of the last round already played when this page first loaded the room: a reload resumes there. */
  const [resumeAt, setResumeAt] = useState(0);
  const [sending, setSending] = useState(false);
  const [error, setError] = useState<UserMessage | null>(null);
  const roundWaiter = useRef<{ rounds: number; resolve: (arrived: boolean) => void } | null>(null);

  const leave = useCallback(() => {
    roundWaiter.current?.resolve(false);
    roundWaiter.current = null;
    store(SEAT_KEY, null);
    setChosenSeat(null);
    setRoom(null);
    setError(null);
  }, []);

  const apply = useCallback((next: RoomView, from: number) => {
    setRoom((prev) => {
      const merged = mergeRoom(prev, next, from);
      const waiter = roundWaiter.current;
      if (waiter && merged.rounds.length > waiter.rounds) {
        roundWaiter.current = null;
        waiter.resolve(true);
      }
      return merged;
    });
  }, []);

  // First load, then poll only while waiting on the other manager. The effect restarts only when that changes or a
  // round arrives, not on every poll response.
  const held = room?.rounds.length ?? 0;
  const waiting = waitingOnOpponent(room);
  const loaded = room !== null;
  useEffect(() => {
    if (!seat || !waiting) return;
    let cancelled = false;
    const tick = () => getRoom(seat, held)
      .then((v) => {
        if (cancelled) return;
        const last = v.rounds.at(-1);
        if (!loaded && last) setResumeAt(last.summary.toSecond);
        apply(v, held);
      })
      .catch((e: unknown) => {
        if (cancelled) return;
        setError(errorMessage(e, 'The room could not be reached'));
        // A stored seat for a room the server no longer has (it restarted, or the room expired): back to the lobby.
        if (!loaded) leave();
      });
    tick();
    const timer = window.setInterval(tick, POLL_MS);
    return () => {
      cancelled = true;
      window.clearInterval(timer);
    };
  }, [seat, waiting, held, loaded, apply, leave]);

  /** Seals orders; resolves true once the round has been played (after the other manager seals too). */
  const seal = useCallback(async (orders: RoundOrders): Promise<boolean> => {
    if (!seat || !room) return false;
    setSending(true);
    setError(null);
    try {
      const before = room.rounds.length;
      const arrived = new Promise<boolean>((resolve) => {
        roundWaiter.current = { rounds: before, resolve };
      });
      apply(await sealRoomOrders(seat, orders), 0);
      return await arrived;
    } catch (e) {
      roundWaiter.current = null;
      setError(errorMessage(e, 'The orders could not be sealed'));
      return false;
    } finally {
      setSending(false);
    }
  }, [seat, room, apply]);

  const reveal = useCallback(() => roomReveal(seat!), [seat]);
  const replay: MatchReplay | null = useMemo(() => (room?.kickoff && room.rounds.length
    ? { engineVersion: room.engineVersion, balanceVersion: room.balanceVersion ?? '', seed: room.seed, kickoff: room.kickoff, rounds: room.rounds }
    : null), [room]);

  if (!seat) {
    return <Lobby key={`${inviteCode}|${storedName}`} mode={mode} onModeChange={onModeChange} initialCode={inviteCode} initialName={storedName}
      onSeat={(s) => {
        store(SEAT_KEY, JSON.stringify(s));
        setChosenSeat(s);
      }} />;
  }
  if (!room) return <Text textStyle="caption" color="ink.secondary">{trn('Connecting to room {0}…', [seat.code])}</Text>;
  if (room.phase === 'WAITING_FOR_OPPONENT') return <WaitingRoom room={room} onLeave={leave} />;

  const you = room.you;
  const youKey = you === 'BLUE' ? 'blue' : 'red';
  const otherKey = you === 'BLUE' ? 'red' : 'blue';
  const players = room.kickoff!.players;
  const opponentName = room.names[otherKey] ?? trn(TEAM_NAME[you === 'BLUE' ? 'RED' : 'BLUE']);
  const pending = sending || room.sealed[youKey];

  if (!replay) {
    const numbers = shirtNumbers(players);
    const full = (id: string): PlayerEnergy => ({ energy: players.find((p) => p.id === id)?.energy ?? 10000, percent: 100, tiringSince: null, asOf: 0 });
    return (
      <Stack gap="4">
        <HStack gap="2" wrap="wrap">
          <Text textStyle="caption" color="ink.secondary">{trn('Room {0}: {1} (Blue) v {2} (Red)', [room.code, room.names.blue ?? '', room.names.red ?? ''])}</Text>
          <Button size="xs" variant="ghost" rounded="full" className="pressable" onClick={leave}>{trn('Leave the room')}</Button>
        </HStack>
        <OrdersPanel nextRound={0} squad={room.squads[youKey] ?? 'BALANCED'}
          lastOrders={{ formation: room.formations[youKey] ?? '4-3-3', tactics: DEFAULT_TACTICS, targeted: { kind: 'NONE', playerId: null } }}
          view={room.kickoff!} numbers={numbers} energy={full} pending={pending} error={error}
          onLock={(orders) => void seal(orders)} you={you} opponentName={opponentName} />
      </Stack>
    );
  }

  return (
    <MatchViewer
      key={room.code}
      replay={replay}
      reveal={reveal}
      play={{
        orders: room.yourOrders.slice(0, Math.max(1, room.rounds.length)),
        squad: room.squads[youKey] ?? 'BALANCED',
        pending,
        error,
        submit: seal,
        you,
        names: room.names,
      }}
      onNewMatch={leave}
      startAt={resumeAt}
    />
  );
}
