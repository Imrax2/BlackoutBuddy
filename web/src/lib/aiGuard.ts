/**
 * Checks the LLM's plain-language explanation before anyone sees it.
 * Pure function so it can be tested (web/tests/matcher.test.ts).
 *
 * The rule result comes from code (matcher.ts). The LLM only rewords it, and is rejected if it
 *  - cites a field that is not in the evidence, or cites nothing
 *  - uses a number that is not in the data it was given (no invented numbers, dates, times)
 *  - forgets to say a person must act when the case was handed off
 *  - promises anything ("guaranteed", "you will get", "definitely")
 */
import type { Cite } from "./types";

export function numbersIn(text: string): string[] {
  return text.match(/\d+(?:\.\d+)?/g) ?? [];
}

export const citeKey = (c: Cite) => `${c.file} ${c.id} ${c.field}`;

const PROMISE = /\b(guarantee[sd]?|definitely|certainly|you will (get|receive|have)|will be (there|delivered|available))\b/i;

/* eslint-disable @typescript-eslint/no-explicit-any */
export function validateExplanation(parsed: any, opts: { cites: Cite[]; handoff: boolean; payloadJson: string }):
  { ok: true; text: string; cited: string[] } | { ok: false; problems: string[] } {
  const problems: string[] = [];
  const text = typeof parsed?.explanation === "string" ? parsed.explanation.trim() : "";
  const cited: string[] = Array.isArray(parsed?.cited) ? parsed.cited.map(String) : [];
  if (!text) problems.push("no explanation");
  if (cited.length === 0) problems.push("no evidence cited");
  const keys = new Set(opts.cites.map(citeKey));
  for (const k of cited) if (!keys.has(k)) problems.push(`cited "${k}", which is not in the evidence`);
  const allowed = new Set(numbersIn(opts.payloadJson));
  for (const n of numbersIn(text)) if (!allowed.has(n)) problems.push(`invented number ${n}`);
  if (opts.handoff && !/\b(coordinator|person|Eva)\b/i.test(text)) problems.push("does not say a person must act");
  if (PROMISE.test(text)) problems.push("makes a promise");
  return problems.length ? { ok: false, problems } : { ok: true, text, cited };
}
