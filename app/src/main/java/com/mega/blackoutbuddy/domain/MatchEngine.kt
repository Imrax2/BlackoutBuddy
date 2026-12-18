package com.mega.blackoutbuddy.domain

import com.mega.blackoutbuddy.data.Cite
import com.mega.blackoutbuddy.data.Dataset
import com.mega.blackoutbuddy.data.HouseholdCols
import com.mega.blackoutbuddy.data.NeedCols
import com.mega.blackoutbuddy.data.ResourceCols
import com.mega.blackoutbuddy.data.ZoneCols
import com.mega.blackoutbuddy.data.Household
import com.mega.blackoutbuddy.data.Match
import com.mega.blackoutbuddy.data.Need
import com.mega.blackoutbuddy.data.Resource
import com.mega.blackoutbuddy.data.Times
import com.mega.blackoutbuddy.data.Trust
import java.time.LocalDateTime

enum class Works { YES, NO, UNKNOWN }

data class WorkCheck(val works: Works, val cited: List<String>, val phrase: String)

data class Fit(
    val capacityKnown: Boolean,
    val mayNotFit: Boolean,
    val note: String?,
    val cited: List<String>,
    val daysOfCover: Int?,
)

data class Counts(val active: Int, val matched: Int, val needEva: Int)

data class BoardResult(
    val matches: List<Match>,   // active needs, sorted: life-critical first
    val waiting: List<Need>,    // inactive needs
    val counts: Counts,
)

/**
 * Deterministic matching rules. The AI never decides eligibility or trust; this does.
 * Every Match cites the fields it used as "ID.column = value" (CSV column names).
 */
object MatchEngine {

    // ---------- Rule 1: active needs ----------

    fun isActive(need: Need, ds: Dataset): Boolean {
        val w = need.activeWhen.trim().lowercase()
        if (w == "now") return true
        if (w == "if power goes out") {
            val zone = ds.zoneOf(ds.householdOf(need)) ?: return false
            return !zone.hasPower
        }
        return false
    }

    // ---------- Rule 2: does a resource work right now ----------

    fun works(r: Resource, ds: Dataset, now: LocalDateTime): WorkCheck {
        val src = Cite.resource(r, ResourceCols.POWER_SOURCE)
        return when (r.powerSource.trim().lowercase()) {
            "grid" -> {
                val zone = ds.zoneOf(ds.householdOf(r))
                when {
                    zone == null -> WorkCheck(Works.UNKNOWN, listOf(src), "its zone is unknown")
                    zone.hasPower -> WorkCheck(Works.YES, listOf(src, Cite.zone(zone, ZoneCols.POWER)), "${zone.streets} has power")
                    else -> WorkCheck(Works.NO, listOf(src, Cite.zone(zone, ZoneCols.POWER)), "${zone.streets} has no power")
                }
            }
            "generator" -> {
                val until = Times.parse(r.availableUntil)
                val c = listOf(src, Cite.resource(r, ResourceCols.AVAILABLE_UNTIL))
                when {
                    until == null -> WorkCheck(Works.UNKNOWN, c, "the generator's end time is unknown")
                    now.isBefore(until) -> WorkCheck(Works.YES, c, "the generator runs until ${Times.short(r.availableUntil, now)}")
                    else -> WorkCheck(Works.NO, c, "the generator stopped at ${Times.short(r.availableUntil, now)}")
                }
            }
            "none" -> WorkCheck(Works.YES, listOf(src), "it needs no power")
            else -> WorkCheck(Works.UNKNOWN, listOf(src), "its power source is unknown")
        }
    }

    // ---------- Rules 5 + 6: capacity and fit ----------

    private val VAGUE = listOf("ask first", "a few", "maybe", "not sure", "unknown")
    private val WATTS = Regex("""(\d+)\s*W\b""")
    private val PER_DAY = Regex("""(\d+)\s*(?:l|litres?|liters?)\s*(?:a|per|/)\s*day""", RegexOption.IGNORE_CASE)
    private val LITRES = Regex("""(\d+)\s*(?:l|litres?|liters?)\b""", RegexOption.IGNORE_CASE)
    private val MEALS = Regex("""meals\s+for\s+(\d+)""", RegexOption.IGNORE_CASE)
    private val DEVICES_NEED = Regex("""(\d+)\s*(?:phones?|devices?)\b""", RegexOption.IGNORE_CASE)
    private val DEVICES_RES = Regex("""(\d+)\s*(?:sockets?|phones?|devices?|plugs?)\b""", RegexOption.IGNORE_CASE)
    private val PEOPLE = Regex("""(\d+)\s*(?:people|persons?)\b""", RegexOption.IGNORE_CASE)
    private val PARTIAL = listOf("shelf", "shelves", "half", "part of", "some space", "corner")

    fun isVagueCapacity(capacity: String): Boolean {
        val c = capacity.trim().lowercase()
        return c.isEmpty() || c.none { it.isDigit() } || VAGUE.any { c.contains(it) }
    }

    fun assessFit(need: Need, r: Resource): Fit {
        val cap = r.capacity
        val cited = mutableListOf(Cite.resource(r, ResourceCols.CAPACITY))
        if (isVagueCapacity(cap)) return Fit(false, false, null, cited, null)

        val needCite = Cite.need(need, NeedCols.DETAILS)
        var mayNotFit = false
        var note: String? = null
        var days: Int? = null

        fun compare(needRe: Regex, resRe: Regex, unit: String) {
            val n = needRe.find(need.details)?.groupValues?.get(1)?.toIntOrNull() ?: return
            val c = resRe.find(cap)?.groupValues?.get(1)?.toIntOrNull() ?: return
            cited += needCite
            if (n > c) { mayNotFit = true; note = "needs $n $unit, offer covers $c" }
        }

        // Watts: "300 W" vs "up to 500 W"
        val needW = WATTS.find(need.details)?.groupValues?.get(1)?.toIntOrNull()
        val resW = WATTS.find(cap)?.groupValues?.get(1)?.toIntOrNull()
        if (needW != null && resW != null) {
            cited += needCite
            note = "needs $needW W, offer is up to $resW W"
            if (needW > resW) mayNotFit = true
        }

        // Water: litres per day vs total litres -> days of cover
        val perDay = PER_DAY.find(need.details)?.groupValues?.get(1)?.toIntOrNull()
        val total = LITRES.find(cap)?.groupValues?.get(1)?.toIntOrNull()
        if (perDay != null && perDay > 0 && total != null) {
            cited += needCite
            days = total / perDay
            note = "$total litres at $perDay a day = $days ${if (days == 1) "day" else "days"} of cover"
            if (days < 1) mayNotFit = true
        }

        compare(DEVICES_NEED, DEVICES_RES, "devices")
        compare(PEOPLE, PEOPLE, "people")
        compare(MEALS, MEALS, "meals")

        // "A full chest freezer" vs "Two empty shelves"
        val resText = "$cap ${r.notes}".lowercase()
        if (need.details.lowercase().contains("full") && PARTIAL.any { resText.contains(it) }) {
            mayNotFit = true
            cited += needCite
            if (r.notes.isNotBlank()) cited += Cite.resource(r, ResourceCols.NOTES)
            note = "\"${need.details}\" may not fit in what is offered"
        }

        return Fit(true, mayNotFit, note, cited.distinct(), days)
    }

    // ---------- Rules 3, 4, 7, 8, 10: one need ----------

    private data class Candidate(
        val r: Resource,
        val work: WorkCheck,
        val fit: Fit,
        val sameZone: Boolean,
        val until: LocalDateTime,
    ) {
        val quality: Int =
            (if (work.works == Works.YES) 1 else 0) +
                (if (fit.capacityKnown) 2 else 0) +
                (if (!fit.mayNotFit) 1 else 0)
    }

    private val rank: Comparator<Candidate> =
        compareByDescending<Candidate> { it.r.confirmed }
            .thenByDescending { it.quality }
            .thenByDescending { it.sameZone }
            .thenByDescending { it.until }
            .thenBy { it.r.resourceId }

    fun matchNeed(need: Need, ds: Dataset, now: LocalDateTime): Match {
        val needHouse = ds.householdOf(need)
        val typeCite = Cite.need(need, NeedCols.NEED_TYPE)
        val lcCite = if (need.lifeCritical) listOf(Cite.need(need, NeedCols.LIFE_CRITICAL)) else emptyList()

        val sameType = ds.resources.filter {
            it.resourceType.trim().equals(need.needType.trim(), ignoreCase = true) &&
                it.householdId != need.householdId
        }
        if (sameType.isEmpty()) {
            return Match(
                needId = need.needId, resourceId = null, trust = Trust.NO_MATCH,
                reason = "Nobody has offered ${need.needType} yet.",
                citedFields = listOf(typeCite) + lcCite,
                warnings = if (need.lifeCritical) listOf("life-critical: Eva must find help") else emptyList(),
            )
        }

        val checks = sameType.map { it to works(it, ds, now) }
        val working = checks.filter { it.second.works != Works.NO }
        if (working.isEmpty()) {
            val why = checks.joinToString("; ") { (r, w) -> "${r.resourceId} ${ownerName(r, ds)}: ${w.phrase}" }
            return Match(
                needId = need.needId, resourceId = null, trust = Trust.NO_MATCH,
                reason = "No ${need.needType} offer works right now ($why).",
                citedFields = (listOf(typeCite) + lcCite + checks.flatMap { it.second.cited }).distinct(),
                warnings = if (need.lifeCritical) listOf("life-critical: Eva must find help") else emptyList(),
            )
        }

        val candidates = working.map { (r, w) ->
            val rz = ds.householdOf(r)?.zone
            Candidate(
                r = r,
                work = w,
                fit = assessFit(need, r),
                sameZone = rz != null && rz == needHouse?.zone,
                until = Times.parse(r.availableUntil) ?: LocalDateTime.MAX,
            )
        }.sortedWith(rank)
        val best = candidates.first()
        val r = best.r

        val warnings = mutableListOf<String>()
        var trust = when {
            !r.confirmed -> Trust.LEAD
            best.work.works == Works.UNKNOWN || !best.fit.capacityKnown || best.fit.mayNotFit -> Trust.UNCLEAR
            else -> Trust.CONFIRMED
        }
        if (!r.confirmed) warnings += "not confirmed: a lead, not a promise"
        if (best.work.works == Works.UNKNOWN) warnings += "power unclear: ${best.work.phrase}"
        if (!best.fit.capacityKnown) warnings += "capacity unknown"
        if (best.fit.mayNotFit) warnings += "may not fit"
        if (need.lifeCritical) trust = Trust.EVA_MUST_CONFIRM

        val confirmCite = if (r.confirmed) {
            listOfNotNull(
                Cite.resource(r, ResourceCols.CONFIRMED),
                Cite.resource(r, ResourceCols.CONFIRMED_BY).takeIf { r.confirmedBy.isNotBlank() },
            )
        } else listOf(Cite.resource(r, ResourceCols.CONFIRMED))

        val cited = (listOf(typeCite) + lcCite + best.work.cited + best.fit.cited + confirmCite).distinct()

        val owner = ds.householdOf(r)
        val who = owner?.let { "${it.name}, ${it.address}," } ?: "${r.resourceId}"
        val capText = if (best.fit.capacityKnown) r.capacity else "capacity unknown"
        val confirmText = if (r.confirmed) {
            if (r.confirmedBy.isNotBlank()) "confirmed by ${r.confirmedBy}" else "confirmed"
        } else "not confirmed yet, so it is a lead, not a promise"
        val parts = listOfNotNull(
            "$who offers ${need.needType} ($capText)",
            best.work.phrase,
            best.fit.note,
            confirmText,
        )
        val reason = parts.joinToString("; ") + "."

        return Match(
            needId = need.needId,
            resourceId = r.resourceId,
            trust = trust,
            reason = reason.replaceFirstChar { it.uppercase() },
            citedFields = cited,
            warnings = warnings.distinct(),
            alternatives = candidates.drop(1).map { it.r.resourceId },
        )
    }

    // ---------- Rule 9: duplicates ----------

    fun normalizeAddress(a: String): String =
        a.lowercase().replace(Regex("""\s+"""), " ").replace(" ,", ",").trim()

    private fun nameTokens(n: String) = n.lowercase().split(Regex("""[\s.]+""")).filter { it.isNotBlank() }

    fun similarNames(a: String, b: String): Boolean {
        val ta = nameTokens(a)
        val tb = nameTokens(b)
        if (ta.isEmpty() || tb.isEmpty()) return false
        if (ta == tb) return true
        return ta.last() == tb.last() && ta.first().first() == tb.first().first()
    }

    /** Map of duplicate household id -> the earlier-registered household it duplicates. */
    fun duplicateHouseholds(ds: Dataset): Map<String, String> {
        val out = mutableMapOf<String, String>()
        ds.households.groupBy { normalizeAddress(it.address) }.values.forEach { group ->
            if (group.size < 2) return@forEach
            val ordered = group.sortedWith(compareBy<Household>({ Times.parse(it.registeredAt) ?: LocalDateTime.MAX }, { it.householdId }))
            for (i in ordered.indices) for (j in 0 until i) {
                val later = ordered[i]
                val earlier = ordered[j]
                if (later.householdId !in out && similarNames(later.name, earlier.name)) {
                    out[later.householdId] = earlier.householdId
                }
            }
        }
        return out
    }

    private fun duplicateMatch(need: Need, original: Need, ds: Dataset): Match {
        val h = ds.householdOf(need)
        val o = ds.householdOf(original)
        val cited = listOfNotNull(
            h?.let { Cite.household(it, HouseholdCols.ADDRESS) },
            o?.let { Cite.household(it, HouseholdCols.ADDRESS) },
            h?.let { Cite.household(it, HouseholdCols.NAME) },
            o?.let { Cite.household(it, HouseholdCols.NAME) },
            Cite.need(original, NeedCols.NEED_TYPE),
        )
        return Match(
            needId = need.needId,
            resourceId = null,
            trust = if (need.lifeCritical) Trust.EVA_MUST_CONFIRM else Trust.UNCLEAR,
            reason = "Same address and a similar name as ${o?.name ?: original.householdId} (${original.householdId}), " +
                "who already asked for ${original.needType} in ${original.needId}; not counted twice until Eva checks.",
            citedFields = cited,
            warnings = listOf("possible duplicate of ${original.householdId}"),
            duplicateOf = original.needId,
        )
    }

    // ---------- Whole board ----------

    fun run(ds: Dataset, now: LocalDateTime): BoardResult {
        val dupHouse = duplicateHouseholds(ds)
        val active = ds.needs.filter { isActive(it, ds) }
        val waiting = ds.needs.filterNot { isActive(it, ds) }.sortedBy { it.needId }

        val matches = active.map { need ->
            val origHouse = dupHouse[need.householdId]
            val origNeed = origHouse?.let { oh ->
                active.firstOrNull { it.householdId == oh && it.needType.equals(need.needType, ignoreCase = true) }
            }
            if (origNeed != null) duplicateMatch(need, origNeed, ds) else matchNeed(need, ds, now)
        }

        val sorted = matches.sortedWith(
            compareBy<Match>(
                { sortGroup(it, ds) },
                { Times.parse(ds.needById[it.needId]?.reportedAt.orEmpty()) ?: LocalDateTime.MAX },
                { it.needId },
            )
        )
        return BoardResult(sorted, waiting, counts(sorted))
    }

    fun counts(matches: List<Match>, evaConfirmed: Set<String> = emptySet()): Counts {
        val real = matches.filter { it.duplicateOf == null }
        return Counts(
            active = real.size,
            matched = real.count { it.resourceId != null && it.trust != Trust.LEAD },
            needEva = matches.count {
                it.needId !in evaConfirmed &&
                    it.trust in setOf(Trust.EVA_MUST_CONFIRM, Trust.UNCLEAR, Trust.NO_MATCH, Trust.LEAD)
            },
        )
    }

    private fun sortGroup(m: Match, ds: Dataset): Int {
        if (ds.needById[m.needId]?.lifeCritical == true) return 0
        return when (m.trust) {
            Trust.EVA_MUST_CONFIRM -> 0
            Trust.NO_MATCH -> 1
            Trust.UNCLEAR -> 2
            Trust.LEAD -> 3
            Trust.CONFIRMED -> 4
        }
    }

    private fun ownerName(r: Resource, ds: Dataset) = ds.householdOf(r)?.name ?: r.householdId

}
