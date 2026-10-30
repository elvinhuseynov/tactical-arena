'use client';

import { useT } from '@/i18n/provider';
import { Box, RadioCard, SimpleGrid, Stack, Text } from '@chakra-ui/react';
import type { TeamTactics } from '@tactical-arena/contracts';
import { useId } from 'react';
import type { OrderGuide } from '@/lib/orderGuide';

/**
 * One team order as a group of choice cards (a radio group: arrow keys move between options). The chosen option's
 * engine behaviour and trade-offs sit below the cards and describe the group for screen readers.
 */
export function OrderChoice<K extends keyof TeamTactics>({ guide, value, onChange }: {
  guide: OrderGuide<K>;
  value: TeamTactics[K];
  onChange: (value: TeamTactics[K]) => void;
}) {
  const trn = useT();
  const detailsId = useId();
  const chosen = guide.options.find((o) => o.value === value) ?? guide.options[0];
  return (
    <RadioCard.Root
      value={value}
      onValueChange={(e) => {
        const next = guide.options.find((o) => o.value === e.value);
        if (next) onChange(next.value);
      }}
      size="sm"
      variant="outline"
      colorPalette="blue"
      aria-describedby={detailsId}
      css={{ '& [data-part=item-text], & [data-part=item-description]': { overflowWrap: 'anywhere', hyphens: 'auto' } }}
    >
      <Stack gap="2">
        <Stack gap="0">
          <RadioCard.Label textStyle="caption" fontWeight="600">
            {trn(guide.title)}
          </RadioCard.Label>
          <Text textStyle="caption" color="ink.secondary">
            {trn(guide.question)}
          </Text>
        </Stack>
        {/* As many columns as fit at about 8 rem each, so long translated labels never squeeze a card. */}
        <SimpleGrid minChildWidth="8rem" gap="2">
          {guide.options.map((o) => (
            <RadioCard.Item key={o.value} value={o.value} rounded="xl" className="pressable">
              <RadioCard.ItemHiddenInput />
              <RadioCard.ItemControl>
                <RadioCard.ItemContent>
                  <RadioCard.ItemText>{trn(o.label)}</RadioCard.ItemText>
                  <RadioCard.ItemDescription textStyle="caption">{trn(o.summary)}</RadioCard.ItemDescription>
                </RadioCard.ItemContent>
                <RadioCard.ItemIndicator />
              </RadioCard.ItemControl>
            </RadioCard.Item>
          ))}
        </SimpleGrid>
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
      </Stack>
    </RadioCard.Root>
  );
}
