'use client';

import { useT } from '@/i18n/provider';
import { Box, HStack, Stack, Text } from '@chakra-ui/react';
import type { RoundSummary } from '@tactical-arena/contracts';
import { clock } from '@/lib/replay';
import type { FatigueNote } from '@/lib/fatigue';
import { EVENT_LABEL, eventExplanations, type PlayerLookup } from '@/lib/matchText';

type KeyEvent = RoundSummary['keyEvents'][number];

type Row = { key: string; second: number; seekTo: number; teamId: KeyEvent['teamId']; label: string; goal: boolean; fatigue: boolean;
  who: string; text: string };

/**
 * The engine's explained key events up to the replay clock, newest first, with fatigue notes where the recorded events
 * link a tiring player's lost ball to an opponent shot. Selecting one rewinds to just before it.
 */
export function KeyMoments({ events, notes = [], players, onSeek }: {
  events: KeyEvent[];
  notes?: FatigueNote[];
  players: PlayerLookup;
  onSeek: (second: number) => void;
}) {
  const trn = useT();
  const name = (id: string) => {
    const p = players.get(id);
    return p ? `#${p.number} ${p.name}` : id;
  };
  const rows: Row[] = [
    ...events.map((k) => ({
      key: k.eventId, second: k.second, seekTo: k.second - 4, teamId: k.teamId, label: EVENT_LABEL[k.type],
      goal: k.type === 'GOAL', fatigue: false, who: name(k.actorId), text: eventExplanations(k, trn),
    })),
    ...notes.map((n) => ({
      key: `fatigue-${n.actorId}-${n.lostAt}`, second: n.at, seekTo: n.lostAt - 4, teamId: n.teamId, label: trn("Fatigue"),
      goal: false, fatigue: true, who: name(n.actorId), text: n.text,
    })),
  ].sort((a, b) => a.second - b.second);
  if (rows.length === 0) {
    return (
      <Text textStyle="caption" color="ink.secondary" py="6" textAlign="center">{trn("Key moments appear here as the match unfolds.")}</Text>
    );
  }
  return (
    <Stack as="ol" gap="1" listStyleType="none" m="0" p="0">
      {[...rows].reverse().map((k) => (
        <Box as="li" key={k.key}>
          <Box
            as="button"
            w="full"
            textAlign="left"
            px="3"
            py="2.5"
            rounded="xl"
            bg={k.goal ? 'accent/10' : 'transparent'}
            _hover={{ bg: k.goal ? 'accent/15' : 'blackAlpha.50', _dark: { bg: k.goal ? 'accent/15' : 'whiteAlpha.100' } }}
            cursor="pointer"
            onClick={() => onSeek(Math.max(0, k.seekTo))}
          >
            <HStack gap="2.5" align="baseline">
              <Text textStyle="caption" fontFamily="mono" color="ink.secondary" minW="10">
                {clock(k.second)}
              </Text>
              <Box w="2" h="2" rounded="full" flexShrink="0" bg={k.teamId === 'BLUE' ? 'team.blue' : 'team.red'} />
              <Text
                textStyle="caption"
                fontWeight={k.goal ? '700' : '600'}
                color={k.fatigue ? 'orange.700' : undefined}
                _dark={k.fatigue ? { color: 'orange.300' } : undefined}
              >
                {trn(k.label)}
              </Text>
              <Text textStyle="caption" color="ink.secondary" truncate>
                {trn(k.who)}
              </Text>
            </HStack>
            {k.text && (
              <Text textStyle="caption" color="ink.secondary" pl="12" mt="0.5">
                {trn(k.text)}
              </Text>
            )}
          </Box>
        </Box>
      ))}
    </Stack>
  );
}
