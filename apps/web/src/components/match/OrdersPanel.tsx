'use client';

import type { UserMessage } from '@/i18n/core';

import { useT } from '@/i18n/provider';
import { Box, Button, HStack, SimpleGrid, Stack, Text, chakra } from '@chakra-ui/react';
import type { Archetype, FormationLabel, PerTeam, PublicMatchView, PublicPlayer, RoundOrders, Substitution, TeamId } from '@tactical-arena/contracts';
import { useState } from 'react';
import { FormationSelector } from '@/components/match/FormationSelector';
import { TiringBadge } from '@/components/match/PlayersPanel';
import { PlanFields, planComplete, type Plan } from '@/components/match/SetupPanel';
import type { PlayerEnergy } from '@/lib/fatigue';
import { orderChanges } from '@/lib/insights';
import { TEAM_NAME, type PlayerLookup } from '@/lib/matchText';
import { FORMATION_NAME, substitutionBlock, SUBSTITUTIONS } from '@/lib/formations';
import { pool, remapToFormation, roleChanges } from '@/lib/lineup';
import { benchOf } from '@/lib/roster';
import { loadFormationSlots, useFormationSlots } from '@/lib/useFormationSlots';
import { useSlow } from '@/lib/useSlow';

/** Disabled while the round is being played, so sealed orders cannot be edited. */
const Fieldset = chakra('fieldset');

/** Lowest-energy players of one side at the end of the round, tiring ones first. */
function FatigueCheck({ team, you, players, numbers, energy }: {
  team: TeamId;
  you: TeamId;
  players: PublicPlayer[];
  numbers: Map<string, number>;
  energy: (id: string) => PlayerEnergy;
}) {
  const trn = useT();
  const outfield = players.filter((p) => p.teamId === team && p.position !== 'GK');
  const lowest = [...outfield].sort((a, b) => energy(a.id).energy - energy(b.id).energy).slice(0, 3);
  const tiring = outfield.filter((p) => energy(p.id).tiringSince !== null).length;
  return (
    <Stack gap="1" minW="0">
      <HStack gap="2">
        <Box w="2" h="2" rounded="full" bg={team === 'BLUE' ? 'team.blue' : 'team.red'} />
        <Text textStyle="caption" fontWeight="600">
          {team === you ? trn("Your side") : trn(TEAM_NAME[team])}
        </Text>
        <Text textStyle="caption" color={tiring ? 'orange.600' : 'ink.secondary'} _dark={tiring ? { color: 'orange.300' } : undefined}>
          {trn(tiring ? trn("{0} tiring", [tiring]) : trn("no one tiring"))}
        </Text>
      </HStack>
      {lowest.map((p) => {
        const e = energy(p.id);
        return (
          <HStack key={p.id} gap="1.5" textStyle="caption" minW="0">
            <Text color="ink.secondary" fontFamily="mono" minW="6" textAlign="right">
              {trn(numbers.get(p.id) ?? '')}
            </Text>
            <Text truncate>{p.name}</Text>
            <Text color="ink.secondary" flexShrink="0">
              {trn(p.position)}
            </Text>
            <Text fontVariantNumeric="tabular-nums" flexShrink="0">
              {trn(e.percent)}%
            </Text>
            {e.tiringSince !== null && <TiringBadge />}
          </HStack>
        );
      })}
    </Stack>
  );
}

/** Only the players who are actually tiring, your side first; one line when no one is. */
function TiringSummary({ you, players, numbers, energy, from }: {
  you: TeamId;
  players: PublicPlayer[];
  numbers: Map<string, number>;
  energy: (id: string) => PlayerEnergy;
  from: number;
}) {
  const trn = useT();
  const tiring = players
    .filter((p) => p.position !== 'GK' && energy(p.id).tiringSince !== null)
    .sort((a, b) => Number(a.teamId !== you) - Number(b.teamId !== you) || energy(a.id).energy - energy(b.id).energy);
  if (tiring.length === 0) {
    return <Text textStyle="caption" color="ink.secondary">{trn("Fatigue check after {0}′: no one is tiring yet.", [from])}</Text>;
  }
  return (
    <Stack gap="1">
      <Text textStyle="caption" fontWeight="600">{trn("Fatigue check after {0}′", [from])}</Text>
      {tiring.map((p) => (
        <HStack key={p.id} gap="1.5" textStyle="caption" minW="0">
          <Box w="2" h="2" rounded="full" flexShrink="0" bg={p.teamId === 'BLUE' ? 'team.blue' : 'team.red'} />
          <Text color="ink.secondary" fontFamily="mono" minW="6" textAlign="right">{trn(numbers.get(p.id) ?? '')}</Text>
          <Text truncate>{p.name}</Text>
          <Text color="ink.secondary" flexShrink="0">{trn(p.position)}</Text>
          <Text fontVariantNumeric="tabular-nums" flexShrink="0">{trn(energy(p.id).percent)}%</Text>
          <TiringBadge />
        </HStack>
      ))}
    </Stack>
  );
}

/**
 * Between rounds: your orders for the next nine minutes. The other side (a bot, or another manager when
 * {@code opponentName} is given) decides at the same moment and never sees these.
 */
export function OrdersPanel({ nextRound, lastOrders, squad, view, numbers, energy, pending, error, onLock, you = 'BLUE',
  opponentName, score }: {
  /** Zero-based index of the round these orders are for. */
  nextRound: number;
  /** Your squad, for the shape preview. */
  squad: Archetype;
  lastOrders: RoundOrders;
  /** The match as the last round ended (or at kick-off): who is on the pitch, in which slot, and both benches. */
  view: PublicMatchView;
  numbers: Map<string, number>;
  energy: (id: string) => PlayerEnergy;
  pending: boolean;
  error: UserMessage | null;
  onLock: (orders: RoundOrders) => void;
  /** The side you manage. */
  you?: TeamId;
  /** The other manager's name in a two-manager match (D-091); absent against a bot. */
  opponentName?: string;
  /** The score as the last round ended. */
  score?: PerTeam<number>;
}) {
  const trn = useT();
  const [plan, setPlan] = useState<Plan>({ formation: lastOrders.formation, tactics: lastOrders.tactics, targeted: lastOrders.targeted });
  const slow = useSlow(pending);
  /** Between rounds the panel opens on a summary; before kick-off there is no last round to keep, so the form opens. */
  const [editing, setEditing] = useState(nextRound === 0);
  /** Exactly what the untouched form would seal: the last round's formation, orders and target, no substitutions or moves. */
  const kept: RoundOrders = { formation: lastOrders.formation, tactics: lastOrders.tactics, targeted: lastOrders.targeted };
  const other: TeamId = you === 'BLUE' ? 'RED' : 'BLUE';
  const from = nextRound * 9;
  const halfTime = nextRound === 5;
  const players = view.players;
  const mine = pool(players, you, trn);
  const bench = benchOf(view, you);
  const opponents = pool(players, other, trn).map((p) => ({ ...p, energy: energy(p.id).energy }));
  const benchState = (you === 'BLUE' ? view.benches?.blue : view.benches?.red) ?? { players: [], used: 0, windows: 0 };
  const [subs, setSubs] = useState<Substitution[]>([]);
  const [lineup, setLineup] = useState<string[]>(() => mine.map((p) => p.id));
  const formation = plan.formation ?? lastOrders.formation;
  const slots = useFormationSlots(squad, formation, you);
  /** The last change of formation: how many players it re-arranged, and the lineup by slot number to go back to. */
  const [rearranged, setRearranged] = useState<{ formation: FormationLabel; changed: number; bySlotNumber: string[] } | null>(null);
  const changeFormation = (next: FormationLabel) => {
    const from = formation;
    const before = lineup;
    setPlan((p) => ({ ...p, formation: next }));
    setRearranged(null);
    if (next === from) return;
    Promise.all([loadFormationSlots(squad, from, you), loadFormationSlots(squad, next, you)])
      .then(([oldSlots, newSlots]) => {
        const remapped = remapToFormation(before, oldSlots, newSlots);
        setLineup(remapped);
        setRearranged({ formation: next, changed: roleChanges(before, oldSlots, remapped, newSlots), bySlotNumber: before });
      })
      .catch(() => undefined);
  };
  const lookup: PlayerLookup = new Map([...players, ...bench].map((p) => [p.id, { name: p.name, teamId: p.teamId, number: numbers.get(p.id) ?? 0 }]));
  /** Where everyone would stand with the substitutions but no moves: each substitute in the slot of the man he replaces. */
  const baseline = mine.map((p) => subs.find((s) => s.outId === p.id)?.inId ?? p.id);
  const moved = lineup.some((id, k) => id !== baseline[k]);
  const next: RoundOrders = {
    formation, tactics: plan.tactics, targeted: plan.targeted,
    ...(subs.length ? { substitutions: subs } : {}),
    ...(moved ? { lineup } : {}),
  };
  // Substitutions are listed on their own, with Undo.
  const changes = orderChanges(lastOrders, { ...next, substitutions: undefined }, lookup, trn);
  const block = nextRound === 0 ? substitutionBlock(0, 0, 0)
    : benchState.used + subs.length >= SUBSTITUTIONS.max ? substitutionBlock(nextRound, SUBSTITUTIONS.max, 0)
      : subs.length === 0 ? substitutionBlock(nextRound, benchState.used, benchState.windows) : null;
  const name = (id: string) => lookup.get(id)?.name ?? id;
  const substitute = (slot: number, inId: string) => {
    const out = lineup[slot];
    const planned = subs.find((s) => s.inId === out);
    setSubs(planned ? subs.map((s) => (s === planned ? { ...s, inId } : s)) : [...subs, { outId: out, inId }]);
    setLineup(lineup.map((id, k) => (k === slot ? inId : id)));
  };
  const undo = (sub: Substitution) => {
    setSubs(subs.filter((s) => s !== sub));
    setLineup(lineup.map((id) => (id === sub.inId ? sub.outId : id)));
  };
  const energyPercent = (id: string) => energy(id).percent;
  const changedParts = [
    ...changes.map((c) => `${trn(c.control)} ${trn(c.from)} → ${trn(c.to)}`),
    ...subs.map((s) => trn("Substitution: {0} off, {1} on", [name(s.outId), name(s.inId)])),
    ...(moved ? lineup.flatMap((id, k) => (id !== baseline[k] && slots[k] ? [trn("Moved: {0} to {1}", [name(id), trn(slots[k].position)])] : [])) : []),
  ];
  const sealNote = opponentName
    ? pending
      ? trn("Sealed. Waiting for {0} to seal their orders; both plans are revealed at full time.", [opponentName])
      : trn("Once sealed they cannot be changed for this round. {0} seals at the same time and never sees them.", [opponentName])
    : trn(pending
      ? 'Sealed. The bot is deciding at the same moment and never sees these orders; both are revealed at full time.'
      : trn("Once sealed they cannot be changed for this round. The bot decides at the same moment and never sees them."));
  const errorLine = (
    <>
      {error && (
        <Text textStyle="caption" color="red.500" role="alert">
          {trn(error)}
        </Text>
      )}
      <Text textStyle="caption" color="ink.secondary" role="status" aria-live="polite" hidden={!slow}>
        {slow ? trn("The server sleeps when idle, so this can take up to a minute.") : ''}
      </Text>
    </>
  );
  const sealingText = slow ? trn("Waking the server up…") : trn("Sealed · playing the round…");
  return (
    <Stack gap="4" p={{ base: 4, md: 5 }} bg="surface.card" rounded="card" borderWidth="2px" borderColor="accent">
      <Stack gap="1">
        <HStack gap="2">
          <Box w="2.5" h="2.5" rounded="full" bg={you === 'BLUE' ? 'team.blue' : 'team.red'} />
          <Text textStyle="title">{trn(halfTime ? trn("Half time: orders for the second half") : trn("Orders for {0}′–{1}′", [from, from + 9]))}</Text>
        </HStack>
        {score && (
          <HStack gap="2" textStyle="caption" fontWeight="600" fontVariantNumeric="tabular-nums">
            <Text>{trn(TEAM_NAME.BLUE)}</Text>
            <Text>{trn(score.blue)} : {trn(score.red)}</Text>
            <Text>{trn(TEAM_NAME.RED)}</Text>
          </HStack>
        )}
        <Text textStyle="caption" color="ink.secondary">
          {opponentName
            ? trn("Round {0} of 10. {1} decides at the same time and never sees your orders.", [nextRound + 1, opponentName])
            : trn("Round {0} of 10. The bot decides at the same time from what it has seen so far and never sees your orders.", [nextRound + 1])}
        </Text>
      </Stack>

      {!editing ? (
        <>
          {nextRound > 0 && <TiringSummary you={you} players={players} numbers={numbers} energy={energy} from={from} />}
          <Stack direction={{ base: 'column', sm: 'row' }} gap="2" align={{ base: 'stretch', sm: 'center' }}>
            <Button
              rounded="full"
              px="6"
              bg="accent"
              color="white"
              className="pressable"
              disabled={!planComplete(plan)}
              loading={pending}
              loadingText={sealingText}
              onClick={() => onLock(kept)}
            >{trn("Keep plan and play")}</Button>
            <Button rounded="full" px="6" variant="outline" className="pressable" disabled={pending} onClick={() => setEditing(true)}>
              {trn("Change orders")}
            </Button>
          </Stack>
          {errorLine}
          <Text textStyle="caption" color="ink.secondary">{sealNote}</Text>
        </>
      ) : (
        <>
          {nextRound > 0 && (
            // Nobody has run yet before kick-off, so there is nothing to check.
            <Stack gap="2" p="3" rounded="xl" bg="blackAlpha.50" _dark={{ bg: 'whiteAlpha.50' }}>
              <Text textStyle="caption" fontWeight="600">{trn("Fatigue check after {0}′", [from])}</Text>
              <SimpleGrid columns={{ base: 1, sm: 2 }} gap="3">
                <FatigueCheck team={you} you={you} players={players} numbers={numbers} energy={energy} />
                <FatigueCheck team={other} you={you} players={players} numbers={numbers} energy={energy} />
              </SimpleGrid>
            </Stack>
          )}
          <Fieldset disabled={pending} border="0" p="0" m="0" minW="0">
            <Stack gap="5">
              <Stack gap="2" p="3" rounded="xl" borderWidth="1px" borderColor="hairline">
                <HStack justify="space-between" gap="2" wrap="wrap">
                  <Text textStyle="caption" fontWeight="600">{trn("Lineup and substitutions")}</Text>
                  <Text textStyle="caption" color="ink.secondary">
                    {trn("Substitutions left: {0} of {1} · windows used: {2} of {3} (half-time is free)", [
                      SUBSTITUTIONS.max - benchState.used - subs.length, SUBSTITUTIONS.max, benchState.windows, SUBSTITUTIONS.windows])}
                  </Text>
                </HStack>
                <FormationSelector team={you} formation={formation} slots={slots} lineup={lineup} players={[...mine, ...bench]}
                  bench={bench.filter((p) => !subs.some((s) => s.inId === p.id))} energy={energyPercent} inMatch
                  substituteBlock={block} onLineup={(l) => l && setLineup(l)} onSubstitute={substitute}
                  onFormation={changeFormation} />
                {rearranged && rearranged.formation === formation && (
                  <HStack gap="2" p="2" rounded="lg" bg="accent/10" justify="space-between" wrap="wrap" role="status">
                    <Text textStyle="caption">
                      {trn("Players re-arranged for {0} so they keep their jobs where they can: {1} changed role.", [trn(FORMATION_NAME[formation] ?? formation), rearranged.changed])}
                    </Text>
                    <Button size="xs" variant="ghost" rounded="full" disabled={pending} onClick={() => {
                      setLineup(rearranged.bySlotNumber);
                      setRearranged(null);
                    }}>{trn("Keep slot numbers")}</Button>
                  </HStack>
                )}
              </Stack>
              <PlanFields plan={{ tactics: plan.tactics, targeted: plan.targeted }} opponents={opponents} atKickoff={nextRound === 0}
                onChange={(p) => setPlan({ ...plan, tactics: p.tactics, targeted: p.targeted })} preview={{ squad, formation }} />
            </Stack>
          </Fieldset>
          {subs.length > 0 && (
            <Stack gap="0.5">
              {subs.map((s) => (
                <HStack key={s.inId} gap="2" textStyle="caption" wrap="wrap">
                  <Text>{trn("Substitution: {0} off, {1} on", [name(s.outId), name(s.inId)])}</Text>
                  <Button size="2xs" variant="ghost" rounded="full" onClick={() => undo(s)} disabled={pending}>{trn("Undo")}</Button>
                </HStack>
              ))}
            </Stack>
          )}
          <Stack gap="1.5">
            <Stack direction={{ base: 'column', sm: 'row' }} gap="3" align={{ base: 'stretch', sm: 'center' }} justify="space-between">
              <Text textStyle="caption" minW="0" aria-live="polite" data-testid="order-changes"
                color={changedParts.length ? undefined : 'ink.secondary'}>
                {changedParts.length ? trn("Changed: {0}", [changedParts.join(', ')]) : trn("Same as the last round.")}
              </Text>
              <Button
                rounded="full"
                px="6"
                bg="accent"
                color="white"
                className="pressable"
                flexShrink="0"
                disabled={!planComplete(plan)}
                loading={pending}
                loadingText={sealingText}
                onClick={() => onLock(next)}
              >{trn("Seal orders and play")}</Button>
            </Stack>
            {errorLine}
            <Text textStyle="caption" color="ink.secondary">{sealNote}</Text>
          </Stack>
        </>
      )}
    </Stack>
  );
}
