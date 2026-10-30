'use client';

import { useT } from '@/i18n/provider';
import { Box, HStack, Stack, Text } from '@chakra-ui/react';
import { clock } from '@/lib/replay';
import { TURNING_LABEL, type TurningPoint } from '@/lib/turningPoints';

/** Turning points up to the replay clock, newest first. Selecting one rewinds to just before it. */
export function TurningPoints({ points, sealed, onSeek }: {
  points: TurningPoint[];
  /** True before full time: order-dependent turning points are still hidden. */
  sealed: boolean;
  onSeek: (second: number) => void;
}) {
  const trn = useT();
  return (
    <Stack gap="2">
      {sealed && (
        <Text textStyle="caption" color="ink.secondary">{trn("Broken-down counters and tactical changes need the hidden orders, so they appear at full time.")}</Text>
      )}
      {points.length === 0 && (
        <Text textStyle="caption" color="ink.secondary" py="6" textAlign="center">{trn("Turning points appear here as the match unfolds.")}</Text>
      )}
      <Stack as="ol" gap="1" listStyleType="none" m="0" p="0">
        {[...points].reverse().map((p) => (
          <Box as="li" key={p.id}>
            <Box as="button" w="full" textAlign="left" px="3" py="2.5" rounded="xl" cursor="pointer"
              bg={p.kind === 'GOAL' ? 'accent/10' : 'transparent'}
              _hover={{ bg: p.kind === 'GOAL' ? 'accent/15' : 'blackAlpha.50', _dark: { bg: p.kind === 'GOAL' ? 'accent/15' : 'whiteAlpha.100' } }}
              onClick={() => onSeek(p.seekTo)}>
              <HStack gap="2.5" align="baseline">
                <Text textStyle="caption" fontFamily="mono" color="ink.secondary" minW="10">{clock(p.at)}</Text>
                <Box w="2" h="2" rounded="full" flexShrink="0" bg={p.teamId === 'BLUE' ? 'team.blue' : 'team.red'} />
                <Text textStyle="caption" fontWeight="600">{trn(TURNING_LABEL[p.kind])}</Text>
              </HStack>
              <Stack gap="0.5" pl="12" mt="0.5">
                <Text textStyle="caption">{trn(p.title)}</Text>
                {p.observed.map((line) => (
                  <Text key={line} textStyle="caption" color="ink.secondary">{trn(line)}</Text>
                ))}
                {p.reading && (
                  <Text textStyle="caption" color="ink.secondary" fontStyle="italic">{trn("Possible reading: {0}", [p.reading])}</Text>
                )}
              </Stack>
            </Box>
          </Box>
        ))}
      </Stack>
    </Stack>
  );
}
