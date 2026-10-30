import { english, type Translator } from '@/i18n/core';
import type { KeeperAttributes, OutfieldAttributes, Position, PublicPlayer } from '@tactical-arena/contracts';

type Key = keyof OutfieldAttributes | keyof KeeperAttributes;

export type Rating = { short: string; full: string; value: number };
const localizedCache = new WeakMap<Translator, ReturnType<typeof createLocalized>>();
function localized(trn: Translator) {
  let value = localizedCache.get(trn);
  if (!value) { value = createLocalized(trn); localizedCache.set(trn, value); }
  return value;
}
function createLocalized(trn: Translator) {
  const LABEL: Record<Key, { short: string; full: string }> = {
    pace: { short: 'PAC', full: trn("Pace") },
    passing: { short: 'PAS', full: trn("Passing") },
    ballControl: { short: 'CTL', full: trn("Ball control") },
    finishing: { short: 'FIN', full: trn("Finishing") },
    defending: { short: 'DEF', full: trn("Defending") },
    stamina: { short: 'STA', full: trn("Stamina") },
    heading: { short: 'HEA', full: trn("Heading") },
    shotStopping: { short: 'SHO', full: trn("Shot stopping") },
    handling: { short: 'HAN', full: trn("Handling") },
    distribution: { short: 'DIS', full: trn("Distribution") },
  };

  /** The ratings that matter most for each position; stamina always, since it decides how fast energy drains. */
  const BY_POSITION: Record<Position, Key[]> = {
    GK: ['shotStopping', 'handling', 'distribution'],
    CB: ['defending', 'heading', 'pace', 'stamina'],
    FB: ['defending', 'pace', 'passing', 'stamina'],
    DM: ['defending', 'passing', 'ballControl', 'stamina'],
    CM: ['passing', 'ballControl', 'defending', 'stamina'],
    AM: ['passing', 'ballControl', 'finishing', 'stamina'],
    W: ['pace', 'ballControl', 'finishing', 'stamina'],
    ST: ['finishing', 'pace', 'heading', 'stamina'],
  };

  /** Public ratings (D-005) worth showing next to a player of this position. */
  function keyRatings(p: Pick<PublicPlayer, 'position' | 'attributes'>): Rating[] {
    const attrs = p.attributes as Partial<Record<Key, number>>;
    return BY_POSITION[p.position].flatMap((k) => (typeof attrs[k] === 'number' ? [{ short: trn(LABEL[k].short), full: trn(LABEL[k].full), value: attrs[k] }] : []));
  }

  /** "Pace 82, Finishing 78": for titles and screen readers. */
  function ratingsText(p: Pick<PublicPlayer, 'position' | 'attributes'>): string {
    return keyRatings(p).map((r) => `${r.full} ${r.value}`).join(', ');
  }

  /** A picker label: name, position, the most relevant ratings, and energy once it has dropped. */
  function playerOptionLabel(p: PublicPlayer): string {
    const ratings = keyRatings(p).slice(0, 3).map((r) => `${r.short} ${r.value}`).join(' ');
    const energy = Math.round(p.energy / 100);
    return `${p.name} · ${trn(p.position)} · ${ratings}${energy < 100 ? trn(" · {0}% energy", [energy]) : ''}`;
  }
  return { keyRatings, ratingsText, playerOptionLabel };
}
export function keyRatings(p: Pick<PublicPlayer, 'position' | 'attributes'>, trn: Translator = english): Rating[] { return localized(trn).keyRatings(p); }

export function ratingsText(p: Pick<PublicPlayer, 'position' | 'attributes'>, trn: Translator = english): string { return localized(trn).ratingsText(p); }

export function playerOptionLabel(p: PublicPlayer, trn: Translator = english): string { return localized(trn).playerOptionLabel(p); }
