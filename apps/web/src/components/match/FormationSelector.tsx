'use client';

import { useT } from '@/i18n/provider';
import { Box, Button, HStack, Spinner, Stack, Text, Wrap, chakra } from '@chakra-ui/react';
import type { FormationLabel, PublicPlayer, TeamId } from '@tactical-arena/contracts';
import { useState, type ReactNode } from 'react';
import { PitchSurface, PlayerToken, shirtNumber, shortName, toSvgUpright } from '@/components/pitch/Pitch';
import { FORMATION_NAME, FORMATIONS } from '@/lib/formations';
import { applyLineup, isNatural, lineupProblem, naturalLineup, replaceInSlot, suitability, swapSlots } from '@/lib/lineup';
import { allRatings } from '@/lib/ratings';
import { toSvg } from '@/lib/pitchGeometry';
import { separate } from '@/lib/tokenLayout';
import { Disclosure } from '@/components/ui/Disclosure';
import { PitchLoading } from '@/components/pitch/PitchLoading';

const SlotButton = chakra('button');

type Place = (x: number, y: number) => { cx: number; cy: number };

/**
 * A line-up pitch: landscape on wide screens, upright with larger tokens below them, so names stay readable on a
 * phone. {@code draw} places the tokens with the given mapping and token scale.
 */
function LineupPitch({ label, draw }: { label: string; draw: (place: Place, scale: number) => ReactNode }) {
  return (
    <>
      <Box rounded="xl" overflow="hidden" display={{ base: 'none', lg: 'block' }}>
        <PitchSurface label={label}>{draw(toSvg, 1.2)}</PitchSurface>
      </Box>
      <Box rounded="xl" overflow="hidden" display={{ base: 'block', lg: 'none' }} w="full" maxW="md" mx="auto">
        <PitchSurface label={label} upright>{draw(toSvgUpright, 1.9)}</PitchSurface>
      </Box>
    </>
  );
}

/** What the next tap does: inspect (the default), move the inspected player to another slot, or bring a substitute on. */
type Mode = { kind: 'inspect' } | { kind: 'move'; slot: number } | { kind: 'substitute'; slot: number } | { kind: 'bringOn'; id: string };
type Selection = { slot: number } | { benchId: string } | null;

/** One rating as a bar out of 100, with the difference from the slot's natural player when it matters for the slot. */
function RatingBar({ label, value, keyRating, delta }: { label: string; value: number; keyRating: boolean; delta?: number }) {
  const trn = useT();
  return (
    <HStack gap="2" textStyle="caption" fontWeight={keyRating ? '600' : '400'} color={keyRating ? 'ink.primary' : 'ink.secondary'}>
      <Text minW="24" truncate>{label}</Text>
      <Box flex="1" h="1.5" rounded="full" bg="blackAlpha.100" _dark={{ bg: 'whiteAlpha.200' }} overflow="hidden" minW="12"
        role="meter" aria-valuemin={0} aria-valuemax={100} aria-valuenow={value} aria-label={label}>
        <Box h="full" w={`${value}%`} rounded="full" bg={keyRating ? 'accent' : 'ink.secondary'} opacity={keyRating ? 1 : 0.45} />
      </Box>
      <Text minW="6" textAlign="right" fontVariantNumeric="tabular-nums">{value}</Text>
      <Text minW="8" textAlign="right" fontVariantNumeric="tabular-nums"
        color={delta === undefined || delta === 0 ? 'ink.secondary' : delta > 0 ? 'green.600' : 'orange.600'}
        _dark={{ color: delta === undefined || delta === 0 ? 'ink.secondary' : delta > 0 ? 'green.300' : 'orange.300' }}>
        {delta === undefined ? '' : trn(delta > 0 ? `+${delta}` : String(delta))}
      </Text>
    </HStack>
  );
}

/** A player's card: who he is, every rating as a bar, and how he compares with the player picked for this slot. */
function PlayerCard({ player, slotPosition, reference, energy, actions, onClose }: {
  player: PublicPlayer;
  /** The position of the slot he would play; his own position when he is on the bench. */
  slotPosition: PublicPlayer['position'];
  /** The player the formation picked for this slot, to compare with; null on the bench. */
  reference: PublicPlayer | null;
  energy?: number;
  actions: { label: string; onClick: () => void; disabled?: boolean; hint?: string | null }[];
  onClose: () => void;
}) {
  const trn = useT();
  const deltas = reference && reference.id !== player.id
    ? new Map(suitability(player, reference, slotPosition, trn).map((s) => [s.short, s.delta])) : null;
  const rows = allRatings(player.attributes, slotPosition, trn);
  const out = reference !== null && player.naturalPosition !== slotPosition;
  return (
    <Stack gap="2.5" p="3" rounded="xl" borderWidth="1px" borderColor="hairline" role="group" aria-live="polite" aria-label={trn("Player card")}>
      <HStack justify="space-between" align="start" gap="2">
        <Stack gap="0.5" minW="0">
          <Text fontWeight="700" truncate>{trn("#{0} {1}", [shirtNumber(player.id), player.name])}</Text>
          <Text textStyle="caption" color="ink.secondary">
            {reference
              ? trn("Natural {0} · plays {1} here", [trn(player.naturalPosition), trn(slotPosition)])
              : trn("Natural {0} · on the bench", [trn(player.naturalPosition)])}
          </Text>
        </Stack>
        <Button size="xs" variant="ghost" rounded="full" onClick={onClose} aria-label={trn("Close the player card")}>{trn("Close")}</Button>
      </HStack>
      {out && (
        <Text textStyle="caption" fontWeight="600" px="2" py="1" rounded="lg" bg="orange.500/10" color="orange.700" _dark={{ color: 'orange.300' }}>
          {trn("Out of position: a natural {0} playing {1}.", [trn(player.naturalPosition), trn(slotPosition)])}
        </Text>
      )}
      {energy !== undefined && <RatingBar label={trn("Energy")} value={energy} keyRating={energy < 60} />}
      <Stack gap="1">
        {rows.map((r) => (
          <RatingBar key={r.attribute} label={r.full} value={r.value} keyRating={r.key} delta={r.key ? deltas?.get(r.short) : undefined} />
        ))}
      </Stack>
      <Text textStyle="caption" color="ink.secondary" fontSize="11px">
        {deltas && reference
          ? trn("Bold ratings matter most for {0}; +/− compares him with {1}, picked for this slot.", [trn(slotPosition), reference.name])
          : trn("Bold ratings matter most for {0}.", [trn(slotPosition)])}
      </Text>
      {actions.length > 0 && (
        <Wrap gap="2">
          {actions.map((a) => (
            <Button key={a.label} size="xs" rounded="full" variant="outline" className="pressable" disabled={a.disabled}
              title={a.hint ? trn(a.hint) : undefined} onClick={a.onClick}>{trn(a.label)}</Button>
          ))}
        </Wrap>
      )}
      {actions.map((a) => a.disabled && a.hint ? <Text key={a.label} textStyle="caption" color="ink.secondary">{trn(a.hint)}</Text> : null)}
    </Stack>
  );
}

/**
 * Formation and lineup for one side (D-089, D-093, D-094). Tapping a player opens his card and never moves him; from
 * the card he can be moved to another slot or replaced from the bench. A player plays the position of the slot he
 * stands in, with his own ratings. The keeper stays in goal and can only be replaced by the bench keeper.
 */
export function FormationSelector({ team, formation, slots, lineup, bench = [], players = [], energy, inMatch = false,
  substituteBlock = null, collapsibleLineup = false, onFormation, onLineup, onSubstitute }: {
  team: TeamId;
  formation: FormationLabel;
  /** The players the formation picks for its slots, in slot order (spots, positions and reference ratings); empty while loading. */
  slots: PublicPlayer[];
  /** Who stands in each slot, by id; undefined for the players picked for the formation. */
  lineup: string[] | undefined;
  /** Substitutes who can still come on. */
  bench?: PublicPlayer[];
  /**
   * Every other player the lineup may name: the eleven on the pitch during a match, or the whole bench before kick-off.
   * {@code bench} lists only who is still available, so a substitute already put in a slot is found here.
   */
  players?: PublicPlayer[];
  /** Energy in percent, during a match. */
  energy?: (id: string) => number;
  /** During a match a bench player comes on as a substitution; before kick-off he simply starts. */
  inMatch?: boolean;
  /** Why no substitution can be made now, or null. */
  substituteBlock?: string | null;
  /** The pitch, the slot list and the bench sit behind a closed "Lineup and bench" disclosure (the formation stays in view). */
  collapsibleLineup?: boolean;
  onFormation?: (formation: FormationLabel) => void;
  onLineup: (lineup: string[] | undefined) => void;
  /** During a match: {@code inId} comes on in {@code slot} for whoever stands there. */
  onSubstitute?: (slot: number, inId: string) => void;
}) {
  const trn = useT();
  const [selection, setSelection] = useState<Selection>(null);
  const [mode, setMode] = useState<Mode>({ kind: 'inspect' });
  const known = [...players, ...bench];
  const fielded = applyLineup(slots, lineup, known, trn);
  const current = lineup ?? naturalLineup(slots, trn);
  const outOfPosition = fielded.filter((p) => p.position !== p.naturalPosition);
  const problem = inMatch ? null : lineupProblem(slots, lineup, known, trn);
  const label = (p: PublicPlayer) => `#${shirtNumber(p.id)} ${p.name}`;
  const close = () => {
    setSelection(null);
    setMode({ kind: 'inspect' });
  };

  const setLineup = (next: string[]) => onLineup(!inMatch && isNatural(slots, next, trn) ? undefined : next);
  const replace = (slot: number, id: string) => {
    if (inMatch && onSubstitute) onSubstitute(slot, id);
    else setLineup(replaceInSlot(current, slot, id, trn));
  };
  const canReplace = (slot: number, p: PublicPlayer) => (slot === 0) === p.goalkeeper;

  const tapSlot = (slot: number) => {
    if (mode.kind === 'move') {
      if (slot !== 0 && slot !== mode.slot) setLineup(swapSlots(current, mode.slot, slot, trn));
      close();
      return;
    }
    if (mode.kind === 'bringOn') {
      const p = bench.find((b) => b.id === mode.id);
      if (p && canReplace(slot, p)) replace(slot, p.id);
      close();
      return;
    }
    setMode({ kind: 'inspect' });
    setSelection({ slot });
  };
  const tapBench = (id: string) => {
    if (mode.kind === 'substitute') {
      const p = bench.find((b) => b.id === id);
      if (p && canReplace(mode.slot, p)) replace(mode.slot, id);
      close();
      return;
    }
    setMode({ kind: 'inspect' });
    setSelection({ benchId: id });
  };

  const selectedSlot = selection && 'slot' in selection ? selection.slot : null;
  const selectedBench = selection && 'benchId' in selection ? bench.find((b) => b.id === selection.benchId) ?? null : null;
  const replaceLabel = inMatch ? 'Substitute' : 'Start a bench player instead';
  const hint = mode.kind === 'move' ? trn("Tap the slot to move {0} to. The player there takes his place.", [fielded[mode.slot]?.name ?? ''])
    : mode.kind === 'substitute' ? trn("Tap a bench player to bring on for {0}.", [fielded[mode.slot]?.name ?? ''])
      : mode.kind === 'bringOn' ? trn("Tap the player {0} replaces.", [bench.find((b) => b.id === mode.id)?.name ?? ''])
        : null;

  const lineupSection = (
    <>
          <LineupPitch label={trn("{0} lineup in {1}", [team === 'BLUE' ? trn("Blue") : trn("Red"), trn(FORMATION_NAME[formation] ?? formation)])}
            draw={(place, scale) => fielded.map((p, slot) => {
                const { cx, cy } = place(slots[slot].x, slots[slot].y);
                const out = p.position !== p.naturalPosition;
                const target = mode.kind === 'move' ? slot !== 0 && slot !== mode.slot
                  : mode.kind === 'bringOn' ? canReplace(slot, bench.find((b) => b.id === mode.id) ?? p) : false;
                return (
                  <g key={slot} role="button" tabIndex={0}
                    aria-label={trn("{0} slot: {1}{2}", [trn(slots[slot].position), label(p), out ? trn(", natural {0}", [trn(p.naturalPosition)]) : ''])}
                    aria-pressed={selectedSlot === slot}
                    style={{ cursor: 'pointer' }}
                    onClick={() => tapSlot(slot)}
                    onKeyDown={(e) => (e.key === 'Enter' || e.key === ' ') && (e.preventDefault(), tapSlot(slot))}>
                    {(selectedSlot === slot || target) && (
                      <circle cx={cx} cy={cy} r={24 * scale} fill="none" stroke="white" strokeWidth={3 * scale} strokeDasharray={target ? '5 4' : undefined} />
                    )}
                    {out && <circle cx={cx} cy={cy} r={20 * scale} fill="none" stroke="#f97316" strokeWidth={2.5 * scale} strokeDasharray="4 3" />}
                    <PlayerToken cx={cx} cy={cy} teamId={team} number={shirtNumber(p.id)} label={shortName(p.name)} scale={scale}
                      title={`${trn(slots[slot].position)}: ${label(p)}`} />
                  </g>
                );
              })} />
          {hint ? (
            <HStack gap="2" p="2" rounded="lg" bg="accent/10" role="status" justify="space-between">
              <Text textStyle="caption" fontWeight="600">{hint}</Text>
              <Button size="xs" variant="ghost" rounded="full" onClick={close}>{trn("Cancel")}</Button>
            </HStack>
          ) : (
            <Text textStyle="caption" color="ink.secondary">{trn("Tap a player to see his ratings. From his card you can move him to another slot or bring on a substitute. A player plays the position of the slot he stands in, with his own ratings.")}</Text>
          )}

          {selectedSlot !== null && fielded[selectedSlot] && mode.kind === 'inspect' && (
            <PlayerCard player={fielded[selectedSlot]} slotPosition={slots[selectedSlot].position} reference={slots[selectedSlot]}
              energy={energy?.(fielded[selectedSlot].id)} onClose={close}
              actions={[
                ...(selectedSlot === 0 ? [] : [{ label: 'Move to another slot', onClick: () => setMode({ kind: 'move', slot: selectedSlot }) }]),
                ...(bench.length ? [{
                  label: replaceLabel, onClick: () => setMode({ kind: 'substitute', slot: selectedSlot }),
                  disabled: inMatch && substituteBlock !== null, hint: inMatch ? substituteBlock : null,
                }] : []),
              ]} />
          )}

          <Stack as="ul" gap="0" listStyleType="none" m="0" p="0" aria-label={trn("Lineup by slot")}>
            {fielded.map((p, slot) => {
              const out = p.position !== p.naturalPosition;
              return (
                <Box as="li" key={slot}>
                  <SlotButton w="full" textAlign="left" px="2" py="1.5" rounded="lg"
                    aria-pressed={selectedSlot === slot} cursor="pointer"
                    bg={selectedSlot === slot ? 'accent/10' : 'transparent'}
                    _hover={{ bg: 'blackAlpha.50', _dark: { bg: 'whiteAlpha.100' } }}
                    onClick={() => tapSlot(slot)}>
                    <HStack gap="2" textStyle="caption">
                      <Text fontFamily="mono" color="ink.secondary" minW="7">{trn(slots[slot].position)}</Text>
                      <Text fontWeight="600" truncate>{trn(label(p))}</Text>
                      {out && (
                        <Text as="span" fontSize="11px" fontWeight="600" px="1.5" rounded="full" bg="orange.500/15" color="orange.700"
                          _dark={{ color: 'orange.300' }} flexShrink="0">{trn("Natural {0}", [trn(p.naturalPosition)])}</Text>
                      )}
                      {energy && <Text color="ink.secondary" ml="auto" flexShrink="0" fontVariantNumeric="tabular-nums">{trn("{0}%", [energy(p.id)])}</Text>}
                    </HStack>
                  </SlotButton>
                </Box>
              );
            })}
          </Stack>

          {bench.length > 0 && (
            <Stack gap="1.5">
              <Text textStyle="caption" fontWeight="600">{trn("Bench")}</Text>
              <Wrap gap="1.5" role="group" aria-label={trn("Bench")}>
                {bench.map((p) => {
                  const target = mode.kind === 'substitute' && canReplace(mode.slot, p);
                  const dim = mode.kind === 'substitute' && !target;
                  return (
                    <Button key={p.id} size="xs" rounded="full" variant={selectedBench?.id === p.id || target ? 'solid' : 'outline'}
                      opacity={dim ? 0.45 : 1} aria-pressed={selectedBench?.id === p.id} className="pressable" onClick={() => tapBench(p.id)}>
                      {trn("#{0} {1} · {2}", [shirtNumber(p.id), shortName(p.name), trn(p.position)])}
                    </Button>
                  );
                })}
              </Wrap>
            </Stack>
          )}

          {selectedBench && mode.kind === 'inspect' && (
            <PlayerCard player={selectedBench} slotPosition={selectedBench.position} reference={null} onClose={close}
              actions={[{
                label: inMatch ? 'Bring him on' : 'Start him', onClick: () => setMode({ kind: 'bringOn', id: selectedBench.id }),
                disabled: inMatch && substituteBlock !== null, hint: inMatch ? substituteBlock : null,
              }]} />
          )}

          {outOfPosition.length > 0 && (
            <Stack gap="1" p="3" rounded="xl" bg="orange.500/10" role="status">
              <Text textStyle="caption" fontWeight="600">{trn("Out of position")}</Text>
              {outOfPosition.map((p) => {
                const slot = fielded.indexOf(p);
                const ratings = suitability(p, slots[slot], p.position, trn);
                const worst = ratings.length ? ratings.reduce((a, b) => (b.delta < a.delta ? b : a)) : null;
                return (
                  <Text key={p.id} textStyle="caption">{worst
                    ? trn('{0} plays {1} (natural {2}); weakest for the slot: {3} {4} vs {5} for {6}.', [label(p), trn(p.position), trn(p.naturalPosition), worst.full, worst.value, worst.natural, label(slots[slot])])
                    : trn("Out of position: a natural {0} playing {1}.", [trn(p.naturalPosition), trn(p.position)])}</Text>
                );
              })}
              {!inMatch && (
                <Button size="xs" variant="outline" rounded="full" alignSelf="start" className="pressable" onClick={() => onLineup(undefined)}>{trn("Restore the natural lineup")}</Button>
              )}
            </Stack>
          )}
          {problem && <Text textStyle="caption" color="red.500" role="alert">{trn(problem)}</Text>}
    </>
  );

  return (
    <Stack gap="3">
      {onFormation && (
        <Stack gap="1.5">
          <Text textStyle="caption" color="ink.secondary">{trn("Formation")}</Text>
          <Wrap gap="1.5" role="group" aria-label={trn("Formation")}>
            {FORMATIONS.map((f) => (
              <Button key={f} size="xs" rounded="full" variant={f === formation ? 'solid' : 'outline'} aria-pressed={f === formation}
                className="pressable" onClick={() => onFormation(f)}>
                {trn(FORMATION_NAME[f] ?? f)}
              </Button>
            ))}
          </Wrap>
        </Stack>
      )}

      {slots.length > 0 && (collapsibleLineup ? (
        <Disclosure label={trn("Lineup and bench")}
          status={problem ? trn("needs attention") : outOfPosition.length ? trn("{0} out of position", [outOfPosition.length]) : null}>
          <Stack gap="3">{lineupSection}</Stack>
        </Disclosure>
      ) : lineupSection)}
      {/* The slots arrive from the API; until then say so rather than show an empty pitch. */}
      {slots.length === 0 && (collapsibleLineup ? (
        <HStack gap="2" role="status">
          <Spinner size="xs" color="ink.secondary" />
          <Text textStyle="caption" color="ink.secondary">{trn("Loading line-up…")}</Text>
        </HStack>
      ) : (
        <>
          <Box display={{ base: 'none', lg: 'block' }}><PitchLoading label={trn("Loading line-up…")} /></Box>
          <Box display={{ base: 'block', lg: 'none' }} w="full" maxW="md" mx="auto"><PitchLoading label={trn("Loading line-up…")} upright /></Box>
        </>
      ))}
    </Stack>
  );
}

/**
 * The other side's eleven as they stood at the end of the last round (or at kick-off), with names, so a targeted order
 * can be aimed at a face rather than a name in a list. Tap a player to pick him.
 */
export function OpponentBoard({ team, players, selectable, selected, onPick, atKickoff = false }: {
  team: TeamId;
  /** Positions are the formation's at kick-off rather than where the last round left them. */
  atKickoff?: boolean;
  players: PublicPlayer[];
  /** Which players the current targeted order may name. */
  selectable: (p: PublicPlayer) => boolean;
  selected: string | null;
  onPick: (id: string) => void;
}) {
  const trn = useT();
  return (
    <Stack gap="1.5">
      <LineupPitch label={trn("{0} players with names", [team === 'BLUE' ? trn("Blue") : trn("Red")])}
        draw={(place, scale) => {
          // End-of-round spots can bunch up; spread them just enough for names to stay apart (display only).
          const at = separate(players.map((p) => ({ id: p.id, ...place(p.x, p.y) })), null, 24, 46 * scale, 60 * scale);
          return players.map((p) => {
            const { cx, cy } = at.get(p.id)!;
            const can = selectable(p);
            return (
              <g key={p.id} role="button" tabIndex={can ? 0 : -1} aria-disabled={!can} aria-pressed={selected === p.id}
                aria-label={trn("{0}, {1}", [`#${shirtNumber(p.id)} ${p.name}`, trn(p.position)])}
                style={{ cursor: can ? 'pointer' : 'default' }}
                onClick={() => can && onPick(p.id)}
                onKeyDown={(e) => can && (e.key === 'Enter' || e.key === ' ') && (e.preventDefault(), onPick(p.id))}>
                {selected === p.id && <circle cx={cx} cy={cy} r={24 * scale} fill="none" stroke="white" strokeWidth={3 * scale} />}
                <PlayerToken cx={cx} cy={cy} teamId={team} number={shirtNumber(p.id)} label={shortName(p.name)} faded={!can} scale={scale}
                  title={`${trn(p.position)}: #${shirtNumber(p.id)} ${p.name}`} />
              </g>
            );
          });
        }} />
      <Text textStyle="caption" color="ink.secondary">
        {atKickoff
          ? trn("Their line-up at kick-off. Tap a player to aim your targeted order at him.")
          : trn("Where they stood when the last round ended. Tap a player to aim your targeted order at him.")}
      </Text>
    </Stack>
  );
}
