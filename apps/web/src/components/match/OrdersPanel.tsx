'use client';

import type { UserMessage } from '@/i18n/core';

import { useT } from '@/i18n/provider';
import { Box, Button, HStack, SimpleGrid, Stack, Text, chakra } from '@chakra-ui/react';
import type { Archetype, PublicPlayer, RoundOrders, TeamId } from '@tactical-arena/contracts';
import { useState } from 'react';
import { TiringBadge } from '@/components/match/PlayersPanel';
import { PlanFields, planComplete, type Plan } from '@/components/match/SetupPanel';
import type { PlayerEnergy } from '@/lib/fatigue';
import { orderChanges } from '@/lib/insights';
import { TEAM_NAME, type PlayerLookup } from '@/lib/matchText';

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

/**
 * Between rounds: your orders for the next nine minutes. The other side (a bot, or another manager when
 * {@code opponentName} is given) decides at the same moment and never sees these.
 */
export function OrdersPanel({ nextRound, lastOrders, squad, opponents, players, numbers, energy, pending, error, onLock, you = 'BLUE',
  opponentName }: {
  /** Zero-based index of the round these orders are for. */
  nextRound: number;
  /** Your squad, for the shape preview. */
  squad: Archetype;
  lastOrders: RoundOrders;
  /** Red's players, with energy as recorded at the end of the last round. */
  opponents: PublicPlayer[];
  players: PublicPlayer[];
  numbers: Map<string, number>;
  energy: (id: string) => PlayerEnergy;
  pending: boolean;
  error: UserMessage | null;
  onLock: (orders: RoundOrders) => void;
  /** The side you manage. */
  you?: TeamId;
  /** The other manager's name in a two-manager match (D-091); absent against a bot. */
  opponentName?: string;
}) {
  const trn = useT();
  const [plan, setPlan] = useState<Plan>(lastOrders);
  const other: TeamId = you === 'BLUE' ? 'RED' : 'BLUE';
  const from = nextRound * 9;
  const halfTime = nextRound === 5;
  const lookup: PlayerLookup = new Map(players.map((p) => [p.id, { name: p.name, teamId: p.teamId, number: numbers.get(p.id) ?? 0 }]));
  const next = { formation: plan.formation ?? lastOrders.formation, tactics: plan.tactics, targeted: plan.targeted };
  const changes = orderChanges(lastOrders, next, lookup, trn);
  return (
    <Stack gap="4" p={{ base: 4, md: 5 }} bg="surface.card" rounded="card" borderWidth="2px" borderColor="accent">
      <Stack gap="1">
        <HStack gap="2">
          <Box w="2.5" h="2.5" rounded="full" bg={you === 'BLUE' ? 'team.blue' : 'team.red'} />
          <Text textStyle="title">{trn(halfTime ? trn("Half time: orders for the second half") : trn("Orders for {0}′–{1}′", [from, from + 9]))}</Text>
        </HStack>
        <Text textStyle="caption" color="ink.secondary">
          {opponentName
            ? trn("Round {0} of 10. {1} decides at the same time and never sees your orders.", [nextRound + 1, opponentName])
            : trn("Round {0} of 10. The bot decides at the same time from what it has seen so far and never sees your orders.", [nextRound + 1])}
        </Text>
      </Stack>
      <Stack gap="2" p="3" rounded="xl" bg="blackAlpha.50" _dark={{ bg: 'whiteAlpha.50' }}>
        <Text textStyle="caption" fontWeight="600">{trn("Fatigue check after {0}′", [from])}</Text>
        <SimpleGrid columns={{ base: 1, sm: 2 }} gap="3">
          <FatigueCheck team={you} you={you} players={players} numbers={numbers} energy={energy} />
          <FatigueCheck team={other} you={you} players={players} numbers={numbers} energy={energy} />
        </SimpleGrid>
      </Stack>
      <Fieldset disabled={pending} border="0" p="0" m="0" minW="0">
        <PlanFields plan={plan} opponents={opponents} onChange={setPlan} preview={{ squad, formation: next.formation }} />
      </Fieldset>
      <Stack gap="1" p="3" rounded="xl" borderWidth="1px" borderColor="hairline" aria-live="polite">
        <Text textStyle="caption" fontWeight="600">{trn("Your orders for {0}′–{1}′", [from, from + 9])}</Text>
        {changes.length === 0 ? (
          <Text textStyle="caption" color="ink.secondary">{trn("Same as the last round.")}</Text>
        ) : (
          changes.map((c) => (
            <Text key={c.control} textStyle="caption">
              {trn(c.control)}: <Text as="span" color="ink.secondary">{trn(c.from)}</Text> → <Text as="span" fontWeight="700" color="accent">{trn(c.to)}</Text>
            </Text>
          ))
        )}
        <Text textStyle="caption" color="ink.secondary">
          {opponentName
            ? pending
              ? trn("Sealed. Waiting for {0} to seal their orders; both plans are revealed at full time.", [opponentName])
              : trn("Once sealed they cannot be changed for this round. {0} seals at the same time and never sees them.", [opponentName])
            : trn(pending
              ? 'Sealed. The bot is deciding at the same moment and never sees these orders; both are revealed at full time.'
              : trn("Once sealed they cannot be changed for this round. The bot decides at the same moment and never sees them."))}
        </Text>
      </Stack>
      <HStack justify="space-between" gap="3" wrap="wrap">
        {error ? (
          <Text textStyle="caption" color="red.500" role="alert">
            {trn(error)}
          </Text>
        ) : (
          <span />
        )}
        <Button
          rounded="full"
          px="6"
          bg="accent"
          color="white"
          className="pressable"
          disabled={!planComplete(plan)}
          loading={pending}
          loadingText={trn("Sealed · playing the round…")}
          onClick={() => onLock(next)}
        >{trn("Seal orders and play")}</Button>
      </HStack>
    </Stack>
  );
}
