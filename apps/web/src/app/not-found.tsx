'use client';
import NextLink from 'next/link';
import { Button, Container, Stack, Text } from '@chakra-ui/react';
import { useT } from '@/i18n/provider';
export default function NotFound() {
  const t = useT();
  return <Container py="16"><Stack gap="4" align="start">
    <Text as="h1" textStyle="title">{t('Page not found')}</Text>
    <Button asChild rounded="full"><NextLink href="/">{t('Return home')}</NextLink></Button>
  </Stack></Container>;
}
