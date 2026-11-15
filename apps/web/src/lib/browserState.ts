import { useCallback, useSyncExternalStore } from 'react';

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

/**
 * True for an address that only makes sense on the same machine or local network: localhost, `.local` names and the
 * private IPv4 ranges. A page served from one is a LAN game (D-091); anything else is the hosted site.
 */
export function isPrivateHost(hostname: string): boolean {
  const h = hostname.toLowerCase().replace(/^\[|\]$/g, '');
  if (h === 'localhost' || h.endsWith('.localhost') || h.endsWith('.local') || h === '::1') return true;
  const ip = h.split('.').map(Number);
  if (ip.length !== 4 || ip.some((n) => !Number.isInteger(n) || n < 0 || n > 255)) return false;
  return ip[0] === 127 || ip[0] === 10 || (ip[0] === 192 && ip[1] === 168) || (ip[0] === 172 && ip[1] >= 16 && ip[1] <= 31);
}

/** Whether this page is open on a local or private address; null while rendering on the server and during hydration. */
export function useOnPrivateNetwork(): boolean | null {
  const value = useBrowserValue(() => (isPrivateHost(window.location.hostname) ? 'yes' : 'no'));
  return value === null ? null : value === 'yes';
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

const DEVELOPER_KEY = 'ta-developer';
const developerListeners = new Set<() => void>();

function subscribeDeveloper(onChange: () => void) {
  developerListeners.add(onChange);
  // Another tab switching the setting.
  const onStorage = (e: StorageEvent) => {
    if (e.key === DEVELOPER_KEY) onChange();
  };
  window.addEventListener('storage', onStorage);
  return () => {
    developerListeners.delete(onChange);
    window.removeEventListener('storage', onStorage);
  };
}

/**
 * Tester-only controls (match seed, debug overlay, keyframe captions, engine versions): off by default, kept in local
 * storage. Every reader on the page updates when it is switched.
 */
export function useDeveloperMode(): [boolean, (on: boolean) => void] {
  const value = useSyncExternalStore(subscribeDeveloper, () => {
    try {
      return window.localStorage.getItem(DEVELOPER_KEY);
    } catch {
      return null;
    }
  }, () => null);
  const set = useCallback((on: boolean) => {
    store(DEVELOPER_KEY, on ? 'on' : null);
    developerListeners.forEach((listener) => listener());
  }, []);
  return [value === 'on', set];
}
