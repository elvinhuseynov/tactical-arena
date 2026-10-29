'use client';

import { Box, Button, Field, HStack, Input, NativeSelect, SegmentGroup, SimpleGrid, Stack, Text } from '@chakra-ui/react';
import type {
  FormationLabel, MatchSetup, PublicPlayer, SideSetup, TargetedInput, TeamId, TeamTactics,
} from '@tactical-arena/contracts';
import type { ReactNode } from 'react';
import {
  BUILD_UP, CONTROLLERS, FOCUS, FORMATIONS, POSTURE, REGAIN, SQUADS, TARGETED, TEAM_NAME, WIDTH,
} from '@/lib/matchText';

/** Watch a whole simulated match, or play it round by round against a bot (you are Blue). */
export type MatchMode = 'watch' | 'play';

function Select<T extends string>({ label, value, options, onChange }: {
  label: string;
  value: T;
  options: { value: T; label: string }[];
  onChange: (value: T) => void;
}) {
  return (
    <Field.Root>
      <Field.Label textStyle="caption" color="ink.secondary">
        {label}
      </Field.Label>
      <NativeSelect.Root size="sm">
        <NativeSelect.Field value={value} onChange={(e) => onChange(e.currentTarget.value as T)} rounded="lg">
          {options.map((o) => (
            <option key={o.value} value={o.value}>
              {o.label}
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

function Card({ children }: { children: ReactNode }) {
  return (
    <Stack gap="4" p={{ base: 4, md: 5 }} bg="surface.card" rounded="card" borderWidth="1px" borderColor="hairline">
      {children}
    </Stack>
  );
}

export type Plan = { formation?: FormationLabel; tactics: TeamTactics; targeted: TargetedInput };

/** The five tactical controls plus the targeted order; with {@code formation} set, the formation too. */
export function PlanFields({ plan, opponents, onChange }: {
  plan: Plan;
  /** Opposing line-up, for targeted orders; empty while it loads. */
  opponents: PublicPlayer[];
  onChange: (plan: Plan) => void;
}) {
  const setTactic = <K extends keyof TeamTactics>(key: K, value: TeamTactics[K]) =>
    onChange({ ...plan, tactics: { ...plan.tactics, [key]: value } });
  const targets = opponents.filter((p) =>
    plan.targeted.kind === 'TARGET_DEFENDER' ? p.position === 'CB' || p.position === 'FB' : !p.goalkeeper);
  return (
    <Stack gap="3">
      <SimpleGrid columns={2} gap="3">
        {plan.formation && (
          <Select
            label="Formation"
            value={plan.formation}
            options={FORMATIONS.map((f) => ({ value: f, label: f }))}
            onChange={(formation) => onChange({ ...plan, formation })}
          />
        )}
        <Select label="Build-up" value={plan.tactics.buildUp} options={entries(BUILD_UP)} onChange={(v) => setTactic('buildUp', v)} />
        <Select
          label="Without the ball"
          value={plan.tactics.defensivePosture}
          options={entries(POSTURE)}
          onChange={(v) => setTactic('defensivePosture', v)}
        />
        <Select label="Attack through" value={plan.tactics.attackFocus} options={entries(FOCUS)} onChange={(v) => setTactic('attackFocus', v)} />
        <Select
          label="Defensive width"
          value={plan.tactics.defensiveWidth}
          options={entries(WIDTH)}
          onChange={(v) => setTactic('defensiveWidth', v)}
        />
        <Select label="After winning it" value={plan.tactics.afterRegain} options={entries(REGAIN)} onChange={(v) => setTactic('afterRegain', v)} />
        <Select
          label="Targeted order"
          value={plan.targeted.kind}
          options={entries(TARGETED)}
          onChange={(kind) => onChange({ ...plan, targeted: { kind, playerId: null } })}
        />
      </SimpleGrid>
      {plan.targeted.kind !== 'NONE' && (
        <Select
          label={plan.targeted.kind === 'MARK_PLAYER' ? 'Player to man-mark' : 'Defender to attack'}
          value={plan.targeted.playerId ?? ''}
          options={[
            { value: '', label: targets.length ? 'Choose a player…' : 'Loading line-up…' },
            ...targets.map((p) => ({ value: p.id, label: `${p.name} · ${p.position}` })),
          ]}
          onChange={(playerId) => onChange({ ...plan, targeted: { ...plan.targeted, playerId: playerId || null } })}
        />
      )}
    </Stack>
  );
}

/** A targeted order must name a player; the server would reject anything else. */
export function planComplete(plan: Plan): boolean {
  return plan.targeted.kind === 'NONE' || plan.targeted.playerId !== null;
}

function SideCard({ team, side, opponents, mode, onChange }: {
  team: TeamId;
  side: SideSetup;
  opponents: PublicPlayer[];
  mode: MatchMode;
  onChange: (side: SideSetup) => void;
}) {
  const manual = side.controller === 'MANUAL';
  // In play mode you are Blue and Red is always a bot.
  const youFixed = mode === 'play' && team === 'BLUE';
  const controllers = mode === 'play' ? CONTROLLERS.filter((c) => c.value !== 'MANUAL') : CONTROLLERS;
  return (
    <Card>
      <HStack gap="2.5">
        <Box w="3" h="3" rounded="full" bg={team === 'BLUE' ? 'team.blue' : 'team.red'} />
        <Text textStyle="title">{TEAM_NAME[team]}</Text>
        <Text textStyle="caption" color="ink.secondary">
          {team === 'BLUE' ? 'attacks left → right' : 'attacks right → left'}
        </Text>
      </HStack>
      <SimpleGrid columns={2} gap="3">
        <Select label="Squad" value={side.squad} options={SQUADS} onChange={(squad) => onChange({ ...side, squad })} />
        <Select
          label="Formation"
          value={side.formation}
          options={FORMATIONS.map((f) => ({ value: f, label: f }))}
          onChange={(formation) => onChange({ ...side, formation })}
        />
      </SimpleGrid>
      <Stack gap="1.5">
        {youFixed ? (
          <Text textStyle="caption" color="ink.secondary">
            Manager: <b>You</b>. You set a plan now and can change it before every round.
          </Text>
        ) : (
          <>
            <Select label="Manager" value={side.controller} options={controllers} onChange={(controller) => onChange({ ...side, controller })} />
            <Text textStyle="caption" color="ink.secondary">
              {CONTROLLERS.find((c) => c.value === side.controller)?.hint}
            </Text>
          </>
        )}
      </Stack>
      {manual && (
        <Stack gap="3" pt="3" borderTopWidth="1px" borderColor="hairline">
          <Text textStyle="caption" fontWeight="600">
            {mode === 'play' ? 'Your plan for the first nine minutes' : 'Your plan (secret until full time)'}
          </Text>
          <PlanFields
            plan={{ tactics: side.tactics, targeted: side.targeted }}
            opponents={opponents}
            onChange={(plan) => onChange({ ...side, tactics: plan.tactics, targeted: plan.targeted })}
          />
        </Stack>
      )}
    </Card>
  );
}

/** True when every targeted order names a player. */
export function setupComplete(setup: MatchSetup): boolean {
  return [setup.blue, setup.red].every((s) => s.controller !== 'MANUAL' || planComplete(s));
}

export function SetupPanel({ setup, mode, lineup, pending, error, onChange, onModeChange, onKickOff }: {
  setup: MatchSetup;
  mode: MatchMode;
  lineup: PublicPlayer[];
  pending: boolean;
  error: string | null;
  onChange: (setup: MatchSetup) => void;
  onModeChange: (mode: MatchMode) => void;
  onKickOff: () => void;
}) {
  const ready = setupComplete(setup);
  return (
    <Stack gap="5">
      <Stack gap="2">
        <SegmentGroup.Root
          size="sm"
          alignSelf="start"
          value={mode === 'watch' ? 'Watch a match' : 'Play vs a bot'}
          onValueChange={(e) => onModeChange(e.value === 'Play vs a bot' ? 'play' : 'watch')}
        >
          <SegmentGroup.Indicator />
          <SegmentGroup.Items items={['Watch a match', 'Play vs a bot']} />
        </SegmentGroup.Root>
        <Text textStyle="caption" color="ink.secondary">
          {mode === 'watch'
            ? 'The server simulates all 90 minutes; you watch it back.'
            : 'You manage Blue. After every nine minutes the match pauses and you set your orders for the next round; the bot decides at the same time without seeing yours.'}
        </Text>
      </Stack>
      <SimpleGrid columns={{ base: 1, md: 2 }} gap="4">
        {(['BLUE', 'RED'] as const).map((team) => {
          const key = team === 'BLUE' ? 'blue' : 'red';
          return (
            <SideCard
              key={team}
              team={team}
              side={setup[key]}
              opponents={lineup.filter((p) => p.teamId !== team)}
              mode={mode}
              onChange={(side) => onChange({ ...setup, [key]: side })}
            />
          );
        })}
      </SimpleGrid>
      <Stack
        direction={{ base: 'column', sm: 'row' }}
        gap="4"
        align={{ base: 'stretch', sm: 'end' }}
        justify="space-between"
      >
        <HStack gap="2" align="end">
          <Field.Root w="auto">
            <Field.Label textStyle="caption" color="ink.secondary">
              Match seed
            </Field.Label>
            <Input
              size="sm"
              w="36"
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
          >
            Shuffle
          </Button>
        </HStack>
        <Button
          size="lg"
          rounded="full"
          px="8"
          bg="accent"
          color="white"
          className="pressable"
          disabled={!ready}
          loading={pending}
          loadingText={mode === 'watch' ? 'Simulating 90 minutes…' : 'Playing the first nine minutes…'}
          onClick={onKickOff}
        >
          Kick off
        </Button>
      </Stack>
      {!ready && (
        <Text textStyle="caption" color="ink.secondary" textAlign={{ sm: 'right' }}>
          Choose the player for your targeted order first.
        </Text>
      )}
      {error && (
        <Text textStyle="caption" color="red.500" role="alert">
          {error}
        </Text>
      )}
    </Stack>
  );
}
