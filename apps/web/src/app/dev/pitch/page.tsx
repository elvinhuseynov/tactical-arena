import { Container, Skeleton } from '@chakra-ui/react';
import type { Metadata } from 'next';
import { Suspense } from 'react';
import { FixtureHeading } from './FixtureError';
import { FixtureView } from './FixtureView';

export const metadata: Metadata = { title: 'Fixture pitch · Tactical Arena' };

export default function FixturePitchPage({ searchParams }: { searchParams: Promise<Record<string, string | string[] | undefined>> }) {
  return (
    <Container maxW="6xl" px={{ base: 4, md: 6 }} py={{ base: 8, md: 12 }}>
      <FixtureHeading />
      <Suspense fallback={<Skeleton height="420px" rounded="card" />}>
        <FixtureView searchParams={searchParams} />
      </Suspense>
    </Container>
  );
}
