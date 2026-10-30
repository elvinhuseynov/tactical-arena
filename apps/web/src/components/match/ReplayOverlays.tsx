'use client';

import { useT } from '@/i18n/provider';
import type { Point, PublicPlayer, TeamId } from '@tactical-arena/contracts';
import { TEAM_FILL } from '@/components/pitch/Pitch';
import { localNumbers } from '@/lib/analysis';
import { SVG_HEIGHT, toSvg } from '@/lib/pitchGeometry';

export type OverlayToggles = { shape: boolean; lines: boolean; numbers: boolean };

/** 15 m in SVG units (decimetres). */
const RING = 150;

export type OverlayGeometry = {
  shape: Record<TeamId, { minX: number; maxX: number; minY: number; maxY: number } | null>;
  backLine: Record<TeamId, number | null>;
  /** The second-last player toward the goal of the side without the ball (keeper included), or null. */
  offside: { team: TeamId; x: number } | null;
  numbers: { attackers: number; defendersGoalSide: number } | null;
};

/** Overlay geometry from one recorded keyframe, in engine coordinates. */
export function overlayGeometry(positions: Map<string, Point>, players: PublicPlayer[], ball: Point,
  possession: TeamId | null): OverlayGeometry {
  const byId = new Map(players.map((p) => [p.id, p]));
  const geo: OverlayGeometry = { shape: { BLUE: null, RED: null }, backLine: { BLUE: null, RED: null }, offside: null, numbers: null };
  for (const team of ['BLUE', 'RED'] as TeamId[]) {
    const outfield = [...positions].filter(([id]) => byId.get(id)?.teamId === team && !byId.get(id)?.goalkeeper).map(([, p]) => p);
    if (outfield.length) {
      geo.shape[team] = {
        minX: Math.min(...outfield.map((p) => p.x)), maxX: Math.max(...outfield.map((p) => p.x)),
        minY: Math.min(...outfield.map((p) => p.y)), maxY: Math.max(...outfield.map((p) => p.y)),
      };
    }
    const defenders = [...positions].filter(([id]) => {
      const p = byId.get(id);
      return p?.teamId === team && (p.position === 'CB' || p.position === 'FB');
    }).map(([, p]) => p.x);
    geo.backLine[team] = defenders.length ? defenders.reduce((a, b) => a + b, 0) / defenders.length : null;
  }
  if (possession) {
    const defending: TeamId = possession === 'BLUE' ? 'RED' : 'BLUE';
    // Blue defends x = 0 and Red x = 10000, so "toward the own goal" is ascending x for Blue and descending for Red.
    const xs = [...positions].filter(([id]) => byId.get(id)?.teamId === defending).map(([, p]) => p.x)
      .sort((a, b) => (defending === 'BLUE' ? a - b : b - a));
    if (xs.length >= 2) geo.offside = { team: defending, x: xs[1] };
    const n = localNumbers(positions, (id) => byId.get(id)?.teamId, (id) => byId.get(id)?.goalkeeper ?? false, ball, possession);
    geo.numbers = { attackers: n.attackers, defendersGoalSide: n.defendersGoalSide };
  }
  return geo;
}

/** Tactical overlays drawn inside the pitch SVG. */
export function ReplayOverlays({ geometry, ball, toggles }: { geometry: OverlayGeometry; ball: Point; toggles: OverlayToggles }) {
  const trn = useT();
  const teams: TeamId[] = ['BLUE', 'RED'];
  const b = toSvg(ball.x, ball.y);
  return (
    <g pointerEvents="none" data-overlays="">
      {toggles.shape && teams.map((t) => {
        const s = geometry.shape[t];
        if (!s) return null;
        const a = toSvg(s.minX, s.minY);
        const c = toSvg(s.maxX, s.maxY);
        return (
          <rect key={`shape-${t}`} data-overlay={`shape-${t}`} x={a.cx} y={a.cy} width={c.cx - a.cx} height={c.cy - a.cy}
            fill={TEAM_FILL[t]} fillOpacity="0.08" stroke={TEAM_FILL[t]} strokeOpacity="0.7" strokeWidth="2" strokeDasharray="8 6" rx="6" />
        );
      })}
      {toggles.lines && teams.map((t) => {
        const x = geometry.backLine[t];
        if (x === null) return null;
        const { cx } = toSvg(x, 0);
        return <line key={`line-${t}`} data-overlay={`backline-${t}`} x1={cx} y1="0" x2={cx} y2={SVG_HEIGHT} stroke={TEAM_FILL[t]} strokeWidth="3" strokeOpacity="0.85" />;
      })}
      {toggles.lines && geometry.offside && (
        <line data-overlay="offside" x1={toSvg(geometry.offside.x, 0).cx} y1="0" x2={toSvg(geometry.offside.x, 0).cx} y2={SVG_HEIGHT}
          stroke="white" strokeWidth="2" strokeDasharray="3 7" strokeOpacity="0.9" />
      )}
      {toggles.numbers && geometry.numbers && (
        <g data-overlay="numbers">
          <circle cx={b.cx} cy={b.cy} r={RING} fill="white" fillOpacity="0.06" stroke="white" strokeOpacity="0.6" strokeWidth="1.5" strokeDasharray="4 6" />
          <text x={b.cx} y={b.cy - RING - 10} textAnchor="middle" fontSize="22" fontWeight="700" fill="white" stroke="black" strokeOpacity="0.4"
            strokeWidth="3" paintOrder="stroke">{trn("{0} v {1}", [geometry.numbers.attackers, geometry.numbers.defendersGoalSide])}</text>
        </g>
      )}
    </g>
  );
}
