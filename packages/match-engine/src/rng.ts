/** Deterministic Mulberry32 generator with serializable state. Not cryptographically secure. */
export type RngState = number;
export type RngResult = { value: number; state: RngState };
export function nextRandom(state: RngState): RngResult {
  const next = (state + 0x6D2B79F5) >>> 0;
  let t = next;
  t = Math.imul(t ^ (t >>> 15), t | 1);
  t ^= t + Math.imul(t ^ (t >>> 7), t | 61);
  return { value: ((t ^ (t >>> 14)) >>> 0) / 4294967296, state: next };
}
export function randomSequence(seed: RngState, count: number): number[] {
  if (!Number.isSafeInteger(count) || count < 0) throw new Error('count must be a non-negative integer');
  const values: number[] = [];
  let state = seed >>> 0;
  for (let i = 0; i < count; i++) {
    const result = nextRandom(state);
    values.push(result.value);
    state = result.state;
  }
  return values;
}
