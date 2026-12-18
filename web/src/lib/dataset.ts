import type { Dataset, Household, Need, Resource, Zone } from "./types.ts";

/** Scenario clock from the sample pack README: "Now is 18 December 2026, 09:30." */
export const NOW_TEXT = "2026-12-18 09:30";

/** "YYYY-MM-DD HH:MM" (local time) to epoch ms. */
export function toMs(t: string): number {
  return Date.parse(t.replace(" ", "T") + ":00");
}
export const NOW = toMs(NOW_TEXT);

/** Minimal RFC 4180 CSV parser (quoted fields, commas inside quotes). */
export function parseCsv(text: string): Record<string, string>[] {
  const rows: string[][] = [];
  let row: string[] = [];
  let field = "";
  let quoted = false;
  for (let i = 0; i < text.length; i++) {
    const c = text[i];
    if (quoted) {
      if (c === '"' && text[i + 1] === '"') { field += '"'; i++; }
      else if (c === '"') quoted = false;
      else field += c;
    } else if (c === '"') quoted = true;
    else if (c === ",") { row.push(field); field = ""; }
    else if (c === "\n" || c === "\r") {
      if (c === "\r" && text[i + 1] === "\n") i++;
      row.push(field); field = "";
      if (row.some((x) => x !== "")) rows.push(row);
      row = [];
    } else field += c;
  }
  row.push(field);
  if (row.some((x) => x !== "")) rows.push(row);
  const [head, ...body] = rows;
  return body.map((r) => Object.fromEntries(head.map((h, i) => [h.trim(), (r[i] ?? "").trim()])));
}

const blank = (v: string) => (v === "" ? null : v);

export function buildDataset(csv: { zones: string; households: string; needs: string; resources: string }): Dataset {
  const zones: Zone[] = parseCsv(csv.zones).map((r) => ({
    zone: r.zone, streets: r.streets, power: r.power as Zone["power"],
    off_since: blank(r.off_since), expected_back: blank(r.expected_back),
  }));
  const households: Household[] = parseCsv(csv.households).map((r) => ({
    household_id: r.household_id, name: r.name, kind: r.kind as Household["kind"], address: r.address,
    zone: r.zone, people: Number(r.people), phone: r.phone, registered_at: r.registered_at,
  }));
  const needs: Need[] = parseCsv(csv.needs).map((r) => ({
    need_id: r.need_id, household_id: r.household_id, need_type: r.need_type as Need["need_type"],
    life_critical: r.life_critical === "yes", details: r.details,
    active_when: r.active_when as Need["active_when"], reported_at: r.reported_at,
  }));
  const resources: Resource[] = parseCsv(csv.resources).map((r) => ({
    resource_id: r.resource_id, household_id: r.household_id, resource_type: r.resource_type as Resource["resource_type"],
    power_source: r.power_source as Resource["power_source"], capacity: blank(r.capacity),
    available_until: blank(r.available_until), confirmed: r.confirmed === "yes",
    confirmed_by: blank(r.confirmed_by), confirmed_at: blank(r.confirmed_at), notes: blank(r.notes),
  }));
  return { zones, households, needs, resources };
}

/**
 * Two dated snapshots of the same neighbourhood. Only zones.csv and the clock differ:
 * the 11:30 snapshot is the operator update (data/updates/2026-12-18-1130/).
 */
export const SNAPSHOTS = [
  { id: "0930", label: "09:30", now_text: "2026-12-18 09:30", zones: "zones.csv" },
  { id: "1130", label: "11:30", now_text: "2026-12-18 11:30", zones: "zones.update-1130.csv" },
] as const;
export type SnapshotId = (typeof SNAPSHOTS)[number]["id"];

export async function loadDataset(snapshot: SnapshotId = "1130", base = "/data"): Promise<Dataset> {
  const snap = SNAPSHOTS.find((s) => s.id === snapshot)!;
  const get = (f: string) => fetch(`${base}/${f}`).then((r) => r.text());
  const [zones, households, needs, resources] = await Promise.all(
    [snap.zones, "households.csv", "needs.csv", "resources.csv"].map(get),
  );
  return { ...buildDataset({ zones, households, needs, resources }), now_text: snap.now_text };
}

/** "2026-12-18 07:15" -> "07:15" today, else "18 Dec 07:15" / "10 Oct". */
export function shortTime(t: string | null): string {
  if (!t) return "missing";
  const [d, hm] = t.split(" ");
  if (d === NOW_TEXT.split(" ")[0]) return hm;
  const months = ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"];
  const [, m, day] = d.split("-");
  return `${Number(day)} ${months[Number(m) - 1]} ${hm}`;
}
