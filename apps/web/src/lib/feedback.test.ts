import { describe, expect, it } from 'vitest';
import { FEEDBACK_FIELDS, feedbackFields, feedbackPageUrl, validFormId } from '@/lib/feedback';

describe('beta feedback', () => {
  const context = { page: '/match?room=K7QX2M', locale: 'tr', build: 'abc1234', viewport: '390x844', userAgent: 'x'.repeat(500) };

  it('sends only the listed context fields, trimmed', () => {
    const fields = feedbackFields(context);
    expect(Object.keys(fields)).toEqual([...FEEDBACK_FIELDS]);
    expect(fields.page).toBe('/match?room=K7QX2M');
    expect(fields.userAgent).toHaveLength(300);
  });

  it('accepts a Tally form id and nothing that could break out of the URL', () => {
    expect(validFormId(' wMx9Ab ')).toBe('wMx9Ab');
    for (const bad of [undefined, '', 'ab', 'w/../x', 'abc?x=1', 'a b c']) expect(validFormId(bad)).toBeNull();
  });

  it('builds the fallback link to the same form with the hidden fields encoded', () => {
    const url = new URL(feedbackPageUrl('wMx9Ab', feedbackFields(context)));
    expect(url.origin + url.pathname).toBe('https://tally.so/r/wMx9Ab');
    expect(url.searchParams.get('page')).toBe('/match?room=K7QX2M');
    expect(url.searchParams.get('locale')).toBe('tr');
  });
});
