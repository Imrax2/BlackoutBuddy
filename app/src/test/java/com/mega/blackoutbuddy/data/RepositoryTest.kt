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
}
