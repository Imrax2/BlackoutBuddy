import test from "node:test";
import assert from "node:assert/strict";
import { bindMapTaps, removeMissingHouses } from "../../main/assets/map3d/interactions.js";

function gestures() {
  const el = new EventTarget();
  const taps = [];
  bindMapTaps(el, (x, y) => taps.push([x, y]));
  function fire(kind, pointerId, timeStamp, clientX = 195, clientY = 422) {
    const event = new Event(kind);
    Object.defineProperty(event, "timeStamp", { value: timeStamp });
    el.dispatchEvent(Object.assign(event, { pointerId, clientX, clientY }));
  }
  return { fire, taps };
}

test("QA-67 pinch cannot trigger selection in either release order", () => {
  for (const firstUp of [1, 2]) {
    const { fire, taps } = gestures();
    fire("pointerdown", 1, 0, 80);
    fire("pointerdown", 2, 20);
    fire("pointermove", 1, 100, 125);
    fire("pointerup", firstUp, 210);
    fire("pointerup", 3 - firstUp, 240);
    assert.deepEqual(taps, []);
    fire("pointerdown", 3, 250);
    fire("pointerup", 3, 340);
    assert.deepEqual(taps, [[195, 422]]);
  }
});

test("drag out and back, cancellations, capture loss and long presses are not taps", () => {
  const { fire, taps } = gestures();
  for (const kind of ["pointermove", "pointercancel", "lostpointercapture"]) {
    fire("pointerdown", 1, 0);
    fire(kind, 1, 100, 280);
    fire("pointerup", 1, 180);
  }
  fire("pointerdown", 1, 0);
  fire("pointerup", 1, 400);
  assert.deepEqual(taps, []);
});

test("QA-68 removed roof is no longer selectable, animated or retained by the scene", () => {
  const disposed = [];
  function mesh(id) {
    return { userData: { householdId: id },
      geometry: { dispose: () => disposed.push(id + " geometry") },
      material: { dispose: () => disposed.push(id + " material") } };
  }
  const gone = mesh("H-103"), kept = mesh("H-104");
  const targets = new Map([["6 birch lane", gone], ["8 birch lane", kept]]);
  const active = new Map([["8 birch lane", {}]]);
  const fades = new Map([[kept, {}], [gone, {}]]);
  const scene = new Set(targets.values());
  for (let i = 0; i < 2; i++) {
    removeMissingHouses(active, targets, fades, { remove: obj => scene.delete(obj) });
  }
  assert.deepEqual([...targets.values()], [kept]);
  assert.deepEqual([...scene], [kept]);
  assert.deepEqual([...fades.keys()], [kept]);
  assert.deepEqual(disposed, ["H-103 geometry", "H-103 material"]);
});
