import { Box, HStack, Stack, Text } from '@chakra-ui/react';
import type { RoundSummary } from '@tactical-arena/contracts';
import { clock } from '@/lib/replay';
import type { PlayerLookup } from '@/lib/matchText';

type KeyEvent = RoundSummary['keyEvents'][number];

const LABEL: Partial<Record<KeyEvent['type'], string>> = {
  GOAL: 'Goal', SHOT: 'Shot', SAVE: 'Save', TURNOVER: 'Ball won', INTERCEPTION: 'Interception', PASS: 'Pass',
};

/** The engine's explained key events up to the replay clock, newest first. Selecting one rewinds to just before it. */
export function KeyMoments({ events, players, onSeek }: {
  events: KeyEvent[];
  players: PlayerLookup;
  onSeek: (second: number) => void;
}) {
  if (events.length === 0) {
    return (
      <Text textStyle="caption" color="ink.secondary" py="6" textAlign="center">
        Key moments appear here as the match unfolds.
      </Text>
    );
  }
  return (
    <Stack as="ol" gap="1" listStyleType="none" m="0" p="0">
      {[...events].reverse().map((k) => {
        const p = players.get(k.actorId);
        const goal = k.type === 'GOAL';
        return (
          <Box as="li" key={k.eventId}>
            <Box
              as="button"
              w="full"
              textAlign="left"
              px="3"
              py="2.5"
              rounded="xl"
              bg={goal ? 'accent/10' : 'transparent'}
              _hover={{ bg: goal ? 'accent/15' : 'blackAlpha.50', _dark: { bg: goal ? 'accent/15' : 'whiteAlpha.100' } }}
              cursor="pointer"
              onClick={() => onSeek(Math.max(0, k.second - 4))}
            >
              <HStack gap="2.5" align="baseline">
                <Text textStyle="caption" fontFamily="mono" color="ink.secondary" minW="10">
                  {clock(k.second)}
                </Text>
                <Box w="2" h="2" rounded="full" flexShrink="0" bg={k.teamId === 'BLUE' ? 'team.blue' : 'team.red'} />
                <Text textStyle="caption" fontWeight={goal ? '700' : '600'}>
                  {LABEL[k.type] ?? k.type}
                </Text>
                <Text textStyle="caption" color="ink.secondary" truncate>
                  {p ? `#${p.number} ${p.name}` : k.actorId}
                </Text>
              </HStack>
              {k.explanations.length > 0 && (
                <Text textStyle="caption" color="ink.secondary" pl="12" mt="0.5">
                  {k.explanations.join(' ')}
                </Text>
              )}
            </Box>
          </Box>
        );
      })}
    </Stack>
  );
}
