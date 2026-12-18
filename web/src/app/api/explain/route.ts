/**
 * "Explain in plain words": an LLM via OpenRouter rewrites the rule result
 * for one need. The decision itself (match, status, hand-off) is made by
 * code in lib/matcher.ts and the model can't change it. Its text is checked by
 * lib/aiGuard.ts. If the check fails, or no key is set, the rule summary is
 * shown and the reason is given. Each call is logged on the server.
 */
import type { NeedResult } from "@/lib/matcher";
import type { Need } from "@/lib/types";
import { citeKey, validateExplanation } from "@/lib/aiGuard";

const ENDPOINT = (process.env.OPENROUTER_BASE_URL || "https://openrouter.ai/api/v1") + "/chat/completions";

const SYSTEM = `You explain one result of a neighbourhood blackout-help tool to a volunteer coordinator.
You get the NEED, the RESULT decided by rules, and the EVIDENCE (CSV fields).
Rules:
- Restate the result in 2-3 short plain-English sentences. Do not change the decision.
- Use only facts in the evidence. Every number, time or date you write must appear in it. Never estimate.
- If a field is missing or unclear, say so and say a person must check it.
- If the result is handed off, say the coordinator must act.
- Never promise anything. An unconfirmed offer is only a lead.
- List the evidence you used as "cited", each written exactly as "<file> <id> <field>".
Reply with JSON only: {"explanation":"...","cited":["needs.csv N-01 details", "..."]}`;

/* eslint-disable @typescript-eslint/no-explicit-any */
export async function POST(req: Request) {
  const { need, result } = (await req.json()) as { need: Need; result: NeedResult };
  const key = process.env.OPENROUTER_API_KEY;
  const model = process.env.OPENROUTER_MODEL || "openrouter/auto";
  const fallback = (note: string) => Response.json({ text: null, note });

  if (!key) return fallback("No OPENROUTER_API_KEY set on the server. The rule result above is the answer.");

  const cites = [...result.cites, ...result.options.flatMap((o) => o.cites)];
  const payload = {
    need: { need_id: need.need_id, need_type: need.need_type, details: need.details, life_critical: need.life_critical },
    result: {
      status: result.status, match: result.match, handed_off: result.handoff, summary: result.summary,
      why_handed_off: result.handoff_reasons, active: result.active_reason,
      offers_checked: result.options.map((o) => ({ resource_id: o.resource_id, verdict: o.verdict, reasons: o.reasons, coverage: o.coverage })),
    },
    evidence: [...new Map(cites.map((c) => [citeKey(c), { key: citeKey(c), value: c.value ?? "MISSING" }])).values()],
  };
  const payloadJson = JSON.stringify(payload);

  let content = "", used = model;
  try {
    const r = await fetch(ENDPOINT, {
      method: "POST",
      headers: { Authorization: `Bearer ${key}`, "Content-Type": "application/json", "X-Title": "BlackoutBuddy hackathon" },
      body: JSON.stringify({
        model, temperature: 0, response_format: { type: "json_object" },
        messages: [{ role: "system", content: SYSTEM }, { role: "user", content: payloadJson }],
      }),
      signal: AbortSignal.timeout(20_000),
    });
    const j: any = await r.json();
    if (!r.ok) throw new Error(j?.error?.message || `HTTP ${r.status}`);
    content = j.choices?.[0]?.message?.content ?? "";
    used = j.model ?? model;
  } catch (e: any) {
    console.log("[ai-explain]", need.need_id, "error", e?.message);
    return fallback(`AI unavailable (${e?.message}). The rule result above is the answer.`);
  }

  let parsed: any;
  try { parsed = JSON.parse(content.slice(content.indexOf("{"), content.lastIndexOf("}") + 1)); }
  catch { return fallback("AI reply was not valid JSON, so it was discarded."); }

  const check = validateExplanation(parsed, { cites, handoff: result.handoff, payloadJson });
  console.log("[ai-explain]", need.need_id, used, check.ok ? "ok" : `REJECTED: ${check.problems.join("; ")}`);
  if (!check.ok) return fallback(`AI text rejected (${check.problems.slice(0, 2).join("; ")}). The rule result above is the answer.`);
  return Response.json({ text: check.text, note: `Written by ${used} from ${check.cited.length} cited fields. Checked: no new numbers, no promises.` });
}
