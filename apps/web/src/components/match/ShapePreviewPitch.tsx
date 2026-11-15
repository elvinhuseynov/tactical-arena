'use client';

import type { UserMessage } from '@/i18n/core';

import { errorMessage } from '@/lib/api';
import { useT } from '@/i18n/provider';
import { Box, HStack, SegmentGroup, Spinner, Stack, Text } from '@chakra-ui/react';
import type { Archetype, FormationLabel, ShapePreview, ShapeScenario, TeamTactics } from '@tactical-arena/contracts';
import { useEffect, useState } from 'react';
import { Ball, PitchSurface, PlayerToken } from '@/components/pitch/Pitch';
import { previewShape } from '@/lib/api';
import { toSvg } from '@/lib/pitchGeometry';
import { fluidSegments } from '@/components/ui/fluidSegments';

const SCENARIOS: { value: ShapeScenario; label: string; caption: string }[] = [
  { value: 'BUILD_UP', label: 'Building up', caption: 'Your centre-back has the ball 20 m from your goal.' },
  { value: 'DEFENDING', label: 'Defending', caption: 'The opponent has the ball in your half.' },
  { value: 'JUST_WON', label: 'Just won it', caption: 'You have just won the ball in midfield from an opponent that had pushed forward.' },
];

/** Shirt number from the engine id ("BLUE-BALANCED-7" → 7): ids end with the slot number. */
const shirt = (id: string) => Number(id.split('-').at(-1)) || 0;

/**
 * Where the engine itself sends your players for these orders in a sample situation (D-090). The request carries only
 * your own orders; the opponent is a Balanced 4-3-3 on default orders. Each change cancels any request still running.
 */
export function ShapePreviewPitch({ squad, formation, tactics }: { squad: Archetype; formation: FormationLabel; tactics: TeamTactics }) {
  const trn = useT();
  const [scenario, setScenario] = useState<ShapeScenario>('DEFENDING');
  const [preview, setPreview] = useState<ShapePreview | null>(null);
  const [error, setError] = useState<UserMessage | null>(null);
  useEffect(() => {
    const abort = new AbortController();
    previewShape({ squad, formation, tactics, scenario }, abort.signal)
      .then((p) => {
        if (abort.signal.aborted) return;
        setPreview(p);
        setError(null);
      })
      .catch((e: unknown) => {
        if (!abort.signal.aborted) setError(errorMessage(e, 'Preview unavailable'));
      });
    return () => abort.abort();
  }, [squad, formation, tactics, scenario]);

  const current = SCENARIOS.find((s) => s.value === scenario)!;
  return (
    <Stack gap="2">
      <HStack justify="space-between" gap="2" wrap="wrap">
        <Text textStyle="caption" fontWeight="600">{trn("Shape preview")}</Text>
        <SegmentGroup.Root size="xs" value={scenario} {...fluidSegments('xs')}
          onValueChange={(e) => setScenario(SCENARIOS.find((s) => s.value === e.value)?.value ?? 'DEFENDING')}>
          <SegmentGroup.Indicator />
          <SegmentGroup.Items items={SCENARIOS.map((s) => ({ value: s.value, label: trn(s.label) }))} />
        </SegmentGroup.Root>
      </HStack>
      <Box position="relative" aria-busy={preview === null && !error}>
      <PitchSurface label={trn("Engine target positions for your orders: {0}", [trn(current.caption)])}>
        {preview?.players.filter((p) => p.playerId.startsWith('RED')).map((p) => {
          const { cx, cy } = toSvg(p.x, p.y);
          return (
            <g key={p.playerId} opacity="0.3">
              <PlayerToken cx={cx} cy={cy} teamId="RED" number={shirt(p.playerId)} title={trn("Opponent #{0}", [shirt(p.playerId)])} />
            </g>
          );
        })}
        {preview?.players.filter((p) => p.playerId.startsWith('BLUE')).map((p) => {
          const { cx, cy } = toSvg(p.x, p.y);
          return <PlayerToken key={p.playerId} cx={cx} cy={cy} teamId="BLUE" number={shirt(p.playerId)} title={trn("Your #{0}", [shirt(p.playerId)])} />;
        })}
        {preview && <Ball x={preview.ball.x} y={preview.ball.y} />}
      </PitchSurface>
      {preview === null && !error && (
        <HStack position="absolute" inset="0" justify="center" gap="2" color="white" bg="blackAlpha.300" rounded="lg" role="status">
          <Spinner size="sm" />
          <Text textStyle="caption" fontWeight="600">{trn("Loading the preview…")}</Text>
        </HStack>
      )}
      </Box>
      <Text textStyle="caption" color="ink.secondary" aria-live="polite">
        {trn(error
          ? trn("Preview unavailable: {0}", [error])
          : trn("{0} Engine target spots for your orders; the opponent (faded) is a Balanced 4-3-3 on default orders. You attack left to right.", [trn(current.caption)]))}
      </Text>
    </Stack>
  );
}
