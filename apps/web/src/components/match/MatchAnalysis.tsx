'use client';

import { useT } from '@/i18n/provider';
import { Accordion, Box, Button, HStack, Stack, Table, Tabs, Text, Wrap } from '@chakra-ui/react';
import type { MatchEvent, MatchReplay, PerTeam, PublicPlayer, TacticalReveal, TeamId } from '@tactical-arena/contracts';
import { useMemo, useState } from 'react';
import { EnergyMeter } from '@/components/match/PlayersPanel';
import { RevealPanel } from '@/components/match/RevealPanel';
import { StatsTable } from '@/components/match/StatsTable';
import { blockHeightByRound, minutesPlayed, playerMatchStats, side, teamStats } from '@/lib/analysis';
import type { FatigueNote, PlayerEnergy } from '@/lib/fatigue';
import { adjustmentReading, adjustments, matchInsights, minutesBySetting, type Insight } from '@/lib/insights';
import { describeEvent, eventExplanations, TEAM_NAME, type PlayerLookup } from '@/lib/matchText';
import { keyRatings } from '@/lib/ratings';
import { clock, sumStats } from '@/lib/replay';

const TEAMS: TeamId[] = ['BLUE', 'RED'];
const teamColor = (t: TeamId | null) => (t === 'BLUE' ? 'team.blue' : t === 'RED' ? 'team.red' : 'ink.secondary');

function Dot({ team }: { team: TeamId | null }) {
  return <Box w="2" h="2" rounded="full" flexShrink="0" bg={teamColor(team)} />;
}

/** An insight: what was recorded, then, visibly separate, a possible reading. */
export function InsightCard({ insight, onSeek }: { insight: Insight; onSeek: (second: number) => void }) {
  const trn = useT();
  return (
    <Stack gap="2" p="3" rounded="xl" borderWidth="1px" borderColor="hairline">
      <HStack gap="2" justify="space-between" align="start">
        <HStack gap="2">
          <Dot team={insight.teamId} />
          <Text fontWeight="600">{trn(insight.title)}</Text>
        </HStack>
        {insight.seekTo !== undefined && (
          <Button size="2xs" variant="ghost" rounded="full" className="pressable" onClick={() => onSeek(Math.max(0, insight.seekTo!))}>{trn("Watch")}</Button>
        )}
      </HStack>
      <Stack gap="1">
        <Text textStyle="caption" fontWeight="600" color="ink.secondary" textTransform="uppercase" letterSpacing="0.06em" fontSize="11px">{trn("Observed")}</Text>
        {insight.observed.map((line) => (
          <Text key={line} textStyle="caption">
            {trn(line)}
          </Text>
        ))}
      </Stack>
      {insight.reading && (
        <Stack gap="1" pl="3" borderLeftWidth="2px" borderColor="hairline">
          <Text textStyle="caption" fontWeight="600" color="ink.secondary" textTransform="uppercase" letterSpacing="0.06em" fontSize="11px">{trn("Possible reading")}</Text>
          <Text textStyle="caption" color="ink.secondary">
            {trn(insight.reading)}
          </Text>
        </Stack>
      )}
    </Stack>
  );
}

function Overview({ replay, insights, onSeek }: { replay: MatchReplay; insights: Insight[]; onSeek: (s: number) => void }) {
  const trn = useT();
  const [all, setAll] = useState(false);
  const summaries = replay.rounds.map((r) => r.summary);
  const s = teamStats(summaries);
  const [b, r] = [s.goals.blue, s.goals.red];
  const result = b === r ? trn("A {0}–{1} draw", [b, r]) : trn("{0} won {1}–{2}", [b > r ? trn("Blue") : trn("Red"), Math.max(b, r), Math.min(b, r)]);
  const shown = all ? insights : insights.slice(0, 3);
  return (
    <Stack gap="5">
      <Text>{trn('{0}. Blue had {1}% of the ball and {2} shots ({3} on target); Red had {4} ({5} on target). Passing accuracy {6}% and {7}%.', [result, Math.round(s.possession.blue), s.shots.blue, s.shotsOnTarget.blue, s.shots.red, s.shotsOnTarget.red, Math.round(s.passAccuracy.blue), Math.round(s.passAccuracy.red)])}</Text>
      <StatsTable stats={sumStats(summaries)} rounds={replay.rounds.length} />
      <Stack gap="3">
        <Text fontWeight="600">{trn("Findings")}</Text>
        {insights.length === 0 && (
          <Text textStyle="caption" color="ink.secondary">{trn("Nothing in this match met the evidence threshold for a finding.")}</Text>
        )}
        {shown.map((i) => (
          <InsightCard key={i.id} insight={i} onSeek={onSeek} />
        ))}
        {insights.length > 3 && (
          <Button size="xs" variant="ghost" rounded="full" alignSelf="start" className="pressable" onClick={() => setAll(!all)}>
            {trn(all ? trn("Show fewer") : trn("Show all {0} findings", [insights.length]))}
          </Button>
        )}
      </Stack>
    </Stack>
  );
}

function PlayerTable({ team, players, numbers, energy, replay }: {
  team: TeamId;
  players: PublicPlayer[];
  numbers: Map<string, number>;
  energy: (id: string) => PlayerEnergy;
  replay: MatchReplay;
}) {
  const trn = useT();
  const stats = useMemo(() => playerMatchStats(replay.rounds.flatMap((r) => r.events)), [replay]);
  const spells = useMemo(() => minutesPlayed(replay), [replay]);
  // Everyone who played: the starters and the substitutes who came on; unused substitutes are left out.
  const list = players.filter((p) => p.teamId === team && spells.has(p.id)).sort((a, b) => (numbers.get(a.id) ?? 0) - (numbers.get(b.id) ?? 0));
  const end = replay.rounds.at(-1)?.summary.toSecond ?? 0;
  return (
    <Stack gap="2">
      <HStack gap="2">
        <Dot team={team} />
        <Text fontWeight="600">{trn(TEAM_NAME[team])}</Text>
      </HStack>
      <Table.ScrollArea borderWidth="1px" borderColor="hairline" rounded="xl">
        <Table.Root size="sm" textStyle="caption">
          <Table.Header>
            <Table.Row bg="transparent">
              {['#', 'Player', 'Min', 'Energy', 'Passes', 'Acc.', 'Shots', 'Goals', 'Won', 'Lost', 'Fouls'].map((h) => (
                <Table.ColumnHeader key={h} color="ink.secondary" whiteSpace="nowrap" textAlign={h === 'Player' || h === 'Energy' ? 'start' : 'end'}>
                  {trn(h)}
                </Table.ColumnHeader>
              ))}
            </Table.Row>
          </Table.Header>
          <Table.Body>
            {list.map((p) => {
              const l = stats.get(p.id);
              const spell = spells.get(p.id);
              const n = numbers.get(p.id) ?? 0;
              const num = (v: number | undefined) => (
                <Table.Cell textAlign="end" fontVariantNumeric="tabular-nums">
                  {trn(v ?? 0)}
                </Table.Cell>
              );
              return (
                <Table.Row key={p.id} bg="transparent">
                  <Table.Cell color="ink.secondary" fontFamily="mono">
                    {trn(n)}
                  </Table.Cell>
                  <Table.Cell minW="36">
                    <Text fontWeight="600" whiteSpace="nowrap">
                      {p.name} <Text as="span" color="ink.secondary" fontWeight="400">{trn(p.position)}</Text>
                    </Text>
                    <Text fontSize="11px" fontFamily="mono" color="ink.secondary" whiteSpace="nowrap">
                      {trn(keyRatings(p, trn).map((r) => `${r.short} ${r.value}`).join('  '))}
                    </Text>
                    {spell && (spell.on > 0 || spell.off < end) && (
                      <Text fontSize="11px" color="ink.secondary" whiteSpace="nowrap">
                        {[spell.on > 0 ? trn("On {0}′", [Math.floor(spell.on / 60)]) : '', spell.off < end ? trn("Off {0}′", [Math.floor(spell.off / 60)]) : '']
                          .filter(Boolean).join(' · ')}
                      </Text>
                    )}
                  </Table.Cell>
                  {num(spell?.minutes)}
                  <Table.Cell minW="28">
                    <EnergyMeter energy={energy(p.id)} label={`#${n} ${p.name}`} />
                  </Table.Cell>
                  <Table.Cell textAlign="end" fontVariantNumeric="tabular-nums" whiteSpace="nowrap">
                    {trn(l ? `${l.passesCompleted}/${l.passes}` : '0/0')}
                  </Table.Cell>
                  <Table.Cell textAlign="end" fontVariantNumeric="tabular-nums">
                    {trn(l && l.passes ? `${Math.round((100 * l.passesCompleted) / l.passes)}%` : '—')}
                  </Table.Cell>
                  {num(l?.shots)}
                  {num(l?.goals)}
                  {num(l?.ballsWon)}
                  {num(l?.ballsLost)}
                  {num(l?.foulsCommitted)}
                </Table.Row>
              );
            })}
          </Table.Body>
        </Table.Root>
      </Table.ScrollArea>
    </Stack>
  );
}

type Filter = 'goals' | 'shots' | 'turnovers' | 'setPieces' | 'fatigue' | 'subs' | 'orders' | 'all';
const FILTERS: { value: Filter; label: string }[] = [
  { value: 'goals', label: 'Goals' }, { value: 'shots', label: 'Shots' }, { value: 'turnovers', label: 'Ball won' },
  { value: 'setPieces', label: 'Set pieces' }, { value: 'fatigue', label: 'Fatigue' }, { value: 'subs', label: 'Substitutions' },
  { value: 'orders', label: 'Order changes' },
  { value: 'all', label: 'Every action' },
];

function matches(e: MatchEvent, active: Set<Filter>): boolean {
  if (active.has('all')) return e.type !== 'MOVE';
  return (active.has('goals') && e.type === 'GOAL')
    || (active.has('shots') && (e.type === 'SHOT' || e.type === 'SAVE'))
    || (active.has('turnovers') && (e.type === 'INTERCEPTION' || e.type === 'TURNOVER'))
    || (active.has('setPieces') && (e.type === 'RESTART' || typeof e.evidence.setPiece === 'string'))
    || (active.has('fatigue') && e.type === 'FATIGUE')
    || (active.has('subs') && e.type === 'SUBSTITUTION');
}

function Timeline({ replay, reveal, players, cueTime, onSeek }: {
  replay: MatchReplay;
  reveal: TacticalReveal;
  players: PlayerLookup;
  cueTime: Map<string, number>;
  onSeek: (s: number) => void;
}) {
  const trn = useT();
  const [active, setActive] = useState<Set<Filter>>(new Set(['goals', 'shots', 'fatigue', 'subs', 'orders']));
  const changes = useMemo(() => adjustments(reveal, replay.rounds.map((r) => r.summary), players, trn), [reveal, replay, players, trn]);
  const explanations = useMemo(
    () => new Map(replay.rounds.flatMap((r) => r.summary.keyEvents.map((k) => [k.eventId, eventExplanations(k, trn)] as const))),
    [replay, trn],
  );
  const toggle = (f: Filter) => {
    const next = new Set(active);
    if (next.has(f)) next.delete(f);
    else next.add(f);
    setActive(next);
  };
  return (
    <Stack gap="3">
      <Wrap gap="1.5" role="group" aria-label={trn("Show in the timeline")}>
        {FILTERS.map((f) => (
          <Button key={f.value} size="xs" rounded="full" variant={active.has(f.value) ? 'solid' : 'outline'} aria-pressed={active.has(f.value)}
            className="pressable" onClick={() => toggle(f.value)}>
            {trn(f.label)}
          </Button>
        ))}
      </Wrap>
      <Accordion.Root multiple collapsible defaultValue={['0']} lazyMount>
        {replay.rounds.map((round, i) => {
          const events = round.events.filter((e) => matches(e, active));
          const roundChanges = active.has('orders') ? changes.filter((c) => c.round === i) : [];
          const g = round.summary.goals;
          return (
            <Accordion.Item key={i} value={String(i)} borderColor="hairline">
              <Accordion.ItemTrigger py="2.5" cursor="pointer">
                <HStack flex="1" gap="3" textStyle="caption">
                  <Text fontWeight="600">{trn("Round {0}", [i + 1])}</Text>
                  <Text color="ink.secondary">{trn(round.summary.fromSecond / 60)}′–{trn(round.summary.toSecond / 60)}′</Text>
                  {(g.blue > 0 || g.red > 0) && <Text color="ink.secondary">{trn("goals {0}–{1}", [g.blue, g.red])}</Text>}
                  <Text color="ink.secondary" ml="auto">{trn("{0} items", [events.length + roundChanges.length])}</Text>
                </HStack>
                <Accordion.ItemIndicator />
              </Accordion.ItemTrigger>
              <Accordion.ItemContent>
                <Stack as="ol" gap="0.5" listStyleType="none" m="0" p="0" pb="2">
                  {roundChanges.map((c) => (
                    <Box as="li" key={`order-${c.teamId}`} px="2" py="1.5" rounded="lg" bg="accent/10">
                      <HStack gap="2" textStyle="caption" align="baseline">
                        <Text fontFamily="mono" color="ink.secondary" minW="10">{clock(round.summary.fromSecond)}</Text>
                        <Dot team={c.teamId} />
                        <Text fontWeight="600">{trn("{0} changed orders", [TEAM_NAME[c.teamId]])}</Text>
                      </HStack>
                      <Text textStyle="caption" color="ink.secondary" pl="14">
                        {trn(c.changes.map((x) => `${x.control}: ${x.from} → ${x.to}`).join(' · '))}
                      </Text>
                    </Box>
                  ))}
                  {events.map((e) => {
                    const at = cueTime.get(e.id) ?? e.second;
                    const why = explanations.get(e.id);
                    return (
                      <Box as="li" key={e.id}>
                        <Box as="button" w="full" textAlign="left" px="2" py="1.5" rounded="lg" cursor="pointer"
                          bg={e.type === 'GOAL' ? 'accent/10' : 'transparent'}
                          _hover={{ bg: 'blackAlpha.50', _dark: { bg: 'whiteAlpha.100' } }}
                          onClick={() => onSeek(Math.max(0, at - 4))}>
                          <HStack gap="2" textStyle="caption" align="baseline">
                            <Text fontFamily="mono" color="ink.secondary" minW="10">{clock(at)}</Text>
                            <Dot team={e.teamId} />
                            <Text fontWeight={e.type === 'GOAL' ? '700' : '400'}>{trn(describeEvent(e, players, trn))}</Text>
                          </HStack>
                          {why && <Text textStyle="caption" color="ink.secondary" pl="14">{trn(why)}</Text>}
                        </Box>
                      </Box>
                    );
                  })}
                  {events.length + roundChanges.length === 0 && (
                    <Text textStyle="caption" color="ink.secondary" px="2" py="1.5">{trn("Nothing of the selected kinds in this round.")}</Text>
                  )}
                </Stack>
              </Accordion.ItemContent>
            </Accordion.Item>
          );
        })}
      </Accordion.Root>
    </Stack>
  );
}

function Tactics({ replay, reveal, players }: { replay: MatchReplay; reveal: TacticalReveal; players: PlayerLookup }) {
  const trn = useT();
  const list = useMemo(() => adjustments(reveal, replay.rounds.map((r) => r.summary), players, trn), [reveal, replay, players, trn]);
  const usage = TEAMS.map((t) => minutesBySetting(reveal.plans[side(t)], players, trn));
  const rounds = (w: { from: number; to: number }) => (w.from === w.to ? trn("round {0}", [w.from + 1]) : trn("rounds {0}–{1}", [w.from + 1, w.to + 1]));
  return (
    <Stack gap="6">
      <Stack gap="2">
        <Text fontWeight="600">{trn("Time in each setting")}</Text>
        <Text textStyle="caption" color="ink.secondary">{trn("Minutes per order, from the revealed plans (9 minutes a round).")}</Text>
        <Table.ScrollArea borderWidth="1px" borderColor="hairline" rounded="xl">
          <Table.Root size="sm" textStyle="caption">
            <Table.Header>
              <Table.Row bg="transparent">
                <Table.ColumnHeader color="ink.secondary">{trn("Order")}</Table.ColumnHeader>
                {TEAMS.map((t) => (
                  <Table.ColumnHeader key={t} color="ink.secondary">
                    <HStack gap="1.5"><Dot team={t} />{trn(TEAM_NAME[t])}</HStack>
                  </Table.ColumnHeader>
                ))}
              </Table.Row>
            </Table.Header>
            <Table.Body>
              {usage[0].map((row, k) => (
                <Table.Row key={row.control} bg="transparent">
                  <Table.Cell color="ink.secondary" whiteSpace="nowrap">{trn(row.control)}</Table.Cell>
                  {usage.map((u, ti) => (
                    <Table.Cell key={ti} whiteSpace="nowrap">
                      {trn([...u[k].minutes].map(([value, mins]) => `${value} ${mins}′`).join(' · '))}
                    </Table.Cell>
                  ))}
                </Table.Row>
              ))}
            </Table.Body>
          </Table.Root>
        </Table.ScrollArea>
      </Stack>

      <Stack gap="2">
        <Text fontWeight="600">{trn("Tactical adjustments")}</Text>
        {list.length === 0 && <Text textStyle="caption" color="ink.secondary">{trn("Neither side changed its orders.")}</Text>}
        {list.map((a) => {
          const reading = adjustmentReading(a, trn);
          return (
            <InsightCard
              key={`${a.teamId}-${a.round}`}
              insight={{
                id: `${a.teamId}-${a.round}`,
                title: `${TEAM_NAME[a.teamId]} at ${a.round * 9}′: ${a.changes.map((c) => `${c.control} ${c.from} → ${c.to}`).join(', ')}`,
                teamId: a.teamId,
                observed: [
                  trn("Before ({0}): {1} shots, {2} chance quality, {3}% possession, {4}% of the time in the opponent half, per round.", [rounds(a.before), a.before.shots.toFixed(1), a.before.chanceQuality.toFixed(2), Math.round(a.before.possession), Math.round(a.before.territory)]),
                  trn("After ({0}): {1} shots, {2} chance quality, {3}% possession, {4}% in the opponent half, per round.", [rounds(a.after), a.after.shots.toFixed(1), a.after.chanceQuality.toFixed(2), Math.round(a.after.possession), Math.round(a.after.territory)]),
                ],
                reading,
                needsOrders: true,
              }}
              onSeek={() => undefined}
            />
          );
        })}
      </Stack>

      <Stack gap="2">
        <Text fontWeight="600">{trn("Round by round")}</Text>
        <Text textStyle="caption" color="ink.secondary">{trn("Changes from the previous round are highlighted.")}</Text>
        <RevealPanel reveal={reveal} players={players} />
      </Stack>
    </Stack>
  );
}

/** One measure per round, both sides, as paired bars scaled to the largest value. */
function PerRoundBars({ label, source, values, format }: {
  label: string;
  source: string;
  values: PerTeam<number | null>[];
  format: (v: number) => string;
}) {
  const trn = useT();
  const max = Math.max(1e-9, ...values.flatMap((v) => [v.blue ?? 0, v.red ?? 0]));
  return (
    <Stack gap="2">
      <HStack justify="space-between" align="baseline" gap="2" wrap="wrap">
        <Text fontWeight="600" textStyle="caption">{trn(label)}</Text>
        <Text textStyle="caption" color="ink.secondary" fontSize="11px">{trn(source)}</Text>
      </HStack>
      <HStack gap="1" align="end" h="16" role="img"
        aria-label={trn("{0} per round. {1}", [label, values.map((v, i) => trn("Round {0}: Blue {1}, Red {2}", [i + 1, v.blue === null ? trn("n/a") : format(v.blue), v.red === null ? trn("n/a") : format(v.red)])).join('; ')])}>
        {values.map((v, i) => (
          <HStack key={i} flex="1" gap="0.5" align="end" h="full" title={trn("Round {0}: Blue {1}, Red {2}", [i + 1, v.blue === null ? trn("n/a") : format(v.blue), v.red === null ? trn("n/a") : format(v.red)])}>
            {TEAMS.map((t) => {
              const value = v[side(t)];
              return <Box key={t} flex="1" bg={teamColor(t)} roundedTop="sm" style={{ height: `${value === null ? 0 : Math.max(2, (100 * value) / max)}%` }} />;
            })}
          </HStack>
        ))}
      </HStack>
      <HStack gap="1">
        {values.map((_, i) => (
          <Text key={i} flex="1" textAlign="center" fontSize="10px" color="ink.secondary" fontVariantNumeric="tabular-nums">{trn(i * 9)}′</Text>
        ))}
      </HStack>
    </Stack>
  );
}

function Compare({ replay, playersById }: { replay: MatchReplay; playersById: Map<string, PublicPlayer> }) {
  const trn = useT();
  const summaries = replay.rounds.map((r) => r.summary);
  const share = (part: number, whole: number) => (whole > 0 ? (100 * part) / whole : 0);
  const block = useMemo(
    () => blockHeightByRound(replay, (id) => playersById.get(id)?.teamId, (id) => playersById.get(id)?.goalkeeper ?? false),
    [replay, playersById],
  );
  const s = teamStats(summaries);
  return (
    <Stack gap="6">
      <HStack gap="4" textStyle="caption">
        {TEAMS.map((t) => <HStack key={t} gap="1.5"><Dot team={t} /><Text>{trn(TEAM_NAME[t])}</Text></HStack>)}
      </HStack>
      <PerRoundBars label={trn("Shots")} source={trn("Round summaries")} values={summaries.map((r) => r.shots)} format={(v) => String(v)} />
      <PerRoundBars label={trn("Chance quality (not xG)")} source="Round summaries; uncalibrated engine estimate" values={summaries.map((r) => r.chanceQuality)} format={(v) => v.toFixed(2)} />
      <PerRoundBars label={trn("Possession")} source={trn("Round summaries")} format={(v) => `${Math.round(v)}%`}
        values={summaries.map((r) => ({ blue: share(r.possessionSeconds.blue, r.possessionSeconds.blue + r.possessionSeconds.red), red: share(r.possessionSeconds.red, r.possessionSeconds.blue + r.possessionSeconds.red) }))} />
      <PerRoundBars label={trn("Time in the opponent half")} source={trn("Round summaries")} format={(v) => `${Math.round(v)}%`}
        values={summaries.map((r) => ({ blue: share(r.secondsInOpponentHalf.blue, r.toSecond - r.fromSecond), red: share(r.secondsInOpponentHalf.red, r.toSecond - r.fromSecond) }))} />
      <PerRoundBars label={trn("Block height without the ball")} source={trn("Recorded keyframes: outfielders’ mean distance from own goal while the opponent holds the ball")} values={block} format={(v) => `${Math.round(v)} m`} />
      <Stack gap="2">
        <Text fontWeight="600" textStyle="caption">{trn("Where each side lost the ball")}</Text>
        <Table.ScrollArea borderWidth="1px" borderColor="hairline" rounded="xl">
          <Table.Root size="sm" textStyle="caption">
            <Table.Header>
              <Table.Row bg="transparent">
                {['', trn("Own defensive third"), trn("Own build-up"), trn("Attacking"), trn("Final third")].map((h) => (
                  <Table.ColumnHeader key={h} color="ink.secondary" whiteSpace="nowrap" textAlign={h ? 'end' : 'start'}>{trn(h)}</Table.ColumnHeader>
                ))}
              </Table.Row>
            </Table.Header>
            <Table.Body>
              {TEAMS.map((t) => {
                const b = s.lostByBand[side(t)];
                return (
                  <Table.Row key={t} bg="transparent">
                    <Table.Cell><HStack gap="1.5"><Dot team={t} />{trn(TEAM_NAME[t])}</HStack></Table.Cell>
                    {[b.defensive, b.buildup, b.attacking, b.finalThird].map((v, i) => (
                      <Table.Cell key={i} textAlign="end" fontVariantNumeric="tabular-nums">{trn(v)}</Table.Cell>
                    ))}
                  </Table.Row>
                );
              })}
            </Table.Body>
          </Table.Root>
        </Table.ScrollArea>
      </Stack>
    </Stack>
  );
}

/**
 * The post-match analysis. Render it only at full time with the revealed orders: everything order-related here
 * comes from {@code reveal}. Overview first; players, timeline, tactics and the per-round comparison behind tabs.
 */
export function MatchAnalysis({ replay, reveal, players, lookup, numbers, energy, notes, cueTime, onSeek }: {
  replay: MatchReplay;
  reveal: TacticalReveal;
  players: PublicPlayer[];
  lookup: PlayerLookup;
  numbers: Map<string, number>;
  energy: (id: string) => PlayerEnergy;
  notes: FatigueNote[];
  cueTime: Map<string, number>;
  onSeek: (second: number) => void;
}) {
  const trn = useT();
  const insights = useMemo(() => matchInsights(replay, reveal, lookup, notes, trn), [replay, reveal, lookup, notes, trn]);
  const playersById = useMemo(() => new Map(players.map((p) => [p.id, p])), [players]);
  return (
    <Tabs.Root defaultValue="overview" variant="line" size="sm" lazyMount>
      <Tabs.List overflowX="auto" overflowY="hidden">
        {['overview', trn("players"), 'timeline', 'tactics', 'compare'].map((v) => (
          <Tabs.Trigger key={v} value={v} whiteSpace="nowrap" flexShrink="0">
            {trn(({ overview: 'Overview', players: 'Players', timeline: 'Timeline', tactics: 'Tactics', compare: 'Compare' } as Record<string, string>)[v])}
          </Tabs.Trigger>
        ))}
      </Tabs.List>
      <Tabs.Content value="overview">
        <Overview replay={replay} insights={insights} onSeek={onSeek} />
      </Tabs.Content>
      <Tabs.Content value="players">
        <Stack gap="5">
          <Text textStyle="caption" color="ink.secondary">
            {trn("Public ratings, energy at full time, and each player’s recorded actions. Lost = his pass or carry was won by the opponent.")}
          </Text>
          {TEAMS.map((t) => (
            <PlayerTable key={t} team={t} players={players} numbers={numbers} energy={energy} replay={replay} />
          ))}
        </Stack>
      </Tabs.Content>
      <Tabs.Content value="timeline">
        <Timeline replay={replay} reveal={reveal} players={lookup} cueTime={cueTime} onSeek={onSeek} />
      </Tabs.Content>
      <Tabs.Content value="tactics">
        <Tactics replay={replay} reveal={reveal} players={lookup} />
      </Tabs.Content>
      <Tabs.Content value="compare">
        <Compare replay={replay} playersById={playersById} />
      </Tabs.Content>
    </Tabs.Root>
  );
}
