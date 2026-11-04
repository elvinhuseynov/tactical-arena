export type Token = { id: string; cx: number; cy: number };

/** Player token radius in SVG units (decimetres). */
export const TOKEN_RADIUS = 15;
/** Centres at least this far apart overlap by no more than 30% of a token's diameter. */
export const MIN_GAP = TOKEN_RADIUS * 2 * 0.7;
/** A token is never drawn further than this from its recorded position (4 m), enough to fan out a five-player pile. */
export const MAX_NUDGE = 40;

/**
 * Display-only readability nudge: pushes overlapping tokens apart so numbers stay legible in pile-ups. The pinned
 * token (the ball carrier) never moves. The result depends continuously on the input positions, so animated
 * tokens do not jitter; exactly coincident tokens part along a fixed direction from their order.
 */
export function separate(tokens: Token[], pinnedId: string | null, iterations = 12, gap = MIN_GAP, maxNudge = MAX_NUDGE): Map<string, { cx: number; cy: number }> {
  const pos = tokens.map((t) => ({ cx: t.cx, cy: t.cy }));
  const pinned = tokens.map((t) => t.id === pinnedId);
  for (let it = 0; it < iterations; it++) {
    let moved = false;
    for (let i = 0; i < pos.length; i++) {
      for (let j = i + 1; j < pos.length; j++) {
        let dx = pos[j].cx - pos[i].cx;
        let dy = pos[j].cy - pos[i].cy;
        let d = Math.hypot(dx, dy);
        if (d >= gap) continue;
        if (d < 1e-6) {
          const angle = ((i * 7 + j * 13) % 12) * (Math.PI / 6);
          dx = Math.cos(angle);
          dy = Math.sin(angle);
          d = 1;
        }
        const overlap = gap - d;
        const share = pinned[i] ? [0, 1] : pinned[j] ? [1, 0] : [0.5, 0.5];
        pos[i].cx -= (dx / d) * overlap * share[0];
        pos[i].cy -= (dy / d) * overlap * share[0];
        pos[j].cx += (dx / d) * overlap * share[1];
        pos[j].cy += (dy / d) * overlap * share[1];
        moved = true;
      }
    }
    for (let i = 0; i < pos.length; i++) {
      const ox = pos[i].cx - tokens[i].cx;
      const oy = pos[i].cy - tokens[i].cy;
      const off = Math.hypot(ox, oy);
      if (off > maxNudge) {
        pos[i].cx = tokens[i].cx + (ox / off) * maxNudge;
        pos[i].cy = tokens[i].cy + (oy / off) * maxNudge;
      }
    }
    if (!moved) break;
  }
  return new Map(tokens.map((t, i) => [t.id, pos[i]]));
}
