import { Badge, Box, Button, Container, SimpleGrid, Stack, Text } from '@chakra-ui/react';
import NextLink from 'next/link';

const STAGES = [
  { week: 'Week 1', title: 'Rules, types, fixtures', state: 'Done', detail: 'Ported to Java; bit-identical to the original TypeScript starter.' },
  { week: 'Week 2', title: 'Event-based engine', state: 'In review', detail: 'Ten 9-minute rounds run headlessly with evidence-backed events.' },
  { week: 'Week 3', title: 'Balance experiments', state: 'In review', detail: 'Four bots, paired-seed batch runs, payoff matrix and defects list.' },
  { week: 'Week 4', title: 'Playable test client', state: 'Not started', detail: 'Two-manager planning, highlights, post-match reveal.' },
] as const;

const TONE: Record<(typeof STAGES)[number]['state'], 'green' | 'blue' | 'gray'> = {
  Done: 'green',
  'In review': 'blue',
  'Not started': 'gray',
};

export default function Home() {
  return (
    <Container maxW="6xl" px={{ base: 4, md: 6 }} py={{ base: 10, md: 16 }}>
      <Stack gap="4" maxW="3xl">
        <Text textStyle="caption" color="ink.secondary" fontWeight="600" textTransform="uppercase">
          Engine spike · not a playable game yet
        </Text>
        <Text as="h1" textStyle="display">
          Two managers. Secret plans. One shared match.
        </Text>
        <Text textStyle="body" color="ink.secondary">
          Both managers lock tactical orders for the next nine minutes at the same time, then watch a
          reproducible 11v11 simulation resolve them. Opponent orders stay hidden until full time.
        </Text>
        <Box pt="2">
          <Button asChild className="pressable" bg="accent" color="white" rounded="full" px="5">
            <NextLink href="/dev/pitch">View the fixture pitch</NextLink>
          </Button>
        </Box>
      </Stack>

      <SimpleGrid columns={{ base: 1, sm: 2, lg: 4 }} gap="4" mt={{ base: 10, md: 14 }}>
        {STAGES.map((s) => (
          <Stack key={s.week} gap="2" p="5" bg="surface.card" rounded="card" borderWidth="1px" borderColor="hairline">
            <Text textStyle="caption" color="ink.secondary">
              {s.week}
            </Text>
            <Text textStyle="title">{s.title}</Text>
            <Badge alignSelf="start" colorPalette={TONE[s.state]} variant="subtle" rounded="full">
              {s.state}
            </Badge>
            <Text textStyle="caption" color="ink.secondary">
              {s.detail}
            </Text>
          </Stack>
        ))}
      </SimpleGrid>
    </Container>
  );
}
