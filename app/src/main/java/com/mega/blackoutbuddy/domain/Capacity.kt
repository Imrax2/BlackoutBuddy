package com.mega.blackoutbuddy.domain

import com.mega.blackoutbuddy.data.Cite
import com.mega.blackoutbuddy.data.Need
import com.mega.blackoutbuddy.data.NeedCols
import com.mega.blackoutbuddy.data.Resource
import com.mega.blackoutbuddy.data.ResourceCols
import com.mega.blackoutbuddy.data.WaterCoverage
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

    /** Only selected offers consume units. Unreadable amounts are never counted as coverage. */
    class Reservations {
        private val byOffer = mutableMapOf<String, MutableList<Need>>()

        fun allocate(r: Resource, need: Need, fit: Fit) {
            if (fit.capacityKnown && fit.demandKnown && !fit.mayNotFit) {
                byOffer.getOrPut(r.resourceId) { mutableListOf() }.add(need)
            }
        }

        fun check(need: Need, r: Resource) = assess(need, r, byOffer[r.resourceId].orEmpty())

        fun water(r: Resource, need: Need): Pair<WaterCoverage, List<String>>? {
            if (r.resourceType != "drinking water") return null
            val assigned = byOffer[r.resourceId] ?: return null
            if (need !in assigned) return null
            val stock = amount(r.capacity, water) ?: return null
            val combined = assigned.sumOf { amount(it.details, daily) ?: return null }
            return WaterCoverage(stock, combined) to assigned.map { Cite.need(it, NeedCols.DETAILS) }
        }
    }

    fun assess(need: Need, r: Resource, assigned: List<Need> = emptyList()): Fit {
        val cited = mutableListOf(Cite.resource(r, ResourceCols.CAPACITY), Cite.need(need, NeedCols.DETAILS))
        val limits = limits(need, r)
        val known = !MatchEngine.isVagueCapacity(r.capacity) && limits.isNotEmpty() && limits.all { it.total != null }
        val readable = limits.isNotEmpty() && limits.all { it.requested != null }
        var note: String? = null
        var days: Int? = null
        val previous = assigned.map { limits(it, r) }
        for ((index, limit) in limits.withIndex()) {
            val (label, total, requested) = limit
            if (total == null) continue
            val remaining = total - previous.sumOf { it[index].requested ?: BigDecimal.ZERO }
            if (remaining.signum() <= 0 || (requested != null && requested > remaining)) {
                cited += assigned.map { Cite.need(it, NeedCols.DETAILS) }
                val problem = if (remaining.signum() <= 0) "no $label left"
                    else "needs $requested $label, only $remaining $label left"
                return Fit(known, true, problem,
                    cited, null, overload = true, demandKnown = readable)
            }
            if (requested == null) continue
            if (label == "W") note = "needs $requested W, offer is up to $total W"
            if (label == "litres") {
                val cover = WaterCoverage(total, requested)
                days = cover.days.toString().toIntOrNull()
                note = cover.summary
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
