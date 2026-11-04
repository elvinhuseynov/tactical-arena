'use client';
import { Box, Button, HStack, SimpleGrid, Stack, Table, Text } from '@chakra-ui/react';
import type { PublicMatchView, TeamId } from '@tactical-arena/contracts';
import NextLink from 'next/link';
import { Pitch } from '@/components/pitch/Pitch';
import type { FixtureQuery } from '@/lib/api';
import { useT } from '@/i18n/provider';
import { FORMATIONS } from '@/lib/formations';

const SQUADS = ['BALANCED', 'POSSESSION', 'COUNTER'];
function Segmented({ query, field, options }: { query: FixtureQuery; field: keyof FixtureQuery; options: string[] }) {
  const trn = useT();
  return (
    <HStack gap="1" p="1" bg="surface.card" rounded="full" borderWidth="1px" borderColor="hairline" wrap="wrap">
      {options.map((option) => {
        const active = query[field] === option;
        const href = `?${new URLSearchParams({ ...query, [field]: option })}`;
        return (
          <Button key={trn(({ BALANCED: 'Balanced', POSSESSION: 'Possession', COUNTER: 'Counter-attack' } as Record<string, string>)[option] ?? option)} asChild size="xs" rounded="full" className="pressable" variant={active ? 'solid' : 'ghost'}
            bg={active ? 'ink.primary' : undefined} color={active ? 'surface.canvas' : 'ink.secondary'}>
            <NextLink href={href} scroll={false} aria-current={active ? 'true' : undefined}>
              {trn(({ BALANCED: 'Balanced', POSSESSION: 'Possession', COUNTER: 'Counter-attack' } as Record<string, string>)[option] ?? option)}
            </NextLink>
          </Button>
        );
      })}
    </HStack>
  );
}

function TeamControls({ team, query }: { team: TeamId; query: FixtureQuery }) {
  const prefix = team === 'BLUE' ? 'blue' : 'red';
  const trn = useT();
  return (
    <Stack gap="2" minW="0">
      <Text textStyle="caption" fontWeight="600" color={team === 'BLUE' ? 'team.blue' : 'team.red'}>
        {trn(team === 'BLUE' ? 'Blue' : 'Red')}
      </Text>
      <Segmented query={query} field={`${prefix}Squad`} options={SQUADS} />
      <Segmented query={query} field={`${prefix}Formation`} options={FORMATIONS as string[]} />
    </Stack>
  );
}

function Lineup({ view, team }: { view: PublicMatchView; team: TeamId }) {
  const players = view.players.filter((p) => p.teamId === team);
  const trn = useT();
  return (
    <Box minW="0" bg="surface.card" rounded="card" borderWidth="1px" borderColor="hairline" overflow="hidden">
      <Table.ScrollArea>
        <Table.Root size="sm" variant="line">
        <Table.Header>
          <Table.Row>
            <Table.ColumnHeader>#</Table.ColumnHeader>
            <Table.ColumnHeader>{trn(team === 'BLUE' ? 'Blue' : 'Red')}</Table.ColumnHeader>
            <Table.ColumnHeader>{trn('Pos')}</Table.ColumnHeader>
            <Table.ColumnHeader>{trn('Zone (own frame)')}</Table.ColumnHeader>
          </Table.Row>
        </Table.Header>
        <Table.Body>
          {players.map((p, i) => (
            <Table.Row key={p.id}>
              <Table.Cell color="ink.secondary">{i + 1}</Table.Cell>
              <Table.Cell>{p.name}</Table.Cell>
              <Table.Cell>{trn(p.position)}</Table.Cell>
              <Table.Cell color="ink.secondary" fontFamily="mono" fontSize="xs">
                {p.zone.band}:{p.zone.lane}
              </Table.Cell>
            </Table.Row>
          ))}
        </Table.Body>
      </Table.Root>
      </Table.ScrollArea>
    </Box>
  );
}

export function FixtureDisplay({ view, query }: { view: PublicMatchView; query: FixtureQuery }) {
  const trn = useT();
  return (
    <Stack gap="6">
      <SimpleGrid columns={{ base: 1, md: 2 }} gap="4">
        <TeamControls team="BLUE" query={query} />
        <TeamControls team="RED" query={query} />
      </SimpleGrid>
      <Box rounded="card" overflow="hidden" boxShadow="0 10px 30px rgba(0,0,0,0.12)">
        <Pitch view={view} />
      </Box>
      <Text textStyle="caption" color="ink.secondary">{trn("Blue attacks left → right. Dashed lines show Blue's 20-zone grid; Red's grid is the mirror image. Engine {0} · {1}", [view.engineVersion, view.balanceVersion])}</Text>
      <SimpleGrid columns={{ base: 1, md: 2 }} gap="4">
        <Lineup view={view} team="BLUE" />
        <Lineup view={view} team="RED" />
      </SimpleGrid>
    </Stack>
  );
}
