import { Box, Flex, HStack, Link, Text } from '@chakra-ui/react';
import NextLink from 'next/link';

const NAV = [
  { href: '/', label: 'Spike status' },
  { href: '/match', label: 'Match viewer' },
  { href: '/dev/pitch', label: 'Fixture pitch' },
];

export function SiteHeader() {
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
      <Flex maxW="6xl" mx="auto" px={{ base: 4, md: 6 }} h="12" align="center" justify="space-between" gap="4">
        <Text fontWeight="600" letterSpacing="-0.01em" whiteSpace="nowrap">
          Tactical Arena
        </Text>
        <HStack gap={{ base: 3, md: 6 }} textStyle="caption" overflowX="auto">
          {NAV.map((item) => (
            <Link key={item.href} asChild color="ink.secondary" whiteSpace="nowrap" _hover={{ color: 'ink.primary' }}>
              <NextLink href={item.href}>{item.label}</NextLink>
            </Link>
          ))}
        </HStack>
      </Flex>
    </Box>
  );
}
