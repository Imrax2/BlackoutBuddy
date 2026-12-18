package com.mega.blackoutbuddy.domain

import com.mega.blackoutbuddy.TestData
import com.mega.blackoutbuddy.data.Trust
import org.junit.Assert.*
import org.junit.Test

class CapacityTest {
    private val ds = TestData.load()
    private val now = AppClock.DEFAULT
    private fun change(id: String, details: String) =
        MatchEngine.matchNeed(ds.needById.getValue(id).copy(details = details), ds, now)

    @Test fun wattsAtAndAroundBoundary() {
        for (text in listOf("499 W", "500 W", "500 watts")) {
            assertEquals(text, "R-03", change("N-02", text).resourceId)
        }
        for (text in listOf("501 W", "1,200 W", "600 w", "700 watts", "500.5 W")) {
            val m = change("N-02", text)
            assertNull(text, m.resourceId)
            assertEquals(Trust.NO_MATCH, m.trust)
            assertTrue(m.reason, m.reason.contains("500 W"))
            assertTrue(m.warnings.contains("life-critical: Eva must find help"))
        }
        assertTrue(change("N-02", "1,200 W").reason.contains("1200 W"))
    }

    @Test fun cannotConfirmUnreadableAmounts() {
        for (text in listOf("twenty phones", "1.5 phones", "1,5 phones", "1 200 phones", "1-2 phones", "0 phones")) {
            val m = change("N-03", text)
            assertEquals(text, Trust.UNCLEAR, m.trust)
            assertTrue(m.warnings.any { "number" in it })
        }
    }

    @Test fun preservesFractionalWaterDemand() {
        val m = change("N-04", "1.5 litres a day")
        assertTrue(m.reason, "26 days of cover" in m.reason)
        assertEquals(Trust.UNCLEAR, change("N-04", "1,5 litres per day").trust)
    }

    @Test fun preferCompatibleAlternativeToUndersizedGenerator() {
        val bigger = ds.resourceById.getValue("R-03").copy(resourceId = "R-big", capacity = "1 device, up to 900 W")
        val need = ds.needById.getValue("N-02").copy(details = "700 W")
        val m = MatchEngine.matchNeed(need, ds.copy(resources = ds.resources + bigger), now)
        assertEquals("R-big", m.resourceId)
        assertFalse("R-03" in m.alternatives)
        assertTrue(m.warnings.any { "R-03" in it })
    }

    private fun extra(type: String, text: String, critical: Boolean = false) =
        ds.needById.getValue("N-03").copy(needId = "N-13", householdId = "H-114", needType = type,
            details = text, reportedAt = "2026-12-18 11:30", lifeCritical = critical)

    @Test fun phonesAndRoomsConsumeFiniteUnitsAcrossTheBoard() {
        for ((type, text, resource) in listOf(
            Triple("phone charging", "6 phones", "R-02"), Triple("warm room", "25 people", "R-04"),
        )) {
            val newNeed = extra(type, text)
            val updated = ds.copy(needs = ds.needs + newNeed)
            val board = MatchEngine.run(updated, now)
            assertEquals(2, board.matches.count { it.resourceId == resource })
            val last = board.matches.single { it.needId == newNeed.needId }
            assertNotEquals(resource, last.resourceId)
            assertNotEquals(Trust.CONFIRMED, last.trust)
            assertTrue(last.warnings.any { it.contains(resource) })
            assertEquals(board, MatchEngine.run(updated.copy(needs = updated.needs.reversed()), now))
        }
    }

    @Test fun exactRemainingUnitsAreUsableAndCriticalRequestsTakePriority() {
        assertEquals("R-02", MatchEngine.matchNeed(extra("phone charging", "5 phones"), ds, now).resourceId)
        val urgent = extra("warm room", "25 people", true)
        val board = MatchEngine.run(ds.copy(needs = ds.needs + urgent), now)
        val room = board.matches.single { it.resourceId == "R-04" }
        assertEquals(urgent.needId, room.needId)
        assertEquals(Trust.EVA_MUST_CONFIRM, room.trust)
    }

    @Test fun waterUsesCombinedDemandAndExcludesDuplicates() {
        val added = extra("drinking water", "10 L/day")
        val board = MatchEngine.run(ds.copy(needs = ds.needs + added), now)
        val users = board.matches.filter { it.resourceId == "R-05" }
        assertEquals(setOf("N-04", "N-13"), users.map { it.needId }.toSet())
        for (m in users) {
            assertTrue(m.reason, "2 days of cover" in m.reason)
            assertFalse("4 days" in m.reason)
            assertTrue(m.citedFields.contains("N-13.details = 10 L/day"))
            assertTrue(m.water!!.runsOutBefore(2881))
            assertFalse(m.water!!.runsOutBefore(2880))
        }
    }

    @Test fun deviceSlotsAreNotReusedWhenThereAreWattsLeft() {
        val second = extra("power for a medical device", "100 W", true)
        val match = MatchEngine.matchNeed(second, ds, now)
        assertNull(match.resourceId)
        assertTrue(match.reason, "no devices left" in match.reason)
    }
}
