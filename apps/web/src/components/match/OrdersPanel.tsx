'use client';

import { Box, Button, HStack, Stack, Text } from '@chakra-ui/react';
import type { PublicPlayer, RoundOrders } from '@tactical-arena/contracts';
import { useState } from 'react';
import { PlanFields, planComplete, type Plan } from '@/components/match/SetupPanel';

/**
 * Between rounds in play mode: your orders for the next nine minutes. The bot decides at the same moment from what
 * it has seen so far and never sees these.
 */
export function OrdersPanel({ nextRound, lastOrders, opponents, pending, error, onLock }: {
  /** Zero-based index of the round these orders are for. */
  nextRound: number;
  lastOrders: RoundOrders;
  opponents: PublicPlayer[];
  pending: boolean;
  error: string | null;
  onLock: (orders: RoundOrders) => void;
}) {
  const [plan, setPlan] = useState<Plan>(lastOrders);
  const from = nextRound * 9;
  const halfTime = nextRound === 5;
  return (
    <Stack gap="4" p={{ base: 4, md: 5 }} bg="surface.card" rounded="card" borderWidth="2px" borderColor="accent">
      <Stack gap="1">
        <HStack gap="2">
          <Box w="2.5" h="2.5" rounded="full" bg="team.blue" />
          <Text textStyle="title">{halfTime ? 'Half time: orders for the second half' : `Orders for ${from}′–${from + 9}′`}</Text>
        </HStack>
        <Text textStyle="caption" color="ink.secondary">
          Round {nextRound + 1} of 10. The bot decides at the same time from what it has seen so far and never sees your orders.
        </Text>
      </Stack>
      <PlanFields plan={plan} opponents={opponents} onChange={setPlan} />
      <HStack justify="space-between" gap="3" wrap="wrap">
        {error ? (
          <Text textStyle="caption" color="red.500" role="alert">
            {error}
          </Text>
        ) : (
          <span />
        )}
        <Button
          rounded="full"
          px="6"
          bg="accent"
          color="white"
          className="pressable"
          disabled={!planComplete(plan)}
          loading={pending}
          loadingText="Playing the round…"
          onClick={() => onLock({ formation: plan.formation ?? lastOrders.formation, tactics: plan.tactics, targeted: plan.targeted })}
        >
          Lock orders and play
        </Button>
      </HStack>
    </Stack>
  );
}
