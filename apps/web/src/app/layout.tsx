import type { Metadata, Viewport } from 'next';
import { I18nProvider } from '@/i18n/provider';
import { serverI18n } from '@/i18n/server';
import type { ReactNode } from 'react';
import { Provider } from '@/components/ui/provider';
import { SiteHeader } from '@/components/SiteHeader';
import './globals.css';

export async function generateMetadata(): Promise<Metadata> {
  const { t } = await serverI18n();
  return { title: 'Tactical Arena', description: t('Live, simultaneous-order 11v11 football tactics — engine spike.') };
}

// The root document language is chosen from each request before HTML is sent.
export const instant = false;

export const viewport: Viewport = {
  themeColor: [
    { media: '(prefers-color-scheme: light)', color: '#f5f5f7' },
    { media: '(prefers-color-scheme: dark)', color: '#000000' },
  ],
};

export default async function RootLayout({ children }: Readonly<{ children: ReactNode }>) {
  const { locale } = await serverI18n();
  return (
    <html lang={locale}>
      <body>
        <I18nProvider initialLocale={locale}>
        <Provider>
          <SiteHeader />
          <main>{children}</main>
        </Provider>
        </I18nProvider>
      </body>
    </html>
  );
}
