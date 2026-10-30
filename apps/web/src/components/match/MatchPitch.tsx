'use client';

import { useT } from '@/i18n/provider';
import type { Point, PublicPlayer } from '@tactical-arena/contracts';
import { ReplayOverlays, type OverlayGeometry, type OverlayToggles } from '@/components/match/ReplayOverlays';
import type { PlayerEnergy } from '@/lib/fatigue';
import { Ball, PitchSurface, PlayerToken } from '@/components/pitch/Pitch';
import { SVG_HEIGHT, SVG_WIDTH, toSvg } from '@/lib/pitchGeometry';
import type { Flight, Sample } from '@/lib/replay';
import { separate, TOKEN_RADIUS } from '@/lib/tokenLayout';

const SHOT = '#ffd60a';
/** Seconds a line stays after the ball arrives. */
const FADE = 1.5;

/** Pass, carry or shot line from where the ball left to where it went, with an open chevron (never ball-like). */
function FlightLine({ flight, t }: { flight: Flight; t: number }) {
  if (flight.kind === 'LOOSE') return null;
  const a = toSvg(flight.from.x, flight.from.y);
  const b = toSvg(flight.to.x, flight.to.y);
  const length = Math.hypot(b.cx - a.cx, b.cy - a.cy);
  if (length < 1) return null;
  const shot = flight.kind === 'SHOT';
  const carry = flight.kind === 'CARRY';
  const colour = shot ? SHOT : 'white';
  const since = t - flight.toDs / 10;
  const opacity = (since <= 0 ? 1 : Math.max(0, 1 - since / FADE)) * (carry ? 0.6 : 0.85);
  const ux = (b.cx - a.cx) / length;
  const uy = (b.cy - a.cy) / length;
  const head = 11;
  const chevron = `M ${b.cx - head * (ux - uy * 0.6)} ${b.cy - head * (uy + ux * 0.6)} L ${b.cx} ${b.cy} L ${b.cx - head * (ux + uy * 0.6)} ${b.cy - head * (uy - ux * 0.6)}`;
  return (
    <g opacity={opacity} stroke={colour} fill="none" strokeLinecap="round" strokeLinejoin="round">
      <line
        x1={a.cx}
        y1={a.cy}
        x2={b.cx}
        y2={b.cy}
        strokeWidth={shot ? 3.5 : carry ? 2 : 2.5}
        strokeDasharray={carry ? '2 7' : flight.completed || shot ? undefined : '10 8'}
      />
      {!carry && <path d={chevron} strokeWidth={shot ? 3.5 : 2.5} />}
    </g>
  );
}

/**
 * The broadcast at one instant. Players and ball come from the engine-recorded track; tokens are nudged apart only
 * for legibility. Draw order: off-ball players, the ball carrier, the ball, then the possession ring.
 */
export function MatchPitch({ players, numbers, sample, flights, t, energy, overlays }: {
  players: PublicPlayer[];
  numbers: Map<string, number>;
  sample: Sample;
  flights: Flight[];
  t: number;
  /** Energy as last recorded at this clock time; tiring players get a marker. */
  energy?: (id: string) => PlayerEnergy;
  /** Tactical overlays from the latest recorded keyframe. */
  overlays?: { geometry: OverlayGeometry; ball: Point; toggles: OverlayToggles };
}) {
  const trn = useT();
  const tokens = players.map((p) => {
    const at = sample.players.get(p.id) ?? p;
    return { id: p.id, ...toSvg(at.x, at.y) };
  });
  const layout = separate(tokens, sample.holderId);
  const ordered = [...players].sort((a, b) => Number(a.id === sample.holderId) - Number(b.id === sample.holderId));
  const holder = sample.holderId ? layout.get(sample.holderId) : undefined;

  return (
    <PitchSurface label={trn("Match replay: 22 players and the ball as recorded by the engine")}>
      <defs>
        <clipPath id="pitch-clip">
          <rect x="0" y="0" width={SVG_WIDTH} height={SVG_HEIGHT} />
        </clipPath>
      </defs>
      <g clipPath="url(#pitch-clip)">
        {flights.map((f) => (
          <FlightLine key={`${f.fromDs}-${f.eventId ?? f.kind}-${f.to.x}`} flight={f} t={t} />
        ))}
      </g>
      {overlays && <ReplayOverlays geometry={overlays.geometry} ball={overlays.ball} toggles={overlays.toggles} />}
      {ordered.map((p) => {
        const at = layout.get(p.id)!;
        const number = numbers.get(p.id) ?? 0;
        const e = energy?.(p.id);
        const tiring = e ? e.tiringSince !== null : false;
        const title = `#${number} ${p.name} · ${trn(p.position)}${e ? trn(" · energy {0}%{1}", [e.percent, tiring ? trn(", tiring") : '']) : ''}`;
        return (
          <PlayerToken key={p.id} cx={at.cx} cy={at.cy} teamId={p.teamId} number={number} title={title} tiring={tiring} />
        );
      })}
      <Ball x={sample.ball.x} y={sample.ball.y} dead={sample.ballState === 'OUT_OF_PLAY'} />
      {holder && (
        <circle cx={holder.cx} cy={holder.cy} r={TOKEN_RADIUS + 6} fill="none" stroke="white" strokeOpacity="0.95" strokeWidth="2" />
      )}
    </PitchSurface>
  );
}
