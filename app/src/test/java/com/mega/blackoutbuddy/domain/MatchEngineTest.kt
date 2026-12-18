package com.mega.blackoutbuddy.domain

import com.mega.blackoutbuddy.TestData
import com.mega.blackoutbuddy.data.Dataset
import com.mega.blackoutbuddy.data.Match
import com.mega.blackoutbuddy.data.Trust
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class MatchEngineTest {

    private val now = LocalDateTime.of(2026, 12, 18, 9, 30)
    private val ds = TestData.load()
    private val board = MatchEngine.run(ds, now)
    private fun m(id: String): Match = board.matches.first { it.needId == id }

    @Test
    fun n01_mira_insulin_to_community_centre_fridge() {
        assertEquals("R-01", m("N-01").resourceId)
        assertEquals(Trust.EVA_MUST_CONFIRM, m("N-01").trust)
        assertTrue(m("N-01").citedFields.contains("zone C.power = on"))
    }

    @Test
    fun n02_rosa_oxygen_to_bens_generator() {
        val x = m("N-02")
        assertEquals("R-03", x.resourceId)
        assertEquals(Trust.EVA_MUST_CONFIRM, x.trust)
        assertTrue(x.citedFields.contains("R-03.capacity = 1 device, up to 500 W"))
        assertTrue(x.citedFields.contains("R-03.available_until = 2026-12-23 09:00"))
        assertFalse(x.warnings.contains("may not fit"))
    }

    @Test
    fun n03_karl_phones_to_community_centre_not_blank_generator() {
        val x = m("N-03")
        assertEquals("R-02", x.resourceId)
        assertEquals(Trust.CONFIRMED, x.trust)
        assertTrue(x.citedFields.contains("R-02.capacity = 12 sockets"))
        assertTrue(x.alternatives.contains("R-07"))
    }

    @Test
    fun r07_blank_capacity_is_unclear() {
        val fit = MatchEngine.assessFit(ds.needById["N-03"]!!, ds.resourceById["R-07"]!!)
        assertFalse(fit.capacityKnown)
    }

    @Test
    fun n04_petra_water_four_days_and_n05_duplicate() {
        val x = m("N-04")
        assertEquals("R-05", x.resourceId)
        assertEquals(Trust.CONFIRMED, x.trust)
        assertTrue(x.reason, x.reason.contains("4 days of cover"))

        val d = m("N-05")
        assertEquals("N-04", d.duplicateOf)
        assertNull(d.resourceId)
        assertTrue(d.warnings.contains("possible duplicate of H-107"))
    }

    @Test
    fun duplicates_not_counted_twice() {
        // Active: N-01..N-07 and N-12 = 8, minus duplicate N-05 = 7.
        assertEquals(7, board.counts.active)
    }

    @Test
    fun n06_ana_full_freezer_may_not_fit() {
        val x = m("N-06")
        assertEquals("R-06", x.resourceId)
        assertEquals(Trust.UNCLEAR, x.trust)
        assertTrue(x.warnings.contains("may not fit"))
    }

    @Test
    fun n07_tom_warm_room_confirmed() {
        assertEquals("R-04", m("N-07").resourceId)
        assertEquals(Trust.CONFIRMED, m("N-07").trust)
    }

    @Test
    fun n12_dario_hot_meals_is_a_lead() {
        val x = m("N-12")
        assertEquals("R-08", x.resourceId)
        assertEquals(Trust.LEAD, x.trust)
        assertTrue(x.citedFields.contains("R-08.confirmed = no"))
    }

    @Test
    fun n08_to_n11_waiting() {
        assertEquals(listOf("N-08", "N-09", "N-10", "N-11"), board.waiting.map { it.needId })
    }

    @Test
    fun life_critical_sorted_first() {
        val firstTwo = board.matches.take(2).map { it.needId }.toSet()
        assertEquals(setOf("N-01", "N-02"), firstTwo)
    }

    @Test
    fun every_match_cites_fields() {
        board.matches.forEach { assertTrue(it.needId, it.citedFields.isNotEmpty()) }
    }

    @Test
    fun zone_c_off_breaks_community_centre_matches() {
        val off = ds.withZonePower("C", "off")
        val b = MatchEngine.run(off, now)
        fun mm(id: String) = b.matches.first { it.needId == id }

        val w = { id: String -> MatchEngine.works(off.resourceById[id]!!, off, now).works }
        assertEquals(Works.NO, w("R-01"))
        assertEquals(Works.NO, w("R-02"))
        assertEquals(Works.NO, w("R-04"))

        assertNull(mm("N-01").resourceId)
        assertEquals(Trust.NO_MATCH, mm("N-01").trust)
        assertTrue(mm("N-01").citedFields.contains("zone C.power = off"))
        assertTrue(mm("N-03").resourceId != "R-02")
        assertNull(mm("N-07").resourceId)
        assertEquals(Trust.NO_MATCH, mm("N-07").trust)
        // N-10 (Leo, Orchard Row) is now active.
        assertTrue(b.matches.any { it.needId == "N-10" })
    }

    @Test
    fun generator_stops_after_available_until() {
        val later = LocalDateTime.of(2026, 12, 23, 10, 0)
        val x = MatchEngine.run(ds, later).matches.first { it.needId == "N-02" }
        assertNull(x.resourceId)
        assertEquals(Trust.NO_MATCH, x.trust)
    }

    private fun Dataset.withZonePower(zone: String, power: String) =
        copy(zones = zones.map { if (it.zone == zone) it.copy(power = power) else it })
}
