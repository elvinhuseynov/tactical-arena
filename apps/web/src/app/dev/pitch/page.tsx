import { Container, Skeleton, Stack, Text } from '@chakra-ui/react';
import type { Metadata } from 'next';
import { Suspense } from 'react';
import { FixtureView } from './FixtureView';

export const metadata: Metadata = { title: 'Fixture pitch · Tactical Arena' };

export default function FixturePitchPage({ searchParams }: { searchParams: Promise<Record<string, string | string[] | undefined>> }) {
  return (
    <Container maxW="6xl" px={{ base: 4, md: 6 }} py={{ base: 8, md: 12 }}>
      <Stack gap="2" mb="6">
        <Text as="h1" textStyle="title" fontSize={{ base: '1.75rem', md: '2.25rem' }} letterSpacing="-0.02em">
          Fixture pitch
        </Text>
        <Text textStyle="body" color="ink.secondary" maxW="2xl">
          Formation anchors of all 22 footballers in the fixture&apos;s starting state, served by the engine&apos;s
          public projection. Kickoff repositioning happens when a round is simulated; no match runs on this page.
        </Text>
      </Stack>
      <Suspense fallback={<Skeleton height="420px" rounded="card" />}>
        <FixtureView searchParams={searchParams} />
      </Suspense>
    </Container>
  );
}
