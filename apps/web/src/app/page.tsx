'use client';

import { useT } from '@/i18n/provider';
import { Badge, Button, Container, HStack, SimpleGrid, Stack, Text } from '@chakra-ui/react';
import NextLink from 'next/link';

const STAGES = [
  { week: 'Week 1', title: 'Rules, types, fixtures', state: 'Done', detail: 'Ported to Java; bit-identical to the original TypeScript starter.' },
  { week: 'Week 2', title: 'Event-based engine', state: 'Done', detail: 'Ten 9-minute rounds run headlessly with evidence-backed events.' },
  { week: 'Week 3', title: 'Balance experiments', state: 'Done', detail: 'Four bots, paired-seed batch runs, payoff matrix and defects list.' },
  { week: 'Week 4', title: 'Playable test client', state: 'In progress', detail: 'Match viewer, play against a bot or a friend on the same network, nine formations and substitutions.' },
] as const;

const TONE: Record<(typeof STAGES)[number]['state'], 'green' | 'orange'> = {
  Done: 'green',
  'In progress': 'orange',
};

export default function Home() {
  const trn = useT();
  return (
    <Container maxW="6xl" px={{ base: 4, md: 6 }} py={{ base: 10, md: 16 }}>
      <Stack gap="4" maxW="3xl">
        <Text textStyle="caption" color="ink.secondary" fontWeight="600" textTransform="uppercase">{trn("Engine spike · playable test build")}</Text>
        <Text as="h1" textStyle="display">{trn("Two managers. Secret plans. One shared match.")}</Text>
        <Text textStyle="body" color="ink.secondary">{trn("Both managers lock tactical orders for the next nine minutes at the same time, then watch a reproducible 11v11 simulation resolve them. Opponent orders stay hidden until full time.")}</Text>
        <HStack pt="2" gap="3" wrap="wrap">
          <Button asChild className="pressable" bg="accent" color="white" rounded="full" px="5">
            <NextLink href="/match">{trn("Play or watch a match")}</NextLink>
          </Button>
          <Button asChild className="pressable" variant="ghost" rounded="full" px="5">
            <NextLink href="/dev/pitch">{trn("Fixture pitch")}</NextLink>
          </Button>
        </HStack>
      </Stack>

      <SimpleGrid columns={{ base: 1, sm: 2, lg: 4 }} gap="4" mt={{ base: 10, md: 14 }}>
        {STAGES.map((s) => (
          <Stack key={s.week} gap="2" p="5" bg="surface.card" rounded="card" borderWidth="1px" borderColor="hairline">
            <Text textStyle="caption" color="ink.secondary">
              {trn(s.week)}
            </Text>
            <Text textStyle="title">{trn(s.title)}</Text>
            <Badge alignSelf="start" colorPalette={TONE[s.state]} variant="subtle" rounded="full">
              {trn(s.state)}
            </Badge>
            <Text textStyle="caption" color="ink.secondary">
              {trn(s.detail)}
            </Text>
          </Stack>
        ))}
      </SimpleGrid>
    </Container>
  );
}
