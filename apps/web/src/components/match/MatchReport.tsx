'use client';

import { useT } from '@/i18n/provider';
import { Button, Field, HStack, Stack, Text, Textarea } from '@chakra-ui/react';
import type { MatchReplay, RoundPlan, TacticalReveal, TeamId } from '@tactical-arena/contracts';
import { useRef, useState } from 'react';
import { clock } from '@/lib/replay';
import type { PlayerLookup } from '@/lib/matchText';

const side = (team: TeamId) => (team === 'BLUE' ? 'blue' : 'red');

/** The squad behind an engine id: "BLUE-POSSESSION-7" belongs to the Possession squad. */
const squadOf = (id: string) => id.split('-')[1] ?? '?';

function plan(p: RoundPlan, players: PlayerLookup): string {
  const t = p.tactics;
  const name = (id: string | null) => (id ? players.get(id)?.name ?? id : '');
  const targeted = p.targeted.kind === 'NONE' ? 'none' : `${p.targeted.kind} ${name(p.targeted.playerId)} (${p.targeted.playerId})`;
  const subs = (p.substitutions ?? []).map((s) => `${name(s.outId)} (${s.outId}) off, ${name(s.inId)} (${s.inId}) on`).join('; ');
  return [
    `${p.formation} ${t.buildUp}/${t.defensivePosture}/${t.attackFocus}/${t.defensiveWidth}/${t.afterRegain}`,
    `targeted ${targeted}`,
    subs ? `subs ${subs}` : '',
    p.lineup ? `lineup ${p.lineup.join(',')}` : '',
  ].filter(Boolean).join(' · ');
}

/**
 * Everything needed to replay this exact match, as plain text for a playtest report: versions and seed, squads and
 * starting line-ups, both sides' orders for every round (revealed at full time), goals and the tester's notes.
 */
export function matchReportText(replay: MatchReplay, reveal: TacticalReveal, players: PlayerLookup, mode: string, notes: string,
  date = new Date()): string {
  const k = replay.kickoff;
  const lines = [
    'Tactical Arena match report',
    `Date: ${date.toISOString().slice(0, 10)} · engine ${replay.engineVersion} · ${replay.balanceVersion} · seed ${replay.seed}`,
    `Mode: ${mode}`,
  ];
  for (const team of ['BLUE', 'RED'] as const) {
    const eleven = k.players.filter((p) => p.teamId === team).sort((a, b) => a.slot - b.slot);
    lines.push(`${team}: ${squadOf(eleven[0]?.id ?? '')} ${reveal.plans[side(team)][0]?.formation ?? '?'} · lineup ${eleven.map((p) => p.id).join(',')}`);
  }
  const goals = replay.rounds.flatMap((r) => r.events).filter((e) => e.type === 'GOAL')
    .map((e) => `${clock(e.second)} ${players.get(e.actorId ?? '')?.name ?? e.actorId} (${e.teamId})`);
  lines.push(`Score: ${reveal.finalScore.blue}-${reveal.finalScore.red}${goals.length ? ` · goals ${goals.join(', ')}` : ''}`);
  lines.push('Orders by round:');
  for (let r = 0; r < replay.rounds.length; r++) {
    lines.push(`R${r + 1} (${r * 9}'-${r * 9 + 9}')`);
    for (const team of ['BLUE', 'RED'] as const) {
      const p = reveal.plans[side(team)][r];
      if (p) lines.push(`  ${team}: ${plan(p, players)}`);
    }
  }
  lines.push('Notes:', notes.trim() || '(none)');
  return lines.join('\n');
}

const NOTES_KEY = (seed: number) => `ta-report-notes:${seed}`;

function readNotes(seed: number): string {
  try {
    return window.localStorage.getItem(NOTES_KEY(seed)) ?? '';
  } catch {
    return '';
  }
}

/** At full time: notes for a playtest and a button that copies the match report to paste into the chat. */
export function MatchReport({ replay, reveal, players, mode }: {
  replay: MatchReplay;
  reveal: TacticalReveal;
  players: PlayerLookup;
  mode: string;
}) {
  const trn = useT();
  const [notes, setNotes] = useState(() => readNotes(replay.seed));
  const [state, setState] = useState<'idle' | 'copied' | 'manual'>('idle');
  const fallback = useRef<HTMLTextAreaElement>(null);
  const text = matchReportText(replay, reveal, players, mode, notes);

  const saveNotes = (value: string) => {
    setNotes(value);
    setState('idle');
    try {
      window.localStorage.setItem(NOTES_KEY(replay.seed), value);
    } catch {
      // Not kept; the report still works.
    }
  };
  const copy = async () => {
    try {
      await navigator.clipboard.writeText(text);
      setState('copied');
    } catch {
      setState('manual');
      requestAnimationFrame(() => fallback.current?.select());
    }
  };

  return (
    <Stack gap="2" p="3" rounded="xl" borderWidth="1px" borderColor="hairline">
      <Text fontWeight="600">{trn("Playtest report")}</Text>
      <Text textStyle="caption" color="ink.secondary">
        {trn("Note what felt unfair, confusing or too strong, then copy the report and paste it into the chat. It holds everything needed to replay this match exactly.")}
      </Text>
      <Field.Root>
        <Field.Label textStyle="caption" color="ink.secondary">{trn("Your notes")}</Field.Label>
        <Textarea size="sm" rounded="lg" rows={3} value={notes} onChange={(e) => saveNotes(e.currentTarget.value)}
          placeholder={trn("For example: the diamond felt unbeatable; I could not tell which player to mark.")} />
      </Field.Root>
      <HStack gap="2" wrap="wrap">
        <Button size="sm" rounded="full" variant="outline" className="pressable" onClick={() => void copy()}>{trn("Copy match report")}</Button>
        {state === 'copied' && <Text textStyle="caption" color="green.600" _dark={{ color: 'green.300' }} role="status">{trn("Copied.")}</Text>}
      </HStack>
      {state === 'manual' && (
        <Stack gap="1">
          <Text textStyle="caption" color="ink.secondary" role="status">{trn("Copying is blocked here; select the text below and copy it.")}</Text>
          <Textarea ref={fallback} size="xs" rounded="lg" rows={8} readOnly value={text} fontFamily="mono" aria-label={trn("Match report")} />
        </Stack>
      )}
    </Stack>
  );
}
