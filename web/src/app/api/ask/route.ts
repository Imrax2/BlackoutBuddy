/**
 * "Ask": the Anthropic API reads a resident's question and answers with ONE resource type
 * (or none). That is all it does. Finding and ranking people is plain code in lib/ask.ts,
 * so the model cannot invent a person, a place or a number. Only the question text is sent:
 * no names, addresses or phone numbers. The key lives only in web/.env.local.
 */
import { RESOURCE_TYPES } from "@/lib/types";
import { isType, keywordType } from "@/lib/ask";

const MODEL = process.env.ANTHROPIC_MODEL || "claude-haiku-5-5";

const SYSTEM = `You route a question from a person during a power cut to ONE kind of help.
The kinds are exactly: ${RESOURCE_TYPES.map((t) => `"${t}"`).join(", ")}.
Pick the single best kind, or null when the question does not clearly match one (for example a general "medical help").
Never answer the question yourself. Reply with JSON only: {"resource_type": <one kind or null>, "unclear": <true if two kinds could fit>}`;

/* eslint-disable @typescript-eslint/no-explicit-any */
export async function POST(req: Request) {
  const { question } = (await req.json()) as { question?: string };
  const q = (question ?? "").trim().slice(0, 300);
  if (!q) return Response.json({ type: null, by: "none", note: "Empty question." });
  const key = process.env.ANTHROPIC_API_KEY;
  const fallback = (note: string) => Response.json({ type: keywordType(q), by: "keywords", note });
  if (!key) return fallback("No ANTHROPIC_API_KEY on the server, so the question was matched by keywords, not by AI.");

  try {
    const r = await fetch("https://api.anthropic.com/v1/messages", {
      method: "POST",
      headers: { "x-api-key": key, "anthropic-version": "2023-06-01", "content-type": "application/json" },
      body: JSON.stringify({ model: MODEL, max_tokens: 100, temperature: 0, system: SYSTEM, messages: [{ role: "user", content: q }] }),
      signal: AbortSignal.timeout(15_000),
    });
    const j: any = await r.json();
    if (!r.ok) throw new Error(j?.error?.message || `HTTP ${r.status}`);
    const text: string = j.content?.[0]?.text ?? "";
    const parsed = JSON.parse(text.slice(text.indexOf("{"), text.lastIndexOf("}") + 1));
    const type = isType(parsed.resource_type) ? parsed.resource_type : null;
    console.log("[ai-ask]", MODEL, type ?? "no type");
    return Response.json({ type, unclear: Boolean(parsed.unclear), by: "ai", note: `Understood by ${MODEL}. It only picks the kind of help; the offers below come from the data.` });
  } catch (e: any) {
    console.log("[ai-ask] error", e?.message);
    return fallback(`AI unavailable (${e?.message}), so the question was matched by keywords.`);
  }
}
