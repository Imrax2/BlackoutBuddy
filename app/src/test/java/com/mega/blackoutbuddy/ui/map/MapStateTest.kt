package com.mega.blackoutbuddy.ui.map

import com.mega.blackoutbuddy.TestData
import com.mega.blackoutbuddy.data.Repository
import com.mega.blackoutbuddy.domain.AppClock
import com.mega.blackoutbuddy.domain.MatchEngine
import com.mega.blackoutbuddy.ui.CardUi
import com.mega.blackoutbuddy.ui.UiState
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime

class MapStateTest {
    private val repo = Repository(TestData.load())

    private fun statuses(now: LocalDateTime = AppClock.DEFAULT): Map<String, String> {
        val ds = repo.dataset.value
        val board = MatchEngine.run(ds, now)
        val approved = repo.approvals.value.intersect(repo.validPairings(ds, board.matches, now))
        val cards = board.matches.map { m ->
            val n = ds.needById.getValue(m.needId)
            val r = ds.resourceById[m.resourceId]
            CardUi(m, n, ds.householdOf(n), r, r?.let(ds::householdOf),
                approved.any { it.needId == m.needId }, "", changed = false, lost = false)
        }
        val state = UiState(ds, now, cards, emptyList(), board.counts, emptyList(), true, false, "")
        val rows = JSONObject(map3dState(state, false)).getJSONArray("households")
        return (0 until rows.length()).map(rows::getJSONObject).associate { it.getString("id") to it.getString("status") }
    }

    @Test fun leadPendingAndUnclearOffersAreNotVerifiedHelpers() {
        val initial = statuses()
        assertEquals("lead", initial["H-112"])
        assertEquals("helper", initial["H-111"])
        assertEquals("pending", initial["H-104"])
        repo.toggleZone("C")
        assertEquals("unclear", statuses()["H-115"])
    }

    @Test fun lostMatchesRestoreCriticalMarkers() {
        val ds = repo.dataset.value
        repo.confirm("N-01", ds.resourceById.getValue("R-01"))
        repo.confirm("N-02", ds.resourceById.getValue("R-03"))
        assertEquals("need", statuses()["H-103"])
        assertEquals("helper", statuses()["H-104"])
        repo.toggleZone("C")
        assertEquals("critical", statuses()["H-103"])
        assertEquals("critical", statuses(LocalDateTime.of(2026, 12, 23, 9, 0))["H-105"])
    }

    @Test fun countsIncludeWaitingAndUnusedOffersAndRespectPlaceOrder() {
        val ds = repo.dataset.value
        val centre = ds.sheetItems("C", ds.householdById["H-111"])
        assertEquals(true, centre.hasFirst)
        assertEquals(3, centre.offers.size)
        assertEquals(0, centre.needs.size)
        assertEquals("N-10", ds.sheetItems("C", ds.householdById["H-113"]).needs.single().needId)
        assertEquals(8, ds.sheetItems("A", null).needs.size)
        val omar = ds.sheetItems("B", ds.householdById["H-108"])
        assertEquals("N-11", omar.needs.single().needId)
        assertEquals("R-05", omar.offers.single().resourceId)
    }

    @Test fun privateMedicalDetailsOnlyForOwnHouseholdOrCoordinator() {
        val need = repo.dataset.value.needById.getValue("N-02")
        assertEquals(true, need.privateFor("H-115"))
        assertEquals(false, need.privateFor(need.householdId))
        assertEquals(false, need.privateFor(null))
    }
}
