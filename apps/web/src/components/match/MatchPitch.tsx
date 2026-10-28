import type { MatchEvent, PublicPlayer } from '@tactical-arena/contracts';
import { Ball, PitchSurface, PlayerDot } from '@/components/pitch/Pitch';
import { toSvg } from '@/lib/pitchGeometry';
import type { Sample } from '@/lib/replay';

const SHOT = '#ffd60a';
const ARROW_WINDOW = 3;

function Arrow({ event, age }: { event: MatchEvent; age: number }) {
  if (!event.from || !event.to) return null;
  const a = toSvg(event.from.x, event.from.y);
  const b = toSvg(event.to.x, event.to.y);
  const shot = event.type === 'SHOT';
  const carry = event.type === 'DRIBBLE';
  const failed = event.evidence.completed === false;
  return (
    <line
      x1={a.cx}
      y1={a.cy}
      x2={b.cx}
      y2={b.cy}
      stroke={shot ? SHOT : 'white'}
      strokeWidth={shot ? 4 : carry ? 2 : 3}
      strokeDasharray={carry ? '2 7' : failed ? '10 8' : undefined}
      strokeLinecap="round"
      markerEnd={carry ? undefined : shot ? 'url(#arrow-shot)' : 'url(#arrow-pass)'}
      opacity={Math.max(0, 1 - age / ARROW_WINDOW) * (carry ? 0.7 : 0.9)}
    />
  );
}

/**
 * The replay at one instant: players and ball at interpolated recorded positions, plus arrows for the passes,
 * carries and shots of the last few seconds. Nothing here is invented; every arrow is a recorded event.
 */
export function MatchPitch({ players, numbers, sample, actions, t, focusId }: {
  players: PublicPlayer[];
  numbers: Map<string, number>;
  sample: Sample;
  actions: MatchEvent[];
  t: number;
  /** Player involved in the latest event, ringed for readability. */
  focusId: string | null;
}) {
  return (
    <PitchSurface label="Match replay: 22 players and the ball at their recorded positions">
      <defs>
        <marker id="arrow-pass" viewBox="0 0 10 10" refX="8" refY="5" markerWidth="5" markerHeight="5" orient="auto-start-reverse">
          <path d="M0 0 L10 5 L0 10 z" fill="white" />
        </marker>
        <marker id="arrow-shot" viewBox="0 0 10 10" refX="8" refY="5" markerWidth="4" markerHeight="4" orient="auto-start-reverse">
          <path d="M0 0 L10 5 L0 10 z" fill={SHOT} />
        </marker>
      </defs>
      {actions.map((e) => (
        <Arrow key={e.id} event={e} age={t - e.second} />
      ))}
      {players.map((p) => {
        const at = sample.players.get(p.id) ?? p;
        return (
          <PlayerDot
            key={p.id}
            x={at.x}
            y={at.y}
            teamId={p.teamId}
            number={numbers.get(p.id) ?? 0}
            title={`#${numbers.get(p.id)} ${p.name} · ${p.position}`}
            highlight={p.id === focusId}
          />
        );
      })}
      <Ball x={sample.ball.x} y={sample.ball.y} />
    </PitchSurface>
  );
}
