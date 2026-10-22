import { BANDS, LANES, type Band, type FormationId, type Lane, type PlayerPosition, type TeamId, type Zone } from '../../shared-types/src/index.js';

export type FormationSlot = {
  position: PlayerPosition;
  role: string;
  zone: Zone;
  x: number;
  y: number;
};
const BAND_X: Record<Band, number> = { DEFENSIVE: 1800, BUILDUP: 3850, ATTACKING: 6300, FINAL_THIRD: 8400 };
const LANE_Y: Record<Lane, number> = { LEFT_WIDE: 900, LEFT_HALF: 3000, CENTER: 5000, RIGHT_HALF: 7000, RIGHT_WIDE: 9100 };
const slot = (position: PlayerPosition, lane: Lane, band: Band, role = 'DEFAULT'): FormationSlot => ({
  position, role, zone: { lane, band }, x: position === 'GK' ? 550 : BAND_X[band], y: LANE_Y[lane]
});
export const ALL_ZONES: ReadonlyArray<Zone> = BANDS.flatMap(band => LANES.map(lane => ({ lane, band })));

const THREE_DEF = [slot('FB','LEFT_WIDE','DEFENSIVE'), slot('CB','LEFT_HALF','DEFENSIVE'),slot('CB','RIGHT_HALF','DEFENSIVE'),slot('FB','RIGHT_WIDE','DEFENSIVE')];
const GK = slot('GK','CENTER','DEFENSIVE','GOALKEEPER');
export const FORMATION_SLOTS: Record<FormationId, ReadonlyArray<FormationSlot>> = {
  '4-3-3': [GK, ...THREE_DEF,
    slot('CM','LEFT_HALF','BUILDUP'), slot('CM','CENTER','BUILDUP'), slot('CM','RIGHT_HALF','BUILDUP'),
    slot('W','LEFT_WIDE','ATTACKING'), slot('ST','CENTER','FINAL_THIRD'), slot('W','RIGHT_WIDE','ATTACKING')],
  '4-4-2': [GK, ...THREE_DEF,
    slot('W','LEFT_WIDE','BUILDUP'), slot('CM','LEFT_HALF','BUILDUP'), slot('CM','RIGHT_HALF','BUILDUP'),slot('W','RIGHT_WIDE','BUILDUP'),
    slot('ST','LEFT_HALF','FINAL_THIRD'),slot('ST','RIGHT_HALF','FINAL_THIRD')],
  '4-2-3-1': [GK, ...THREE_DEF,
    slot('DM','LEFT_HALF','BUILDUP'),slot('DM','RIGHT_HALF','BUILDUP'),
    slot('W','LEFT_WIDE','ATTACKING'),slot('AM','CENTER','ATTACKING'),slot('W','RIGHT_WIDE','ATTACKING'),
    slot('ST','CENTER','FINAL_THIRD')]
};

export function orientSlot(slot: FormationSlot, side: TeamId): FormationSlot {
  return { ...slot, zone: { ...slot.zone }, x: side === 'BLUE' ? slot.x : 10000 - slot.x, y: side === 'BLUE' ? slot.y : 10000 - slot.y };
}
export function zoneId(zone: Zone): string { return `${zone.band}:${zone.lane}`; }
export function assertFormationsAreLegal(): void {
  for (const [id, slots] of Object.entries(FORMATION_SLOTS)) {
    if (slots.length !== 11 || slots.filter(s => s.position === 'GK').length !== 1) throw new Error(`Invalid formation ${id}`);
    for (const s of slots) {
      if (!BANDS.includes(s.zone.band) || !LANES.includes(s.zone.lane)) throw new Error(`Invalid zone in ${id}`);
      if (s.x < 0 || s.x > 10000 || s.y < 0 || s.y > 10000) throw new Error(`Bad coordinate in ${id}`);
    }
  }
}
