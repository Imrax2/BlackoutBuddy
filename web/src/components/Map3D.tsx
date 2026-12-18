"use client";

import { useEffect, useMemo, useRef, useState } from "react";
import * as THREE from "three";
import { OrbitControls } from "three/addons/controls/OrbitControls.js";
import { mergeGeometries } from "three/addons/utils/BufferGeometryUtils.js";
import type { Dataset } from "@/lib/types";
import type { MatchRun } from "@/lib/matcher";
import {
  ROAD_W, householdBuildings, offStreetLines, offStreetNames, streetLabels, type Building, type Placement, type XY,
} from "@/lib/mapgeo";
import { Star } from "lucide-react";
import { BLUE, HOUSE_STATUS, INK, TYPE_ICON, houseStatus, splitAddress, type HouseStatus } from "@/lib/ui";

/**
 * The same map in 3D: real OSM building outlines raised to their height (from OSM
 * where tagged, otherwise a typical height for the building type), roads and the
 * no-power street painted on the ground, and a marker over every household.
 * Drag to turn, scroll or pinch to zoom, right-drag to move.
 *
 * World axes: x = east, z = south (the SVG y), y = up, all in metres.
 */
interface Props {
  data: Dataset;
  run: MatchRun;
  place: Placement;
  role: "coordinator" | "resident";
  trusted: Set<string>;
  found: Map<string, number>;
  me: [number, number] | null;
  onMove: (p: [number, number]) => void;
  selectedHousehold: string | null;
  link: { from: string; to: string; tone: "ok" | "warn" } | null;
  onSelect: (household_id: string) => void;
}

const MARGIN = 300; // metres of context around the frame, as exported

function extrude(pts: XY[], h: number): THREE.BufferGeometry | null {
  if (pts.length < 4) return null;
  const shape = new THREE.Shape(pts.map(([x, y]) => new THREE.Vector2(x, -y)));
  const g = new THREE.ExtrudeGeometry(shape, { depth: h, bevelEnabled: false });
  g.rotateX(-Math.PI / 2); // (x, -y, depth) -> (x, depth, y)
  return g;
}

function groundTexture(place: Placement, offLines: XY[][]) {
  const [fx0, fy0, fx1, fy1] = place.frame;
  const x0 = fx0 - MARGIN, y0 = fy0 - MARGIN, w = fx1 - fx0 + 2 * MARGIN, h = fy1 - fy0 + 2 * MARGIN;
  const px = 2048 / Math.max(w, h);
  const c = document.createElement("canvas");
  c.width = Math.round(w * px);
  c.height = Math.round(h * px);
  const g = c.getContext("2d")!;
  const tx = (p: XY) => [(p[0] - x0) * px, (p[1] - y0) * px] as const;
  const line = (pts: XY[]) => { g.beginPath(); pts.forEach((p, i) => (i ? g.lineTo(...tx(p)) : g.moveTo(...tx(p)))); };
  g.fillStyle = "#dde1e6";
  g.fillRect(0, 0, c.width, c.height);
  g.fillStyle = "#d3dccf";
  for (const p of place.parks) { line(p); g.closePath(); g.fill(); }
  g.lineCap = "round";
  g.lineJoin = "round";
  g.strokeStyle = "#d3dce6";
  g.lineWidth = 10 * px;
  for (const wtr of place.water) { line(wtr); g.stroke(); }
  g.strokeStyle = "#c9ced5";
  for (const r of place.roads) { g.lineWidth = ((ROAD_W[r.kind] ?? 8) + 3) * px; line(r.pts); g.stroke(); }
  g.strokeStyle = "#ffffff";
  for (const r of place.roads) { g.lineWidth = (ROAD_W[r.kind] ?? 8) * px; line(r.pts); g.stroke(); }
  g.strokeStyle = INK;
  g.lineWidth = 12 * px;
  for (const l of offLines) { line(l); g.stroke(); }
  const tex = new THREE.CanvasTexture(c);
  tex.colorSpace = THREE.SRGBColorSpace;
  tex.anisotropy = 8;
  return { tex, cx: x0 + w / 2, cy: y0 + h / 2, w, h };
}

const wallColour = (s: (typeof HOUSE_STATUS)[HouseStatus]) => (s.fill === "#fff" ? "#f7f7f7" : s.fill);

export default function Map3D({ data, run, place, role, trusted, found, me, onMove, selectedHousehold, link, onSelect }: Props) {
  const privacy = (st: HouseStatus): HouseStatus => (role === "resident" && st === "critical" ? "need" : st);
  const box = useRef<HTMLDivElement>(null);
  const markerEls = useRef(new Map<string, HTMLElement>());
  const labelEls = useRef(new Map<string, HTMLElement>());
  const houseMeshes = useRef(new Map<string, THREE.Mesh>());
  const linkGroup = useRef<THREE.Group | null>(null);
  const paint = useRef<(() => void) | null>(null);
  const meEl = useRef<HTMLSpanElement | null>(null);
  const meRef = useRef(me);
  const moveRef = useRef(onMove);
  useEffect(() => { meRef.current = me; moveRef.current = onMove; });
  // this component only renders in the browser (loaded with ssr: false), so the check can run here
  const [failed] = useState(() => !document.createElement("canvas").getContext("webgl2"));
  const [hover, setHover] = useState<{ b: Building; x: number; y: number } | null>(null);

  const off = useMemo(() => offStreetNames(data), [data]);
  const buildings = useMemo(() => householdBuildings(data, run, place), [data, run, place]);
  const labels = useMemo(() => streetLabels(place), [place]);
  const tagged = place.heights.filter((h) => h[1]).length;

  // the scene: built once per map
  useEffect(() => {
    const el = box.current;
    if (!el || failed) return;
    const renderer = new THREE.WebGLRenderer({ antialias: true });
    renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2));
    renderer.shadowMap.enabled = true;
    renderer.shadowMap.type = THREE.PCFSoftShadowMap;
    el.prepend(renderer.domElement);
    renderer.domElement.style.display = "block";

    const scene = new THREE.Scene();
    scene.background = new THREE.Color("#dde1e6");
    const [fx0, fy0, fx1, fy1] = place.frame;
    const cx = (fx0 + fx1) / 2, cz = (fy0 + fy1) / 2;
    scene.fog = new THREE.Fog("#dde1e6", 600, 1200);

    const camera = new THREE.PerspectiveCamera(38, 1, 1, 4000);
    camera.position.set(cx + 100, 175, cz + 225);
    const controls = new OrbitControls(camera, renderer.domElement);
    controls.target.set(cx, 0, cz);
    controls.enableDamping = true;
    controls.maxPolarAngle = 1.32;
    controls.minDistance = 60;
    controls.maxDistance = 1100;
    controls.update();

    scene.add(new THREE.HemisphereLight("#ffffff", "#c9ced6", 1.9));
    const sun = new THREE.DirectionalLight("#ffffff", 2.2);
    sun.position.set(cx - 220, 380, cz - 160);
    sun.target.position.set(cx, 0, cz);
    sun.castShadow = true;
    sun.shadow.mapSize.set(2048, 2048);
    Object.assign(sun.shadow.camera, { left: -450, right: 450, top: 450, bottom: -450, near: 10, far: 1200 });
    sun.shadow.bias = -0.0005;
    scene.add(sun, sun.target);

    // ground with roads painted on
    const gt = groundTexture(place, offStreetLines(place, off));
    const ground = new THREE.Mesh(new THREE.PlaneGeometry(gt.w, gt.h), new THREE.MeshLambertMaterial({ map: gt.tex }));
    ground.rotation.x = -Math.PI / 2;
    ground.position.set(gt.cx, 0, gt.cy);
    ground.receiveShadow = true;
    scene.add(ground);

    // context buildings, merged into one mesh
    const geos = place.buildings.map((pts, i) => extrude(pts, place.heights[i]?.[0] ?? 7)).filter((g): g is THREE.ExtrudeGeometry => !!g);
    const merged = mergeGeometries(geos);
    geos.forEach((g) => g.dispose());
    const town = new THREE.Mesh(merged, new THREE.MeshLambertMaterial({ color: "#f1f2f4" }));
    town.castShadow = true;
    town.receiveShadow = true;
    scene.add(town);

    // household buildings, one mesh each so they take their status colour
    houseMeshes.current.clear();
    for (const b of householdBuildings(data, run, place)) {
      const g = extrude(b.shape, b.height);
      if (!g) continue;
      const m = new THREE.Mesh(g, new THREE.MeshLambertMaterial({ color: "#dfe2e7" }));
      m.castShadow = true;
      m.receiveShadow = true;
      scene.add(m);
      houseMeshes.current.set(b.key, m);
    }

    const lg = new THREE.Group();
    scene.add(lg);
    linkGroup.current = lg;
    paint.current?.(); // a rebuilt scene keeps its colours and arc

    // size and render loop; markers and labels follow their 3D anchor on screen
    let w = 1, h = 1;
    const ro = new ResizeObserver(([e]) => {
      w = Math.max(1, e.contentRect.width);
      h = Math.max(1, e.contentRect.height);
      renderer.setSize(w, h);
      camera.aspect = w / h;
      camera.updateProjectionMatrix();
    });
    ro.observe(el);
    const v = new THREE.Vector3();
    const anchors = new Map(householdBuildings(data, run, place).map((b) => [b.key, new THREE.Vector3(b.xy[0], b.height + 4, b.xy[1])]));
    const labelAnchors = new Map(streetLabels(place).map(([n, l]) => [n, new THREE.Vector3(l.x, 0.5, l.y)]));
    const place2d = (elx: HTMLElement | undefined, p: THREE.Vector3) => {
      if (!elx) return;
      v.copy(p).project(camera);
      const visible = v.z < 1 && Math.abs(v.x) < 1.1 && Math.abs(v.y) < 1.1;
      elx.style.visibility = visible ? "visible" : "hidden";
      elx.style.transform = `translate(${((v.x + 1) / 2) * w}px, ${((1 - v.y) / 2) * h}px)`;
    };
    // a tap (not a drag) on the ground moves the user's fake spot
    const ray = new THREE.Raycaster(), ndc = new THREE.Vector2();
    let down: [number, number] | null = null;
    const onDown = (e: PointerEvent) => { down = [e.clientX, e.clientY]; };
    const onUp = (e: PointerEvent) => {
      if (!down || Math.hypot(e.clientX - down[0], e.clientY - down[1]) > 5) { down = null; return; }
      down = null;
      const r = renderer.domElement.getBoundingClientRect();
      ndc.set(((e.clientX - r.left) / r.width) * 2 - 1, -((e.clientY - r.top) / r.height) * 2 + 1);
      ray.setFromCamera(ndc, camera);
      const hit = ray.intersectObject(ground)[0];
      if (hit) moveRef.current([Math.round(hit.point.x), Math.round(hit.point.z)]);
    };
    renderer.domElement.addEventListener("pointerdown", onDown);
    renderer.domElement.addEventListener("pointerup", onUp);
    const meAnchor = new THREE.Vector3();
    let raf = 0;
    const tick = () => {
      controls.update();
      if (meRef.current) { meAnchor.set(meRef.current[0], 1, meRef.current[1]); place2d(meEl.current ?? undefined, meAnchor); }
      else if (meEl.current) meEl.current.style.visibility = "hidden";
      renderer.render(scene, camera);
      for (const [k, p] of anchors) place2d(markerEls.current.get(k), p);
      for (const [k, p] of labelAnchors) place2d(labelEls.current.get(k), p);
      raf = requestAnimationFrame(tick);
    };
    tick();

    return () => {
      renderer.domElement.removeEventListener("pointerdown", onDown);
      renderer.domElement.removeEventListener("pointerup", onUp);
      cancelAnimationFrame(raf);
      ro.disconnect();
      controls.dispose();
      scene.traverse((o) => {
        if (o instanceof THREE.Mesh) {
          o.geometry.dispose();
          (Array.isArray(o.material) ? o.material : [o.material]).forEach((m) => m.dispose());
        }
      });
      gt.tex.dispose();
      renderer.dispose();
      renderer.domElement.remove();
      linkGroup.current = null;
    };
    // the scene depends on the map and the data; colours and the link update below without a rebuild
  }, [place, data, run, off, failed]);

  // status colours (with the resident view's privacy) and the match arc, painted on the current scene.
  // Kept in a ref so a rebuilt scene can repaint straight away.
  useEffect(() => {
    paint.current = () => {
      for (const b of buildings) {
        const m = houseMeshes.current.get(b.key);
        if (m) (m.material as THREE.MeshLambertMaterial).color.set(wallColour(HOUSE_STATUS[role === "resident" && b.status === "critical" ? "need" : b.status]));
      }
      const lg = linkGroup.current;
      if (!lg) return;
      lg.children.forEach((c) => { if (c instanceof THREE.Mesh) { c.geometry.dispose(); (c.material as THREE.Material).dispose(); } });
      lg.clear();
      if (!link) return;
      const find = (id: string) => buildings.find((b) => b.units.some((u) => u.household_id === id));
      const a = find(link.from), z = find(link.to);
      if (!a || !z || a === z) return;
      const pa = new THREE.Vector3(a.xy[0], a.height + 2, a.xy[1]);
      const pz = new THREE.Vector3(z.xy[0], z.height + 2, z.xy[1]);
      const mid = pa.clone().add(pz).multiplyScalar(0.5);
      mid.y += 18 + pa.distanceTo(pz) * 0.35;
      const curve = new THREE.QuadraticBezierCurve3(pa, mid, pz);
      const mat = new THREE.MeshBasicMaterial({ color: link.tone === "ok" ? INK : BLUE });
      lg.add(new THREE.Mesh(new THREE.TubeGeometry(curve, 48, 2.3, 8), new THREE.MeshBasicMaterial({ color: "#ffffff" })));
      lg.add(new THREE.Mesh(new THREE.TubeGeometry(curve, 48, 1.3, 8), mat));
      const tip = new THREE.Mesh(new THREE.ConeGeometry(3, 7, 16), mat.clone());
      tip.position.copy(pz).add(new THREE.Vector3(0, 3.5, 0));
      tip.rotation.x = Math.PI; // point down onto the roof
      lg.add(tip);
    };
    paint.current();
  }, [buildings, role, link]);

  if (failed) {
    return <p className="p-6 text-sm text-[#3d3d3d]">3D needs WebGL, which this browser has turned off. The 2D map shows the same data.</p>;
  }

  return (
    <div ref={box} className="relative h-full w-full touch-none overflow-hidden" aria-label={`3D map of Linden Hill households on real buildings in ${place.town}`}>
      <span ref={meEl} aria-label="You are here" className="pointer-events-none absolute left-0 top-0" style={{ visibility: "hidden" }}>
        <span className="relative block -translate-x-1/2 -translate-y-1/2">
          <span className="block h-4 w-4 rounded-full border-2 border-white bg-[#141414]" />
          <span className="absolute -top-5 left-1/2 -translate-x-1/2 text-xs font-semibold text-[#141414] [text-shadow:0_0_3px_#fff,0_0_3px_#fff]">You</span>
        </span>
      </span>
      {labels.map(([name]) => (
        <span key={name} ref={(n) => { if (n) labelEls.current.set(name, n); else labelEls.current.delete(name); }} aria-hidden
          className={`pointer-events-none absolute left-0 top-0 whitespace-nowrap text-xs font-medium ${off.has(name) ? "text-[#141414]" : "text-[#3d3d3d]"}`}
          style={{ visibility: "hidden" }}>
          <span className="block -translate-x-1/2 -translate-y-1/2 rounded bg-white/85 px-1.5 py-0.5">{name}</span>
        </span>
      ))}

      {buildings.map((b) => {
        const s = HOUSE_STATUS[privacy(b.status)];
        const Icon = b.type && !(role === "resident" && b.status === "critical") ? TYPE_ICON[b.type] : null;
        const selected = b.units.some((u) => u.household_id === selectedHousehold) ||
          (link && b.units.some((u) => u.household_id === link.from || u.household_id === link.to));
        const label = role === "resident" ? `${b.number} ${b.street}. ${s.label}` : `${b.number} ${b.street}: ${b.units.map((u) => u.name).join(", ")}. ${s.label}`;
        return (
          <button key={b.key} ref={(n) => { if (n) markerEls.current.set(b.key, n); else markerEls.current.delete(b.key); }}
            aria-label={label} onClick={() => onSelect(b.units[0].household_id)}
            onMouseEnter={(e) => setHover({ b, x: e.clientX, y: e.clientY })} onMouseLeave={() => setHover(null)}
            className="absolute left-0 top-0 focus-visible:outline-none" style={{ visibility: "hidden" }}>
            <span className="relative block -translate-x-1/2 -translate-y-full">
              <span className={`grid h-6 w-6 place-items-center rounded-[5px] ${selected || b.units.some((u) => found.has(u.household_id)) ? "ring-2 ring-[#141414] ring-offset-2" : ""}`}
                style={{ background: s.fill, border: `1.5px ${s.dash ? "dashed" : "solid"} ${s.fill === "#fff" ? s.stroke : "#fff"}` }}>
                {Icon && <Icon size={13} strokeWidth={2} color={s.icon} aria-hidden />}
              </span>
              <span className="mx-auto block h-2 w-px bg-[#141414]/50" />
              {b.units.some((u) => found.has(u.household_id)) && (
                <span className="absolute -bottom-1 -right-3 grid h-4 w-4 place-items-center rounded-full bg-white text-[10px] font-bold text-[#141414] ring-1 ring-[#141414]">
                  {Math.min(...b.units.map((u) => found.get(u.household_id) ?? 99))}
                </span>
              )}
              {b.units.some((u) => trusted.has(u.household_id)) && (
                <span className="absolute -left-2 -top-2 grid h-4 w-4 place-items-center rounded-full bg-white ring-1 ring-[#141414]" title="Trusted">
                  <Star size={10} strokeWidth={1.5} fill="#141414" color="#141414" aria-label="Trusted" />
                </span>
              )}
              {b.units.length > 1 && (
                <span className="absolute -right-2 -top-2 grid h-4 w-4 place-items-center rounded-full border border-white bg-[#141414] text-[10px] font-semibold leading-none text-white">{b.units.length}</span>
              )}
            </span>
          </button>
        );
      })}

      <p className="pointer-events-none absolute left-4 top-3 max-w-[22rem] rounded bg-white/90 px-2 py-1 text-xs text-[#3d3d3d]">
        Drag to turn, scroll to zoom. Heights: {tagged} of {place.heights.length} buildings from OSM, the rest a typical height for their type.
      </p>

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
