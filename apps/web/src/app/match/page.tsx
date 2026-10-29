import { Container, Stack, Text } from '@chakra-ui/react';
import type { Metadata } from 'next';
import { MatchLab } from '@/components/match/MatchLab';

export const metadata: Metadata = { title: 'Match viewer · Tactical Arena' };

export default function MatchPage() {
  return (
    <Container maxW="6xl" px={{ base: 4, md: 6 }} py={{ base: 8, md: 12 }}>
      <Stack gap="2" mb="6">
        <Text as="h1" textStyle="title" fontSize={{ base: '1.75rem', md: '2.25rem' }} letterSpacing="-0.02em">
          Match viewer
        </Text>
        <Text textStyle="body" color="ink.secondary" maxW="2xl">
          Watch a fully simulated match, or play one against a bot and change your orders before every nine-minute
          round. Both plans stay sealed until full time.
        </Text>
      </Stack>
      <MatchLab />
    </Container>
  );
}
