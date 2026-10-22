import { describe, expect, it } from 'vitest';
import { parsePublicMatchView, PrivatePayloadError } from '@/lib/api';
import { sampleView } from '@/test/fixtureView';

describe('parsePublicMatchView', () => {
  it('accepts a public projection', () => {
    expect(parsePublicMatchView(sampleView()).players).toHaveLength(22);
  });

  it.each([
    ['activeOrders', (v: Record<string, unknown>) => ({ ...v, activeOrders: { blue: {}, red: {} } })],
    ['rngState', (v: Record<string, unknown>) => ({ ...v, rngState: 12345 })],
    ['nested privateAudit', (v: Record<string, unknown>) => ({ ...v, extra: [{ privateAudit: {} }] })],
  ])('refuses a payload carrying %s', (_, leak) => {
    expect(() => parsePublicMatchView(leak(sampleView()))).toThrow(PrivatePayloadError);
  });

  it('refuses a payload without 22 players', () => {
    expect(() => parsePublicMatchView({ ...sampleView(), players: [] })).toThrow();
  });
});
