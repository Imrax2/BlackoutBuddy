package com.mega.blackoutbuddy.data

import java.math.BigDecimal
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/*
 * Property names mirror the CSV columns (snake_case in the CSV, camelCase here).
 * Cited fields always use the CSV column names, e.g. "R-03.capacity".
 * Blank fields stay blank: never filled or guessed.
 */

data class Zone(
    val zone: String,
    val streets: String,
    val power: String,          // on | off
    val offSince: String,       // blank when on (or unknown)
    val expectedBack: String,   // blank when on (or unknown)
) {
    val hasPower: Boolean get() = power.equals("on", ignoreCase = true)
}

data class Household(
    val householdId: String,
    val name: String,
    val kind: String,
    val address: String,
    val zone: String,
    val people: String,
    val phone: String,
    val registeredAt: String,
)

data class Need(
    val needId: String,
    val householdId: String,
    val needType: String,
    val lifeCritical: Boolean,
    val details: String,
    val activeWhen: String,     // "now" | "if power goes out"
    val reportedAt: String,
)

data class Resource(
    val resourceId: String,
    val householdId: String,
    val resourceType: String,
    val powerSource: String,    // grid | generator | none
    val capacity: String,       // raw text as the owner entered it
    val availableUntil: String,
    val confirmed: Boolean,
    val confirmedBy: String,
    val confirmedAt: String,
    val notes: String,
)

// ---------- CSV column names: the ONLY place they are written down ----------
// A new or renamed CSV field touches this file (constants + fields()) and SampleData.kt.

object ZoneCols {
    const val ZONE = "zone"; const val STREETS = "streets"; const val POWER = "power"
    const val OFF_SINCE = "off_since"; const val EXPECTED_BACK = "expected_back"
}

object HouseholdCols {
    const val HOUSEHOLD_ID = "household_id"; const val NAME = "name"; const val KIND = "kind"
    const val ADDRESS = "address"; const val ZONE = "zone"; const val PEOPLE = "people"
    const val PHONE = "phone"; const val REGISTERED_AT = "registered_at"
}

object NeedCols {
    const val NEED_ID = "need_id"; const val HOUSEHOLD_ID = "household_id"; const val NEED_TYPE = "need_type"
    const val LIFE_CRITICAL = "life_critical"; const val DETAILS = "details"
    const val ACTIVE_WHEN = "active_when"; const val REPORTED_AT = "reported_at"
}

object ResourceCols {
    const val RESOURCE_ID = "resource_id"; const val HOUSEHOLD_ID = "household_id"; const val RESOURCE_TYPE = "resource_type"
    const val POWER_SOURCE = "power_source"; const val CAPACITY = "capacity"; const val AVAILABLE_UNTIL = "available_until"
    const val CONFIRMED = "confirmed"; const val CONFIRMED_BY = "confirmed_by"; const val CONFIRMED_AT = "confirmed_at"
    const val NOTES = "notes"
}

private fun yesNo(b: Boolean) = if (b) "yes" else "no"

/** CSV column -> value, exactly as in the CSV. Used for citations and for the AI input. */
fun Zone.fields(): Map<String, String> = linkedMapOf(
    ZoneCols.ZONE to zone, ZoneCols.STREETS to streets, ZoneCols.POWER to power,
    ZoneCols.OFF_SINCE to offSince, ZoneCols.EXPECTED_BACK to expectedBack,
)

fun Household.fields(): Map<String, String> = linkedMapOf(
    HouseholdCols.HOUSEHOLD_ID to householdId, HouseholdCols.NAME to name, HouseholdCols.KIND to kind,
    HouseholdCols.ADDRESS to address, HouseholdCols.ZONE to zone, HouseholdCols.PEOPLE to people,
    HouseholdCols.PHONE to phone, HouseholdCols.REGISTERED_AT to registeredAt,
)

fun Need.fields(): Map<String, String> = linkedMapOf(
    NeedCols.NEED_ID to needId, NeedCols.HOUSEHOLD_ID to householdId, NeedCols.NEED_TYPE to needType,
    NeedCols.LIFE_CRITICAL to yesNo(lifeCritical), NeedCols.DETAILS to details,
    NeedCols.ACTIVE_WHEN to activeWhen, NeedCols.REPORTED_AT to reportedAt,
)

fun Resource.fields(): Map<String, String> = linkedMapOf(
    ResourceCols.RESOURCE_ID to resourceId, ResourceCols.HOUSEHOLD_ID to householdId,
    ResourceCols.RESOURCE_TYPE to resourceType, ResourceCols.POWER_SOURCE to powerSource,
    ResourceCols.CAPACITY to capacity, ResourceCols.AVAILABLE_UNTIL to availableUntil,
    ResourceCols.CONFIRMED to yesNo(confirmed), ResourceCols.CONFIRMED_BY to confirmedBy,
    ResourceCols.CONFIRMED_AT to confirmedAt, ResourceCols.NOTES to notes,
)

/** Evidence chip text: "R-03.capacity = 1 device, up to 500 W". Blank values show as "(empty)", never filled. */
object Cite {
    fun of(id: String, col: String, value: String) = "$id.$col = ${value.ifBlank { "(empty)" }}"
    fun zone(z: Zone, col: String) = of("zone ${z.zone}", col, z.fields()[col].orEmpty())
    fun need(n: Need, col: String) = of(n.needId, col, n.fields()[col].orEmpty())
    fun resource(r: Resource, col: String) = of(r.resourceId, col, r.fields()[col].orEmpty())
    fun household(h: Household, col: String) = of(h.householdId, col, h.fields()[col].orEmpty())
}

enum class Trust { CONFIRMED, LEAD, UNCLEAR, EVA_MUST_CONFIRM, NO_MATCH }

data class WaterCoverage(val litres: BigDecimal, val litresPerDay: BigDecimal) {
    val days = litres.divideToIntegralValue(litresPerDay).toBigInteger()
    val duration get() = "$days ${if (days == java.math.BigInteger.ONE) "day" else "days"}"
    val summary get() = "$litres litres at $litresPerDay a day = $duration of cover"
    fun runsOutBefore(minutes: Long) =
        litres * BigDecimal(1440) < litresPerDay * BigDecimal.valueOf(minutes)
}

data class Match(
    val needId: String,
    val resourceId: String?,
    val trust: Trust,
    val reason: String,
    val citedFields: List<String>,
    val warnings: List<String>,
    /** Other resources of the right type that also work now, best first. */
    val alternatives: List<String> = emptyList(),
    /** Set when this need looks like a duplicate of another need (not counted twice). */
    val duplicateOf: String? = null,
    val water: WaterCoverage? = null,
)

data class Dataset(
    val zones: List<Zone>,
    val households: List<Household>,
    val needs: List<Need>,
    val resources: List<Resource>,
) {
    val zoneById: Map<String, Zone> = zones.associateBy { it.zone }
    val householdById: Map<String, Household> = households.associateBy { it.householdId }
    val needById: Map<String, Need> = needs.associateBy { it.needId }
    val resourceById: Map<String, Resource> = resources.associateBy { it.resourceId }

    fun householdOf(need: Need): Household? = householdById[need.householdId]
    fun householdOf(resource: Resource): Household? = householdById[resource.householdId]
    fun zoneOf(household: Household?): Zone? = household?.let { zoneById[it.zone] }
}

val ResourceTypes = listOf(
    "medicine cooling",
    "power for a medical device",
    "food cooling",
    "phone charging",
    "drinking water",
    "warm room",
    "hot meals",
)

object Times {
    private val fmt: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
    private val hm: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    private val dayHm: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM HH:mm", java.util.Locale.UK)

    fun parse(s: String): LocalDateTime? =
        if (s.isBlank()) null else runCatching { LocalDateTime.parse(s.trim(), fmt) }.getOrNull()

    fun format(t: LocalDateTime): String = t.format(fmt)
    fun hhmm(t: LocalDateTime): String = t.format(hm)

    /** "18:00" when on the same day as [now], else "23 Dec 09:00". */
    fun short(s: String, now: LocalDateTime): String {
        val t = parse(s) ?: return "unknown"
        return if (t.toLocalDate() == now.toLocalDate()) t.format(hm) else t.format(dayHm)
    }

    /** "2h 28m", "12m", "3d 4h". */
    fun since(from: String, now: LocalDateTime): String {
        val t = parse(from) ?: return "unknown"
        val mins = java.time.Duration.between(t, now).toMinutes().coerceAtLeast(0)
        val d = mins / (60 * 24)
        val h = (mins / 60) % 24
        val m = mins % 60
        return when {
            d > 0 -> "${d}d ${h}h"
            h > 0 -> "${h}h ${m}m"
            else -> "${m}m"
        }
    }
}
