package com.mega.blackoutbuddy.ai

import com.mega.blackoutbuddy.data.Dataset
import com.mega.blackoutbuddy.data.Household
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
- If life_critical is "yes", needs_person must be true.
- Never call an unconfirmed offer (confirmed = "no") available. Call it a lead, not a promise.
- resource_id must be the rule_engine.resource_id (or null if it is null).
- reason is one short plain sentence a stressed volunteer can read in two seconds.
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

    private fun householdJson(h: Household) = JSONObject()
        .put("household_id", h.householdId).put("name", h.name).put("kind", h.kind)
        .put("address", h.address).put("zone", h.zone).put("people", h.people)

    private fun resourceJson(r: Resource) = JSONObject()
        .put("resource_id", r.resourceId).put("household_id", r.householdId).put("resource_type", r.resourceType)
        .put("power_source", r.powerSource).put("capacity", r.capacity).put("available_until", r.availableUntil)
        .put("confirmed", if (r.confirmed) "yes" else "no").put("confirmed_by", r.confirmedBy)
        .put("confirmed_at", r.confirmedAt).put("notes", r.notes)

    /** Candidate resources = every offer of the same type (the rule engine decided which one works). */
    fun candidates(need: Need, ds: Dataset): List<Resource> =
        ds.resources.filter { it.resourceType.equals(need.needType, ignoreCase = true) && it.householdId != need.householdId }

    fun payload(need: Need, match: Match, ds: Dataset, now: String): String {
        val cands = candidates(need, ds)
        val houses = (listOfNotNull(ds.householdOf(need)) + cands.mapNotNull { ds.householdOf(it) }).distinctBy { it.householdId }
        return JSONObject()
            .put("now", now)
            .put("need", JSONObject()
                .put("need_id", need.needId).put("household_id", need.householdId).put("need_type", need.needType)
                .put("life_critical", if (need.lifeCritical) "yes" else "no").put("details", need.details)
                .put("active_when", need.activeWhen).put("reported_at", need.reportedAt))
            .put("households", JSONArray(houses.map { householdJson(it) }))
            .put("candidate_resources", JSONArray(cands.map { resourceJson(it) }))
            .put("zones", JSONArray(ds.zones.map {
                JSONObject().put("zone", it.zone).put("streets", it.streets).put("power", it.power)
                    .put("off_since", it.offSince).put("expected_back", it.expectedBack)
            }))
            .put("rule_engine", JSONObject()
                .put("resource_id", match.resourceId ?: JSONObject.NULL)
                .put("trust", match.trust.name)
                .put("reason", match.reason)
                .put("warnings", JSONArray(match.warnings)))
            .toString(2)
    }

    private val NEED_COLS = setOf("need_id", "household_id", "need_type", "life_critical", "details", "active_when", "reported_at")
    private val RES_COLS = setOf("resource_id", "household_id", "resource_type", "power_source", "capacity", "available_until", "confirmed", "confirmed_by", "confirmed_at", "notes")
    private val HOUSE_COLS = setOf("household_id", "name", "kind", "address", "zone", "people", "phone", "registered_at")
    private val ZONE_COLS = setOf("zone", "streets", "power", "off_since", "expected_back")

    /** The real value of a cited field, or null if the field doesn't exist in the input. */
    fun lookup(ref: String, need: Need, ds: Dataset, cands: List<Resource>): String? {
        val dot = ref.lastIndexOf('.')
        if (dot <= 0) return null
        val id = ref.substring(0, dot).trim()
        val col = ref.substring(dot + 1).trim()
        if (id.startsWith("zone ", ignoreCase = true)) {
            val z = ds.zoneById[id.substring(5).trim()] ?: return null
            if (col !in ZONE_COLS) return null
            return when (col) { "zone" -> z.zone; "streets" -> z.streets; "power" -> z.power; "off_since" -> z.offSince; else -> z.expectedBack }
        }
        if (id == need.needId && col in NEED_COLS) return when (col) {
            "need_id" -> need.needId; "household_id" -> need.householdId; "need_type" -> need.needType
            "life_critical" -> if (need.lifeCritical) "yes" else "no"; "details" -> need.details
            "active_when" -> need.activeWhen; else -> need.reportedAt
        }
        cands.firstOrNull { it.resourceId == id }?.let { r ->
            if (col !in RES_COLS) return null
            return when (col) {
                "resource_id" -> r.resourceId; "household_id" -> r.householdId; "resource_type" -> r.resourceType
                "power_source" -> r.powerSource; "capacity" -> r.capacity; "available_until" -> r.availableUntil
                "confirmed" -> if (r.confirmed) "yes" else "no"; "confirmed_by" -> r.confirmedBy
                "confirmed_at" -> r.confirmedAt; else -> r.notes
            }
        }
        ds.householdById[id]?.let { h ->
            if (col !in HOUSE_COLS) return null
            return when (col) {
                "household_id" -> h.householdId; "name" -> h.name; "kind" -> h.kind; "address" -> h.address
                "zone" -> h.zone; "people" -> h.people; "phone" -> h.phone; else -> h.registeredAt
            }
        }
        return null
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

        // Never call a lead available.
        if (match.trust == Trust.LEAD && Regex("""\bavailable\b""", RegexOption.IGNORE_CASE).containsMatchIn(reason) &&
            !Regex("""not\s+(yet\s+)?(confirmed|available)""", RegexOption.IGNORE_CASE).containsMatchIn(reason)
        ) return Check.Invalid("called a lead available")

        val warnArr = json.optJSONArray("warnings")
        val warnings = if (warnArr == null) emptyList() else (0 until warnArr.length()).map { warnArr.optString(it) }.filter { it.isNotBlank() }
        val needsPerson = json.optBoolean("needs_person", true) || need.lifeCritical

        return Check.Valid(AiView.Ok(reason, cited, warnings, needsPerson))
    }
}
