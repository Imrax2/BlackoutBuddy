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
}
