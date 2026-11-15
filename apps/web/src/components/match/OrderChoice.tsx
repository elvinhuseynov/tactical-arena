'use client';

import { useT } from '@/i18n/provider';
import { Box, Grid, SegmentGroup, Stack, Text } from '@chakra-ui/react';
import type { TeamTactics } from '@tactical-arena/contracts';
import { useId } from 'react';
import { Disclosure } from '@/components/ui/Disclosure';
import { fluidSegments } from '@/components/ui/fluidSegments';
import type { OrderGuide } from '@/lib/orderGuide';

/**
 * One team order as a compact row: its title and question, a segmented control (a radio group: arrow keys move
 * between options), one line on the chosen option, and its engine behaviour and trade-offs behind "Details". The
 * line and the details describe the group for screen readers.
 */
export function OrderChoice<K extends keyof TeamTactics>({ guide, value, onChange }: {
  guide: OrderGuide<K>;
  value: TeamTactics[K];
  onChange: (value: TeamTactics[K]) => void;
}) {
  const trn = useT();
  const titleId = useId();
  const summaryId = useId();
  const detailsId = useId();
  const chosen = guide.options.find((o) => o.value === value) ?? guide.options[0];
  return (
    <Grid templateColumns={{ base: '1fr', lg: 'minmax(9rem, 0.8fr) minmax(0, 2fr)' }} columnGap="4" rowGap="1.5" alignItems="start">
      <Stack gap="0" minW="0">
        <Text id={titleId} textStyle="caption" fontWeight="600">{trn(guide.title)}</Text>
        <Text textStyle="caption" color="ink.secondary">{trn(guide.question)}</Text>
      </Stack>
      <Stack gap="1" minW="0">
        <SegmentGroup.Root
          size="sm"
          value={value}
          aria-labelledby={titleId}
          aria-describedby={`${summaryId} ${detailsId}`}
          onValueChange={(e) => {
            const next = guide.options.find((o) => o.value === e.value);
            if (next) onChange(next.value);
          }}
          {...fluidSegments('sm')}
          w="full"
        >
          <SegmentGroup.Indicator />
          <SegmentGroup.Items items={guide.options.map((o) => ({ value: o.value, label: trn(o.label) }))} />
        </SegmentGroup.Root>
        <Disclosure label={trn("Details")} lead={<Text id={summaryId} textStyle="caption" color="ink.secondary">{trn(chosen.summary)}</Text>}>
          <Box id={detailsId} px="3" py="2" rounded="lg" bg="blackAlpha.50" _dark={{ bg: 'whiteAlpha.50' }}>
            <Text textStyle="caption" fontWeight="600">{trn("{0}: in the engine", [trn(chosen.label)])}</Text>
            <Stack as="ul" gap="0" pl="4" m="0" textStyle="caption" color="ink.secondary">
              {chosen.engine.map((line) => (
                <li key={line}>{trn(line)}</li>
              ))}
            </Stack>
            <Text textStyle="caption" fontWeight="600" mt="1">
              {trn("Trade-offs")}
            </Text>
            <Stack as="ul" gap="0" pl="4" m="0" textStyle="caption" color="ink.secondary">
              {chosen.tradeoffs.map((line) => (
                <li key={line}>{trn(line)}</li>
              ))}
            </Stack>
          </Box>
        </Disclosure>
      </Stack>
    </Grid>
  );
}
