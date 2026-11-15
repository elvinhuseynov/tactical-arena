import az from './messages/az.json';
import tr from './messages/tr.json';
import ru from './messages/ru.json';

export const LOCALES = ['en', 'az', 'tr', 'ru'] as const;
export type Locale = (typeof LOCALES)[number];
export const LANGUAGE_NAMES: Record<Locale, string> = { en: 'English', az: 'Azərbaycanca', tr: 'Türkçe', ru: 'Русский' };
export const LOCALE_COOKIE = 'ta-locale';
export const LOCALE_STORAGE = 'ta-locale';
export type Message = { key: string; values?: readonly unknown[] };
export type UserMessage = string | Message;
export type Translator = (message: string | number | Message | null | undefined, values?: readonly unknown[]) => string;
const catalogs: Record<Exclude<Locale, 'en'>, Record<string, string>> = { az, tr, ru };
export function resolveLocale(value: string | null | undefined): Locale {
  const language = value?.toLowerCase().split(/[-_]/)[0];
  return LOCALES.includes(language as Locale) ? language as Locale : 'en';
}
/** Choose the highest-priority supported browser language, including regional variants. */
export function negotiateLocale(header: string | null | undefined): Locale {
  const candidates = (header ?? '').split(',').map((part, index) => {
    const [language, weight] = part.trim().split(';q=');
    return { language: language.toLowerCase().split(/[-_]/)[0], weight: weight === undefined ? 1 : Number(weight), index };
  }).filter((item) => item.weight > 0 && LOCALES.includes(item.language as Locale))
    .sort((a, b) => b.weight - a.weight || a.index - b.index);
  return candidates[0]?.language as Locale ?? 'en';
}

/** The context prefix of a key such as "[nav] Play". */
const CONTEXT = /^\[[a-z]+\] /;

export function translator(locale: Locale): Translator {
  const t: Translator = (message, values) => {
    if (typeof message === 'object' && message !== null) {
      return t(message.key, message.values?.map((value) => typeof value === 'string' ? t(value) : value));
    }
    const key = String(message ?? '');
    const catalog = locale === 'en' ? null : catalogs[locale];
    // A key may carry a context ("[nav] Play") where one English word has two meanings; English shows the text after it.
    const template = catalog && Object.hasOwn(catalog, key) ? catalog[key] : key.replace(CONTEXT, '');
    return values ? template.replace(/\{(\d+)\}/g, (token, index: string) => {
      const value = values[Number(index)];
      return typeof value === 'object' && value !== null && 'key' in value
        ? t(value as Message) : String(value ?? token);
    }) : template;
  };
  return t;
}
export const english = translator('en');
