package com.mega.blackoutbuddy.data

import com.mega.blackoutbuddy.TestData
import com.mega.blackoutbuddy.domain.AppClock
import com.mega.blackoutbuddy.domain.MatchEngine
import org.junit.Assert.*
import org.junit.Test

class RepositoryTest {
    private val ds = TestData.load()
    private val repo = Repository(ds)
    private val fridge = ds.resourceById.getValue("R-01")
    private val generator = ds.resourceById.getValue("R-03")

    @Test fun gridLossClearsOnlyAffectedApprovalAndDoesNotResurrectIt() {
        assertTrue(repo.confirm("N-01", fridge))
        assertTrue(repo.confirm("N-02", generator))
        repo.toggleZone("C")
        assertEquals(listOf("N-02"), repo.approvals.value.map { it.needId })
        assertFalse(repo.confirm("N-01", fridge))
        repo.toggleZone("C")
        assertEquals(listOf("N-02"), repo.approvals.value.map { it.needId })
        repo.undoConfirm("N-02")
        assertTrue(repo.approvals.value.isEmpty())
    }

    @Test fun lostFridgeReturnsToTheQueue() {
        assertTrue(repo.confirm("N-01", fridge))
        repo.toggleZone("C")
        val board = MatchEngine.run(repo.dataset.value, AppClock.DEFAULT)
        assertTrue(repo.approvals.value.isEmpty())
        assertEquals(11, board.counts.needEva)
    }

    @Test fun generatorCutoffIsExclusive() {
        val end = Times.parse(generator.availableUntil)!!
        assertTrue(repo.confirm("N-02", generator))
        repo.reconcile(end.minusMinutes(1))
        assertEquals(1, repo.approvals.value.size)
        repo.reconcile(end)
        assertTrue(repo.approvals.value.isEmpty())
        assertEquals(6, MatchEngine.run(ds, end).counts.needEva)
        repo.reconcile(AppClock.DEFAULT)
        assertTrue(repo.approvals.value.isEmpty())
    }

    @Test fun cannotApproveAStalePairOrAvailabilityPeriod() {
        assertFalse(repo.confirm("N-01", generator))
        assertFalse(repo.confirm("N-02", generator.copy(availableUntil = "2026-12-24 12:00")))
        assertTrue(repo.approvals.value.isEmpty())
    }

    @Test fun countsIncludeOnlyConfirmedCoverage() {
        val ordinary = MatchEngine.run(ds, AppClock.DEFAULT)
        assertEquals(5, ordinary.counts.matched)
        assertEquals(6, MatchEngine.counts(ordinary.matches, setOf("N-01")).matched)
        repo.toggleZone("C")
        val outage = MatchEngine.run(repo.dataset.value, AppClock.DEFAULT)
        assertEquals(1, outage.counts.matched)
        assertEquals(11, outage.counts.needEva)
        for (id in listOf("N-03", "N-10", "N-11")) {
            val charger = outage.matches.single { it.needId == id }
            assertEquals(Trust.UNCLEAR, charger.trust)
            assertFalse(MatchEngine.covered(charger, false))
        }
        assertEquals(11, MatchEngine.counts(outage.matches, setOf("N-01")).needEva)
    }

    @Test fun activationUsesOutageTimeAndNeverRegistrationDate() {
        val now = AppClock.DEFAULT
        fun age(id: String, dataset: Dataset = repo.dataset.value, at: java.time.LocalDateTime = now) =
            MatchEngine.age(ds.needById.getValue(id), dataset, at)
        assertEquals("10m", age("N-09"))
        assertEquals("unknown", age("N-10"))
        repo.toggleZone("C", now)
        assertEquals("0m", age("N-10"))
        assertEquals("15m", age("N-10", at = now.plusMinutes(15)))
        repo.toggleZone("C", now.plusMinutes(16))
        repo.toggleZone("C", now.plusMinutes(20))
        assertEquals("0m", age("N-10", at = now.plusMinutes(20)))
        repo.resetZones()
        assertEquals(ds.zones, repo.dataset.value.zones)
    }
}
