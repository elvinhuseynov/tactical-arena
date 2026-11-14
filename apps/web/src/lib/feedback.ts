/**
 * Beta feedback through a Tally form (D-100): the player rates the game, says whether it is feedback or a bug, and
 * comments; the form itself lives in the owner's Tally account. These fields travel as the form's hidden fields so a
 * report says where it came from. Nothing private: never a seat token, never an order.
 */
export type FeedbackContext = {
  /** Path and query of the page, e.g. /match?room=K7QX2M. */
  page: string;
  locale: string;
  /** Deployed commit, when the host provides it. */
  build: string;
  /** Window size, e.g. 390x844. */
  viewport: string;
  userAgent: string;
};

/** Hidden-field names; the Tally form must define hidden fields with exactly these names. */
export const FEEDBACK_FIELDS = ['page', 'locale', 'build', 'viewport', 'userAgent'] as const;

/** Tally form ids are short letter-and-digit codes; anything else is ignored rather than put into a URL. */
export function validFormId(id: string | undefined): string | null {
  const trimmed = id?.trim();
  return trimmed && /^[A-Za-z0-9]{3,20}$/.test(trimmed) ? trimmed : null;
}

/** The context as hidden-field values, each trimmed to a length a form can store. */
export function feedbackFields(context: FeedbackContext): Record<string, string> {
  return Object.fromEntries(FEEDBACK_FIELDS.map((k) => [k, context[k].slice(0, 300)]));
}

/** The form on Tally's own page, with the same hidden fields: used when the popup script cannot load (ad blockers). */
export function feedbackPageUrl(formId: string, fields: Record<string, string>): string {
  const url = new URL(`https://tally.so/r/${encodeURIComponent(formId)}`);
  for (const [k, v] of Object.entries(fields)) url.searchParams.set(k, v);
  return url.toString();
}
