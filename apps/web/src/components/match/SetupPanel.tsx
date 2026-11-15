'use client';

import type { UserMessage } from '@/i18n/core';

import { useT } from '@/i18n/provider';
import { Box, Button, Field, Grid, HStack, Input, NativeSelect, SegmentGroup, SimpleGrid, Stack, Text, useBreakpointValue } from '@chakra-ui/react';
import type {
  Archetype, FormationLabel, MatchSetup, PublicPlayer, SideSetup, TargetedInput, TeamId, TeamTactics,
} from '@tactical-arena/contracts';
import type { ReactNode } from 'react';
import { useDeveloperMode, useOnPrivateNetwork } from '@/lib/browserState';
import { CONTROLLERS, SQUADS, TARGETED, TEAM_NAME } from '@/lib/matchText';
import { FORMATION_NAME, FORMATIONS, isDefender } from '@/lib/formations';
import { FormationSelector, OpponentBoard } from '@/components/match/FormationSelector';
import { OrderChoice } from '@/components/match/OrderChoice';
import { ShapePreviewPitch } from '@/components/match/ShapePreviewPitch';
import { applyLineup, pool } from '@/lib/lineup';
import { ORDER_GUIDE, type OrderGuide } from '@/lib/orderGuide';
import { playerOptionLabel } from '@/lib/ratings';
import { fluidSegments } from '@/components/ui/fluidSegments';
import { useSlow } from '@/lib/useSlow';

/** Watch a whole simulated match, or play it round by round against a bot (you are Blue). */
export type MatchMode = 'watch' | 'play' | 'friend';

export function Select<T extends string>({ label, value, options, onChange }: {
  label: string;
  value: T;
  options: { value: T; label: string }[];
  onChange: (value: T) => void;
}) {
  const trn = useT();
  return (
    <Field.Root>
      <Field.Label textStyle="caption" color="ink.secondary">
        {trn(label)}
      </Field.Label>
      <NativeSelect.Root size="sm">
        <NativeSelect.Field value={value} onChange={(e) => onChange(e.currentTarget.value as T)} rounded="lg">
          {options.map((o) => (
            <option key={o.value} value={o.value}>
              {trn(o.label)}
            </option>
          ))}
        </NativeSelect.Field>
        <NativeSelect.Indicator />
      </NativeSelect.Root>
    </Field.Root>
  );
}

const entries = <T extends string>(labels: Record<T, string>) =>
  (Object.entries(labels) as [T, string][]).map(([value, label]) => ({ value, label }));

function Card({ children, gap = '4' }: { children: ReactNode; gap?: string }) {
  return (
    <Stack gap={gap} p={{ base: 4, md: 5 }} bg="surface.card" rounded="card" borderWidth="1px" borderColor="hairline">
      {children}
    </Stack>
  );
}

export type Plan = { formation?: FormationLabel; tactics: TeamTactics; targeted: TargetedInput };

/**
 * The five team orders as choice cards, the targeted order, and (with {@code formation} set) the formation. With
 * {@code preview} it also shows where the engine sends your players for these orders.
 */
export function PlanFields({ plan, opponents, onChange, preview, atKickoff = false }: {
  plan: Plan;
  /** Opposing line-up, for targeted orders; empty while it loads. */
  opponents: PublicPlayer[];
  onChange: (plan: Plan) => void;
  preview?: { squad: Archetype; formation: FormationLabel };
  /** Before kick-off the opponents stand at their formation's spots. */
  atKickoff?: boolean;
}) {
  const trn = useT();
  const canTarget = (p: PublicPlayer) => (plan.targeted.kind === 'TARGET_DEFENDER' ? isDefender(p.position) : !p.goalkeeper);
  const targets = opponents.filter(canTarget);
  return (
    <Stack gap="3">
      {plan.formation && (
        <Select
          label={trn("Formation")}
          value={plan.formation}
          options={FORMATIONS.map((f) => ({ value: f, label: FORMATION_NAME[f] ?? f }))}
          onChange={(formation) => onChange({ ...plan, formation })}
        />
      )}
      {(ORDER_GUIDE as readonly OrderGuide[]).map((guide) => (
        <OrderChoice
          key={guide.key}
          guide={guide}
          value={plan.tactics[guide.key]}
          onChange={(value) => onChange({ ...plan, tactics: { ...plan.tactics, [guide.key]: value } })}
        />
      ))}
      <SimpleGrid columns={{ base: 1, sm: 2 }} gap="3">
        <Select
          label={trn("Targeted order")}
          value={plan.targeted.kind}
          options={entries(TARGETED)}
          onChange={(kind) => onChange({ ...plan, targeted: { kind, playerId: null } })}
        />
      </SimpleGrid>
      {plan.targeted.kind !== 'NONE' && (
        <Select
          label={plan.targeted.kind === 'MARK_PLAYER' ? trn("Player to man-mark") : trn("Defender to attack")}
          value={plan.targeted.playerId ?? ''}
          options={[
            { value: '', label: targets.length ? 'Choose a player…' : 'Loading line-up…' },
            ...targets.map((p) => ({ value: p.id, label: playerOptionLabel(p, trn) })),
          ]}
          onChange={(playerId) => onChange({ ...plan, targeted: { ...plan.targeted, playerId: playerId || null } })}
        />
      )}
      {plan.targeted.kind !== 'NONE' && opponents.length > 0 && (
        <OpponentBoard team={opponents[0].teamId} players={opponents} atKickoff={atKickoff} selectable={canTarget} selected={plan.targeted.playerId}
          onPick={(playerId) => onChange({ ...plan, targeted: { ...plan.targeted, playerId } })} />
      )}
      {preview && <ShapePreviewPitch squad={preview.squad} formation={plan.formation ?? preview.formation} tactics={plan.tactics} />}
    </Stack>
  );
}

/** A targeted order must name a player; the server would reject anything else. */
export function planComplete(plan: Plan): boolean {
  return plan.targeted.kind === 'NONE' || plan.targeted.playerId !== null;
}

/**
 * One side before kick-off. A side you manage gets the full card (squad, manager, formation and lineup, your plan);
 * a bot side gets the compact one: squad, formation and manager in a row, its lineup behind a disclosure.
 * {@code preview} renders under the formation picker (the shape preview on narrow screens).
 */
function SideCard({ team, side, squad, bench, opponents, mode, compact = false, preview, onChange }: {
  team: TeamId;
  side: SideSetup;
  /** This side's generated players in slot order, for the formation selector; empty while loading. */
  squad: PublicPlayer[];
  /** Its substitutes (D-094), who may start instead. */
  bench: PublicPlayer[];
  /** The opposing side as it will be fielded, for targeted orders. */
  opponents: PublicPlayer[];
  mode: MatchMode;
  compact?: boolean;
  preview?: ReactNode;
  onChange: (side: SideSetup) => void;
}) {
  const trn = useT();
  const manual = side.controller === 'MANUAL';
  // In play mode you are Blue and Red is always a bot.
  const youFixed = mode === 'play' && team === 'BLUE';
  const controllers = mode === 'play' ? CONTROLLERS.filter((c) => c.value !== 'MANUAL') : CONTROLLERS;
  const squadSelect = <Select label={trn("Squad")} value={side.squad} options={SQUADS} onChange={(value) => onChange({ ...side, squad: value })} />;
  const managerSelect = <Select label={trn("Manager")} value={side.controller} options={controllers} onChange={(controller) => onChange({ ...side, controller })} />;
  const managerHint = (
    <Text textStyle="caption" color="ink.secondary">
      {trn(CONTROLLERS.find((c) => c.value === side.controller)?.hint)}
    </Text>
  );
  const formationSelector = (withPicker: boolean) => (
    <FormationSelector
      team={team}
      formation={side.formation}
      slots={squad}
      bench={bench.filter((p) => !side.lineup?.includes(p.id)).concat(side.lineup ? squad.filter((p) => !side.lineup!.includes(p.id)) : [])}
      players={bench}
      lineup={side.lineup}
      collapsibleLineup
      onFormation={withPicker ? (formation) => onChange({ ...side, formation }) : undefined}
      onLineup={(lineup) => onChange({ ...side, lineup })}
    />
  );
  const header = (
    <HStack gap="2.5" wrap="wrap">
      <Box w="3" h="3" rounded="full" bg={team === 'BLUE' ? 'team.blue' : 'team.red'} />
      <Text textStyle="title">{trn(TEAM_NAME[team])}</Text>
      <Text textStyle="caption" color="ink.secondary">
        {trn(team === 'BLUE' ? trn("attacks left → right") : trn("attacks right → left"))}
      </Text>
    </HStack>
  );

  if (compact) {
    return (
      <Card gap="3">
        {header}
        <SimpleGrid minChildWidth="8.5rem" gap="3">
          {squadSelect}
          <Select
            label={trn("Formation")}
            value={side.formation}
            options={FORMATIONS.map((f) => ({ value: f, label: FORMATION_NAME[f] ?? f }))}
            onChange={(formation) => onChange({ ...side, formation })}
          />
          {managerSelect}
        </SimpleGrid>
        {managerHint}
        {formationSelector(false)}
      </Card>
    );
  }

  return (
    <Card>
      {header}
      <SimpleGrid columns={{ base: 1, sm: 2 }} gap="3" alignItems="end">
        {squadSelect}
        {youFixed ? (
          <Text textStyle="caption" color="ink.secondary">
            {trn('Manager: You. You set a plan now and can change it before every round.')}
          </Text>
        ) : managerSelect}
      </SimpleGrid>
      {!youFixed && managerHint}
      {formationSelector(true)}
      {preview}
      {manual && (
        <Stack gap="3" pt="3" borderTopWidth="1px" borderColor="hairline">
          <Text textStyle="caption" fontWeight="600">
            {trn(mode === 'play' ? trn("Your plan for the first nine minutes") : trn("Your plan (secret until full time)"))}
          </Text>
          <PlanFields
            plan={{ tactics: side.tactics, targeted: side.targeted }}
            opponents={opponents}
            atKickoff
            onChange={(plan) => onChange({ ...side, tactics: plan.tactics, targeted: plan.targeted })}
          />
        </Stack>
      )}
    </Card>
  );
}

/** Watch a simulated match, play a bot, or play another manager (D-091); with a line on what each means. */
export function ModeSwitch({ mode, onModeChange }: { mode: MatchMode; onModeChange: (mode: MatchMode) => void }) {
  const trn = useT();
  const local = useOnPrivateNetwork() === true;
  return (
    <Stack gap="2">
      <SegmentGroup.Root size="sm" alignSelf="start" value={mode} {...fluidSegments('sm')}
        onValueChange={(e) => onModeChange(e.value === 'play' || e.value === 'friend' ? e.value : 'watch')}>
        <SegmentGroup.Indicator />
        <SegmentGroup.Items items={[
          { value: 'watch', label: trn('Watch a match') },
          { value: 'play', label: trn('Play vs a bot') },
          { value: 'friend', label: trn('Play a friend') },
        ]} />
      </SegmentGroup.Root>
      <Text textStyle="caption" color="ink.secondary">
        {mode === 'watch'
          ? trn('The server simulates all 90 minutes; you watch it back.')
          : mode === 'play'
            ? trn('You manage Blue. After every nine minutes the match pauses and you set your orders for the next round; the bot decides at the same time without seeing yours.')
            : local
              ? trn('Two managers, one match. One opens a room and shares its code; the other joins from any device on the same network. You both seal orders for every nine minutes without seeing each other’s.')
              : trn('Two managers, one match. One opens a room and shares its code; the other joins from any device. You both seal orders for every nine minutes without seeing each other’s.')}
      </Text>
    </Stack>
  );
}

/** True when every targeted order names a player. */
export function setupComplete(setup: MatchSetup): boolean {
  return [setup.blue, setup.red].every((s) => s.controller !== 'MANUAL' || planComplete(s));
}

export function SetupPanel({ setup, mode, lineup, benches, pending, error, below, onChange, onModeChange, onKickOff }: {
  setup: MatchSetup;
  mode: MatchMode;
  lineup: PublicPlayer[];
  /** Each side's substitutes, by team. */
  benches: Record<TeamId, PublicPlayer[]>;
  pending: boolean;
  error: UserMessage | null;
  /** Shown after both sides and above the action bar, so Kick off stays in view while it is read. */
  below?: ReactNode;
  onChange: (setup: MatchSetup) => void;
  onModeChange: (mode: MatchMode) => void;
  onKickOff: () => void;
}) {
  const trn = useT();
  const [developer] = useDeveloperMode();
  const slow = useSlow(pending);
  const ready = setupComplete(setup);
  /** Wide screens show the shape preview pinned in the side column; narrow ones under the formation picker. */
  const wide = useBreakpointValue({ base: false, lg: true }) ?? false;
  const teams = ['BLUE', 'RED'] as const;
  const keyOf = (team: TeamId) => (team === 'BLUE' ? 'blue' : 'red');
  const humans = teams.filter((team) => setup[keyOf(team)].controller === 'MANUAL');
  const card = (team: TeamId, compact: boolean, preview?: ReactNode) => {
    const key = keyOf(team);
    const other = team === 'BLUE' ? 'RED' : 'BLUE';
    return (
      <SideCard
        key={team}
        team={team}
        side={setup[key]}
        squad={pool(lineup, team, trn)}
        bench={benches[team]}
        opponents={applyLineup(pool(lineup, other, trn), setup[keyOf(other)].lineup, benches[other], trn)}
        mode={mode}
        compact={compact}
        preview={preview}
        onChange={(side) => onChange({ ...setup, [key]: side })}
      />
    );
  };
  // The engine preview is for Blue's orders (you attack left to right).
  const blue = setup.blue;
  const preview = blue.controller === 'MANUAL'
    ? <ShapePreviewPitch squad={blue.squad} formation={blue.formation} tactics={blue.tactics} /> : null;

  let sides: ReactNode;
  if (humans.length === 1) {
    const human = humans[0];
    const bot = human === 'BLUE' ? 'RED' : 'BLUE';
    sides = (
      <Grid templateColumns={{ base: '1fr', lg: 'minmax(0, 1.9fr) minmax(0, 1fr)' }} gap="4">
        <Box alignSelf="start" minW="0">{card(human, false, wide ? undefined : preview)}</Box>
        <Stack gap="4" minW="0">
          {card(bot, true)}
          {wide && preview && (
            <Box position="sticky" top="20" p={{ base: 4, md: 5 }} bg="surface.card" rounded="card" borderWidth="1px" borderColor="hairline">
              {preview}
            </Box>
          )}
        </Stack>
      </Grid>
    );
  } else {
    sides = (
      <SimpleGrid columns={{ base: 1, md: 2 }} gap="4" alignItems="start">
        {teams.map((team) => card(team, humans.length === 0, team === 'BLUE' ? preview : undefined))}
      </SimpleGrid>
    );
  }

  return (
    <Stack gap="5">
      <ModeSwitch mode={mode} onModeChange={onModeChange} />
      {sides}
      {below}
      {/* Always in view during setup, so a new player can start on the default orders without scrolling. */}
      <Box
        position="sticky"
        bottom="0"
        zIndex="sticky"
        className="material"
        bg="surface.bar"
        borderTopWidth="1px"
        borderColor="hairline"
        mx={{ base: -4, md: -6 }}
        px={{ base: 4, md: 6 }}
        py="3"
      >
        <Stack direction={{ base: 'column', sm: 'row' }} gap="3" align={{ base: 'stretch', sm: 'center' }} justify="space-between">
          <Stack gap="1" minW="0" flex="1">
            {/* On a narrow phone the seed field gives way, so a long translated Shuffle label never pushes the page sideways.
                Without developer mode every kick-off draws a fresh seed (still in the match report). */}
            {developer && <HStack gap="2" align="end" minW="0">
              <Field.Root w="auto" flex={{ base: '1', sm: 'initial' }} minW="0">
                <Field.Label textStyle="caption" color="ink.secondary">{trn("Match seed")}</Field.Label>
                <Input
                  size="sm"
                  w={{ base: 'full', sm: '36' }}
                  rounded="lg"
                  inputMode="numeric"
                  value={String(setup.seed)}
                  onChange={(e) => {
                    const seed = Number(e.currentTarget.value.replace(/\D/g, '').slice(0, 9));
                    onChange({ ...setup, seed });
                  }}
                />
              </Field.Root>
              <Button
                size="sm"
                variant="outline"
                rounded="lg"
                className="pressable"
                onClick={() => onChange({ ...setup, seed: Math.floor(Math.random() * 1_000_000_000) })}
              >{trn("Shuffle")}</Button>
            </HStack>}
            {!ready && (
              <Text textStyle="caption" color="ink.secondary">{trn("Choose the player for your targeted order first.")}</Text>
            )}
            {error && (
              <Text textStyle="caption" color="red.500" role="alert">
                {trn(error)}
              </Text>
            )}
            <Text textStyle="caption" color="ink.secondary" role="status" aria-live="polite" hidden={!slow}>
              {slow ? trn("The server sleeps when idle, so this first match can take up to a minute.") : ''}
            </Text>
          </Stack>
          <Button
            size="lg"
            rounded="full"
            px="8"
            bg="accent"
            color="white"
            className="pressable"
            flexShrink="0"
            disabled={!ready}
            loading={pending}
            loadingText={slow ? trn("Waking the server up…") : mode === 'watch' ? trn("Simulating 90 minutes…") : trn("Playing the first nine minutes…")}
            onClick={onKickOff}
          >{trn("Kick off")}</Button>
        </Stack>
      </Box>
    </Stack>
  );
}
