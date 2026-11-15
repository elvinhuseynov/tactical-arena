'use client';

import { useT } from '@/i18n/provider';
import { Box, Button, HStack, Stack, Text } from '@chakra-ui/react';
import type { RoundSummary } from '@tactical-arena/contracts';
import { useState } from 'react';
import { clock } from '@/lib/replay';
import type { FatigueNote } from '@/lib/fatigue';
import { EVENT_LABEL, eventExplanations, type PlayerLookup } from '@/lib/matchText';

type KeyEvent = RoundSummary['keyEvents'][number];

type Row = { key: string; second: number; seekTo: number; teamId: KeyEvent['teamId']; label: string; goal: boolean; fatigue: boolean;
  who: string; text: string; highlight: boolean };

/** Always worth listing; everything else (most of it long-range shots) waits behind "Show all". */
const HIGHLIGHT_TYPES: ReadonlySet<KeyEvent['type']> = new Set(['GOAL', 'SAVE', 'SUBSTITUTION']);

/**
 * The engine's explained key events up to the replay clock, newest first, with fatigue notes where the recorded events
 * link a tiring player's lost ball to an opponent shot. Selecting one rewinds to just before it. By default only goals,
 * saves, substitutions and events behind a turning point are listed; "Show all" lists everything the engine recorded.
 */
export function KeyMoments({ events, notes = [], players, turningEventIds, onSeek }: {
  events: KeyEvent[];
  notes?: FatigueNote[];
  players: PlayerLookup;
  /** Events that a turning point listed so far is built from. */
  turningEventIds?: ReadonlySet<string>;
  onSeek: (second: number) => void;
}) {
  const trn = useT();
  const [showAll, setShowAll] = useState(false);
  const name = (id: string) => {
    const p = players.get(id);
    return p ? `#${p.number} ${p.name}` : id;
  };
  const rows: Row[] = [
    ...events.map((k) => ({
      key: k.eventId, second: k.second, seekTo: k.second - 4, teamId: k.teamId, label: EVENT_LABEL[k.type],
      goal: k.type === 'GOAL', fatigue: false, who: name(k.actorId), text: eventExplanations(k, trn),
      highlight: HIGHLIGHT_TYPES.has(k.type) || (turningEventIds?.has(k.eventId) ?? false),
    })),
    ...notes.map((n) => ({
      key: `fatigue-${n.actorId}-${n.lostAt}`, second: n.at, seekTo: n.lostAt - 4, teamId: n.teamId, label: trn("Fatigue"),
      goal: false, fatigue: true, who: name(n.actorId), text: n.text, highlight: false,
    })),
  ].sort((a, b) => a.second - b.second);
  if (rows.length === 0) {
    return (
      <Text textStyle="caption" color="ink.secondary" py="6" textAlign="center">{trn("Key moments appear here as the match unfolds.")}</Text>
    );
  }
  const shown = showAll ? rows : rows.filter((k) => k.highlight);
  const hidden = rows.length - shown.length;
  return (
    <Stack gap="2">
      {(hidden > 0 || showAll) && (
        <HStack justify="space-between" gap="2" wrap="wrap">
          <Text textStyle="caption" color="ink.secondary">
            {showAll ? trn("All {0} recorded moments", [rows.length]) : trn("Goals, saves, substitutions and turning points")}
          </Text>
          <Button size="xs" rounded="full" variant="outline" className="pressable" aria-pressed={showAll} onClick={() => setShowAll(!showAll)}>
            {showAll ? trn("Show highlights only") : trn("Show all ({0})", [rows.length])}
          </Button>
        </HStack>
      )}
      {shown.length === 0 && (
        <Text textStyle="caption" color="ink.secondary" py="4" textAlign="center">{trn("No goals, saves or substitutions yet.")}</Text>
      )}
      <Stack as="ol" gap="1" listStyleType="none" m="0" p="0">
        {[...shown].reverse().map((k) => (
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
    </Stack>
  );
}
