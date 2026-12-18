package com.mega.blackoutbuddy.domain

import com.mega.blackoutbuddy.data.Cite
import com.mega.blackoutbuddy.data.Need
import com.mega.blackoutbuddy.data.NeedCols
import com.mega.blackoutbuddy.data.Resource
import com.mega.blackoutbuddy.data.ResourceCols
import java.math.BigDecimal

/** Quantities for one offer. Never read the suffix of a decimal, range or grouped number. */
internal object Capacity {
    private const val NUMBER = """(?<![\w.,/+\-])(\d+(?:[.,]\d+)*)"""
    private fun unit(pattern: String) = Regex("""$NUMBER\s*(?:$pattern)\b""", RegexOption.IGNORE_CASE)
    private val watts = unit("w|watts?")
    private val water = unit("l|litres?|liters?")
    private val daily = unit("""(?:l|litres?|liters?)\s*(?:a|per|/)\s*day""")
    private val phones = unit("phones?|devices?|sockets?|plugs?")
    private val people = unit("people|persons?")
    private val meals = Regex("""\bmeals?\s+for\s+$NUMBER(?![\d.,]\d)\b""", RegexOption.IGNORE_CASE)
    private val mealCount = unit("meals?")
    private val households = unit("households?")
    private val devices = unit("devices?")
    private val loads = unit("freezer loads?")
    private val partial = listOf("shelf", "shelves", "half", "part of", "some space", "corner")

    private fun amount(text: String, pattern: Regex): BigDecimal? {
        val match = pattern.findAll(text).singleOrNull() ?: return null
        val raw = match.groupValues[1]
        if (raw.length > 16 || text.take(match.range.first).trimEnd().lastOrNull()?.isDigit() == true) return null
        val normalized = when {
            ',' !in raw -> raw
            pattern == watts && raw.matches(Regex("""[1-9]\d{0,2}(,\d{3})+""")) -> raw.replace(",", "")
            else -> return null // ambiguous separator
        }
        val value = normalized.toBigDecimalOrNull() ?: return null
        if (value.signum() <= 0 || value.scale() > 0 && pattern != daily && pattern != water && pattern != watts) return null
        return value
    }

    private data class Limit(val label: String, val total: BigDecimal?, val requested: BigDecimal?)

    private fun limits(need: Need, r: Resource): List<Limit> {
        val text = need.details
        val cap = r.capacity
        fun limit(label: String, offered: Regex, requested: Regex = offered) =
            Limit(label, amount(cap, offered), amount(text, requested))
        return when (r.resourceType.trim().lowercase()) {
            "phone charging" -> listOf(limit("sockets", phones))
            "warm room" -> listOf(limit("places", people))
            "drinking water" -> listOf(limit("litres", water, daily))
            "hot meals" -> listOf(Limit("meals", amount(cap, meals) ?: amount(cap, mealCount),
                amount(text, meals) ?: amount(text, mealCount)))
            "medicine cooling" -> listOf(Limit("households", amount(cap, households), BigDecimal.ONE))
            "food cooling" -> listOf(limit("freezer loads", loads))
            "power for a medical device" -> buildList {
                add(limit("W", watts))
                if (devices.containsMatchIn(cap)) add(Limit("devices", amount(cap, devices),
                    if (devices.containsMatchIn(text)) amount(text, devices) else BigDecimal.ONE))
            }
            else -> emptyList()
        }
    }

    fun assess(need: Need, r: Resource): Fit {
        val cited = mutableListOf(Cite.resource(r, ResourceCols.CAPACITY), Cite.need(need, NeedCols.DETAILS))
        val limits = limits(need, r)
        val known = !MatchEngine.isVagueCapacity(r.capacity) && limits.isNotEmpty() && limits.all { it.total != null }
        val readable = limits.isNotEmpty() && limits.all { it.requested != null }
        var note: String? = null
        var days: Int? = null
        for ((label, total, requested) in limits) {
            if (total == null || requested == null) continue
            if (requested > total) {
                return Fit(known, true, "needs $requested $label, offer covers $total $label",
                    cited, null, overload = true, demandKnown = readable)
            }
            if (label == "W") note = "needs $requested W, offer is up to $total W"
            if (label == "litres") {
                days = total.divideToIntegralValue(requested).toPlainString().substringBefore('.').toIntOrNull()
                if (days != null) note = "$total litres at $requested a day = $days ${if (days == 1) "day" else "days"} of cover"
            }
        }
        val possibleMisfit = need.details.contains("full", ignoreCase = true) &&
            partial.any { "${r.capacity} ${r.notes}".contains(it, ignoreCase = true) }
        if (possibleMisfit) {
            if (r.notes.isNotBlank()) cited += Cite.resource(r, ResourceCols.NOTES)
            note = "The full load may not fit in the offered space"
        }
        return Fit(known, possibleMisfit, note, cited, days, demandKnown = readable)
    }
}
