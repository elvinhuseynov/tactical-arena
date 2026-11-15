'use client';

import { useT } from '@/i18n/provider';
import { Container, Stack, Text } from '@chakra-ui/react';
import { MatchLab } from '@/components/match/MatchLab';
import { DeveloperToggle } from '@/components/DeveloperToggle';


export default function MatchPage() {
  const trn = useT();
  return (
    <Container maxW="6xl" px={{ base: 4, md: 6 }} pt={{ base: 6, md: 8 }} pb={{ base: 8, md: 12 }}>
      <Stack gap="2" mb="5">
        <Text as="h1" textStyle="title" fontSize={{ base: '1.75rem', md: '2.25rem' }} letterSpacing="-0.02em">{trn("[nav] Play")}</Text>
        <Text textStyle="body" color="ink.secondary" maxW="2xl">{trn("Watch a fully simulated match, or play one against a bot and change your orders before every nine-minute round. Both plans stay sealed until full time.")}</Text>
      </Stack>
      <MatchLab />
      <Stack mt="10" pt="4" borderTopWidth="1px" borderColor="hairline">
        <DeveloperToggle />
      </Stack>
    </Container>
  );
}
