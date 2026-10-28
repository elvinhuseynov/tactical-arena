'use client';

import createCache, { type EmotionCache } from '@emotion/cache';
import { CacheProvider } from '@emotion/react';
import { useServerInsertedHTML } from 'next/navigation';
import { useState, type ReactNode } from 'react';

type Inserted = { name: string; isGlobal: boolean };

/**
 * Collects the styles Emotion (Chakra's styling engine) inserts during server rendering and emits them into
 * <head> via `useServerInsertedHTML`, the App Router pattern for CSS-in-JS. Without it Emotion writes <style> tags
 * inline in <body> on the server and hoists them on the client, so hydration sees a different DOM.
 */
export function EmotionRegistry({ children }: Readonly<{ children: ReactNode }>) {
  const [registry] = useState(() => {
    const cache: EmotionCache = createCache({ key: 'css' });
    // Compat mode stops Emotion from inlining <style> tags next to components during SSR.
    cache.compat = true;
    const originalInsert = cache.insert;
    let inserted: Inserted[] = [];
    cache.insert = (...args) => {
      const [selector, serialized] = args;
      if (cache.inserted[serialized.name] === undefined) {
        inserted.push({ name: serialized.name, isGlobal: !selector });
      }
      return originalInsert(...args);
    };
    const flush = () => {
      const flushed = inserted;
      inserted = [];
      return flushed;
    };
    return { cache, flush };
  });

  useServerInsertedHTML(() => {
    const flushed = registry.flush();
    if (flushed.length === 0) return null;
    let styles = '';
    let names = '';
    const globals: { name: string; style: string }[] = [];
    for (const { name, isGlobal } of flushed) {
      const style = registry.cache.inserted[name];
      if (typeof style !== 'string') continue;
      if (isGlobal) {
        globals.push({ name, style });
      } else {
        styles += style;
        names += ` ${name}`;
      }
    }
    return (
      <>
        {globals.map(({ name, style }) => (
          <style
            key={name}
            data-emotion={`${registry.cache.key}-global ${name}`}
            dangerouslySetInnerHTML={{ __html: style }}
          />
        ))}
        {styles && (
          <style data-emotion={`${registry.cache.key}${names}`} dangerouslySetInnerHTML={{ __html: styles }} />
        )}
      </>
    );
  });

  return <CacheProvider value={registry.cache}>{children}</CacheProvider>;
}
