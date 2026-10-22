import { PITCH_LENGTH_M, PITCH_SIZE, PITCH_WIDTH_M } from '@tactical-arena/contracts';

/** SVG units are decimetres of the 105 m × 68 m reference pitch. */
export const SVG_WIDTH = PITCH_LENGTH_M * 10;
export const SVG_HEIGHT = PITCH_WIDTH_M * 10;

/**
 * Maps absolute engine coordinates to the SVG. BLUE attacks left → right, so BLUE's left flank (low y)
 * is at the top; RED is stored rotated by the engine, so no per-team flipping happens here.
 */
export function toSvg(x: number, y: number): { cx: number; cy: number } {
  return { cx: (x / PITCH_SIZE) * SVG_WIDTH, cy: (y / PITCH_SIZE) * SVG_HEIGHT };
}

/** Band and lane boundaries of the 20-zone model, in BLUE's (absolute) frame. Mirrors Pitch.java. */
export const BAND_EDGES = [2800, 5000, 7400];
export const LANE_EDGES = [2000, 4000, 6000, 8000];
