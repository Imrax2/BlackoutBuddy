// Map geometry shared by the 2D map and the 3D view. All coordinates are local
// metres from scripts/place_on_osm.py: x east, y south (SVG order), north up.
import type { Dataset, Household, ResourceType } from "./types";
import type { MatchRun } from "./matcher";
import { RANK, houseStatus, splitAddress, type HouseStatus } from "./ui";

export type XY = [number, number];

export interface Placement {
  town: string;
  note: string;
  attribution: string;
  frame: [number, number, number, number];
  street_mapping: Record<string, string>;
  roads: { kind: string; sample: string | null; pts: XY[] }[];
  water: XY[][];
  parks: XY[][];
  buildings: XY[][];
  /** [metres, true if OSM tagged the height or storeys; false = typical height for the building type] */
  heights: [number, boolean][];
  households: Record<string, { xy: XY; shape: XY[]; h: [number, boolean] }>;
}

export interface Building {
  key: string;
  street: string;
  number: number;
  units: Household[];
  xy: XY;
  shape: XY[];
  height: number;
  status: HouseStatus;
  type: ResourceType | null;
}

export const ROAD_W: Record<string, number> = { primary: 13, secondary: 12, tertiary: 11, residential: 9, unclassified: 8, living_street: 7 };

/** One entry per address: the households in it, its real building, its most urgent status and what it is about. */
export function householdBuildings(data: Dataset, run: MatchRun, place: Placement): Building[] {
  const map = new Map<string, Building>();
  for (const h of data.households) {
    const a = splitAddress(h.address);
    const p = place.households[h.household_id];
    const b = map.get(a.key) ?? {
      key: a.key, street: a.street, number: a.number, units: [], xy: p.xy, shape: p.shape, height: p.h?.[0] ?? 7,
      status: "idle" as HouseStatus, type: null,
    };
    b.units.push(h);
    map.set(a.key, b);
  }
  const list = [...map.values()];
  for (const b of list) {
    b.status = b.units.map((u) => houseStatus(data, run, u.household_id)).sort((x, y) => RANK[x] - RANK[y])[0];
    const ids = new Set(b.units.map((u) => u.household_id));
    const needs = data.needs.filter((n) => ids.has(n.household_id) && run.results.get(n.need_id)?.active);
    const crit = needs.find((n) => n.life_critical);
    const res = data.resources.find((r) => ids.has(r.household_id));
    const planned = data.needs.find((n) => ids.has(n.household_id));
    b.type = (crit ?? needs[0])?.need_type ?? res?.resource_type ?? planned?.need_type ?? null;
  }
  // urgent ones last, so they draw on top
  return list.sort((x, y) => RANK[y.status] - RANK[x.status]);
}

export function offStreetNames(data: Dataset): Set<string> {
  return new Set(data.zones.filter((z) => z.power === "off").map((z) => z.streets));
}

/** The OSM pieces of each no-power street, joined end to end so the black line has no seams. */
export function offStreetLines(place: Placement, off: Set<string>): XY[][] {
  const out: XY[][] = [];
  const near = (a: XY, b: XY) => Math.hypot(a[0] - b[0], a[1] - b[1]) < 0.5;
  for (const name of off) {
    const parts = place.roads.filter((r) => r.sample === name).map((r) => [...r.pts]);
    while (parts.length) {
      let line = parts.shift()!;
      for (let grew = true; grew;) {
        grew = false;
        for (let i = 0; i < parts.length; i++) {
          const p = parts[i], a = line[0], z = line[line.length - 1];
          if (near(z, p[0])) line = [...line, ...p.slice(1)];
          else if (near(z, p[p.length - 1])) line = [...line, ...[...p].reverse().slice(1)];
          else if (near(a, p[p.length - 1])) line = [...p, ...line.slice(1)];
          else if (near(a, p[0])) line = [...[...p].reverse(), ...line.slice(1)];
          else continue;
          parts.splice(i, 1);
          grew = true;
          break;
        }
      }
      out.push(line);
    }
  }
  return out;
}

/** One label per mapped street, on its longest segment inside the frame, kept upright (angle in degrees). */
export function streetLabels(place: Placement): [string, { x: number; y: number; a: number }][] {
  const best = new Map<string, { len: number; x: number; y: number; a: number }>();
  const [a0, b0, a1, b1] = place.frame;
  for (const r of place.roads) {
    if (!r.sample) continue;
    for (let i = 1; i < r.pts.length; i++) {
      const [x1, y1] = r.pts[i - 1], [x2, y2] = r.pts[i];
      const len = Math.hypot(x2 - x1, y2 - y1);
      const mx = (x1 + x2) / 2, my = (y1 + y2) / 2;
      const inFrame = mx > a0 + 40 && mx < a1 - 40 && my > b0 + 15 && my < b1 - 15;
      if (inFrame && len > (best.get(r.sample)?.len ?? 0)) {
        let a = (Math.atan2(y2 - y1, x2 - x1) * 180) / Math.PI;
        if (a > 90) a -= 180;
        if (a < -90) a += 180;
        best.set(r.sample, { len, x: mx, y: my, a });
      }
    }
  }
  return [...best.entries()];
}

/**
 * A fake GPS fix: the middle of a random building (not a registered home) that stands within
 * 40 m of a street with no power, inside the map frame. Stand-in for a phone's location.
 */
export function fakeGps(data: Dataset, place: Placement, rand: () => number = Math.random): XY | null {
  const lines = offStreetLines(place, offStreetNames(data));
  const [fx0, fy0, fx1, fy1] = place.frame;
  const dist = (p: XY, a: XY, b: XY) => {
    const dx = b[0] - a[0], dy = b[1] - a[1], l2 = dx * dx + dy * dy || 1;
    const t = Math.max(0, Math.min(1, ((p[0] - a[0]) * dx + (p[1] - a[1]) * dy) / l2));
    return Math.hypot(p[0] - (a[0] + t * dx), p[1] - (a[1] + t * dy));
  };
  const homes = new Set(Object.values(place.households).map((h) => h.xy.join()));
  const spots: XY[] = [];
  for (const shape of place.buildings) {
    const c: XY = [shape.reduce((s, p) => s + p[0], 0) / shape.length, shape.reduce((s, p) => s + p[1], 0) / shape.length];
    if (c[0] < fx0 + 20 || c[0] > fx1 - 20 || c[1] < fy0 + 20 || c[1] > fy1 - 20 || homes.has(c.join())) continue;
    if (lines.some((l) => l.some((p, i) => i > 0 && dist(c, l[i - 1], p) < 40))) spots.push([Math.round(c[0]), Math.round(c[1])]);
  }
  return spots.length ? spots[Math.floor(rand() * spots.length)] : null;
}
