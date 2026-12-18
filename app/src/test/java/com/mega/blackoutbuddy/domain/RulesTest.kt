package com.mega.blackoutbuddy.domain

import com.mega.blackoutbuddy.data.Dataset
import com.mega.blackoutbuddy.data.Household
import com.mega.blackoutbuddy.data.Need
import com.mega.blackoutbuddy.data.Resource
import com.mega.blackoutbuddy.data.Trust
import com.mega.blackoutbuddy.data.Zone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

/**
 * One test per match rule, each on a tiny made-up dataset so a changed rule means
 * one edit in MatchEngine plus one test here. (MatchEngineTest checks the sample pack.)
 */
class RulesTest {

    private val now = LocalDateTime.of(2026, 12, 18, 9, 30)

    private fun zone(z: String, power: String = "on") = Zone(z, "Street $z", power, "", "")
    private fun house(id: String, zone: String = "A", address: String = "1 Street $zone", name: String = "Person $id") =
        Household(id, name, "household", address, zone, "1", "555-0000", "2026-10-01 09:00")
    private fun need(id: String, hh: String, type: String = "phone charging", details: String = "2 phones",
                     lc: Boolean = false, whenActive: String = "now", at: String = "2026-12-18 08:00") =
        Need(id, hh, type, lc, details, whenActive, at)
    private fun res(id: String, hh: String, type: String = "phone charging", src: String = "none", cap: String = "10 sockets",
                    until: String = "", confirmed: Boolean = true, notes: String = "") =
        Resource(id, hh, type, src, cap, until, confirmed, if (confirmed) "E. Moreau" else "", "", notes)

    private fun ds(needs: List<Need>, resources: List<Resource>, zones: List<Zone> = listOf(zone("A"), zone("B")),
                   extra: List<Household> = emptyList()): Dataset {
        val ids = (needs.map { it.householdId } + resources.map { it.householdId }).distinct()
        val hs = extra + ids.filter { id -> extra.none { it.householdId == id } }.map { house(it, zone = if (it.endsWith("B")) "B" else "A") }
        return Dataset(zones, hs, needs, resources)
    }

    private fun only(d: Dataset) = MatchEngine.run(d, now).matches.single()

    @Test
    fun rule1_if_power_goes_out_is_active_only_when_its_zone_is_dark() {
        val n = need("N-1", "H-A", whenActive = "if power goes out")
        val on = ds(listOf(n), emptyList())
        assertEquals(listOf("N-1"), MatchEngine.run(on, now).waiting.map { it.needId })
        val off = on.copy(zones = listOf(zone("A", "off"), zone("B")))
        assertEquals(listOf("N-1"), MatchEngine.run(off, now).matches.map { it.needId })
    }

    @Test
    fun rule2_resource_works_by_power_source() {
        val grid = res("R-g", "H-B", src = "grid")
        val gen = res("R-gen", "H-A", src = "generator", until = "2026-12-18 12:00")
        val genBlank = res("R-blank", "H-A", src = "generator", until = "")
        val none = res("R-n", "H-A", src = "none")
        val d = ds(emptyList(), listOf(grid, gen, genBlank, none))
        assertEquals(Works.YES, MatchEngine.works(grid, d, now).works)
        assertEquals(Works.NO, MatchEngine.works(grid, d.copy(zones = listOf(zone("A"), zone("B", "off"))), now).works)
        assertEquals(Works.YES, MatchEngine.works(gen, d, now).works)
        assertEquals(Works.NO, MatchEngine.works(gen, d, now.plusHours(3)).works)
        assertEquals(Works.UNKNOWN, MatchEngine.works(genBlank, d, now).works)
        assertEquals(Works.YES, MatchEngine.works(none, d, now).works)
    }

    @Test
    fun rule3_candidate_must_be_the_same_type() {
        val m = only(ds(listOf(need("N-1", "H-A")), listOf(res("R-1", "H-B", type = "warm room"))))
        assertEquals(Trust.NO_MATCH, m.trust)
        assertNull(m.resourceId)
    }

    @Test
    fun rule4_unconfirmed_offer_is_a_lead() {
        val m = only(ds(listOf(need("N-1", "H-A")), listOf(res("R-1", "H-B", confirmed = false))))
        assertEquals("R-1", m.resourceId)
        assertEquals(Trust.LEAD, m.trust)
        assertTrue(m.citedFields.contains("R-1.confirmed = no"))
    }

    @Test
    fun rule5_blank_or_vague_capacity_is_unclear() {
        for (cap in listOf("", "a few crates, ask first", "some")) {
            val m = only(ds(listOf(need("N-1", "H-A")), listOf(res("R-1", "H-B", cap = cap))))
            assertEquals(cap, Trust.UNCLEAR, m.trust)
            assertTrue(cap, m.warnings.contains("capacity unknown"))
        }
    }

    @Test
    fun rule6_fit_check_watts_water_and_obvious_misfit() {
        val watts = only(ds(listOf(need("N-1", "H-A", type = "power for a medical device", details = "Pump, 600 W")),
            listOf(res("R-1", "H-B", type = "power for a medical device", cap = "1 device, up to 500 W"))))
        assertTrue(watts.warnings.contains("may not fit"))

        val water = only(ds(listOf(need("N-1", "H-A", type = "drinking water", details = "10 litres a day")),
            listOf(res("R-1", "H-B", type = "drinking water", cap = "40 litres"))))
        assertEquals(Trust.CONFIRMED, water.trust)
        assertTrue(water.reason, water.reason.contains("4 days of cover"))

        val freezer = only(ds(listOf(need("N-1", "H-A", type = "food cooling", details = "A full chest freezer")),
            listOf(res("R-1", "H-B", type = "food cooling", cap = "1 freezer load", notes = "Two empty shelves."))))
        assertEquals(Trust.UNCLEAR, freezer.trust)
        assertTrue(freezer.warnings.contains("may not fit"))
    }

    @Test
    fun rule7_preference_order() {
        val n = listOf(need("N-1", "H-A"))
        // confirmed > lead
        assertEquals("R-c", only(ds(n, listOf(res("R-l", "H-B", confirmed = false), res("R-c", "H-B")))).resourceId)
        // known capacity > unknown
        assertEquals("R-k", only(ds(n, listOf(res("R-u", "H-B", cap = ""), res("R-k", "H-B")))).resourceId)
        // same zone > other zone
        assertEquals("R-same", only(ds(n, listOf(res("R-other", "H-B"), res("R-same", "H-A2")),
            extra = listOf(house("H-A2", zone = "A")))).resourceId)
        // later available_until > earlier
        assertEquals("R-late", only(ds(n, listOf(
            res("R-early", "H-A", src = "generator", until = "2026-12-18 12:00"),
            res("R-late", "H-A", src = "generator", until = "2026-12-20 12:00"),
        ))).resourceId)
    }

    @Test
    fun rule8_life_critical_always_needs_eva_and_sorts_first() {
        val d = ds(
            listOf(need("N-1", "H-A", at = "2026-12-18 06:00"), need("N-2", "H-A", lc = true, at = "2026-12-18 09:00")),
            listOf(res("R-1", "H-B")),
        )
        val ms = MatchEngine.run(d, now).matches
        assertEquals("N-2", ms.first().needId)
        assertEquals(Trust.EVA_MUST_CONFIRM, ms.first().trust)
    }

    @Test
    fun rule9_same_address_and_similar_name_is_a_duplicate_not_counted_twice() {
        val a = house("H-1", address = "14 Birch Lane, flat 3", name = "Petra Lind").copy(registeredAt = "2026-10-07 12:00")
        val b = house("H-2", address = "14 Birch Lane, Flat 3", name = "P. Lind").copy(registeredAt = "2026-12-18 07:22")
        val d = ds(listOf(need("N-1", "H-1"), need("N-2", "H-2")), listOf(res("R-1", "H-B")), extra = listOf(a, b))
        val board = MatchEngine.run(d, now)
        val dup = board.matches.first { it.needId == "N-2" }
        assertEquals("N-1", dup.duplicateOf)
        assertTrue(dup.warnings.contains("possible duplicate of H-1"))
        assertEquals(1, board.counts.active)
    }

    @Test
    fun rule10_no_working_candidate_is_no_match_with_reason_and_citations() {
        val d = ds(listOf(need("N-1", "H-A")), listOf(res("R-1", "H-B", src = "grid")),
            zones = listOf(zone("A"), zone("B", "off")))
        val m = only(d)
        assertEquals(Trust.NO_MATCH, m.trust)
        assertTrue(m.reason.isNotBlank())
        assertTrue(m.citedFields.contains("zone B.power = off"))
    }
}
