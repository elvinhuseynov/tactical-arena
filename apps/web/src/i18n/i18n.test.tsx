import { cleanup, fireEvent, render, screen } from '@testing-library/react';
import { afterEach, describe, expect, it } from 'vitest';
import { describeEvent, eventExplanations } from '@/lib/matchText';
import { ApiError, browserLocale, errorMessage, previewShape } from '@/lib/api';
import { I18nProvider, LanguageSelector, useT } from './provider';
import { LOCALES, negotiateLocale, translator } from './core';
import en from './messages/en.json';
import az from './messages/az.json';
import tr from './messages/tr.json';
import ru from './messages/ru.json';
import { vi } from 'vitest';
import type { MatchEvent, RoundSummary } from '@tactical-arena/contracts';

afterEach(() => { cleanup(); vi.unstubAllGlobals(); document.cookie = 'ta-locale=; Max-Age=0; Path=/'; localStorage.clear(); });

describe('internationalization', () => {
  it('negotiates browser language preferences and renders nested error messages', () => {
    expect(negotiateLocale('de, tr-TR;q=0.9, ru;q=0.8')).toBe('tr');
    expect(negotiateLocale('ru;q=0, az-AZ;q=0.8')).toBe('az');
    expect(negotiateLocale('fr')).toBe('en');
    for (const key of ['constructor', 'toString', '__proto__']) expect(translator('ru')(key)).toBe(key);
    expect(translator('ru')('Preview unavailable: {0}', [{ key: 'Invalid tactics' }])).toBe('Предпросмотр недоступен: Недопустимая тактика');
  });

  it('tells apart one English word with two meanings by a context prefix that English never shows', () => {
    expect(translator('en')('[nav] Play')).toBe('Play');
    expect(translator('ru')('[nav] Play')).toBe('Играть');
    expect(translator('ru')('Play')).toBe('Воспроизвести');
  });

  it('covers every catalog key in all languages with matching interpolation values', () => {
    const placeholders = (s: string) => [...s.matchAll(/\{\d+\}/g)].map((m) => m[0]).sort();
    for (const catalog of [az, tr, ru]) {
      expect(Object.keys(catalog).sort()).toEqual(Object.keys(en).sort());
      for (const [key, value] of Object.entries(catalog)) {
        expect(value.trim(), key).not.toBe('');
        expect(placeholders(value), key).toEqual(placeholders(key));
      }
    }
  });

  it('switches visible text, document language, API language, and persistence together', () => {
    function Screen() { const t = useT(); return <><LanguageSelector /><p>{t('Formation')}</p><p>{t({ key: 'Invalid formation {0}', values: ['3-5-2'] })}</p></>; }
    render(<I18nProvider initialLocale="az"><Screen /></I18nProvider>);
    expect(screen.getByText('Düzülüş')).toBeTruthy();
    expect(document.documentElement.lang).toBe('az');
    fireEvent.change(screen.getByRole('combobox'), { target: { value: 'ru' } });
    expect(screen.getByText('Расстановка')).toBeTruthy();
    expect(screen.getByText('Недопустимая расстановка: 3-5-2')).toBeTruthy();
    expect(document.documentElement.lang).toBe('ru');
    expect(localStorage.getItem('ta-locale')).toBe('ru');
    expect(browserLocale()).toBe('ru');
  });

  it('retranslates backend explanations already loaded in another language', () => {
    const event = { explanations: ['Ötürmə kəsildi.'], explanationMessages: [{ key: "{0} {1} {2} m from {3}'s goal.", values: ['Blue', 'intercepted the ball', '25', 'Red'] }] } as RoundSummary['keyEvents'][number];
    expect(eventExplanations(event, translator('ru'))).toBe('Синие перехватили мяч в 25 м от ворот команды Красные.');
    expect(eventExplanations(event, translator('tr'))).toBe('Mavi, Kırmızı kalesinden 25 m uzakta pası kesti.');
    expect(eventExplanations(event, translator('en'))).toBe("Blue intercepted the ball 25 m from Red's goal.");
  });

  it('renders public event commentary for every locale without touching player names or engine ids', () => {
    const event = { type: 'GOAL', actorId: 'BLUE-1', teamId: 'BLUE', evidence: {} } as MatchEvent;
    const players = new Map([['BLUE-1', { number: 9, name: 'A. Smith', teamId: 'BLUE' as const }]]);
    const expected = ['Goal! #9 A. Smith scores for Blue', 'Qol! #9 A. Smith, Mavi üçün qol vurur', 'Gol! #9 A. Smith, Mavi için gol atıyor', 'Гол! #9 A. Smith забивает за Синие'];
    LOCALES.forEach((locale, i) => expect(describeEvent(event, players, translator(locale))).toBe(expected[i]));
  });

  it('sends the selected locale and retains translatable API error metadata', async () => {
    document.cookie = 'ta-locale=tr; Path=/';
    const fetch = vi.fn().mockResolvedValue({ ok: false, status: 400, json: async () => ({ detail: 'Geçersiz diziliş', messageKey: 'Invalid formation {0}', messageValues: ['bad'] }) });
    vi.stubGlobal('fetch', fetch);
    let error: unknown;
    try { await previewShape({ squad: 'BALANCED', formation: '4-3-3', tactics: { buildUp: 'MIXED', defensivePosture: 'MID', attackFocus: 'BALANCED', defensiveWidth: 'BALANCED', afterRegain: 'SECURE' }, scenario: 'DEFENDING' }); } catch (e) { error = e; }
    expect(fetch.mock.calls[0][1].headers['Accept-Language']).toBe('tr');
    expect(error).toBeInstanceOf(ApiError);
    expect(translator('az')(errorMessage(error, 'Preview unavailable'))).toBe('Yanlış düzülüş: bad');
  });
});
