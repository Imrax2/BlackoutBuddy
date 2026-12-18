// Run with Node 22.15+ via node --test app/src/test/js/*.test.mjs.
// Use the shipped scene, camera, controls and raycaster. Only the browser and GPU are simulated.
import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { registerHooks } from "node:module";
import { Vector3 } from "../../main/assets/map3d/lib/three.module.min.js";

test("pinch, single tap and deleted roof in the bundled map at 390 × 844", async () => {
  const assets = new URL("../../main/assets/map3d/", import.meta.url);
  const place = JSON.parse(readFileSync(new URL("placement.json", assets), "utf8"));
  const canvas = Object.assign(new EventTarget(), {
    style: {}, clientHeight: 844, clientWidth: 390, getRootNode: () => document,
    setPointerCapture() {}, releasePointerCapture() {},
    getBoundingClientRect: () => ({ left: 0, top: 0, width: 390, height: 844 }),
  });
  let frame, camera, fog;
  const selected = [];
  const ready = Promise.withResolvers();
  globalThis.window = Object.assign(new EventTarget(), {
    innerWidth: 390, innerHeight: 844, devicePixelRatio: 1,
    Android: { onReady: ready.resolve, onFail: ready.reject, onSelect: id => selected.push(id), onZone() {} },
  });
  globalThis.document = Object.assign(new EventTarget(), {
    body: { appendChild() {} },
    createElement: () => ({ getContext: () => ({
      fillRect() {}, beginPath() {}, lineTo() {}, moveTo() {}, stroke() {},
    }) }),
  });
  globalThis.fetch = async () => ({ ok: true, json: async () => place });
  globalThis.requestAnimationFrame = fn => { frame = fn; };
  globalThis.TestRenderer = class {
    domElement = canvas;
    setSize() {}
    setPixelRatio() {}
    setClearColor() {}
    render(scene, view) {
      scene.updateMatrixWorld();
      view.updateMatrixWorld();
      camera = view;
      fog = scene.fog;
    }
  };
  const shim = `export * from "${new URL("lib/three.module.min.js", assets)}";
    export const WebGLRenderer = globalThis.TestRenderer;`;
  const hooks = registerHooks({
    resolve(specifier, context, next) {
      if (specifier !== "three") return next(specifier, context);
      return { shortCircuit: true, url: "data:text/javascript," + encodeURIComponent(shim) };
    },
  });
  try {
    await import(new URL("map3d.js", assets));
    await ready.promise;
    const zones = [{ zone: "A", streets: "Birch Lane", on: false }];
    window.bb.setState({ zones, households: [{ id: "H-103", zone: "A", address: "6 Birch Lane", status: "critical" }] });
    frame();
    function roof() {
      const { xy: [x, z], h } = place.households["H-103"];
      const p = new Vector3(x, h[0], z).project(camera);
      return [(1 + p.x) * 195, (1 - p.y) * 422];
    }
    function fire(type, pointerId, timeStamp, [x, y]) {
      const event = new Event(type);
      Object.defineProperty(event, "timeStamp", { value: timeStamp });
      canvas.dispatchEvent(Object.assign(event, { pointerId, pointerType: "touch", clientX: x, clientY: y, pageX: x, pageY: y }));
    }
    // Zoom all the way out, then change sheet height. The centre roof must stay in front of the fog.
    for (let i = 0; i < 60; i++) {
      canvas.dispatchEvent(Object.assign(new Event("wheel"), { deltaY: 120, deltaMode: 0, clientX: 195, clientY: 422 }));
      frame();
    }
    assert.ok(camera.position.length() > 1090);
    for (const percent of [20, 56]) {
      window.bb.cover(percent);
      frame();
      assert.ok(fog.near > camera.position.length());
      const [x, y] = roof();
      assert.ok(x > 0 && x < 390 && y > 0 && y < 844 * (1 - percent / 100));
    }
    window.bb.recenter();
    frame();
    const point = roof();
    fire("pointerdown", 1, 0, [60, 270]);
    fire("pointerdown", 2, 10, point);
    fire("pointermove", 1, 130, [105, 270]);
    fire("pointerup", 2, 200, point);
    fire("pointerup", 1, 220, [105, 270]);
    assert.deepEqual(selected, []);
    frame();
    const afterZoom = roof();
    fire("pointerdown", 3, 300, afterZoom);
    fire("pointerup", 3, 380, afterZoom);
    assert.deepEqual(selected, ["H-103"]);
    window.bb.setState({ zones, households: [] });
    frame();
    fire("pointerdown", 4, 500, afterZoom);
    fire("pointerup", 4, 580, afterZoom);
    assert.deepEqual(selected, ["H-103"]);
  } finally {
    hooks.deregister();
  }
});
