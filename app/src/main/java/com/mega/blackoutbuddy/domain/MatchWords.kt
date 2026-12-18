package com.mega.blackoutbuddy.domain

import com.mega.blackoutbuddy.data.*
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Wording only. The engine has already chosen the offer and checked fit and power. */
internal object MatchWords {
    private val day = DateTimeFormatter.ofPattern("d MMM", Locale.UK)

    fun name(h: Household?, fallback: String): String = when {
        h == null -> fallback
        h.kind == "place" && h.name.endsWith("Community Centre") -> "the Community Centre"
        h.kind == "place" -> h.name
        else -> h.name.substringBefore(" ").ifBlank { fallback }
    }

    fun offer(need: Need, r: Resource, ds: Dataset, uncertain: Boolean): String {
        val resident = ds.householdOf(need)
        val owner = ds.householdOf(r)
        val who = name(resident, "your neighbour")
        val helper = name(owner, "a neighbour")
        val nearby = when {
            owner == null || resident == null || owner.kind == "place" -> ""
            owner.address.substringBefore(',') == resident.address.substringBefore(',') &&
                r.notes.contains("same landing", true) -> " next door"
            owner.zone == resident.zone -> " on the same street"
            else -> ""
        }
        val source = "$helper$nearby".replaceFirstChar { it.uppercase() }
        if (!r.confirmed) return "$source might be able to help $who with ${need.needType}. Eva needs to check first."
        if (uncertain) return "$source has offered ${need.needType}. Eva needs to check if it works for $who."
        val place = if (owner?.kind == "place") "at $helper" else "with $helper$nearby"
        return when (need.needType) {
            "power for a medical device" -> {
                val device = if (need.details.contains("oxygen concentrator", true)) "oxygen machine" else "medical device"
                val until = Times.parse(r.availableUntil)
                if (r.powerSource != "generator" || until == null) return "$source has offered power for $who's $device."
                val back = ds.zoneOf(resident)?.expectedBack?.let(Times::parse)
                val timing = when {
                    back == null -> ""
                    until.isAfter(back) -> ", past the earliest time power could return"
                    until.isBefore(back) -> ", before power is expected back"
                    else -> ""
                }
                "$source has a generator that can run $who's $device. It runs until ${day.format(until)}$timing."
            }
            "medicine cooling" -> "$who's medicine can stay cold $place."
            "food cooling" -> "$who can keep food cold $place."
            "phone charging" -> "$who can charge a phone $place."
            "warm room" -> "$who can warm up $place."
            "hot meals" -> "$source has offered a hot meal for $who."
            "drinking water" -> "$source can share drinking water with $who."
            else -> "$source has offered to help $who."
        }
    }

    fun evidence(need: Need, r: Resource, ds: Dataset): List<String> = buildList {
        val resident = ds.householdOf(need)
        val owner = ds.householdOf(r)
        for (h in listOfNotNull(resident, owner)) {
            add(Cite.household(h, HouseholdCols.NAME))
            add(Cite.household(h, HouseholdCols.ADDRESS))
            add(Cite.household(h, HouseholdCols.ZONE))
        }
        if (r.notes.isNotBlank()) add(Cite.resource(r, ResourceCols.NOTES))
        if (r.confirmedAt.isNotBlank()) add(Cite.resource(r, ResourceCols.CONFIRMED_AT))
        ds.zoneOf(resident)?.takeIf { !it.hasPower }?.let { add(Cite.zone(it, ZoneCols.EXPECTED_BACK)) }
    }
}
