/**
 * What changed between two snapshots. Every line is computed from the two matcher runs
 * and the two zones.csv files, so nothing here is written by hand or guessed.
 */
import type { Dataset } from "./types.ts";
import type { MatchRun } from "./matcher.ts";
import { shortTime } from "./dataset.ts";

export interface Change { kind: "zone" | "need" | "offer"; id: string; text: string }

const STATUS: Record<string, string> = {
  matched: "matched", confirm: "waiting for a person to confirm", check: "waiting for a person to check",
  lead: "a lead only", none: "no resource available", inactive: "not active",
};

export function diffSnapshots(a: Dataset, ra: MatchRun, b: Dataset, rb: MatchRun): Change[] {
  const out: Change[] = [];
  for (const zb of b.zones) {
    const za = a.zones.find((z) => z.zone === zb.zone);
    if (!za) continue;
    if (za.power !== zb.power)
      out.push({ kind: "zone", id: zb.zone, text: `${zb.streets}: power ${zb.power === "off" ? `went off at ${shortTime(zb.off_since)}` : "is back"}` +
        (zb.expected_back ? `, estimated back ${shortTime(zb.expected_back)}` : "") + "." });
    else if (za.expected_back !== zb.expected_back)
      out.push({ kind: "zone", id: zb.zone, text: `${zb.streets}: estimated return moved from ${shortTime(za.expected_back)} to ${shortTime(zb.expected_back)}.` });
  }
  const hh = new Map(b.households.map((h) => [h.household_id, h]));
  for (const n of b.needs) {
    const x = ra.results.get(n.need_id)!, y = rb.results.get(n.need_id)!;
    if (x.status === y.status && x.match === y.match) continue;
    out.push({ kind: "need", id: n.need_id, text: `${n.need_id} ${n.need_type} (${hh.get(n.household_id)!.name}): ${STATUS[x.status]} → ${STATUS[y.status]}` +
      (y.match ? `, ${y.match}` : "") + "." });
  }
  for (const r of b.resources) {
    const stopped = [...rb.results.values()].some((res) => res.options.some((o) => o.resource_id === r.resource_id && o.verdict === "not_working"));
    const was = [...ra.results.values()].some((res) => res.options.some((o) => o.resource_id === r.resource_id && o.verdict === "not_working"));
    if (stopped && !was)
      out.push({ kind: "offer", id: r.resource_id, text: `${r.resource_id} (${hh.get(r.household_id)!.name}, ${hh.get(r.household_id)!.address}) stopped working: it runs on ${r.power_source} power in a zone that lost it.` });
  }
  return out;
}
