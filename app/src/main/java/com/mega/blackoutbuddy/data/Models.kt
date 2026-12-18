package com.mega.blackoutbuddy.data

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

enum class Trust { CONFIRMED, LEAD, UNCLEAR, EVA_MUST_CONFIRM, NO_MATCH }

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
