'use client';

import { usePathname } from 'next/navigation';
import { createContext, useContext, useEffect, useMemo, useState, type ReactNode } from 'react';
import { LANGUAGE_NAMES, LOCALE_COOKIE, LOCALE_STORAGE, resolveLocale, translator, type Locale, type Translator } from './core';

const I18nContext = createContext<{ locale: Locale; t: Translator; setLocale: (locale: Locale) => void }>({
  locale: 'en', t: translator('en'), setLocale: () => undefined,
});

export function I18nProvider({ children, initialLocale = 'en' }: { children: ReactNode; initialLocale?: Locale }) {
  const pathname = usePathname() ?? '/';
  const [locale, setLocale] = useState(initialLocale);
  const t = useMemo(() => translator(locale), [locale]);
  useEffect(() => {
    document.documentElement.lang = locale;
    document.title = `${t(pathname === '/match' ? 'Match viewer' : pathname === '/dev/pitch' ? 'Fixture pitch' : 'Spike status')} · Tactical Arena`;
  }, [locale, t, pathname]);
  const value = useMemo(() => ({ locale, t, setLocale: (next: Locale) => {
    const supported = resolveLocale(next);
    document.cookie = `${LOCALE_COOKIE}=${supported}; Path=/; Max-Age=31536000; SameSite=Lax`;
    try { localStorage.setItem(LOCALE_STORAGE, supported); } catch { /* Cookies still persist when storage is unavailable. */ }
    setLocale(supported);
  } }), [locale, t]);
  return <I18nContext.Provider value={value}>{children}</I18nContext.Provider>;
}
export function useI18n() { return useContext(I18nContext); }
export function useT() { return useI18n().t; }

export function LanguageSelector() {
  const { locale, t, setLocale } = useI18n();
  return <select aria-label={t('Language')} value={locale} onChange={(e) => setLocale(resolveLocale(e.target.value))}
    style={{ font: 'inherit', color: 'inherit', background: 'transparent', border: '1px solid var(--chakra-colors-hairline)', borderRadius: '8px', padding: '4px 6px', maxWidth: '130px' }}>
    {Object.entries(LANGUAGE_NAMES).map(([value, label]) => <option key={value} value={value} lang={value}>{label}</option>)}
  </select>;
}
