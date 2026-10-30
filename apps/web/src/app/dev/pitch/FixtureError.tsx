'use client';
import { Alert, Stack, Text } from '@chakra-ui/react';
import { useT } from '@/i18n/provider';
export function FixtureHeading() {
  const t = useT();
  return <Stack gap="2" mb="6">
    <Text as="h1" textStyle="title" fontSize={{ base: '1.75rem', md: '2.25rem' }}>{t('Fixture pitch')}</Text>
    <Text textStyle="body" color="ink.secondary" maxW="2xl">{t("Formation anchors of all 22 footballers in the fixture's starting state, served by the engine's public projection. Kickoff repositioning happens when a round is simulated; no match runs on this page.")}</Text>
  </Stack>;
}
export function FixtureError() {
  const t = useT();
  return <Alert.Root status="warning" rounded="card"><Alert.Indicator /><Alert.Content>
    <Alert.Title>{t("The engine API isn't reachable")}</Alert.Title>
    <Alert.Description>{t('Start it with `npm run api` and reload. Nothing is drawn without authoritative data.')}</Alert.Description>
  </Alert.Content></Alert.Root>;
}
