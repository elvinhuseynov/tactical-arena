'use client';

import { LanguageSelector, useT } from '@/i18n/provider';
import { Box, Flex, HStack, Link, Text } from '@chakra-ui/react';
import NextLink from 'next/link';
import { FeedbackButton } from '@/components/FeedbackButton';

const NAV = [
  { href: '/', label: 'Spike status' },
  { href: '/match', label: 'Match viewer' },
];

export function SiteHeader() {
  const trn = useT();
  return (
    <Box
      as="header"
      className="material"
      position="sticky"
      top="0"
      zIndex="sticky"
      bg="surface.material"
      borderBottomWidth="1px"
      borderColor="hairline"
    >
      {/* On phones the title and language selector share the first row and the links get their own, so the selector is
          never pushed off-screen by longer translated links. */}
      <Flex maxW="6xl" mx="auto" px={{ base: 4, md: 6 }} minH="12" py="2" wrap="wrap" align="center" columnGap="4" rowGap="1">
        <Text fontWeight="600" letterSpacing="-0.01em" whiteSpace="nowrap">{trn("Tactical Arena")}</Text>
        <HStack order={{ base: 3, md: 2 }} flexBasis={{ base: 'full', md: 'auto' }} ml={{ md: 'auto' }} minW="0" overflowX="auto"
          gap={{ base: 4, md: 6 }} textStyle="caption" py="1">
          {NAV.map((item) => (
            <Link key={item.href} asChild color="ink.secondary" whiteSpace="nowrap" _hover={{ color: 'ink.primary' }}>
              <NextLink href={item.href}>{trn(item.label)}</NextLink>
            </Link>
          ))}
        </HStack>
        <HStack order={{ base: 2, md: 3 }} ml={{ base: 'auto', md: '0' }} gap="2" textStyle="caption">
          <FeedbackButton />
          <LanguageSelector />
        </HStack>
      </Flex>
    </Box>
  );
}
