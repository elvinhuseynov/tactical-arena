import { useSyncExternalStore } from 'react';

const noSubscription = () => () => undefined;

/**
 * A value that exists only in the browser (the page URL, local storage): null while rendering on the server and during
 * hydration, then the browser's value. Reads must return a primitive so React can compare snapshots.
 */
export function useBrowserValue(read: () => string | null): string | null {
  return useSyncExternalStore(noSubscription, () => {
    try {
      return read();
    } catch {
      return null;
    }
  }, () => null);
}

/** The `?room=` code of an invite link, upper-cased, or null. */
export function useInviteCode(): string | null {
  return useBrowserValue(() => new URLSearchParams(window.location.search).get('room')?.toUpperCase() ?? null);
}

/** Local storage is a convenience (resume after a reload) and may be unavailable, so every access is guarded. */
export function useStored(key: string): string | null {
  return useBrowserValue(() => window.localStorage.getItem(key));
}

export function store(key: string, value: string | null) {
  try {
    if (value === null) window.localStorage.removeItem(key);
    else window.localStorage.setItem(key, value);
  } catch {
    // Not persisted; the page still works.
  }
}
