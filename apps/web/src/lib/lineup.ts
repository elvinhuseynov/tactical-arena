import { english, type Translator } from '@/i18n/core';
import type { Position, PublicPlayer, TeamId } from '@tactical-arena/contracts';
import { keyRatings } from '@/lib/ratings';

export type Suitability = { short: string; full: string; value: number; natural: number; delta: number };
const localizedCache = new WeakMap<Translator, ReturnType<typeof createLocalized>>();
function localized(trn: Translator) {
  let value = localizedCache.get(trn);
  if (!value) { value = createLocalized(trn); localizedCache.set(trn, value); }
  return value;
}
function createLocalized(trn: Translator) {
  /** A side's eleven in formation-slot order (keeper first). */
  function pool(players: PublicPlayer[], team: TeamId): PublicPlayer[] {
    return players.filter((p) => p.teamId === team).sort((a, b) => a.slot - b.slot);
  }

  function naturalLineup(squad: PublicPlayer[]): string[] {
    return squad.map((p) => p.id);
  }

  function isNatural(squad: PublicPlayer[], lineup: string[] | undefined): boolean {
    return !lineup || lineup.every((id, i) => id === squad[i]?.id);
  }

  /**
   * The side as the engine will field it (D-089): slot k takes its position, role and spot from {@code slots} (the
   * players picked for the formation), and is filled by the player the lineup names there, from the squad or the bench
   * (D-094), who keeps his own attributes and natural position.
   */
  function applyLineup(slots: PublicPlayer[], lineup: string[] | undefined, bench: PublicPlayer[] = []): PublicPlayer[] {
    if (!lineup) return slots;
    const byId = new Map([...slots, ...bench].map((p) => [p.id, p]));
    return slots.map((slot, k) => {
      const p = byId.get(lineup[k]) ?? slot;
      return { ...slot, id: p.id, name: p.name, energy: p.energy, attributes: p.attributes, goalkeeper: p.goalkeeper, naturalPosition: p.naturalPosition };
    });
  }

  /** Puts bench player {@code id} in slot {@code slot}; the player there drops to the bench. */
  function replaceInSlot(lineup: string[], slot: number, id: string): string[] {
    return lineup.map((x, k) => (k === slot ? id : x));
  }

  /** Swaps the players in two outfield slots; the keeper stays in goal, so slot 0 never moves. */
  function swapSlots(lineup: string[], a: number, b: number): string[] {
    if (a === b || a === 0 || b === 0) return lineup;
    const next = [...lineup];
    [next[a], next[b]] = [next[b], next[a]];
    return next;
  }

  /** Why a lineup cannot be sent, or null when it can. The server checks the same rules (Squads.createSide). */
  function lineupProblem(squad: PublicPlayer[], lineup: string[] | undefined, bench: PublicPlayer[] = []): string | null {
    if (!lineup) return null;
    const byId = new Map([...squad, ...bench].map((p) => [p.id, p]));
    if (lineup.length !== squad.length) return trn("The lineup must name all {0} players.", [squad.length]);
    if (new Set(lineup).size !== lineup.length) return trn("A player is named twice.");
    if (lineup.some((id) => !byId.has(id))) return trn("The lineup names a player who is not in this squad.");
    if (!byId.get(lineup[0])?.goalkeeper || lineup.slice(1).some((id) => byId.get(id)?.goalkeeper)) {
      return trn("The goalkeeper must stay in goal.");
    }
    return null;
  }

  /**
   * How a player's own ratings compare with those of the player picked for this slot, on the ratings that matter for
   * the slot's position. Real attribute differences only; no invented score.
   */
  function suitability(player: PublicPlayer, slotOwner: PublicPlayer, slotPosition: PublicPlayer['position']): Suitability[] {
    const own = keyRatings({ position: slotPosition, attributes: player.attributes }, trn);
    const natural = new Map(keyRatings({ position: slotPosition, attributes: slotOwner.attributes }, trn).map((r) => [r.short, r.value]));
    return own.map((r) => {
      const n = natural.get(r.short) ?? r.value;
      return { ...r, natural: n, delta: r.value - n };
    });
  }
  return { pool, naturalLineup, isNatural, applyLineup, replaceInSlot, swapSlots, lineupProblem, suitability };
}
export function pool(players: PublicPlayer[], team: TeamId, trn: Translator = english): PublicPlayer[] { return localized(trn).pool(players, team); }

export function naturalLineup(squad: PublicPlayer[], trn: Translator = english): string[] { return localized(trn).naturalLineup(squad); }

export function isNatural(squad: PublicPlayer[], lineup: string[] | undefined, trn: Translator = english): boolean { return localized(trn).isNatural(squad, lineup); }

export function applyLineup(slots: PublicPlayer[], lineup: string[] | undefined, bench: PublicPlayer[] = [], trn: Translator = english): PublicPlayer[] { return localized(trn).applyLineup(slots, lineup, bench); }

export function replaceInSlot(lineup: string[], slot: number, id: string, trn: Translator = english): string[] { return localized(trn).replaceInSlot(lineup, slot, id); }

export function swapSlots(lineup: string[], a: number, b: number, trn: Translator = english): string[] { return localized(trn).swapSlots(lineup, a, b); }

export function lineupProblem(squad: PublicPlayer[], lineup: string[] | undefined, bench: PublicPlayer[] = [], trn: Translator = english): string | null { return localized(trn).lineupProblem(squad, lineup, bench); }

export function suitability(player: PublicPlayer, slotOwner: PublicPlayer, slotPosition: PublicPlayer['position'], trn: Translator = english): Suitability[] { return localized(trn).suitability(player, slotOwner, slotPosition); }

const FAMILY: Record<Position, string> = { GK: 'GK', CB: 'DEF', FB: 'DEF', WB: 'DEF', DM: 'MID', CM: 'MID', AM: 'MID', W: 'ATT', ST: 'ATT' };
/** How far apart two positions' jobs are, beyond being in the same family (1) or not (3). */
const NEAR: Record<string, number> = {
  'FB|WB': 0.4, 'CM|DM': 0.5, 'AM|CM': 0.6, 'AM|ST': 1, 'AM|W': 1, 'ST|W': 1, 'CB|FB': 1, 'CB|WB': 1, 'W|WB': 1.5, 'CB|DM': 1.5,
  'CM|W': 2,
};
const wide = (y: number) => Math.abs(y - 5000) > 3000;

/** Cost of moving the player from {@code from} (his slot now) to {@code to} (a slot of the new formation). */
function moveCost(from: PublicPlayer, fromSlot: number, to: PublicPlayer, toSlot: number): number {
  const a = from.position;
  const b = to.position;
  const key = [a, b].sort().join('|');
  // A wide midfielder and a winger do the same job on the flank (4-4-2's wide men are CMs, D-068).
  const flank = key === 'CM|W' && wide(from.y) && wide(to.y);
  const role = a === b ? 0 : flank ? 0.6 : NEAR[key] ?? (FAMILY[a] === FAMILY[b] ? 1 : 3);
  return role + (0.6 * Math.abs(from.y - to.y)) / 8200 + (fromSlot === toSlot ? 0 : 0.05);
}

/**
 * Who plays where after a change of formation between rounds (D-093). The engine keeps each player in his slot
 * number; this picks, among all ways to place the ten outfielders, the one that changes their jobs least: same position
 * first, then a neighbouring one (full-back ↔ wing-back, central ↔ holding midfielder, wide midfielder ↔ winger), with
 * left kept left. Exact (dynamic programming over the slots taken); the keeper stays in goal.
 *
 * @param lineup   ids in the current formation's slot order
 * @param oldSlots the current formation's slots (positions and spots)
 * @param newSlots the new formation's slots
 * @returns ids in the new formation's slot order
 */
export function remapToFormation(lineup: string[], oldSlots: PublicPlayer[], newSlots: PublicPlayer[]): string[] {
  const n = lineup.length - 1;
  if (n <= 0 || oldSlots.length !== lineup.length || newSlots.length !== lineup.length) return lineup;
  const cost = (i: number, j: number) => moveCost(oldSlots[i + 1], i + 1, newSlots[j + 1], j + 1);
  const full = (1 << n) - 1;
  const best = new Float64Array(1 << n).fill(Infinity);
  const choice = new Int8Array(1 << n).fill(-1);
  best[0] = 0;
  for (let mask = 0; mask < full; mask++) {
    if (best[mask] === Infinity) continue;
    let i = 0;
    for (let m = mask; m; m &= m - 1) i++;
    for (let j = 0; j < n; j++) {
      if (mask & (1 << j)) continue;
      const next = mask | (1 << j);
      const c = best[mask] + cost(i, j);
      if (c < best[next] - 1e-9) {
        best[next] = c;
        choice[next] = j;
      }
    }
  }
  const out = [...lineup];
  let mask = full;
  for (let i = n - 1; i >= 0; i--) {
    const j = choice[mask];
    out[j + 1] = lineup[i + 1];
    mask &= ~(1 << j);
  }
  return out;
}

/** How many of the eleven play a different position in {@code next} (new slots) than in {@code lineup} (old slots). */
export function roleChanges(lineup: string[], oldSlots: PublicPlayer[], next: string[], newSlots: PublicPlayer[]): number {
  return next.filter((id, k) => oldSlots[lineup.indexOf(id)]?.position !== newSlots[k]?.position).length;
}
