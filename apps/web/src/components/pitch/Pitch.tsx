'use client';

import { useT } from '@/i18n/provider';
import type { PublicMatchView, TeamId } from '@tactical-arena/contracts';
import type { ReactNode } from 'react';
import { BAND_EDGES, LANE_EDGES, SVG_HEIGHT, SVG_WIDTH, toSvg } from '@/lib/pitchGeometry';

const LINE = 'var(--chakra-colors-pitch-line)';
export const TEAM_FILL = { BLUE: 'var(--chakra-colors-team-blue)', RED: 'var(--chakra-colors-team-red)' } as const;

function PenaltyArea({ left }: { left: boolean }) {
  const x = (m: number) => (left ? m * 10 : SVG_WIDTH - m * 10);
  const box = (depth: number, width: number) => {
    const top = (SVG_HEIGHT - width * 10) / 2;
    return <rect x={Math.min(x(0), x(depth))} y={top} width={depth * 10} height={width * 10} fill="none" stroke={LINE} strokeWidth="2" />;
  };
  return (
    <>
      {box(16.5, 40.32)}
      {box(5.5, 18.32)}
      <circle cx={x(11)} cy={SVG_HEIGHT / 2} r="3" fill={LINE} />
    </>
  );
}

/** Fatigue marker colour (Chakra orange.500), readable on both team colours and the grass. */
const TIRING_FILL = '#f97316';

/**
 * One footballer token at SVG coordinates; positioned with a transform so it can move every animation frame.
 * {@code tiring} adds a small marker once the engine has reported the player tiring.
 */
export function PlayerToken({ cx, cy, teamId, number, title, tiring = false }: {
  cx: number;
  cy: number;
  teamId: TeamId;
  number: number;
  title: string;
  tiring?: boolean;
}) {
  const trn = useT();
  return (
    <g transform={`translate(${cx} ${cy})`}>
      <title>{trn(title)}</title>
      <circle r="15" fill={TEAM_FILL[teamId]} stroke="white" strokeWidth="2.5" />
      <text dy="0.35em" textAnchor="middle" fontSize="13" fontWeight="600" fill="white">
        {trn(number)}
      </text>
      {tiring && <circle data-tiring="" cx="11" cy="-11" r="5" fill={TIRING_FILL} stroke="white" strokeWidth="1.5" />}
    </g>
  );
}

/** One footballer at engine coordinates. */
export function PlayerDot({ x, y, ...rest }: { x: number; y: number; teamId: TeamId; number: number; title: string }) {
  const { cx, cy } = toSvg(x, y);
  return <PlayerToken cx={cx} cy={cy} {...rest} />;
}

/** The one ball; a dead ball (out of play) is drawn dimmed. */
export function Ball({ x, y, dead = false }: { x: number; y: number; dead?: boolean }) {
  const { cx, cy } = toSvg(x, y);
  return <circle cx={cx} cy={cy} r="6" fill="white" stroke="#1d1d1f" strokeWidth="1.5" opacity={dead ? 0.55 : 1} />;
}

/** Shirt numbers 1–11 per team, in the engine's slot order (keeper first). */
export function shirtNumbers(players: readonly { id: string; teamId: TeamId }[]): Map<string, number> {
  const numbers = new Map<string, number>();
  for (const team of ['BLUE', 'RED'] as const) {
    players.filter((p) => p.teamId === team).forEach((p, i) => numbers.set(p.id, i + 1));
  }
  return numbers;
}

/** Schematic 105 × 68 m pitch markings with the 20-zone grid; children draw on top in SVG decimetres. */
export function PitchSurface({ label, children }: { label: string; children: ReactNode }) {
  return (
    <svg
      viewBox={`-20 -20 ${SVG_WIDTH + 40} ${SVG_HEIGHT + 40}`}
      role="img"
      aria-label={label}
      style={{ width: '100%', height: 'auto', display: 'block' }}
    >
      <rect x="-20" y="-20" width={SVG_WIDTH + 40} height={SVG_HEIGHT + 40} rx="18" fill="var(--chakra-colors-pitch-grass)" />
      <g stroke={LINE} strokeOpacity="0.22" strokeDasharray="6 8" strokeWidth="1.5">
        {BAND_EDGES.map((edge) => {
          const { cx } = toSvg(edge, 0);
          return <line key={`b${edge}`} x1={cx} y1="0" x2={cx} y2={SVG_HEIGHT} />;
        })}
        {LANE_EDGES.map((edge) => {
          const { cy } = toSvg(0, edge);
          return <line key={`l${edge}`} x1="0" y1={cy} x2={SVG_WIDTH} y2={cy} />;
        })}
      </g>
      <rect x="0" y="0" width={SVG_WIDTH} height={SVG_HEIGHT} fill="none" stroke={LINE} strokeWidth="2.5" />
      <line x1={SVG_WIDTH / 2} y1="0" x2={SVG_WIDTH / 2} y2={SVG_HEIGHT} stroke={LINE} strokeWidth="2" />
      <circle cx={SVG_WIDTH / 2} cy={SVG_HEIGHT / 2} r="91.5" fill="none" stroke={LINE} strokeWidth="2" />
      <PenaltyArea left />
      <PenaltyArea left={false} />
      {children}
    </svg>
  );
}

/** Schematic 105 × 68 m pitch. Draws only the authoritative positions it is given. */
export function Pitch({ view }: { view: PublicMatchView }) {
  const trn = useT();
  const numbers = shirtNumbers(view.players);
  return (
    <PitchSurface label={trn("Pitch with 22 players in their fixture positions")}>
      {view.players.map((p) => (
        <PlayerDot
          key={p.id}
          x={p.x}
          y={p.y}
          teamId={p.teamId}
          number={numbers.get(p.id) ?? 0}
          title={`${p.name} · ${p.position} · ${p.zone.band}:${p.zone.lane}`}
        />
      ))}
      <Ball x={view.ball.x} y={view.ball.y} />
    </PitchSurface>
  );
}
