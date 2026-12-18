// BlackoutBuddy 3D map. Plain JS port of web/src/components/Map3D.tsx, dark restyle.
// Kotlin pushes state with window.bb.setState(json); taps go back through
// Android.onSelect(householdId) and Android.onZone(zoneId).
// World axes: x = east, z = south, y = up, in metres (placement.json from place_on_osm.py).
import { bindMapTaps, removeMissingHouses } from "./interactions.js";
import * as THREE from "three";
import { OrbitControls } from "./lib/OrbitControls.js";
import { mergeGeometries } from "./lib/BufferGeometryUtils.js";

const C = {
  ground: "#050505", road: "#161616", noPower: "#2A2A2A", building: "#1A1A1A",
  blue: "#4C8DF6", critical: "#E5484D",
};
const ROAD_W = { primary: 13, secondary: 12, tertiary: 11, residential: 9, unclassified: 8, living_street: 7 };
const MARGIN = 300;

const bridge = window.Android;
const fail = (why) => { try { bridge && bridge.onFail(String(why)); } catch (_) {} };
window.addEventListener("error", (e) => fail(e.message));
window.addEventListener("unhandledrejection", (e) => fail(e.reason));

let state = { zones: [], households: [], reducedMotion: false };
let place = null;
let covered = 0.44;
function frameMap() {
  const w = Math.max(1, window.innerWidth), h = Math.max(1, window.innerHeight);
  // Centre the town between the legend and the moving edge of the sheet, preserving zoom.
  camera.setViewOffset(w, h, 0, h * (covered - 0.12) / 2, w, h);
  camera.updateProjectionMatrix();
}
let scene, camera, renderer, controls, groundMesh, groundTex;
const houseMeshes = new Map();   // buildingKey -> mesh
const markers = [];              // { mesh, ring, kind }
const markerGroup = new THREE.Group();
const fades = new Map();         // mesh -> { from, to, start }

// "8 Birch Lane, flat 2" and "8 Birch Lane, flat 1" share one building.
const addressKey = (a) => (a || "").split(",")[0].trim().toLowerCase();

function extrude(pts, h) {
  if (!pts || pts.length < 4) return null;
  const shape = new THREE.Shape(pts.map(([x, y]) => new THREE.Vector2(x, -y)));
  const g = new THREE.ExtrudeGeometry(shape, { depth: h, bevelEnabled: false });
  g.rotateX(-Math.PI / 2);
  return g;
}

function offStreets() {
  return new Set(state.zones.filter((z) => !z.on).map((z) => z.streets));
}

function paintGround() {
  const [fx0, fy0, fx1, fy1] = place.frame;
  const x0 = fx0 - MARGIN, y0 = fy0 - MARGIN, w = fx1 - fx0 + 2 * MARGIN, h = fy1 - fy0 + 2 * MARGIN;
  const px = 2048 / Math.max(w, h);
  const c = groundTex ? groundTex.image : document.createElement("canvas");
  c.width = Math.round(w * px);
  c.height = Math.round(h * px);
  const g = c.getContext("2d");
  const tx = (p) => [(p[0] - x0) * px, (p[1] - y0) * px];
  const line = (pts) => { g.beginPath(); pts.forEach((p, i) => (i ? g.lineTo(...tx(p)) : g.moveTo(...tx(p)))); };
  g.fillStyle = C.ground;
  g.fillRect(0, 0, c.width, c.height);
  g.lineCap = "round";
  g.lineJoin = "round";
  g.strokeStyle = C.road;
  for (const r of place.roads) { g.lineWidth = (ROAD_W[r.kind] || 8) * px; line(r.pts); g.stroke(); }
  const off = offStreets();
  g.strokeStyle = C.noPower;
  for (const r of place.roads) {
    if (r.sample && off.has(r.sample)) { g.lineWidth = ((ROAD_W[r.kind] || 8) + 4) * px; line(r.pts); g.stroke(); }
  }
  if (!groundTex) {
    groundTex = new THREE.CanvasTexture(c);
    groundTex.colorSpace = THREE.SRGBColorSpace;
    groundTex.anisotropy = 4;
    groundMesh = new THREE.Mesh(new THREE.PlaneGeometry(w, h), new THREE.MeshBasicMaterial({ map: groundTex }));
    groundMesh.rotation.x = -Math.PI / 2;
    groundMesh.position.set(x0 + w / 2, 0, y0 + h / 2);
    scene.add(groundMesh);
  } else {
    groundTex.needsUpdate = true;
  }
}

function buildScene() {
  renderer = new THREE.WebGLRenderer({ antialias: true });
  renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2));
  renderer.setClearColor(0x000000, 1);
  document.body.appendChild(renderer.domElement);

  scene = new THREE.Scene();
  const [fx0, fy0, fx1, fy1] = place.frame;
  const cx = (fx0 + fx1) / 2, cz = (fy0 + fy1) / 2;
  scene.fog = new THREE.Fog("#000000", 500, 1100);

  camera = new THREE.PerspectiveCamera(40, 1, 1, 4000);
  controls = new OrbitControls(camera, renderer.domElement);
  controls.enableDamping = true;
  controls.maxPolarAngle = 1.32;
  controls.minDistance = 60;
  controls.maxDistance = 1100;
  recenter();

  scene.add(new THREE.HemisphereLight("#ffffff", "#202020", 0.9));
  const sun = new THREE.DirectionalLight("#ffffff", 0.8);
  sun.position.set(cx - 220, 380, cz - 160);
  scene.add(sun);

  paintGround();

  // Context buildings, merged into one dark mesh.
  const geos = place.buildings.map((pts, i) => extrude(pts, (place.heights[i] && place.heights[i][0]) || 7)).filter(Boolean);
  if (geos.length) {
    const town = new THREE.Mesh(mergeGeometries(geos), new THREE.MeshLambertMaterial({ color: C.building }));
    geos.forEach((g) => g.dispose());
    scene.add(town);
  }
  scene.add(markerGroup);

  const resize = () => {
    const w = Math.max(1, window.innerWidth), h = Math.max(1, window.innerHeight);
    renderer.setSize(w, h);
    camera.aspect = w / h;
    frameMap();
  };
  window.addEventListener("resize", resize);
  resize();

  bindMapTaps(renderer.domElement, tap);

  const clock = new THREE.Clock();
  const tick = () => {
    const t = clock.getElapsedTime();
    controls.update();
    // Keep the town inside the clear part of the scene, even at maximum zoom-out.
    const distance = camera.position.distanceTo(controls.target);
    scene.fog.near = distance + 220;
    scene.fog.far = distance + 900;
    const now = performance.now();
    for (const [mesh, f] of fades) {
      const k = state.reducedMotion ? 1 : Math.min(1, Math.max(0, (now - f.start) / 570));
      mesh.material.emissiveIntensity = f.from + (f.to - f.from) * k;
      if (k >= 1) fades.delete(mesh);
    }
    for (const m of markers) {
      if (m.kind === "critical" && !state.reducedMotion) {
        // 1.4 s pulse, like the Compose criticalPulse.
        const k = 0.5 + 0.5 * Math.sin((t / 1.4) * Math.PI * 2);
        m.ring.scale.setScalar(1 + k * 0.9);
        m.ring.material.opacity = 0.55 * (1 - k);
        m.mesh.material.opacity = 0.75 + 0.25 * k;
      } else {
        m.ring.scale.setScalar(1);
        m.ring.material.opacity = m.kind === "critical" ? 0.35 : 0.25;
        m.mesh.material.opacity = 1;
      }
    }
    renderer.render(scene, camera);
    requestAnimationFrame(tick);
  };
  tick();
}

function recenter() {
  const [fx0, fy0, fx1, fy1] = place.frame;
  const cx = (fx0 + fx1) / 2, cz = (fy0 + fy1) / 2;
  camera.position.set(cx + 80, 420, cz + 400);
  controls.target.set(cx, 0, cz);
  controls.update();
}

const raycaster = new THREE.Raycaster();
function tap(x, y) {
  const p = new THREE.Vector2((x / window.innerWidth) * 2 - 1, -(y / window.innerHeight) * 2 + 1);
  raycaster.setFromCamera(p, camera);
  const targets = [...houseMeshes.values(), ...markers.map((m) => m.mesh)];
  const hit = raycaster.intersectObjects(targets, false)[0];
  if (hit && hit.object.userData.householdId) {
    bridge && bridge.onSelect(hit.object.userData.householdId);
    return;
  }
  const g = raycaster.intersectObject(groundMesh, false)[0];
  if (!g) return;
  let best = null, bestD = 30;
  for (const r of place.roads) {
    if (!r.sample) continue;
    for (let i = 1; i < r.pts.length; i++) {
      const d = segDist(g.point.x, g.point.z, r.pts[i - 1], r.pts[i]);
      if (d < bestD) { bestD = d; best = r.sample; }
    }
  }
  const z = best && state.zones.find((zz) => zz.streets === best);
  if (z) bridge && bridge.onZone(z.zone);
}

function segDist(px, py, [ax, ay], [bx, by]) {
  const dx = bx - ax, dy = by - ay;
  const l = dx * dx + dy * dy || 1;
  const t = Math.max(0, Math.min(1, ((px - ax) * dx + (py - ay) * dy) / l));
  return Math.hypot(px - (ax + t * dx), py - (ay + t * dy));
}

const RANK = { critical: 0, helper: 1, lead: 2, unclear: 3, pending: 4, need: 5, none: 6 };
const markerColours = { critical: C.critical, helper: C.blue, lead: "#70B8FF", unclear: "#FFE629", pending: "#FFE629" };

function paintHouseholds() {
  const zoneOn = new Map(state.zones.map((z) => [z.zone, z.on]));
  // Group households by building.
  const byKey = new Map();
  for (const h of state.households) {
    const p = place.households[h.id];
    if (!p) continue;
    const key = addressKey(h.address) || h.id;
    const b = byKey.get(key) || { key, units: [], p };
    b.units.push(h);
    byKey.set(key, b);
  }
  removeMissingHouses(byKey, houseMeshes, fades, scene);
  // Clear old markers.
  for (const m of markers) { markerGroup.remove(m.mesh, m.ring); m.mesh.geometry.dispose(); m.mesh.material.dispose(); m.ring.geometry.dispose(); m.ring.material.dispose(); }
  markers.length = 0;

  let order = 0;
  for (const b of byKey.values()) {
    const height = (b.p.h && b.p.h[0]) || 7;
    let mesh = houseMeshes.get(b.key);
    if (!mesh) {
      const g = extrude(b.p.shape, height);
      if (!g) continue;
      mesh = new THREE.Mesh(g, new THREE.MeshLambertMaterial({ color: C.building }));
      scene.add(mesh);
      houseMeshes.set(b.key, mesh);
    }
    const top = [...b.units].sort((x, y) => RANK[x.status] - RANK[y.status])[0];
    mesh.userData.householdId = top.id;
    // Lit windows: households in powered zones glow blue.
    const lit = b.units.some((u) => zoneOn.get(u.zone));
    const mat = mesh.material;
    mat.color.set(C.building);
    mat.emissive.set(C.blue);
    // Windows light up (or go dark) one building after another, 30 ms apart, under 600 ms each.
    fades.set(mesh, { from: mat.emissiveIntensity, to: lit ? 0.6 : 0, start: performance.now() + order++ * 30 });

    const colour = markerColours[top.status];
    if (colour) {
      const geometry = top.status === "helper" || top.status === "critical"
        ? new THREE.SphereGeometry(4.2, 20, 14) : new THREE.OctahedronGeometry(5.8);
      const m = new THREE.Mesh(geometry, new THREE.MeshBasicMaterial({ color: colour, transparent: true }));
      m.position.set(b.p.xy[0], height + 9, b.p.xy[1]);
      m.userData.householdId = top.id;
      const ring = new THREE.Mesh(new THREE.RingGeometry(5.5, 7.5, 32), new THREE.MeshBasicMaterial({ color: colour, transparent: true, side: THREE.DoubleSide, depthWrite: false }));
      ring.rotation.x = -Math.PI / 2;
      ring.position.set(b.p.xy[0], height + 0.4, b.p.xy[1]);
      markerGroup.add(m, ring);
      markers.push({ mesh: m, ring, kind: top.status });
    }
  }
}

function apply() {
  if (!place || !scene) return;
  paintGround();
  paintHouseholds();
}

window.bb = {
  setState(json) {
    state = typeof json === "string" ? JSON.parse(json) : json;
    apply();
  },
  cover(percent) { covered = percent / 100; if (camera) frameMap(); },
  recenter() { if (camera) recenter(); },
};

(async () => {
  const probe = document.createElement("canvas");
  if (!(probe.getContext("webgl2") || probe.getContext("webgl"))) { fail("no WebGL"); return; }
  const res = await fetch("./placement.json");
  if (!res.ok) { fail("placement.json " + res.status); return; }
  place = await res.json();
  buildScene();
  apply();
  try { bridge && bridge.onReady(); } catch (_) {}
})();
