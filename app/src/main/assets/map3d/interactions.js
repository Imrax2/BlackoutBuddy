// OrbitControls handles the gesture itself. Only an uninterrupted single pointer can select.
export function bindMapTaps(canvas, tap) {
  const active = new Set();
  let start = null;
  const moved = e => Math.hypot(e.clientX - start.x, e.clientY - start.y) >= 10;

  canvas.addEventListener("pointerdown", e => {
    active.add(e.pointerId);
    start = active.size === 1 && e.isPrimary !== false
      ? { id: e.pointerId, x: e.clientX, y: e.clientY, time: e.timeStamp } : null;
  });
  canvas.addEventListener("pointermove", e => {
    if (start && start.id === e.pointerId && moved(e)) start = null;
  });
  canvas.addEventListener("pointerup", e => {
    if (!active.delete(e.pointerId)) return;
    const select = start && start.id === e.pointerId && active.size === 0 &&
      !moved(e) && e.timeStamp - start.time < 400;
    start = null;
    if (select) tap(e.clientX, e.clientY);
  });
  const cancel = e => {
    if (active.delete(e.pointerId)) start = null;
  };
  canvas.addEventListener("pointercancel", cancel);
  canvas.addEventListener("lostpointercapture", cancel);
}

// houseMeshes also supplies the raycaster's targets. Clear every reference before disposal.
export function removeMissingHouses(buildings, houseMeshes, fades, scene) {
  for (const [key, mesh] of houseMeshes) {
    if (buildings.has(key)) continue;
    houseMeshes.delete(key);
    fades.delete(mesh);
    scene.remove(mesh);
    mesh.geometry.dispose();
    mesh.material.dispose();
  }
}
