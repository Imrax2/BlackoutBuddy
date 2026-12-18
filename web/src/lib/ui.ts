// Shared look. The chrome is ink and grey; colour is spent on three things only:
// red for a life-critical need, blue for a confirmed offer, and the mark itself
// (dashed = not confirmed, hollow = not active yet). Icons are grey and say WHAT.
import {
  Droplet, Flame, HeartPulse, Refrigerator, Smartphone, Soup, Syringe, type LucideIcon,
} from "lucide-react";
import type { Dataset, ResourceType } from "./types";
import type { MatchRun, Status } from "./matcher";

export const TYPE_ICON: Record<ResourceType, LucideIcon> = {
  "medicine cooling": Syringe,
  "power for a medical device": HeartPulse,
  "food cooling": Refrigerator,
  "phone charging": Smartphone,
  "drinking water": Droplet,
  "warm room": Flame,
  "hot meals": Soup,
};

export const TYPE_LABEL: Record<ResourceType, string> = {
  "medicine cooling": "Medicine cooling",
  "power for a medical device": "Medical device power",
  "food cooling": "Food cooling",
  "phone charging": "Phone charging",
  "drinking water": "Drinking water",
  "warm room": "Warm room",
  "hot meals": "Hot meals",
};

export const INK = "#141414";
export const RED = "#c4242a";
export const BLUE = "#1d5fbf";
export const GREY = "#6b6b6b";

/** What a household on the map is, most urgent first. */
export type HouseStatus = "critical" | "need" | "offer" | "lead" | "planned" | "idle";

/** fill / stroke / dash: the mark on the map and in the key are drawn from this one object. */
export const HOUSE_STATUS: Record<HouseStatus, { fill: string; stroke: string; dash?: string; icon: string; label: string }> = {
  critical: { fill: RED, stroke: RED, icon: "#fff", label: "Life-critical need" },
  need: { fill: INK, stroke: INK, icon: "#fff", label: "Needs help now" },
  offer: { fill: BLUE, stroke: BLUE, icon: "#fff", label: "Confirmed offer" },
  lead: { fill: "#fff", stroke: BLUE, dash: "3 2", icon: BLUE, label: "Offer, not confirmed" },
  planned: { fill: "#fff", stroke: "#8a8a8a", icon: "#5f5f5f", label: "Needs help if power goes" },
  idle: { fill: "#d4d4d4", stroke: "#bdbdbd", icon: "#5f5f5f", label: "Registered, nothing listed" },
};

export function houseStatus(d: Dataset, run: MatchRun, household_id: string): HouseStatus {
  const needs = d.needs.filter((n) => n.household_id === household_id);
  const res = d.resources.filter((r) => r.household_id === household_id);
  const active = needs.filter((n) => run.results.get(n.need_id)?.active);
  if (active.some((n) => n.life_critical)) return "critical";
  if (active.length) return "need";
  if (res.some((r) => r.confirmed)) return "offer";
  if (res.length) return "lead";
  if (needs.length) return "planned";
  return "idle";
}

export const RANK: Record<HouseStatus, number> = { critical: 0, need: 1, offer: 2, lead: 3, planned: 4, idle: 5 };

/** Match status of a need, as a pale pill. Red only where a person must act on a life-critical case. */
export const NEED_STATUS: Record<Status, { label: string; tone: "neg" | "warn" | "pos" | "neutral" }> = {
  confirm: { label: "Confirm by phone", tone: "neg" },
  none: { label: "No match", tone: "neg" },
  check: { label: "Person must check", tone: "warn" },
  lead: { label: "Lead only", tone: "warn" },
  matched: { label: "Matched", tone: "pos" },
  inactive: { label: "Not active", tone: "neutral" },
};

export const PILL: Record<"neg" | "warn" | "pos" | "neutral" | "blue", string> = {
  neg: "bg-[#ffedea] text-[#831c1e]",
  warn: "bg-[#fffbeb] text-[#92400e]",
  pos: "bg-[#e8f0fb] text-[#143f7e]",
  neutral: "bg-[#eeeeee] text-[#3d3d3d]",
  blue: "bg-[#e8f0fb] text-[#143f7e]",
};

/** "8 Birch Lane, flat 1" -> { key: "8 birch lane", number: 8, street: "Birch Lane", unit: "flat 1" } */
export function splitAddress(address: string) {
  const [main, ...rest] = address.split(",");
  const m = main.trim().match(/^(\d+)\s+(.*)$/)!;
  return { key: main.trim().toLowerCase(), number: Number(m[1]), street: m[2], unit: rest.join(",").trim() || null };
}
