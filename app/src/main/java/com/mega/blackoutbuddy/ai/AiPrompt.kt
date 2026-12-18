package com.mega.blackoutbuddy.ai

import com.mega.blackoutbuddy.data.Dataset
import com.mega.blackoutbuddy.data.Household
import com.mega.blackoutbuddy.data.HouseholdCols
import com.mega.blackoutbuddy.data.fields
import com.mega.blackoutbuddy.data.Match
import com.mega.blackoutbuddy.data.Need
import com.mega.blackoutbuddy.data.Resource
import com.mega.blackoutbuddy.data.Trust
import org.json.JSONArray
import org.json.JSONObject

/** Builds the AI input (only real CSV fields) and validates the answer. Pure Kotlin + org.json. */
object AiPrompt {

    val SYSTEM = """
You explain one match for a neighbourhood power-cut coordinator (Eva). A rule engine has already decided the match and its trust level; you only explain it in plain words.
Rules:
- Work only from the fields in the JSON you are given. Do not use outside knowledge.
- Cite every field you use in cited_fields, written exactly as "ID.column = value" (for zones: "zone C.power = on"), with the value copied from the input.
- Never invent a number, date, capacity or match. If something is missing or unclear, say so plainly and set needs_person to true.
- If rule_engine.review_line is present, copy it verbatim as reason and set needs_person to true.
- Never assert approval, guarantees, availability or directions to act. Copy warnings only from rule_engine.warnings.
- Never call an unconfirmed offer (confirmed = "no") available. Call it a lead, not a promise.
- resource_id must be the rule_engine.resource_id (or null if it is null).
- Write a warm, plain reason in at most two short sentences. Use first names only. No IDs, field names, semicolons or full addresses.
- Say "next door", "on the same street" or "at the Community Centre" only when the data supports it. Keep ratings in the evidence. Include a number only if it helps the reader.
- Style examples only. Never borrow facts, names or dates from the examples:
  "Ben next door has a generator that can run Rosa's oxygen machine. It runs until 23 Dec, past the earliest time power could return."
  "Karl can charge a phone at the Community Centre."
""".trimIndent()

    val SCHEMA: JSONObject = JSONObject("""
{
  "type": "object",
  "properties": {
    "resource_id": {"anyOf": [{"type": "string"}, {"type": "null"}]},
    "reason": {"type": "string"},
    "cited_fields": {"type": "array", "items": {"type": "string"}},
    "warnings": {"type": "array", "items": {"type": "string"}},
    "needs_person": {"type": "boolean"}
  },
  "required": ["resource_id", "reason", "cited_fields", "warnings", "needs_person"],
  "additionalProperties": false
}
""")

    private fun householdJson(h: Household) = JSONObject(h.fields().filterKeys { it != HouseholdCols.PHONE })
    private fun resourceJson(r: Resource) = JSONObject(r.fields())

    /** Candidate resources = every offer of the same type (the rule engine decided which one works). */
    fun candidates(need: Need, ds: Dataset): List<Resource> =
        ds.resources.filter { it.resourceType.equals(need.needType, ignoreCase = true) && it.householdId != need.householdId }

    // Offer confirmation and Eva's approval of a pairing are different facts.
    private fun reviewLine(match: Match, ds: Dataset): String? =
        if (match.trust != Trust.CONFIRMED || ds.resourceById[match.resourceId]?.confirmed != true) match.reason
        else null

    private val assurance = Regex(
        """\b(approv\w*|guarantee\w*|promis\w*|available|confirmed|reserved|secured|go now|go ahead|head over|proceed|signed off|ready for pickup)\b""",
        RegexOption.IGNORE_CASE,
    )

    fun payload(need: Need, match: Match, ds: Dataset, now: String): String {
        val cands = candidates(need, ds)
        val houses = (listOfNotNull(ds.householdOf(need)) + cands.mapNotNull { ds.householdOf(it) }).distinctBy { it.householdId }
        return JSONObject()
            .put("now", now)
            .put("need", JSONObject(need.fields()))
            .put("households", JSONArray(houses.map { householdJson(it) }))
            .put("candidate_resources", JSONArray(cands.map { resourceJson(it) }))
            .put("zones", JSONArray(ds.zones.map { JSONObject(it.fields()) }))
            .put("rule_engine", JSONObject()
                .put("resource_id", match.resourceId ?: JSONObject.NULL)
                .put("trust", match.trust.name)
                .put("review_line", reviewLine(match, ds))
                .put("reason", match.reason)
                .put("warnings", JSONArray(match.warnings)))
            .toString(2)
    }

    /** The real value of a cited field ("R-03.capacity", "zone C.power"), or null if it isn't in the input. */
    fun lookup(ref: String, need: Need, ds: Dataset, cands: List<Resource>): String? {
        val dot = ref.lastIndexOf('.')
        if (dot <= 0) return null
        val id = ref.substring(0, dot).trim()
        val col = ref.substring(dot + 1).trim()
        val fields = when {
            id.startsWith("zone ", ignoreCase = true) -> ds.zoneById[id.substring(5).trim()]?.fields()
            id == need.needId -> need.fields()
            else -> cands.firstOrNull { it.resourceId == id }?.fields() ?: ds.householdById[id]?.fields()
        }
        return fields?.get(col)
    }

    sealed interface Check {
        data class Valid(val view: AiView.Ok) : Check
        data class Invalid(val why: String) : Check
    }

    /** Validate the model's JSON. Anything off -> Invalid, and the UI keeps the rule-based reason. */
    fun validate(text: String, need: Need, match: Match, ds: Dataset, prompt: String): Check {
        val json = runCatching {
            JSONObject(text.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim())
        }.getOrElse { return Check.Invalid("not JSON") }

        val rid = if (json.isNull("resource_id")) null else json.optString("resource_id").ifBlank { null }
        val cands = candidates(need, ds)
        if (rid != null && cands.none { it.resourceId == rid }) return Check.Invalid("resource_id $rid is not a candidate")
        if (rid != match.resourceId) return Check.Invalid("resource_id differs from the rule engine")

        val reason = json.optString("reason").trim()
        if (reason.isEmpty()) return Check.Invalid("empty reason")

        val citedArr = json.optJSONArray("cited_fields") ?: return Check.Invalid("no cited_fields")
        val cited = (0 until citedArr.length()).map { citedArr.optString(it).trim() }.filter { it.isNotEmpty() }
        if (cited.isEmpty()) return Check.Invalid("no cited_fields")
        for (c in cited) {
            val eq = c.indexOf(" = ")
            val ref = if (eq >= 0) c.substring(0, eq) else c
            val real = lookup(ref, need, ds, cands) ?: return Check.Invalid("cited field does not exist: $ref")
            if (eq >= 0) {
                val claimed = c.substring(eq + 3).trim()
                val ok = claimed.equals(real.trim(), ignoreCase = true) ||
                    (real.isBlank() && claimed.lowercase() in setOf("", "(empty)", "empty", "blank", "unknown", "null"))
                if (!ok) return Check.Invalid("cited value for $ref does not match the data")
            }
        }

        // Every number in the reason must appear in the input: no invented numbers.
        val inputNumbers = Regex("""\d+""").findAll(prompt).mapNotNull { it.value.toLongOrNull() }.toSet()
        val bad = Regex("""\d+""").findAll(reason).map { it.value }.firstOrNull { it.toLongOrNull() !in inputNumbers }
        if (bad != null) return Check.Invalid("reason has a number not in the data: $bad")

        val review = reviewLine(match, ds)
        if (reason != review && assurance.containsMatchIn(reason)) return Check.Invalid("unverified assurance")
        if (review != null && ds.resourceById[rid]?.confirmed != true && reason != review) {
            return Check.Invalid("unverified offer or no match")
        }
        val warnArr = json.optJSONArray("warnings") ?: return Check.Invalid("no warnings array")
        val warnings = (0 until warnArr.length()).map { warnArr.optString(it) }
        if (!match.warnings.containsAll(warnings)) return Check.Invalid("unverified warning")
        val needsPerson = json.optBoolean("needs_person", true) || need.lifeCritical || review != null

        // Even a novel paraphrase cannot grant permission to act on a pending match.
        return Check.Valid(AiView.Ok(review ?: match.water?.summary ?: reason, cited, warnings, needsPerson))
    }
}
