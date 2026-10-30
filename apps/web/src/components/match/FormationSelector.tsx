'use client';

import { useT } from '@/i18n/provider';
import { Box, Button, HStack, Stack, Text, Wrap, chakra } from '@chakra-ui/react';
import type { FormationLabel, PublicPlayer, TeamId } from '@tactical-arena/contracts';
import { useState } from 'react';
import { PitchSurface, PlayerToken } from '@/components/pitch/Pitch';
import {
  applyLineup, isNatural, lineupProblem, naturalLineup, PLANNED_FORMATIONS, suitability, SUPPORTED_FORMATIONS, swapSlots,
} from '@/lib/lineup';
import { ratingsText } from '@/lib/ratings';
import { toSvg } from '@/lib/pitchGeometry';

const shirt = (id: string) => Number(id.split('-').at(-1)) || 0;
const SlotButton = chakra('button');

/**
 * Formation and lineup for one side (D-089). Tap a player, then another outfielder, to swap them; the keeper stays in
 * goal. A player plays the position of the slot he stands in, with his own ratings. Only the formations the engine
 * plays can be chosen.
 */
export function FormationSelector({ team, formation, squad, lineup, onFormation, onLineup }: {
  team: TeamId;
  formation: FormationLabel;
  /** The side's generated players in slot order, as picked for {@code formation}; empty while loading. */
  squad: PublicPlayer[];
  lineup: string[] | undefined;
  onFormation: (formation: FormationLabel) => void;
  onLineup: (lineup: string[] | undefined) => void;
}) {
  const trn = useT();
  const [selected, setSelected] = useState<number | null>(null);
  const fielded = applyLineup(squad, lineup, trn);
  const current = lineup ?? naturalLineup(squad, trn);
  const outOfPosition = fielded.filter((p) => p.position !== p.naturalPosition);
  const problem = lineupProblem(squad, lineup, trn);

  const pick = (slot: number) => {
    if (slot === 0) return;
    if (selected === null || selected === slot) {
      setSelected(selected === slot ? null : slot);
      return;
    }
    const next = swapSlots(current, selected, slot, trn);
    onLineup(isNatural(squad, next, trn) ? undefined : next);
    setSelected(null);
  };

  const label = (p: PublicPlayer) => `#${shirt(p.id)} ${p.name}`;
  const inspected = selected !== null ? fielded[selected] : null;

  return (
    <Stack gap="3">
      <Stack gap="1.5">
        <Text textStyle="caption" color="ink.secondary">{trn("Formation")}</Text>
        <Wrap gap="1.5" role="group" aria-label={trn("Formation")}>
          {SUPPORTED_FORMATIONS.map((f) => (
            <Button key={f} size="xs" rounded="full" variant={f === formation ? 'solid' : 'outline'} aria-pressed={f === formation}
              className="pressable" onClick={() => onFormation(f)}>
              {trn(f)}
            </Button>
          ))}
          {PLANNED_FORMATIONS.map((f) => (
            <Button key={f} size="xs" rounded="full" variant="outline" disabled title={trn("Not supported by the engine yet")}>
              {trn(f)}
            </Button>
          ))}
        </Wrap>
        <Text textStyle="caption" color="ink.secondary" fontSize="11px">{trn("{0}: planned, not yet supported by the engine.", [PLANNED_FORMATIONS.join(', ')])}</Text>
      </Stack>

      {squad.length > 0 && (
        <>
          <Box rounded="xl" overflow="hidden">
            <PitchSurface label={trn("{0} lineup in {1}", [team === 'BLUE' ? trn("Blue") : trn("Red"), formation])}>
              {fielded.map((p, slot) => {
                const { cx, cy } = toSvg(squad[slot].x, squad[slot].y);
                const out = p.position !== p.naturalPosition;
                return (
                  <g key={slot} role="button" tabIndex={slot === 0 ? -1 : 0} aria-disabled={slot === 0}
                    aria-label={trn("{0} slot: {1}{2}", [trn(squad[slot].position), label(p), out ? trn(", natural {0}", [trn(p.naturalPosition)]) : ''])}
                    style={{ cursor: slot === 0 ? 'default' : 'pointer' }}
                    onClick={() => pick(slot)}
                    onKeyDown={(e) => (e.key === 'Enter' || e.key === ' ') && (e.preventDefault(), pick(slot))}>
                    {selected === slot && <circle cx={cx} cy={cy} r="24" fill="none" stroke="white" strokeWidth="3" />}
                    {out && <circle cx={cx} cy={cy} r="20" fill="none" stroke="#f97316" strokeWidth="2.5" strokeDasharray="4 3" />}
                    <PlayerToken cx={cx} cy={cy} teamId={team} number={shirt(p.id)} title={`${trn(squad[slot].position)}: ${label(p)}`} />
                  </g>
                );
              })}
            </PitchSurface>
          </Box>
          <Text textStyle="caption" color="ink.secondary">{trn("Tap a player, then another outfielder, to swap them. The keeper stays in goal. A player plays the position of the slot he stands in, with his own ratings.")}</Text>

          <Stack as="ul" gap="0" listStyleType="none" m="0" p="0" aria-label={trn("Lineup by slot")}>
            {fielded.map((p, slot) => {
              const out = p.position !== p.naturalPosition;
              return (
                <Box as="li" key={slot}>
                  <SlotButton w="full" textAlign="left" px="2" py="1.5" rounded="lg" disabled={slot === 0}
                    aria-pressed={selected === slot} cursor={slot === 0 ? 'default' : 'pointer'}
                    bg={selected === slot ? 'accent/10' : 'transparent'}
                    _hover={slot === 0 ? undefined : { bg: 'blackAlpha.50', _dark: { bg: 'whiteAlpha.100' } }}
                    onClick={() => pick(slot)}>
                    <HStack gap="2" textStyle="caption">
                      <Text fontFamily="mono" color="ink.secondary" minW="7">{trn(squad[slot].position)}</Text>
                      <Text fontWeight="600" truncate>{trn(label(p))}</Text>
                      {out && (
                        <Text as="span" fontSize="11px" fontWeight="600" px="1.5" rounded="full" bg="orange.500/15" color="orange.700"
                          _dark={{ color: 'orange.300' }} flexShrink="0">{trn("Natural {0}", [trn(p.naturalPosition)])}</Text>
                      )}
                      {slot === 0 && <Text color="ink.secondary" flexShrink="0">{trn("stays in goal")}</Text>}
                    </HStack>
                  </SlotButton>
                </Box>
              );
            })}
          </Stack>

          {inspected && selected !== null && (
            <Stack gap="1" p="3" rounded="xl" borderWidth="1px" borderColor="hairline" aria-live="polite">
              <Text textStyle="caption" fontWeight="600">{trn("{0} · natural {1} · in the {2} slot", [label(inspected), trn(inspected.naturalPosition), trn(squad[selected].position)])}</Text>
              <Text textStyle="caption" color="ink.secondary">{trn("All ratings: {0}", [ratingsText({ position: inspected.naturalPosition, attributes: inspected.attributes }, trn)])}</Text>
              {inspected.position !== inspected.naturalPosition && (
                <Text textStyle="caption">{trn("Against {0}, picked for this slot: {1}", [label(squad[selected]), suitability(inspected, squad[selected], squad[selected].position, trn)
                    .map((s) => `${s.short} ${s.value} (${s.delta >= 0 ? '+' : ''}${s.delta})`).join(' · ')])}</Text>
              )}
              <Text textStyle="caption" color="ink.secondary">{trn("Now tap another outfielder to swap with him.")}</Text>
            </Stack>
          )}

          {outOfPosition.length > 0 && (
            <Stack gap="1" p="3" rounded="xl" bg="orange.500/10" role="status">
              <Text textStyle="caption" fontWeight="600">{trn("Out of position")}</Text>
              {outOfPosition.map((p) => {
                const slot = fielded.indexOf(p);
                const worst = suitability(p, squad[slot], p.position, trn).reduce((a, b) => (b.delta < a.delta ? b : a));
                return (
                  <Text key={p.id} textStyle="caption">{trn('{0} plays {1} (natural {2}); weakest for the slot: {3} {4} vs {5} for {6}.', [label(p), trn(p.position), trn(p.naturalPosition), worst.full, worst.value, worst.natural, label(squad[slot])])}</Text>
                );
              })}
              <Button size="xs" variant="outline" rounded="full" alignSelf="start" className="pressable" onClick={() => onLineup(undefined)}>{trn("Restore the natural lineup")}</Button>
            </Stack>
          )}
          {problem && <Text textStyle="caption" color="red.500" role="alert">{trn(problem)}</Text>}
        </>
      )}
    </Stack>
  );
}
