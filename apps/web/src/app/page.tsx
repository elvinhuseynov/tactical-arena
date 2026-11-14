'use client';

import { useT } from '@/i18n/provider';
import { Button, Container, HStack, Stack, Text } from '@chakra-ui/react';
import NextLink from 'next/link';

export default function Home() {
  const trn = useT();
  return (
    <Container maxW="6xl" px={{ base: 4, md: 6 }} py={{ base: 10, md: 16 }}>
      <Stack gap="4" maxW="3xl">
        <Text textStyle="caption" color="ink.secondary" fontWeight="600" textTransform="uppercase">{trn("Engine spike · playable test build")}</Text>
        <Text as="h1" textStyle="display">{trn("Two managers. Secret plans. One shared match.")}</Text>
        <Text textStyle="body" color="ink.secondary">{trn("Both managers lock tactical orders for the next nine minutes at the same time, then watch a reproducible 11v11 simulation resolve them. Opponent orders stay hidden until full time.")}</Text>
        <HStack pt="2" gap="3" wrap="wrap">
          <Button asChild className="pressable" bg="accent" color="white" rounded="full" px="5">
            <NextLink href="/match">{trn("Play or watch a match")}</NextLink>
          </Button>
        </HStack>
      </Stack>
    </Container>
  );
}
