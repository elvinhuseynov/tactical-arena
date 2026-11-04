import { english, type Translator } from '@/i18n/core';
import type { PublicPlayer, TeamId } from '@tactical-arena/contracts';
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
