"use client";

import { useEffect, useMemo, useRef, useState } from "react";
import type { Dataset } from "@/lib/types";
import { ROAD_W, householdBuildings, offStreetLines, offStreetNames, streetLabels, type Building, type Placement } from "@/lib/mapgeo";
import type { MatchRun } from "@/lib/matcher";
import { Star } from "lucide-react";
import { BLUE, HOUSE_STATUS, INK, TYPE_ICON, houseStatus, splitAddress, type HouseStatus } from "@/lib/ui";

/**
 * Real OpenStreetMap geometry (Fall Creek, Ithaca, NY) with the fictional
 * Linden Hill households drawn on real buildings (scripts/place_on_osm.py).
 * Coordinates are local metres, north up, so the SVG viewBox is the map frame.
 */
export type { Placement } from "@/lib/mapgeo";

interface Props {
  data: Dataset;
  run: MatchRun;
  place: Placement;
  role: "coordinator" | "resident";
  trusted: Set<string>;
  /** household -> rank (1 = best) for the answer to "Ask" */
  found: Map<string, number>;
  /** the user's (fake) spot in local metres, and how to move it */
  me: [number, number] | null;
  onMove: (p: [number, number]) => void;
  selectedHousehold: string | null;
  link: { from: string; to: string; tone: "ok" | "warn" } | null; // household ids
  onSelect: (household_id: string) => void;
}

const path = (pts: [number, number][], close = false) =>
  pts.map((p, i) => `${i ? "L" : "M"}${p[0]},${p[1]}`).join("") + (close ? "Z" : "");

export default function StreetMap({ data, run, place, role, trusted, found, me, onMove, selectedHousehold, link, onSelect }: Props) {
  // the resident view never shows who has a life-critical need: it reads as "needs help now", without names
  const privacy = (st: HouseStatus): HouseStatus => (role === "resident" && st === "critical" ? "need" : st);
  const [hover, setHover] = useState<{ b: Building; x: number; y: number } | null>(null);
  const offStreets = useMemo(() => offStreetNames(data), [data]);
  const buildings = useMemo(() => householdBuildings(data, run, place), [data, run, place]);
  const byHousehold = new Map<string, Building>();
  for (const b of buildings) for (const u of b.units) byHousehold.set(u.household_id, b);
  const offLines = useMemo(() => offStreetLines(place, offStreets), [place, offStreets]);
  const labels = useMemo(() => streetLabels(place), [place]);

  // fit the frame to the panel: the view grows on the long side, so real streets fill it
  const box = useRef<HTMLDivElement>(null);
  const svgRef = useRef<SVGSVGElement>(null);
  const [size, setSize] = useState({ w: 4, h: 3 });
  useEffect(() => {
    const el = box.current;
    if (!el) return;
    const ro = new ResizeObserver(([e]) => setSize({ w: e.contentRect.width || 4, h: e.contentRect.height || 3 }));
    ro.observe(el);
    return () => ro.disconnect();
  }, []);
  // on a tall phone panel, fit the households themselves (plus 25 m) to the width instead of the padded frame
  const hxs = Object.values(place.households).map((h) => h.xy[0]);
  const [fx0, fy0, fx1, fy1] = size.w < size.h
    ? [Math.min(...hxs) - 25, place.frame[1], Math.max(...hxs) + 25, place.frame[3]]
    : place.frame;
  const fw = fx1 - fx0, fh = fy1 - fy0;
  const vw = size.w / size.h > fw / fh ? (fh * size.w) / size.h : fw;
  const vh = size.w / size.h > fw / fh ? fh : (fw * size.h) / size.w;
  const x0 = (fx0 + fx1) / 2 - vw / 2, y0 = (fy0 + fy1) / 2 - vh / 2, x1 = x0 + vw, y1 = y0 + vh;
  const k = size.w / vw; // screen px per metre
  const M = Math.max(13, 24 / k); // marker: 13 m, never under 24 px on screen
  const u = M / 13;

  return (
    <div ref={box} className="relative h-full w-full overflow-hidden">
      <svg ref={svgRef} viewBox={`${x0} ${y0} ${x1 - x0} ${y1 - y0}`} className="h-full w-full" preserveAspectRatio="none"
        role="img" aria-label={`Map of Linden Hill households on real streets in ${place.town}`}>
        <defs>
          <marker id="arrow" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="5" markerHeight="5" orient="auto-start-reverse">
            <path d="M0,0 L10,5 L0,10 z" fill={INK} />
          </marker>
          <marker id="arrow-lead" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="5" markerHeight="5" orient="auto-start-reverse">
            <path d="M0,0 L10,5 L0,10 z" fill={BLUE} />
          </marker>
        </defs>

        <rect x={x0} y={y0} width={vw} height={vh} fill="#eef0f3" onClick={(e) => {
          const svg = svgRef.current, m = svg?.getScreenCTM();
          if (!svg || !m) return;
          const p = new DOMPoint(e.clientX, e.clientY).matrixTransform(m.inverse());
          onMove([Math.round(p.x), Math.round(p.y)]);
        }} />
        {place.parks.map((p, i) => <path key={`p${i}`} d={path(p, true)} fill="#e3e8e1" />)}
        {place.water.map((w, i) => <path key={`w${i}`} d={path(w)} fill="none" stroke="#d3dce6" strokeWidth={10} strokeLinecap="round" />)}

        {/* roads: casing, then fill */}
        <g fill="none" strokeLinecap="round" strokeLinejoin="round">
          {place.roads.map((r, i) => <path key={`c${i}`} d={path(r.pts)} stroke="#d9dce1" strokeWidth={(ROAD_W[r.kind] ?? 8) + 3} />)}
          {place.roads.map((r, i) => <path key={`r${i}`} d={path(r.pts)} stroke="#ffffff" strokeWidth={ROAD_W[r.kind] ?? 8} />)}
        </g>

        {/* a street without power: its OSM pieces joined into one line, one width, drawn over the junctions */}
        <g fill="none" stroke={INK} strokeWidth={12} strokeLinecap="round" strokeLinejoin="round">
          {offLines.map((pts, i) => <path key={`off${i}`} d={path(pts)} />)}
        </g>

        {place.buildings.map((b, i) => <path key={`b${i}`} d={path(b, true)} fill="#dcdfe4" />)}

        {/* match link */}
        {link && byHousehold.get(link.from) && byHousehold.get(link.to) && (() => {
          const [ax, ay] = byHousehold.get(link.from)!.xy;
          const [bx, by] = byHousehold.get(link.to)!.xy;
          const d = Math.hypot(bx - ax, by - ay);
          if (d < 1) return null;
          const ux = (bx - ax) / d, uy = (by - ay) / d, gap = M * 0.75;
          const sx = ax + ux * gap, sy = ay + uy * gap, ex = bx - ux * gap, ey = by - uy * gap;
          const mx = (sx + ex) / 2 - uy * d * 0.15, my = (sy + ey) / 2 + ux * d * 0.15;
          return (
            <g>
            <path d={`M${sx},${sy} Q${mx},${my} ${ex},${ey}`} fill="none" stroke="#fff" strokeWidth={7} strokeLinecap="round" />
            <path d={`M${sx},${sy} Q${mx},${my} ${ex},${ey}`} fill="none" stroke={link.tone === "ok" ? INK : BLUE}
              strokeWidth={3} strokeDasharray={link.tone === "ok" ? undefined : "8 6"}
              markerEnd={link.tone === "ok" ? "url(#arrow)" : "url(#arrow-lead)"} />
            </g>
          );
        })()}

        {/* households: the real building takes the status fill, a marker carries the icon */}
        {buildings.map((b) => {
          const s = HOUSE_STATUS[privacy(b.status)];
          const selected = b.units.some((u) => u.household_id === selectedHousehold) ||
            (link && b.units.some((u) => u.household_id === link.from || u.household_id === link.to));
          const Icon = b.type && !(role === "resident" && b.status === "critical") ? TYPE_ICON[b.type] : null;
          const [cx, cy] = b.xy;
          const rank = Math.min(...b.units.map((u) => found.get(u.household_id) ?? 99));
          const label = role === "resident" ? `${b.number} ${b.street}. ${s.label}` : `${b.number} ${b.street}: ${b.units.map((u) => u.name).join(", ")}. ${s.label}`;
          return (
            <g key={b.key} className="cursor-pointer outline-none" tabIndex={0} role="button" aria-label={label}
              onClick={() => onSelect(b.units[0].household_id)}
              onKeyDown={(e) => { if (e.key === "Enter" || e.key === " ") { e.preventDefault(); onSelect(b.units[0].household_id); } }}
              onMouseEnter={(e) => setHover({ b, x: e.clientX, y: e.clientY })}
              onMouseMove={(e) => setHover({ b, x: e.clientX, y: e.clientY })}
              onMouseLeave={() => setHover(null)}>
              <path d={path(b.shape, true)} fill={s.fill === "#fff" ? "#c9ccd2" : s.fill} opacity={0.35} />
              {rank < 99 && (
                <g>
                  <circle cx={cx} cy={cy} r={M * 1.05} fill={INK} opacity={0.08} />
                  <circle cx={cx} cy={cy} r={M * 0.95} fill="none" stroke={INK} strokeWidth={2.5} />
                </g>
              )}
              {selected && <rect x={cx - M / 2 - 4 * u} y={cy - M / 2 - 4 * u} width={M + 8 * u} height={M + 8 * u} rx={6 * u} fill="none" stroke={INK} strokeWidth={2.5} />}
              <rect x={cx - M / 2} y={cy - M / 2} width={M} height={M} rx={3 * u} fill={s.fill} stroke={s.fill === "#fff" ? s.stroke : "#fff"}
                strokeWidth={1.6 * u} strokeDasharray={s.dash} />
              {Icon && <Icon x={cx - 4.25 * u} y={cy - 4.25 * u} width={8.5 * u} height={8.5 * u} color={s.icon} strokeWidth={2} aria-hidden />}
              {b.units.some((u) => trusted.has(u.household_id)) && (
                <g transform={`translate(${cx - M / 2 + u},${cy - M / 2 - u}) scale(${u})`}>
                  <circle r={5.5} fill="#fff" stroke={INK} strokeWidth={0.9} />
                  <Star x={-3.6} y={-3.6} width={7.2} height={7.2} fill={INK} color={INK} strokeWidth={1.2} aria-hidden />
                </g>
              )}
              {rank < 99 && (
                <g transform={`translate(${cx + M / 2 + u},${cy + M / 2 + u}) scale(${u})`}>
                  <circle r={6.5} fill="#fff" stroke={INK} strokeWidth={1.2} />
                  <text textAnchor="middle" dy={3.4} fill={INK} style={{ font: "700 9px var(--font-geist-sans)" }}>{rank}</text>
                </g>
              )}
              {b.units.length > 1 && (
                <g transform={`translate(${cx + M / 2 - u},${cy - M / 2 - u}) scale(${u})`}>
                  <circle r={5.5} fill={INK} stroke="#fff" strokeWidth={1.2} />
                  <text textAnchor="middle" dy={3.2} fill="#fff" style={{ font: "600 7px var(--font-geist-sans)" }}>{b.units.length}</text>
                </g>
              )}
            </g>
          );
        })}
        {/* you are here: a fake spot, tap the map to move it */}
        {me && <g pointerEvents="none">
          <circle cx={me[0]} cy={me[1]} r={M * 0.9} fill={INK} opacity={0.12} />
          <circle cx={me[0]} cy={me[1]} r={M * 0.42} fill={INK} stroke="#fff" strokeWidth={2.2 * u} />
          <text x={me[0]} y={me[1] - M * 0.75} textAnchor="middle" fill={INK} stroke="#fff" strokeWidth={3 * u} paintOrder="stroke"
            style={{ font: `600 ${12 / k}px var(--font-geist-sans)` }}>You</text>
        </g>}
      </svg>

      {/* street names as page text, so they stay 12px at any zoom */}
      {labels.map(([name, l]) => (
        <span key={name} aria-hidden
          className={`pointer-events-none absolute whitespace-nowrap text-xs font-medium ${offStreets.has(name) ? "text-white" : "text-[#3d3d3d]"}`}
          style={{ left: (l.x - x0) * k, top: (l.y - y0) * k, transform: `translate(-50%, -50%) rotate(${l.a}deg)` }}>
          {name}
        </span>
      ))}

      {/* taste-skill-ignore: the tooltip floats, so it may cast a shadow */}
      {hover && (
        <div className="pointer-events-none fixed z-50 w-64 rounded-md border border-[#e6e6e6] bg-white p-3 text-[13px] shadow-[0_4px_16px_rgba(0,0,0,0.08)]"
          style={{ left: hover.x + 14, top: hover.y + 14 }}>
          <div className="mb-1 font-medium text-[#0a0a0a]">{hover.b.number} {hover.b.street}</div>
          {hover.b.units.map((u) => {
            const st = HOUSE_STATUS[privacy(houseStatus(data, run, u.household_id))];
            const unit = splitAddress(u.address).unit;
            return (
              <div key={u.household_id} className="flex items-center gap-2 py-0.5">
                <span className="h-2.5 w-2.5 flex-none rounded-[2px]" style={{ background: st.fill, outline: `1.5px ${st.dash ? "dashed" : "solid"} ${st.stroke}`, outlineOffset: -1.5 }} />
                <span className="truncate text-[#0a0a0a]">{role === "resident" ? (unit ?? "Household") : u.name}{role !== "resident" && unit ? `, ${unit}` : ""}</span>
                <span className="ml-auto whitespace-nowrap text-xs text-[#6b6b6b]">{st.label}</span>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}
