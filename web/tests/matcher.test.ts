// Run: npm test   (Node's built-in test runner, TypeScript via type stripping)
// Each case is checked against the real sample pack in data/sample-pack/.
import { test } from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { buildDataset } from "../src/lib/dataset.ts";
import { runMatcher } from "../src/lib/matcher.ts";
import { validateExplanation, citeKey } from "../src/lib/aiGuard.ts";
import type { Dataset } from "../src/lib/types.ts";

const dir = new URL("../../data/sample-pack/", import.meta.url);
const read = (f: string) => readFileSync(new URL(f, dir), "utf8");
const load = (): Dataset => buildDataset({
  zones: read("zones.csv"), households: read("households.csv"), needs: read("needs.csv"), resources: read("resources.csv"),
});
const data = load();
const run = runMatcher(data);
const r = (id: string) => run.results.get(id)!;
const cited = (id: string, field: string) =>
  [...r(id).cites, ...r(id).options.flatMap((o) => o.cites)].some((c) => c.field === field);

test("01 CSV parser keeps quoted commas (H-104 address)", () => {
  assert.equal(data.households.find((h) => h.household_id === "H-104")!.address, "8 Birch Lane, flat 1");
  assert.equal(data.households.length, 18);
  assert.equal(data.needs.length, 12);
  assert.equal(data.resources.length, 9);
});

test("02 life-critical needs are processed first", () => {
  const firstTwoActive = run.order.filter((id) => r(id).active).slice(0, 2);
  assert.deepEqual(firstTwoActive.sort(), ["N-01", "N-02"]);
});

test("03 N-01 insulin -> R-01, but a person must confirm (life-critical)", () => {
  assert.equal(r("N-01").match, "R-01");
  assert.equal(r("N-01").status, "confirm");
  assert.equal(r("N-01").handoff, true);
});

test("04 N-02 oxygen 300 W -> R-03 generator up to 500 W, person must confirm", () => {
  assert.equal(r("N-02").match, "R-03");
  assert.equal(r("N-02").status, "confirm");
  assert.ok(cited("N-02", "available_until"));
});

test("05 N-03 phone charging -> R-02; R-07 has no capacity, so it is 'unclear', not guessed", () => {
  assert.equal(r("N-03").match, "R-02");
  const r07 = r("N-03").options.find((o) => o.resource_id === "R-07")!;
  assert.equal(r07.verdict, "unclear");
  assert.match(r07.reasons.join(" "), /Capacity is missing/);
});

test("06 N-04 water -> R-05; coverage is computed only from CSV numbers", () => {
  assert.equal(r("N-04").match, "R-05");
  const o = r("N-04").options.find((x) => x.resource_id === "R-05")!;
  assert.equal(o.coverage, "40 litres ÷ 10 litres a day promised = 4 full days of water");
});

test("07 R-09 'a few crates, ask first' is never turned into a number", () => {
  const o = r("N-04").options.find((x) => x.resource_id === "R-09")!;
  assert.equal(o.verdict, "unclear");
});

test("08 N-05 (P. Lind) is flagged as a possible duplicate of Petra Lind and not matched", () => {
  assert.equal(r("N-05").status, "check");
  assert.equal(r("N-05").match, null);
  assert.match(r("N-05").handoff_reasons[0], /H-107/);
  assert.deepEqual(run.duplicates.map((d) => [d.earlier, d.later]), [["H-107", "H-116"]]);
});

test("09 N-06 freezer: '1 freezer load' vs 'two empty shelves' is unclear and handed to a person", () => {
  assert.equal(r("N-06").status, "check");
  assert.ok(r("N-06").options[0].cites.some((c) => c.field === "notes"));
});

test("10 N-07 warm room -> R-04 (grid, zone C has power)", () => {
  assert.equal(r("N-07").match, "R-04");
  assert.equal(r("N-07").status, "matched");
});

test("11 N-08..N-11 'if power goes out' in zones with power are not active", () => {
  for (const id of ["N-08", "N-09", "N-10", "N-11"]) assert.equal(r(id).status, "inactive", id);
});

test("12 N-12 hot meals: R-08 is unconfirmed, so lead only, never promised", () => {
  assert.equal(r("N-12").status, "lead");
  assert.equal(r("N-12").match, null);
});

test("13 grid resource stops working when its zone loses power", () => {
  const d = load();
  d.zones.find((z) => z.zone === "C")!.power = "off";
  const x = runMatcher(d);
  const o = x.results.get("N-07")!.options.find((y) => y.resource_id === "R-04")!;
  assert.equal(o.verdict, "not_working");
  assert.notEqual(x.results.get("N-07")!.status, "matched");
});

test("14 a generator past its available_until is not working", () => {
  const x = runMatcher(data, Date.parse("2026-12-24T10:00:00"));
  assert.equal(x.results.get("N-02")!.options[0].verdict, "not_working");
  assert.equal(x.results.get("N-02")!.status, "none");
});

test("15 'if power goes out' need becomes active when its zone loses power", () => {
  const d = load();
  d.zones.find((z) => z.zone === "B")!.power = "off";
  const x = runMatcher(d);
  assert.equal(x.results.get("N-09")!.active, true); // Samuel's insulin
  assert.equal(x.results.get("N-09")!.status, "confirm");
});

test("16 capacity runs out: a fifth medicine need doesn't fit in '4 households'", () => {
  const d = load();
  for (let i = 0; i < 4; i++)
    d.needs.push({ ...d.needs.find((n) => n.need_id === "N-01")!, need_id: `X-${i}`, reported_at: `2026-12-18 08:0${i}` });
  const x = runMatcher(d);
  assert.equal(x.results.get("X-3")!.options[0].verdict, "no_room");
});

// ---- AI explanation guard ----
const n01 = r("N-01");
const cites = [...n01.cites, ...n01.options.flatMap((o) => o.cites)];
const payload = JSON.stringify({ evidence: cites.map((c) => ({ key: citeKey(c), value: c.value })) });
const g = (explanation: string, cite = ["resources.csv R-01 capacity"]) =>
  validateExplanation({ explanation, cited: cite }, { cites, handoff: n01.handoff, payloadJson: payload });

test("17 guard accepts a faithful explanation", () => {
  assert.equal(g("R-01 at the community centre has room for 4 households and was confirmed at 07:15. The coordinator must confirm before Mira relies on it.").ok, true);
});

test("18 guard rejects an invented number", () => {
  assert.equal(g("The fridge keeps insulin cold for 48 hours. The coordinator must confirm.").ok, false);
});

test("19 guard rejects a promise", () => {
  assert.equal(g("Mira will definitely get a fridge slot. The coordinator must confirm.").ok, false);
});

test("20 guard rejects a citation that is not in the evidence", () => {
  assert.equal(g("Confirmed fridge. The coordinator must confirm.", ["resources.csv R-01 temperature"]).ok, false);
});

test("21 guard rejects text that hides the hand-off to a person", () => {
  assert.equal(g("R-01 has room for 4 households.").ok, false);
});

test("22 guard rejects an explanation with no citations", () => {
  assert.equal(g("The coordinator must confirm R-01.", []).ok, false);
});
