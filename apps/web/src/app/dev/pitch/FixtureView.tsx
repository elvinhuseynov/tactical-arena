import { Alert, Box, Button, HStack, SimpleGrid, Stack, Table, Text } from '@chakra-ui/react';
import type { PublicMatchView, TeamId } from '@tactical-arena/contracts';
import NextLink from 'next/link';
import { Pitch } from '@/components/pitch/Pitch';
import { fetchDemoFixture, type FixtureQuery } from '@/lib/api';

const FORMATIONS = ['4-3-3', '4-4-2', '4-2-3-1'];
const SQUADS = ['BALANCED', 'POSSESSION', 'COUNTER'];
const DEFAULTS: FixtureQuery = { blueSquad: 'POSSESSION', redSquad: 'COUNTER', blueFormation: '4-3-3', redFormation: '4-4-2' };

type SearchParams = Record<string, string | string[] | undefined>;

function pick(params: SearchParams, key: keyof FixtureQuery, allowed: string[]): string {
  const value = params[key];
  return typeof value === 'string' && allowed.includes(value) ? value : DEFAULTS[key];
}

function Segmented({ query, field, options }: { query: FixtureQuery; field: keyof FixtureQuery; options: string[] }) {
  return (
    <HStack gap="1" p="1" bg="surface.card" rounded="full" borderWidth="1px" borderColor="hairline" wrap="wrap">
      {options.map((option) => {
        const active = query[field] === option;
        const href = `?${new URLSearchParams({ ...query, [field]: option })}`;
        return (
          <Button key={option} asChild size="xs" rounded="full" className="pressable" variant={active ? 'solid' : 'ghost'}
            bg={active ? 'ink.primary' : undefined} color={active ? 'surface.canvas' : 'ink.secondary'}>
            <NextLink href={href} scroll={false} aria-current={active ? 'true' : undefined}>
              {option}
            </NextLink>
          </Button>
        );
      })}
    </HStack>
  );
}

function TeamControls({ team, query }: { team: TeamId; query: FixtureQuery }) {
  const prefix = team === 'BLUE' ? 'blue' : 'red';
  return (
    <Stack gap="2" minW="0">
      <Text textStyle="caption" fontWeight="600" color={team === 'BLUE' ? 'team.blue' : 'team.red'}>
        {team}
      </Text>
      <Segmented query={query} field={`${prefix}Squad`} options={SQUADS} />
      <Segmented query={query} field={`${prefix}Formation`} options={FORMATIONS} />
    </Stack>
  );
}

function Lineup({ view, team }: { view: PublicMatchView; team: TeamId }) {
  const players = view.players.filter((p) => p.teamId === team);
  return (
    <Box minW="0" bg="surface.card" rounded="card" borderWidth="1px" borderColor="hairline" overflow="hidden">
      <Table.ScrollArea>
        <Table.Root size="sm" variant="line">
        <Table.Header>
          <Table.Row>
            <Table.ColumnHeader>#</Table.ColumnHeader>
            <Table.ColumnHeader>{team}</Table.ColumnHeader>
            <Table.ColumnHeader>Pos</Table.ColumnHeader>
            <Table.ColumnHeader>Zone (own frame)</Table.ColumnHeader>
          </Table.Row>
        </Table.Header>
        <Table.Body>
          {players.map((p, i) => (
            <Table.Row key={p.id}>
              <Table.Cell color="ink.secondary">{i + 1}</Table.Cell>
              <Table.Cell>{p.name}</Table.Cell>
              <Table.Cell>{p.position}</Table.Cell>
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

export async function FixtureView({ searchParams }: { searchParams: Promise<SearchParams> }) {
  const params = await searchParams;
  const query: FixtureQuery = {
    blueSquad: pick(params, 'blueSquad', SQUADS),
    redSquad: pick(params, 'redSquad', SQUADS),
    blueFormation: pick(params, 'blueFormation', FORMATIONS),
    redFormation: pick(params, 'redFormation', FORMATIONS),
  };
  let view: PublicMatchView;
  try {
    view = await fetchDemoFixture(query);
  } catch (error) {
    return (
      <Alert.Root status="warning" rounded="card">
        <Alert.Indicator />
        <Alert.Content>
          <Alert.Title>The engine API isn&apos;t reachable</Alert.Title>
          <Alert.Description>
            Start it with <code>npm run api</code> and reload. Nothing is drawn without authoritative data.
            {error instanceof Error ? ` (${error.message})` : null}
          </Alert.Description>
        </Alert.Content>
      </Alert.Root>
    );
  }
  return (
    <Stack gap="6">
      <SimpleGrid columns={{ base: 1, md: 2 }} gap="4">
        <TeamControls team="BLUE" query={query} />
        <TeamControls team="RED" query={query} />
      </SimpleGrid>
      <Box rounded="card" overflow="hidden" boxShadow="0 10px 30px rgba(0,0,0,0.12)">
        <Pitch view={view} />
      </Box>
      <Text textStyle="caption" color="ink.secondary">
        BLUE attacks left → right. Dashed lines show BLUE&apos;s 20-zone grid; RED&apos;s grid is the mirror image.
        Engine {view.engineVersion} · {view.balanceVersion}
      </Text>
      <SimpleGrid columns={{ base: 1, md: 2 }} gap="4">
        <Lineup view={view} team="BLUE" />
        <Lineup view={view} team="RED" />
      </SimpleGrid>
    </Stack>
  );
}
