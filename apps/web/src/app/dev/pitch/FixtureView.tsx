import { fetchDemoFixture, type FixtureQuery } from '@/lib/api';
import { FixtureDisplay } from './FixtureDisplay';
import { FixtureError } from './FixtureError';
import { serverI18n } from '@/i18n/server';
const DEFAULTS: FixtureQuery = { blueSquad: 'POSSESSION', redSquad: 'COUNTER', blueFormation: '4-3-3', redFormation: '4-4-2' };
export async function FixtureView({ searchParams }: { searchParams: Promise<Record<string, string | string[] | undefined>> }) {
  const params = await searchParams;
  const query = { ...DEFAULTS };
  for (const key of Object.keys(query) as (keyof FixtureQuery)[]) {
    const allowed = key.endsWith('Squad') ? ['BALANCED', 'POSSESSION', 'COUNTER'] : ['4-3-3', '4-4-2', '4-2-3-1'];
    const value = params[key];
    if (typeof value === 'string' && allowed.includes(value)) query[key] = value;
  }
  const { locale } = await serverI18n();
  const view = await fetchDemoFixture(query, locale).catch(() => null);
  return view ? <FixtureDisplay view={view} query={query} /> : <FixtureError />;
}
