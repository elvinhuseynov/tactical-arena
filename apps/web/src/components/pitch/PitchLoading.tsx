'use client';

import { Box, HStack, Spinner, Text } from '@chakra-ui/react';
import { PitchSurface } from '@/components/pitch/Pitch';

/** A pitch-shaped placeholder while its players load, so an empty pitch never looks like the answer. */
export function PitchLoading({ label, upright = false }: {
  /** Already translated, for example "Loading line-up…". */
  label: string;
  upright?: boolean;
}) {
  return (
    <Box position="relative" rounded="xl" overflow="hidden" aria-busy="true">
      <Box opacity="0.45">
        <PitchSurface label={label} upright={upright}>{null}</PitchSurface>
      </Box>
      <HStack position="absolute" inset="0" justify="center" gap="2" color="white" role="status">
        <Spinner size="sm" />
        <Text textStyle="caption" fontWeight="600">{label}</Text>
      </HStack>
    </Box>
  );
}
