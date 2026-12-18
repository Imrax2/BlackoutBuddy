/**
 * "Where do I find ...?" Two steps, kept apart on purpose:
 *  1. the question is turned into ONE resource type (an AI model, or keywords when no key is set);
 *  2. plain rules find the offers of that type. Favourites (trusted people) come first inside a tier.
 * The model never sees the data and never picks a person. Its only output is one value from RESOURCE_TYPES.
 */
import { RESOURCE_TYPES, type Dataset, type Resource, type ResourceType } from "./types.ts";
import type { MatchRun } from "./matcher.ts";
import { toMs } from "./dataset.ts";

const KEYWORDS: [ResourceType, RegExp][] = [
  ["power for a medical device", /oxygen|concentrator|ventilat|cpap|dialysis|medical device|nebuli|breathing machine/i],
  ["medicine cooling", /insulin|medicine|medication|fridge.*(med|insulin)|(med|insulin).*fridge|pens?\b/i],
  ["drinking water", /\bwater\b|thirst|drink/i],
  ["phone charging", /phone|charg|socket|battery/i],
  ["warm room", /\bwarm|\bheat|\bcold\b|shelter/i],
  ["hot meals", /\bmeals?\b|hot food|\bcook|\beat\b|hungry|dinner|lunch/i],
  ["food cooling", /freezer|food.*(cool|fridge|keep)|fridge/i],
];

/** Offline fallback: the first matching keyword wins. Returns null when nothing matches (never a guess). */
export function keywordType(question: string): ResourceType | null {
  for (const [t, re] of KEYWORDS) if (re.test(question)) return t;
  return null;
}

/** "where do I find medical help?" is ambiguous: say so instead of choosing. */
export const MEDICAL_GROUP: ResourceType[] = ["medicine cooling", "power for a medical device"];
export const isMedicalHelp = (q: string) => /medical help|medical|doctor|nurse|first aid|ill\b|sick|health/i.test(q) && keywordType(q) == null;

export interface Candidate {
  resource_id: string;
  household_id: string;
  type: ResourceType;
  /** confirmed and working, or only a lead */
  tier: "confirmed" | "lead";
  trusted: boolean;
  reasons: string[];
  /** metres from the user's spot, measured on the drawn map (placement is illustrative) */
  distance_m: number | null;
}

export interface Found { candidates: Candidate[]; notWorking: Resource[] }

/** Offers of the given types, ranked: confirmed before lead, then trusted first, then the closest to `from`. */
export interface From { pos: [number, number]; xy: Map<string, [number, number]> }

export function findHelp(types: ResourceType[], d: Dataset, trusted: Set<string>, now: number, from?: From): Found {
  const zone = new Map(d.zones.map((z) => [z.zone, z]));
  const hh = new Map(d.households.map((h) => [h.household_id, h]));
  const candidates: Candidate[] = [];
  const notWorking: Resource[] = [];
  for (const r of d.resources.filter((x) => types.includes(x.resource_type))) {
    const z = zone.get(hh.get(r.household_id)!.zone)!;
    const reasons: string[] = [];
    if (r.power_source === "grid") {
      if (z.power !== "on") { notWorking.push(r); continue; }
      reasons.push(`On grid power in ${z.streets}, which has power.`);
    } else if (r.power_source === "generator") {
      if (!r.available_until) { reasons.push("Generator with no end time: ask how long it runs."); }
      else if (toMs(r.available_until) <= now) { notWorking.push(r); continue; }
      else reasons.push(`Generator runs until ${r.available_until}.`);
    } else reasons.push("Needs no power.");
    reasons.push(r.confirmed ? `Confirmed by ${r.confirmed_by} at ${r.confirmed_at}.` : "Not confirmed yet: only a lead, never promised.");
    candidates.push({ resource_id: r.resource_id, household_id: r.household_id, type: r.resource_type,
      tier: r.confirmed ? "confirmed" : "lead", trusted: trusted.has(r.household_id), reasons,
      distance_m: from && from.xy.has(r.household_id) ? Math.round(Math.hypot(...(from.xy.get(r.household_id)!.map((v, i) => v - from.pos[i]) as [number, number]))) : null });
  }
  candidates.sort((a, b) => Number(a.tier === "lead") - Number(b.tier === "lead") || Number(b.trusted) - Number(a.trusted) ||
    (a.distance_m ?? Infinity) - (b.distance_m ?? Infinity));
  return { candidates, notWorking };
}

export const isType = (v: unknown): v is ResourceType => typeof v === "string" && (RESOURCE_TYPES as readonly string[]).includes(v);
export type { MatchRun };
