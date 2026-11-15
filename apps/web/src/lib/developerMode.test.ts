import { act, cleanup, renderHook } from '@testing-library/react';
import { afterEach, describe, expect, it } from 'vitest';
import { useDeveloperMode } from '@/lib/browserState';

afterEach(() => {
  cleanup();
  localStorage.clear();
});

describe('developer mode', () => {
  it('is off by default, persists in local storage, and updates every reader at once', () => {
    const a = renderHook(() => useDeveloperMode());
    const b = renderHook(() => useDeveloperMode());
    expect(a.result.current[0]).toBe(false);
    act(() => a.result.current[1](true));
    expect(b.result.current[0]).toBe(true);
    expect(localStorage.getItem('ta-developer')).toBe('on');
    act(() => b.result.current[1](false));
    expect(a.result.current[0]).toBe(false);
    expect(localStorage.getItem('ta-developer')).toBeNull();
  });
});
