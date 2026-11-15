import { useEffect, useState } from 'react';

/** How long a request may run before the page says the server is probably waking up (the free host sleeps when idle). */
export const SLOW_MS = 5000;

/** True once {@code pending} has stayed true for {@code ms}; false again as soon as it ends. */
export function useSlow(pending: boolean, ms = SLOW_MS): boolean {
  const [slow, setSlow] = useState(false);
  useEffect(() => {
    if (!pending) return;
    const timer = window.setTimeout(() => setSlow(true), ms);
    return () => {
      window.clearTimeout(timer);
      setSlow(false);
    };
  }, [pending, ms]);
  return pending && slow;
}
