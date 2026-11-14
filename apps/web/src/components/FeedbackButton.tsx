'use client';

import { Button } from '@chakra-ui/react';
import { useState } from 'react';
import { useI18n } from '@/i18n/provider';
import { feedbackFields, feedbackPageUrl, validFormId } from '@/lib/feedback';

/** Set in the hosting environment (Vercel); public by design, it is the form's share id. Unset: no button. */
const FORM_ID = validFormId(process.env.NEXT_PUBLIC_FEEDBACK_FORM_ID);
const BUILD = (process.env.NEXT_PUBLIC_VERCEL_GIT_COMMIT_SHA ?? 'local').slice(0, 7);
const SCRIPT = 'https://tally.so/widgets/embed.js';

type TallyPopupOptions = {
  layout?: 'default' | 'modal';
  width?: number;
  autoClose?: number;
  hiddenFields?: Record<string, string>;
};
declare global {
  interface Window {
    Tally?: { openPopup: (formId: string, options?: TallyPopupOptions) => void };
  }
}

let loading: Promise<void> | null = null;

/** Loads Tally's popup script once, on the first click only, so no third-party code runs for players who never use it. */
function loadTally(): Promise<void> {
  if (window.Tally) return Promise.resolve();
  loading ??= new Promise<void>((resolve, reject) => {
    const script = document.createElement('script');
    script.src = SCRIPT;
    script.async = true;
    script.onload = () => (window.Tally ? resolve() : reject(new Error('Tally did not start')));
    script.onerror = () => reject(new Error('Tally could not be loaded'));
    document.head.appendChild(script);
  }).catch((e: unknown) => {
    loading = null;
    throw e;
  });
  return loading;
}

/** "Feedback" in the header: rate the game, comment or report a bug, in a popup over the page (D-100). */
export function FeedbackButton() {
  const { t, locale } = useI18n();
  const [opening, setOpening] = useState(false);
  if (!FORM_ID) return null;
  const formId = FORM_ID;

  async function open() {
    const fields = feedbackFields({
      page: window.location.pathname + window.location.search,
      locale,
      build: BUILD,
      viewport: `${window.innerWidth}x${window.innerHeight}`,
      userAgent: navigator.userAgent,
    });
    setOpening(true);
    try {
      await loadTally();
      window.Tally!.openPopup(formId, { layout: 'modal', width: 520, autoClose: 4000, hiddenFields: fields });
    } catch {
      // Blocked or offline: the same form on Tally's page, in a new tab.
      window.open(feedbackPageUrl(formId, fields), '_blank', 'noopener');
    } finally {
      setOpening(false);
    }
  }

  return (
    <Button size="xs" variant="outline" rounded="full" className="pressable" loading={opening} onClick={open}>
      {t('Feedback')}
    </Button>
  );
}
