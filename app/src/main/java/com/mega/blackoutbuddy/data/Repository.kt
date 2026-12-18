package com.mega.blackoutbuddy.data

import com.mega.blackoutbuddy.domain.AppClock
import com.mega.blackoutbuddy.domain.MatchEngine
import java.time.LocalDateTime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/**
 * In-memory source of truth, seeded from the CSVs in assets. Works fully offline.
 * Local changes (zone what-ifs, posted needs, Eva's confirmations) live here.
 */
class Repository(private val base: Dataset) {

    val baseZones = base.zones

    private val _dataset = MutableStateFlow(base)
    val dataset: StateFlow<Dataset> = _dataset

    data class Approval(val needId: String, val resourceId: String, val until: String)
    private val _approvals = MutableStateFlow<Set<Approval>>(emptySet())
    val approvals: StateFlow<Set<Approval>> = _approvals

    /** Prune even if power flips back before the next UI frame. */
    fun reconcile(now: LocalDateTime = AppClock.now.value) {
        if (_approvals.value.isEmpty()) return
        val ds = _dataset.value
        val valid = validPairings(ds, MatchEngine.run(ds, now).matches, now)
        _approvals.update { it.intersect(valid) }
    }

    fun validPairings(ds: Dataset, matches: List<Match>, now: LocalDateTime): Set<Approval> =
        matches.mapNotNullTo(mutableSetOf()) { m ->
            val r = ds.resourceById[m.resourceId] ?: return@mapNotNullTo null
            if (Times.parse(r.availableUntil)?.let { !now.isBefore(it) } == true) return@mapNotNullTo null
            Approval(m.needId, r.resourceId, r.availableUntil)
        }

    /** Demo "what if": flip a zone's power. Times we don't know stay blank. */
    fun toggleZone(zone: String) {
        _dataset.update { ds ->
            ds.copy(zones = ds.zones.map { z ->
                if (z.zone != zone) return@map z
                val original = base.zoneById[zone]
                val newPower = if (z.hasPower) "off" else "on"
                if (original != null && original.power.equals(newPower, ignoreCase = true)) original
                else z.copy(power = newPower, offSince = "", expectedBack = "")
            })
        }
        reconcile()
    }

    fun resetZones() {
        _dataset.update { it.copy(zones = base.zones) }
        reconcile()
    }

    fun nextNeedId(): String {
        val max = _dataset.value.needs.mapNotNull { it.needId.removePrefix("N-").toIntOrNull() }.maxOrNull() ?: 0
        return "N-%02d".format(max + 1)
    }

    fun addNeed(need: Need) {
        _dataset.update { it.copy(needs = it.needs + need) }
        reconcile()
    }

    fun confirm(needId: String, reviewed: Resource): Boolean {
        val ds = _dataset.value
        val now = AppClock.now.value
        val approval = Approval(needId, reviewed.resourceId, reviewed.availableUntil)
        if (approval !in validPairings(ds, MatchEngine.run(ds, now).matches, now)) return false
        _approvals.update { it + approval }
        return true
    }

    fun undoConfirm(needId: String) {
        _approvals.update { entries -> entries.filterNotTo(mutableSetOf()) { it.needId == needId } }
    }
}
