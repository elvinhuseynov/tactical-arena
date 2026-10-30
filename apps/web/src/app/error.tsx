'use client';
import { Button, Container, Stack, Text } from '@chakra-ui/react';
import { useT } from '@/i18n/provider';
export default function ErrorPage({ reset }: { reset: () => void }) {
  const t = useT();
  return <Container py="16"><Stack gap="4" align="start">
    <Text as="h1" textStyle="title">{t('Something went wrong')}</Text>
    <Button rounded="full" onClick={reset}>{t('Try again')}</Button>
  </Stack></Container>;
}
