import { cookies, headers } from 'next/headers';
import { LOCALE_COOKIE, resolveLocale, negotiateLocale, translator } from './core';
export async function serverI18n() {
  const jar = await cookies();
  const request = await headers();
  const locale = jar.has(LOCALE_COOKIE) ? resolveLocale(jar.get(LOCALE_COOKIE)?.value) : negotiateLocale(request.get('accept-language'));
  return { locale, t: translator(locale) };
}
