import { Box, HStack, Stack, Table, Text } from '@chakra-ui/react';
import type { RoundPlan, TacticalReveal, TeamId } from '@tactical-arena/contracts';
import { BUILD_UP, FOCUS, POSTURE, REGAIN, TARGETED, TEAM_NAME, WIDTH, type PlayerLookup } from '@/lib/matchText';

const COLUMNS: { label: string; value: (p: RoundPlan, players: PlayerLookup) => string }[] = [
  { label: 'Formation', value: (p) => p.formation },
  { label: 'Build-up', value: (p) => BUILD_UP[p.tactics.buildUp] },
  { label: 'Without ball', value: (p) => POSTURE[p.tactics.defensivePosture] },
  { label: 'Attack', value: (p) => FOCUS[p.tactics.attackFocus] },
  { label: 'Width', value: (p) => WIDTH[p.tactics.defensiveWidth] },
  { label: 'After regain', value: (p) => REGAIN[p.tactics.afterRegain] },
  {
    label: 'Targeted',
    value: (p, players) => {
      if (p.targeted.kind === 'NONE') return '—';
      const target = p.targeted.playerId ? players.get(p.targeted.playerId) : undefined;
      return `${TARGETED[p.targeted.kind]}${target ? `: ${target.name}` : ''}`;
    },
  },
];

function PlanTable({ team, plans, players }: { team: TeamId; plans: RoundPlan[]; players: PlayerLookup }) {
  return (
    <Stack gap="2">
      <HStack gap="2">
        <Box w="2.5" h="2.5" rounded="full" bg={team === 'BLUE' ? 'team.blue' : 'team.red'} />
        <Text fontWeight="600">{TEAM_NAME[team]}</Text>
      </HStack>
      <Table.ScrollArea borderWidth="1px" borderColor="hairline" rounded="xl">
        <Table.Root size="sm" textStyle="caption">
          <Table.Header>
            <Table.Row bg="transparent">
              <Table.ColumnHeader color="ink.secondary">Round</Table.ColumnHeader>
              {COLUMNS.map((c) => (
                <Table.ColumnHeader key={c.label} color="ink.secondary" whiteSpace="nowrap">
                  {c.label}
                </Table.ColumnHeader>
              ))}
            </Table.Row>
          </Table.Header>
          <Table.Body>
            {plans.map((plan, i) => (
              <Table.Row key={plan.roundIndex} bg="transparent">
                <Table.Cell fontVariantNumeric="tabular-nums" whiteSpace="nowrap">
                  {plan.roundIndex + 1} · {plan.roundIndex * 9}′
                </Table.Cell>
                {COLUMNS.map((c) => {
                  const value = c.value(plan, players);
                  const changed = i > 0 && value !== c.value(plans[i - 1], players);
                  return (
                    <Table.Cell key={c.label} whiteSpace="nowrap" fontWeight={changed ? '700' : '400'} color={changed ? 'accent' : undefined}>
                      {value}
                    </Table.Cell>
                  );
                })}
              </Table.Row>
            ))}
          </Table.Body>
        </Table.Root>
      </Table.ScrollArea>
    </Stack>
  );
}

/** Both sides' orders, round by round. Changes from the previous round are highlighted. */
export function RevealPanel({ reveal, players }: { reveal: TacticalReveal; players: PlayerLookup }) {
  return (
    <Stack gap="5">
      <PlanTable team="BLUE" plans={reveal.plans.blue} players={players} />
      <PlanTable team="RED" plans={reveal.plans.red} players={players} />
    </Stack>
  );
}
