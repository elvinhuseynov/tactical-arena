'use client';

import { Box, Collapsible, HStack, Text } from '@chakra-ui/react';
import type { ReactNode } from 'react';

function Chevron() {
  return (
    <svg width="10" height="10" viewBox="0 0 10 10" aria-hidden="true">
      <path d="M3 1.5 6.5 5 3 8.5" fill="none" stroke="currentColor" strokeWidth="1.6" strokeLinecap="round" strokeLinejoin="round" />
    </svg>
  );
}

/**
 * Content on demand: a button that shows or hides what follows (closed by default). The trigger carries
 * {@code aria-expanded} and {@code aria-controls}; the content stays in the page while closed, so anything that
 * describes a control by id still resolves.
 */
export function Disclosure({ label, status, lead, defaultOpen = false, children }: {
  /** Already translated. */
  label: string;
  /** A short note after the label, already translated (for example how many players are out of position). */
  status?: string | null;
  /** Shown on the trigger's line, before it (for example a one-line description). */
  lead?: ReactNode;
  defaultOpen?: boolean;
  children: ReactNode;
}) {
  const trigger = (
    <Collapsible.Trigger
      display="inline-flex"
      alignItems="center"
      gap="1.5"
      px="1.5"
      py="0.5"
      // Alone, the label lines up with the text above; after a lead line the gap keeps the focus ring clear of it.
      mx={lead ? '0' : '-1.5'}
      rounded="md"
      cursor="pointer"
      textStyle="caption"
      fontWeight="600"
      color="accent"
      _hover={{ bg: 'accent/10' }}
      focusVisibleRing="outside"
      css={{ '&[data-state=open] [data-part=chevron]': { transform: 'rotate(90deg)' } }}
    >
      <Box as="span" data-part="chevron" display="inline-flex" transition="transform 0.15s ease">
        <Chevron />
      </Box>
      <HStack as="span" gap="1.5">
        <span>{label}</span>
        {status && <Text as="span" fontWeight="400" color="ink.secondary">{status}</Text>}
      </HStack>
    </Collapsible.Trigger>
  );
  return (
    <Collapsible.Root defaultOpen={defaultOpen}>
      {lead ? (
        <HStack gap="2" align="baseline" wrap="wrap" rowGap="0">
          {lead}
          {trigger}
        </HStack>
      ) : trigger}
      <Collapsible.Content>
        <Box pt="2">{children}</Box>
      </Collapsible.Content>
    </Collapsible.Root>
  );
}
