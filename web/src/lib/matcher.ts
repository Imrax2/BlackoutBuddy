/**
 * BlackoutBuddy matcher: the AI feature's decision step. It is plain rules,
 * so the team can explain every result.
 *
 * It follows the sample pack's rules (data/sample-pack/README.md):
 *  - Life-critical needs are processed first. A person confirms every life-critical match.
 *  - A match needs a CONFIRMED resource of the RIGHT TYPE that is WORKING and has ROOM.
 *  - Grid-powered resources work only while their zone has power.
 *  - A generator works until its available_until time.
 *  - An unconfirmed offer is shown as a lead, never promised.
 *  - A need "if power goes out" is active only when its zone has no power.
 *  - Water needs are per day; water offers are a total stock.
 *  - An offer with an end time is compared with the zone's expected_back. An offer that ends
 *    before power is back is flagged for a person. expected_back is only an estimate, so the
 *    matcher never turns it into a duration the data does not give.
 *
 * Every statement carries the CSV fields it used (Cite). If a field is
 * missing, or capacity and need can't be compared, the result says so and
 * hands the case to the coordinator. It never estimates.
 */
import type { Cite, Dataset, Household, Need, Resource, ResourceType } from "./types.ts";
import { NOW, toMs } from "./dataset.ts";

export type Status = "matched" | "confirm" | "check" | "lead" | "none" | "inactive";
export type Verdict = "usable" | "lead" | "unclear" | "not_working" | "no_room";

export interface Option {
  resource_id: string;
  verdict: Verdict;
  reasons: string[];
  cites: Cite[];
  coverage?: string;
  /** the offer is usable but something about it needs a person (for example it ends before power is back) */
  warnings?: string[];
}

export interface NeedResult {
  need_id: string;
  active: boolean;
  status: Status;
  /** resource proposed for this need (never set for "lead" / "none" / "inactive") */
  match: string | null;
  handoff: boolean;
  handoff_reasons: string[];
  summary: string;
  active_reason: string;
  options: Option[];
  cites: Cite[];
}

export interface MatchRun {
  results: Map<string, NeedResult>;
  /** order in which needs were processed (life-critical first, then oldest report) */
  order: string[];
  duplicates: DuplicatePair[];
}

export interface DuplicatePair {
  earlier: string; // household_id registered first
  later: string;
  reason: string;
  cites: Cite[];
}

const c = (file: Cite["file"], id: string, field: string, value: string | number | boolean | null): Cite =>
  ({ file, id, field, value: value == null ? null : String(value) });

// ---------- capacity: only exact, comparable numbers, otherwise "unclear" ----------

interface Units { unit: string; capacity: number | null; demand: number | null; why?: string }

function num(text: string | null, re: RegExp): number | null {
  if (!text) return null;
  const m = text.match(re);
  return m ? Number(m[1]) : null;
}

/** Reads capacity and need in the same unit, or returns nulls if the texts can't be compared. */
function units(type: ResourceType, capacity: string | null, details: string): Units {
  switch (type) {
    case "phone charging":
      return { unit: "sockets", capacity: num(capacity, /^(\d+)\s*sockets?$/i), demand: num(details, /(\d+)\s*phones?/i) };
    case "medicine cooling":
      return { unit: "households", capacity: num(capacity, /^(\d+)\s*households?$/i), demand: 1 };
    case "warm room":
      return { unit: "people", capacity: num(capacity, /^(\d+)\s*people$/i), demand: num(details, /(\d+)\s*(?:person|people)/i) };
    case "hot meals":
      return { unit: "meals", capacity: num(capacity, /^meals for\s*(\d+)$/i), demand: num(details, /for\s*(\d+)/i) };
    case "drinking water":
      return { unit: "litres", capacity: num(capacity, /^(\d+)\s*litres?$/i), demand: num(details, /(\d+)\s*litres?\s*a day/i) };
    case "power for a medical device": {
      const watts = num(capacity, /up to\s*(\d+)\s*W\b/i);
      const devices = num(capacity, /^(\d+)\s*device/i);
      const need = num(details, /(\d+)\s*W\b/i);
      if (watts != null && need != null && need > watts)
        return { unit: "devices", capacity: 0, demand: 1, why: `the device needs ${need} W but the offer is up to ${watts} W` };
      return { unit: "devices", capacity: watts != null && need != null ? devices : null, demand: 1 };
    }
    case "food cooling":
      // "1 freezer load" vs "A full chest freezer": no shared unit in the data
      return { unit: "freezer loads", capacity: null, demand: null };
  }
}

// ---------- duplicates: same address and same surname/initial ----------

const normAddr = (a: string) => a.toLowerCase().replace(/\s+/g, " ").trim();
function sameName(a: string, b: string) {
  const pa = a.toLowerCase().replace(/\./g, "").split(/\s+/), pb = b.toLowerCase().replace(/\./g, "").split(/\s+/);
  const sa = pa[pa.length - 1], sb = pb[pb.length - 1];
  return sa === sb && pa[0][0] === pb[0][0];
}

export function findDuplicates(d: Dataset): DuplicatePair[] {
  const out: DuplicatePair[] = [];
  const hs = [...d.households].sort((a, b) => toMs(a.registered_at) - toMs(b.registered_at));
  for (let i = 0; i < hs.length; i++)
    for (let j = i + 1; j < hs.length; j++) {
      const a = hs[i], b = hs[j];
      if (normAddr(a.address) === normAddr(b.address) && sameName(a.name, b.name))
        out.push({
          earlier: a.household_id, later: b.household_id,
          reason: `${b.household_id} "${b.name}" has the same address as ${a.household_id} "${a.name}" and a matching name. It may be the same household registered twice.`,
          cites: [c("households.csv", a.household_id, "name", a.name), c("households.csv", a.household_id, "address", a.address),
            c("households.csv", b.household_id, "name", b.name), c("households.csv", b.household_id, "address", b.address),
            c("households.csv", b.household_id, "registered_at", b.registered_at)],
        });
    }
  return out;
}

// ---------- main ----------

export function runMatcher(d: Dataset, now = NOW): MatchRun {
  const hh = new Map(d.households.map((h) => [h.household_id, h]));
  const zone = new Map(d.zones.map((z) => [z.zone, z]));
  const duplicates = findDuplicates(d);
  const results = new Map<string, NeedResult>();

  // remaining room per resource, in the units() unit; water tracks litres/day promised
  const used = new Map<string, number>();
  const sharedWith = new Map<string, string[]>();

  const order = [...d.needs].sort((a, b) =>
    Number(b.life_critical) - Number(a.life_critical) || toMs(a.reported_at) - toMs(b.reported_at));

  for (const need of order) {
    const home = hh.get(need.household_id)!;
    const z = zone.get(home.zone)!;
    const cites: Cite[] = [
      c("needs.csv", need.need_id, "need_type", need.need_type),
      c("needs.csv", need.need_id, "details", need.details),
      c("needs.csv", need.need_id, "life_critical", need.life_critical ? "yes" : "no"),
      c("needs.csv", need.need_id, "active_when", need.active_when),
      c("zones.csv", z.zone, "power", z.power),
    ];

    // 1. is the need active?
    const active = need.active_when === "now" || (need.active_when === "if power goes out" && z.power === "off");
    const active_reason = need.active_when === "now"
      ? "Needed now (active_when = now)."
      : active
        ? `Registered for a power cut, and zone ${z.zone} has no power, so it is active.`
        : `Only needed if the power goes out. Zone ${z.zone} (${z.streets}) has power, so it is not active.`;
    if (!active) {
      results.set(need.need_id, { need_id: need.need_id, active, status: "inactive", match: null, handoff: false,
        handoff_reasons: [], summary: "Not active: the zone still has power.", active_reason, options: [], cites });
      continue;
    }

    // 2. possible duplicate registration: a person must check before giving twice
    const dup = duplicates.find((p) => p.later === need.household_id &&
      d.needs.some((n) => n.household_id === p.earlier && n.need_type === need.need_type));
    if (dup) {
      const twin = d.needs.find((n) => n.household_id === dup.earlier && n.need_type === need.need_type)!;
      results.set(need.need_id, {
        need_id: need.need_id, active, status: "check", match: null, handoff: true,
        handoff_reasons: [`${dup.reason} ${twin.need_id} asks for the same thing ("${twin.details}"). Call to check before giving it twice.`],
        summary: `Possible duplicate of ${twin.need_id}: not matched until a person checks.`,
        active_reason, options: [],
        cites: [...cites, ...dup.cites, c("needs.csv", twin.need_id, "details", twin.details)],
      });
      continue;
    }

    // 3. evaluate every resource of the right type
    const options: Option[] = [];
    for (const r of d.resources.filter((x) => x.resource_type === need.need_type)) {
      options.push(evaluate(need, r, hh.get(r.household_id)!, zone, used, now, z));
    }
    const rank: Record<Verdict, number> = { usable: 0, unclear: 1, lead: 2, no_room: 3, not_working: 4 };
    options.sort((a, b) => rank[a.verdict] - rank[b.verdict]);

    const usable = options.find((o) => o.verdict === "usable");
    const handoff_reasons: string[] = [];
    let status: Status;
    let match: string | null = null;
    let summary: string;

    if (usable) {
      match = usable.resource_id;
      handoff_reasons.push(...(usable.warnings ?? []));
      const u = units(need.need_type, d.resources.find((r) => r.resource_id === match)!.capacity, need.details);
      used.set(match, (used.get(match) ?? 0) + (u.demand ?? 0));
      sharedWith.set(match, [...(sharedWith.get(match) ?? []), need.need_id]);
      const owner = hh.get(d.resources.find((r) => r.resource_id === match)!.household_id)!;
      if (need.life_critical) {
        status = "confirm";
        handoff_reasons.push("Life-critical need: a person must confirm this match before anyone relies on it.");
        summary = `Proposed: ${match} at ${owner.name}. The coordinator must confirm it.`;
      } else if (usable.warnings?.length) {
        status = "check";
        summary = `${match} at ${owner.name} fits, but a person has to check it first.`;
      } else {
        status = "matched";
        summary = `Matched to ${match} at ${owner.name} (${owner.address}).`;
      }
    } else if (options.some((o) => o.verdict === "unclear")) {
      status = "check";
      const o = options.find((x) => x.verdict === "unclear")!;
      handoff_reasons.push(`No offer can be confirmed from the data. ${o.resource_id}: ${o.reasons[o.reasons.length - 1]}`);
      summary = "Unclear: a person has to check the offer.";
    } else if (options.some((o) => o.verdict === "lead")) {
      status = "lead";
      const o = options.find((x) => x.verdict === "lead")!;
      handoff_reasons.push(`${o.resource_id} is not confirmed. It can be followed up as a lead, but it is not promised.`);
      summary = `Lead only: ${o.resource_id} is not confirmed.`;
    } else {
      status = "none";
      handoff_reasons.push(options.length
        ? "Every offer of this type is either not working or full."
        : `Nobody offers "${need.need_type}".`);
      summary = "No resource available. Passed to the coordinator.";
    }
    // a lead or unclear option next to a match is still worth showing, but it is never the match
    results.set(need.need_id, { need_id: need.need_id, active, status, match, handoff: status !== "matched",
      handoff_reasons, summary, active_reason, options, cites });
  }

  // water: say how long the shared stock lasts, based only on the numbers in the data
  for (const [rid, needIds] of sharedWith) {
    const r = d.resources.find((x) => x.resource_id === rid)!;
    if (r.resource_type !== "drinking water") continue;
    const stock = num(r.capacity, /^(\d+)\s*litres?$/i)!;
    const daily = used.get(rid)!;
    const home = zone.get(hh.get(d.needs.find((n) => n.need_id === needIds[0])!.household_id)!.zone)!;
    const back = home.power === "off" && home.expected_back ? home.expected_back : null;
    const hours = back ? Math.round((toMs(back) - now) / 3600000) : null;
    for (const nid of needIds) {
      const o = results.get(nid)!.options.find((x) => x.resource_id === rid)!;
      o.coverage = `${stock} litres ÷ ${daily} litres a day promised = ${Math.floor(stock / daily)} full day${Math.floor(stock / daily) === 1 ? "" : "s"} of water` +
        (needIds.length > 1 ? ` (shared by ${needIds.join(", ")})` : "") +
        (back && hours != null ? `. Estimated return of power: ${back}, about ${hours} hours from now.` : "");
    }
  }

  return { results, order: order.map((n) => n.need_id), duplicates };
}

function evaluate(need: Need, r: Resource, owner: Household, zone: Map<string, { zone: string; power: string; streets: string }>,
  used: Map<string, number>, now: number, needZone: { zone: string; power: string; streets: string; expected_back?: string | null }): Option {
  const reasons: string[] = [];
  const warnings: string[] = [];
  const cites: Cite[] = [c("resources.csv", r.resource_id, "resource_type", r.resource_type)];
  const rz = zone.get(owner.zone)!;

  // working?
  cites.push(c("resources.csv", r.resource_id, "power_source", r.power_source));
  if (r.power_source === "grid") {
    cites.push(c("zones.csv", rz.zone, "power", rz.power));
    if (rz.power !== "on") {
      reasons.push(`Runs on grid power and zone ${rz.zone} (${rz.streets}) has no power, so it is not working.`);
      return { resource_id: r.resource_id, verdict: "not_working", reasons, cites, warnings };
    }
    reasons.push(`On grid power in zone ${rz.zone}, which has power.`);
  } else if (r.power_source === "generator") {
    cites.push(c("resources.csv", r.resource_id, "available_until", r.available_until));
    if (!r.available_until) {
      reasons.push("Generator with no end time (available_until is missing). A person must ask how long it runs.");
      return { resource_id: r.resource_id, verdict: "unclear", reasons, cites, warnings };
    }
    if (toMs(r.available_until) <= now) {
      reasons.push(`Generator stopped at ${r.available_until}.`);
      return { resource_id: r.resource_id, verdict: "not_working", reasons, cites, warnings };
    }
    reasons.push(`Generator runs until ${r.available_until}.`);
    // outage horizon: compare the end time with the estimated return of the NEED's zone
    if (needZone.power === "off" && needZone.expected_back) {
      cites.push(c("zones.csv", needZone.zone, "expected_back", needZone.expected_back));
      if (toMs(r.available_until) < toMs(needZone.expected_back)) {
        const w = `Ends ${r.available_until}, before the estimated return of power in zone ${needZone.zone} (${needZone.expected_back}). Nothing is known about how the need is covered after that.`;
        reasons.push(w);
        warnings.push(w);
      } else {
        reasons.push(`Estimated return of power in zone ${needZone.zone} is ${needZone.expected_back}. That is only an estimate: if power is later than ${r.available_until}, this offer ends first.`);
      }
    }
  } else {
    reasons.push("Needs no power.");
  }

  // confirmed?
  cites.push(c("resources.csv", r.resource_id, "confirmed", r.confirmed ? "yes" : "no"));
  if (!r.confirmed) {
    reasons.push("Not confirmed by the coordinator (confirmed = no). Shown as a lead only, never promised.");
    return { resource_id: r.resource_id, verdict: "lead", reasons, cites, warnings };
  }
  cites.push(c("resources.csv", r.resource_id, "confirmed_by", r.confirmed_by), c("resources.csv", r.resource_id, "confirmed_at", r.confirmed_at));
  reasons.push(`Confirmed by ${r.confirmed_by} at ${r.confirmed_at}.`);

  // room?
  cites.push(c("resources.csv", r.resource_id, "capacity", r.capacity));
  if (r.capacity == null) {
    reasons.push("Capacity is missing, so we can't say there is room. A person must ask.");
    return { resource_id: r.resource_id, verdict: "unclear", reasons, cites, warnings };
  }
  const u = units(need.need_type, r.capacity, need.details);
  if (u.why) {
    reasons.push(`No room: ${u.why}.`);
    return { resource_id: r.resource_id, verdict: "no_room", reasons, cites, warnings };
  }
  if (u.capacity == null || u.demand == null) {
    if (r.notes) cites.push(c("resources.csv", r.resource_id, "notes", r.notes));
    reasons.push(`Capacity "${r.capacity}" can't be compared with the need "${need.details}"` +
      (r.notes ? ` (owner's note: "${r.notes}")` : "") + ". A person must check.");
    return { resource_id: r.resource_id, verdict: "unclear", reasons, cites, warnings };
  }
  const left = u.capacity - (used.get(r.resource_id) ?? 0);
  if (left < u.demand) {
    reasons.push(`No room left: ${left} of ${u.capacity} ${u.unit} free, the need is ${u.demand}.`);
    return { resource_id: r.resource_id, verdict: "no_room", reasons, cites, warnings };
  }
  reasons.push(need.need_type === "drinking water"
    ? `${u.capacity} litres in stock; the need is ${u.demand} litres a day.`
    : `Room: ${left} of ${u.capacity} ${u.unit} free, the need is ${u.demand}` +
      (need.need_type === "phone charging" ? " (assumes one phone per socket)." : "."));
  return { resource_id: r.resource_id, verdict: "usable", reasons, cites, warnings };
}
