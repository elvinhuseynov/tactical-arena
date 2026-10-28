'use client';

import { ChakraProvider } from '@chakra-ui/react';
import type { ReactNode } from 'react';
import { system } from '@/theme/system';
import { EmotionRegistry } from './emotion-registry';

/** Colour mode follows the OS via a CSS media query (see `theme/system.ts`), so no theme script is needed. */
export function Provider({ children }: Readonly<{ children: ReactNode }>) {
  return (
    <EmotionRegistry>
      <ChakraProvider value={system}>{children}</ChakraProvider>
    </EmotionRegistry>
  );
}
