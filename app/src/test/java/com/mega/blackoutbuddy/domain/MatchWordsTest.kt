package com.mega.blackoutbuddy.domain

import com.mega.blackoutbuddy.TestData
import org.junit.Assert.*
import org.junit.Test

class MatchWordsTest {
    private val ds = TestData.load()
    private val board = MatchEngine.run(ds, AppClock.DEFAULT)

    @Test fun shortReasonsKeepRawEvidenceSeparate() {
        for (m in board.matches) {
            assertFalse(m.reason, ';' in m.reason)
            assertFalse(m.reason, Regex("""[NRH]-\d+|\w+_\w+""").containsMatchIn(m.reason))
            assertTrue(m.reason, m.reason.count { it == '.' } <= 2)
        }
        val rosa = board.matches.single { it.needId == "N-02" }
        assertTrue(rosa.reason, "Ben next door" in rosa.reason && "Rosa's oxygen machine" in rosa.reason)
        assertTrue(rosa.reason, "23 Dec" in rosa.reason)
        assertTrue("R-03.capacity = 1 device, up to 500 W" in rosa.citedFields)
        assertTrue("zone A.expected_back = 2026-12-21 12:00" in rosa.citedFields)
        assertFalse("Carver" in rosa.reason)
        assertTrue("at the Community Centre" in board.matches.single { it.needId == "N-01" }.reason)
    }

    @Test fun draftsAreAddressedToTheChosenContact() {
        val r = ds.resourceById.getValue("R-03")
        val owner = ds.householdOf(r)!!
        val draft = SmsDraft.forHelper(owner, r, false)
        assertTrue(draft.startsWith("Hi Ben,"))
        assertTrue(draft.contains("?"))
        assertFalse(draft.contains("Rosa"))
        assertFalse(draft.contains("oxygen", ignoreCase = true))
        val n = ds.needById.getValue("N-06")
        val m = board.matches.single { it.needId == "N-06" }
        assertTrue(SmsDraft.forNeed(n, ds.householdOf(n), null, null, m.trust, AppClock.DEFAULT).startsWith("Hi Ana,"))
    }
}
