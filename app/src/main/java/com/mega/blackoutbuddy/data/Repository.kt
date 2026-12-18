package com.mega.blackoutbuddy.data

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

    private val _evaConfirmed = MutableStateFlow<Set<String>>(emptySet())
    /** Need ids whose match Eva confirmed by phone (local only). */
    val evaConfirmed: StateFlow<Set<String>> = _evaConfirmed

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
    }

    fun resetZones() {
        _dataset.update { it.copy(zones = base.zones) }
    }

    fun nextNeedId(): String {
        val max = _dataset.value.needs.mapNotNull { it.needId.removePrefix("N-").toIntOrNull() }.maxOrNull() ?: 0
        return "N-%02d".format(max + 1)
    }

    fun addNeed(need: Need) {
        _dataset.update { it.copy(needs = it.needs + need) }
    }

    fun setEvaConfirmed(needId: String, confirmed: Boolean) {
        _evaConfirmed.update { if (confirmed) it + needId else it - needId }
    }
}
