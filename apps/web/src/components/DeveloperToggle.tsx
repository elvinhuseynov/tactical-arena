'use client';

import { useT } from '@/i18n/provider';
import { Stack, Switch, Text } from '@chakra-ui/react';
import { useDeveloperMode } from '@/lib/browserState';

/** Shows or hides the tester-only controls; the choice is kept in this browser. */
export function DeveloperToggle() {
  const trn = useT();
  const [developer, setDeveloper] = useDeveloperMode();
  return (
    <Stack gap="1" align="start">
      <Switch.Root size="sm" checked={developer} onCheckedChange={(e) => setDeveloper(e.checked)}>
        <Switch.HiddenInput />
        <Switch.Control>
          <Switch.Thumb />
        </Switch.Control>
        <Switch.Label textStyle="caption" color="ink.secondary">{trn("Developer")}</Switch.Label>
      </Switch.Root>
      <Text textStyle="caption" color="ink.secondary" fontSize="11px">
        {trn("Shows the match seed, debug tools and engine versions.")}
      </Text>
    </Stack>
  );
}
