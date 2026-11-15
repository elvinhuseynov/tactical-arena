import { act, renderHook } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { useSlow } from '@/lib/useSlow';

afterEach(() => vi.useRealTimers());

describe('slow request', () => {
  it('turns on only after a request has been pending for five seconds, and off as soon as it ends', () => {
    vi.useFakeTimers();
    const { result, rerender } = renderHook(({ pending }) => useSlow(pending), { initialProps: { pending: true } });
    act(() => vi.advanceTimersByTime(4900));
    expect(result.current).toBe(false);
    act(() => vi.advanceTimersByTime(200));
    expect(result.current).toBe(true);
    rerender({ pending: false });
    expect(result.current).toBe(false);
    rerender({ pending: true });
    expect(result.current).toBe(false);
  });
});
