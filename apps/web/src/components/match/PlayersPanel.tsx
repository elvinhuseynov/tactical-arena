'use client';

import { useT } from '@/i18n/provider';
import { Box, Grid, HStack, Stack, Text } from '@chakra-ui/react';
import type { PublicPlayer, TeamId } from '@tactical-arena/contracts';
import type { PlayerEnergy } from '@/lib/fatigue';
import { TEAM_NAME } from '@/lib/matchText';
import { clock } from '@/lib/replay';
import { keyRatings, ratingsText } from '@/lib/ratings';

/** Compact energy bar with its value; orange once the engine has reported the player tiring. */
export function EnergyMeter({ energy, label }: { energy: PlayerEnergy; label: string }) {
  const trn = useT();
  const tiring = energy.tiringSince !== null;
  return (
    <HStack gap="2" minW="0">
      <Box
        role="meter"
        aria-label={trn("{0} energy", [label])}
        aria-valuemin={0}
        aria-valuemax={100}
        aria-valuenow={energy.percent}
        aria-valuetext={`${energy.percent}%${tiring ? trn(', tiring') : ''}`}
        flex="1"
        minW="6"
        h="1.5"
        rounded="full"
        bg="blackAlpha.100"
        _dark={{ bg: 'whiteAlpha.200' }}
        overflow="hidden"
      >
        <Box h="full" rounded="full" bg={tiring ? 'orange.500' : 'green.500'} style={{ width: `${energy.percent}%` }} />
      </Box>
      <Text textStyle="caption" fontVariantNumeric="tabular-nums" minW="8" textAlign="right" color={tiring ? 'orange.600' : 'ink.secondary'} _dark={tiring ? { color: 'orange.300' } : undefined}>
        {trn(energy.percent)}%
      </Text>
    </HStack>
  );
}

export function TiringBadge() {
  const trn = useT();
  return (
    <Text
      as="span"
      textStyle="caption"
      fontSize="11px"
      fontWeight="600"
      px="1.5"
      rounded="full"
      bg="orange.500/15"
      color="orange.700"
      _dark={{ color: 'orange.300' }}
      flexShrink="0"
    >{trn("Tiring")}</Text>
  );
}

function TeamList({ team, players, numbers, energy }: {
  team: TeamId;
  players: PublicPlayer[];
  numbers: Map<string, number>;
  energy: (id: string) => PlayerEnergy;
}) {
  const trn = useT();
  const tiring = players.filter((p) => energy(p.id).tiringSince !== null).length;
  return (
    <Stack gap="1.5" minW="0">
      <HStack gap="2" justify="space-between">
        <HStack gap="2">
          <Box w="2.5" h="2.5" rounded="full" bg={team === 'BLUE' ? 'team.blue' : 'team.red'} />
          <Text fontWeight="600">{trn(TEAM_NAME[team])}</Text>
        </HStack>
        <Text textStyle="caption" color={tiring ? 'orange.600' : 'ink.secondary'} _dark={tiring ? { color: 'orange.300' } : undefined}>
          {trn(tiring ? trn("{0} tiring", [tiring]) : trn("No one tiring"))}
        </Text>
      </HStack>
      <Stack as="ul" gap="0" listStyleType="none" m="0" p="0">
        {players.map((p) => {
          const e = energy(p.id);
          const n = numbers.get(p.id) ?? 0;
          // Two position ratings plus stamina fit the narrow sidebar; the full set is in the row's title and label.
          const ratings = keyRatings(p, trn).filter((r, i) => i < 2 || r.short === trn('STA'));
          return (
            <Grid
              as="li"
              key={p.id}
              templateColumns="1.5rem minmax(0, 1fr) minmax(4.75rem, 7rem)"
              gap="2"
              alignItems="center"
              py="1.5"
              borderTopWidth="1px"
              borderColor="hairline"
              title={trn("#{0} {1} · {2} · {3} · energy {4}%{5}", [n, p.name, trn(p.position), ratingsText(p, trn), e.percent, e.tiringSince !== null ? trn(", tiring since {0}", [clock(e.tiringSince)]) : ''])}
            >
              <Text textStyle="caption" fontFamily="mono" color="ink.secondary" textAlign="right">
                {trn(n)}
              </Text>
              <Stack gap="0" minW="0">
                <HStack gap="1.5" minW="0">
                  <Text textStyle="caption" fontWeight="600" truncate>
                    {p.name}
                  </Text>
                  <Text textStyle="caption" color="ink.secondary" flexShrink="0">
                    {trn(p.position)}
                  </Text>
                  {e.tiringSince !== null && <TiringBadge />}
                </HStack>
                <Text textStyle="caption" fontSize="11px" color="ink.secondary" fontFamily="mono" whiteSpace="pre" truncate aria-label={ratingsText(p, trn)}>
                  {trn(ratings.map((r) => `${r.short} ${r.value}`).join('  '))}
                </Text>
              </Stack>
              <EnergyMeter energy={e} label={`#${n} ${p.name}`} />
            </Grid>
          );
        })}
      </Stack>
    </Stack>
  );
}

/**
 * Both squads with public ratings (D-005) and energy as last recorded by the engine: at kick-off, at each round's end,
 * and when a player starts tiring. Values are never estimated between those readings.
 */
export function PlayersPanel({ players, numbers, energy }: {
  players: PublicPlayer[];
  numbers: Map<string, number>;
  energy: (id: string) => PlayerEnergy;
}) {
  const trn = useT();
  const byNumber = (team: TeamId) =>
    players.filter((p) => p.teamId === team).sort((a, b) => (numbers.get(a.id) ?? 0) - (numbers.get(b.id) ?? 0));
  return (
    <Stack gap="4">
      <Text textStyle="caption" color="ink.secondary">{trn("Energy as last recorded: at kick-off, the end of each round, and when a player starts tiring.")}</Text>
      <TeamList team="BLUE" players={byNumber('BLUE')} numbers={numbers} energy={energy} />
      <TeamList team="RED" players={byNumber('RED')} numbers={numbers} energy={energy} />
    </Stack>
  );
}
