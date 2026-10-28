import { Box, HStack, Stack, Text } from '@chakra-ui/react';
import type { PerTeam } from '@tactical-arena/contracts';
import type { MatchStats } from '@/lib/replay';

const pct = (part: number, whole: number) => (whole > 0 ? Math.round((100 * part) / whole) : 0);

function Row({ label, blue, red, share }: { label: string; blue: string; red: string; share: PerTeam<number> }) {
  const total = share.blue + share.red;
  const blueShare = total > 0 ? (100 * share.blue) / total : 50;
  return (
    <Stack gap="1.5">
      <HStack justify="space-between" textStyle="caption">
        <Text fontWeight="600" fontVariantNumeric="tabular-nums">
          {blue}
        </Text>
        <Text color="ink.secondary">{label}</Text>
        <Text fontWeight="600" fontVariantNumeric="tabular-nums">
          {red}
        </Text>
      </HStack>
      <HStack gap="1" h="1.5">
        <Box h="full" rounded="full" bg="team.blue" style={{ width: `${blueShare}%` }} />
        <Box h="full" rounded="full" bg="team.red" flex="1" />
      </HStack>
    </Stack>
  );
}

/** Totals over the rounds already played in the replay. */
export function StatsTable({ stats, rounds }: { stats: MatchStats; rounds: number }) {
  if (rounds === 0) {
    return (
      <Text textStyle="caption" color="ink.secondary" py="6" textAlign="center">
        Statistics appear after the first round (9′).
      </Text>
    );
  }
  const s = stats;
  const possession = { blue: pct(s.possessionSeconds.blue, s.possessionSeconds.blue + s.possessionSeconds.red), red: 0 };
  possession.red = 100 - possession.blue;
  const passing = { blue: pct(s.passesCompleted.blue, s.passesAttempted.blue), red: pct(s.passesCompleted.red, s.passesAttempted.red) };
  return (
    <Stack gap="4">
      <Text textStyle="caption" color="ink.secondary">
        After {rounds} of 10 rounds ({rounds * 9}′)
      </Text>
      <Row label="Possession" blue={`${possession.blue}%`} red={`${possession.red}%`} share={possession} />
      <Row label="Shots" blue={String(s.shots.blue)} red={String(s.shots.red)} share={s.shots} />
      <Row label="On target" blue={String(s.shotsOnTarget.blue)} red={String(s.shotsOnTarget.red)} share={s.shotsOnTarget} />
      <Row
        label="Chance quality (not xG)"
        blue={s.chanceQuality.blue.toFixed(2)}
        red={s.chanceQuality.red.toFixed(2)}
        share={s.chanceQuality}
      />
      <Row
        label="Passes completed"
        blue={`${s.passesCompleted.blue} · ${passing.blue}%`}
        red={`${s.passesCompleted.red} · ${passing.red}%`}
        share={s.passesCompleted}
      />
      <Row label="Corners" blue={String(s.corners.blue)} red={String(s.corners.red)} share={s.corners} />
      <Row label="Fouls" blue={String(s.foulsCommitted.blue)} red={String(s.foulsCommitted.red)} share={s.foulsCommitted} />
    </Stack>
  );
}
