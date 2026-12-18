package com.mega.blackoutbuddy.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mega.blackoutbuddy.AppGraph
import com.mega.blackoutbuddy.ai.AiCoordinator
import com.mega.blackoutbuddy.ai.AiView
import com.mega.blackoutbuddy.ai.IntakeReview
import com.mega.blackoutbuddy.ai.NeedIntake
import com.mega.blackoutbuddy.data.Dataset
import com.mega.blackoutbuddy.data.Household
import com.mega.blackoutbuddy.data.Match
import com.mega.blackoutbuddy.data.Need
import com.mega.blackoutbuddy.data.Repository
import com.mega.blackoutbuddy.data.Resource
import com.mega.blackoutbuddy.data.Times
import com.mega.blackoutbuddy.data.Trust
import com.mega.blackoutbuddy.data.Zone
import com.mega.blackoutbuddy.domain.AppClock
import com.mega.blackoutbuddy.domain.Counts
import com.mega.blackoutbuddy.domain.MatchEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDateTime

data class CardUi(
    val match: Match,
    val need: Need,
    val household: Household?,
    val resource: Resource?,
    val owner: Household?,
    val evaConfirmed: Boolean,
    val since: String,
    /** True right after a recompute changed this card's resource or trust. */
    val changed: Boolean,
    /** True when this need had a resource before the last change and now has none. */
    val lost: Boolean,
    /** Zone of the household that needs help (read-only, for display). */
    val needZone: Zone? = null,
    /** Zone of the household that offers help (read-only, for display). */
    val ownerZone: Zone? = null,
) {
    val lifeCritical: Boolean get() = need.lifeCritical

    /** Same test as MatchEngine.counts().needEva: this match still needs Eva. Read-only. */
    val needsEva: Boolean
        get() = !evaConfirmed &&
            match.trust in setOf(Trust.EVA_MUST_CONFIRM, Trust.UNCLEAR, Trust.NO_MATCH, Trust.LEAD)
}

data class UiState(
    val ds: Dataset,
    val now: LocalDateTime,
    val cards: List<CardUi>,
    val waiting: List<Pair<Need, Household?>>,
    val counts: Counts,
    val statusLines: List<String>,
    val anyDark: Boolean,
    val online: Boolean,
    val dataAsOf: String,
    val ai: Map<String, AiView> = emptyMap(),
)

class MainViewModel : ViewModel() {

    private val repo = AppGraph.repository
    private val network = AppGraph.network

    private val _selected = MutableStateFlow<String?>(null)
    val selectedNeedId: StateFlow<String?> = _selected

    private val _toast = MutableStateFlow<Toast?>(null)
    val toast: StateFlow<Toast?> = _toast

    private val aiCoordinator = AiCoordinator(AppGraph.ai, viewModelScope)

    private var previous: Map<String, Pair<String?, Trust>> = emptyMap()
    private var baseline: Map<String, Pair<String?, Trust>> = emptyMap()
    private var lastInput: Pair<Dataset, LocalDateTime>? = null
    private val dataAsOf = Times.hhmm(AppClock.now.value)

    val state: StateFlow<UiState> = combine(
        repo.dataset, AppClock.now, repo.approvals, network.online, aiCoordinator.views,
    ) { ds, now, eva, online, ai -> build(ds, now, eva, online).copy(ai = ai) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, build(repo.dataset.value, AppClock.now.value, emptySet(), true))

    private fun build(ds: Dataset, now: LocalDateTime, approvals: Set<Repository.Approval>, online: Boolean): UiState {
        val board = MatchEngine.run(ds, now)
        val eva = approvals.intersect(repo.validPairings(ds, board.matches, now)).mapTo(mutableSetOf()) { it.needId }
        aiCoordinator.update(board.matches, ds, now, online)
        val current = board.matches.associate { it.needId to (it.resourceId to it.trust) }
        // Only a change in data or time moves the "before" snapshot (AI/eva/online updates don't).
        if (lastInput != (ds to now)) {
            baseline = previous
            previous = current
            lastInput = ds to now
        }
        val prev = baseline

        val cards = board.matches.map { m ->
            val need = ds.needById.getValue(m.needId)
            val res = m.resourceId?.let { ds.resourceById[it] }
            val before = prev[m.needId]
            CardUi(
                match = m,
                need = need,
                household = ds.householdOf(need),
                resource = res,
                owner = res?.let { ds.householdOf(it) },
                evaConfirmed = m.needId in eva,
                // A need registered "if power goes out" counts from when the street went dark.
                since = ds.householdOf(need)?.let { ds.zoneById[it.zone] }
                    ?.takeIf { need.activeWhen.trim().equals("if power goes out", true) && it.offSince.isNotBlank() }
                    ?.let { Times.since(it.offSince, now) }
                    ?: Times.since(need.reportedAt, now),
                changed = before != null && before != (m.resourceId to m.trust),
                lost = before?.first != null && m.resourceId == null,
                needZone = ds.householdOf(need)?.let { ds.zoneById[it.zone] },
                ownerZone = res?.let { ds.householdOf(it) }?.let { ds.zoneById[it.zone] },
            )
        }
        val dark = ds.zones.filter { !it.hasPower }
        val lines = if (dark.isEmpty()) listOf("Every street has power") else dark.map { z ->
            val since = if (z.offSince.isBlank()) "unknown" else Times.short(z.offSince, now)
            "${z.streets} dark since $since · back ${com.mega.blackoutbuddy.ui.components.backText(z)}"
        }
        return UiState(
            ds = ds,
            now = now,
            cards = cards,
            waiting = board.waiting.map { it to ds.householdOf(it) },
            counts = MatchEngine.counts(board.matches, eva),
            statusLines = lines,
            anyDark = dark.isNotEmpty(),
            online = online,
            dataAsOf = dataAsOf,
        )
    }

    // ----- actions -----

    fun select(needId: String?) { _selected.value = needId }

    fun toggleZone(zone: String) {
        val now = AppClock.now.value
        val before = MatchEngine.run(repo.dataset.value, now).matches.associate { it.needId to (it.resourceId to it.trust) }
        repo.toggleZone(zone)
        val ds = repo.dataset.value
        val after = MatchEngine.run(ds, now).matches
        val changed = after.count { m -> before[m.needId] != (m.resourceId to m.trust) } +
            before.keys.count { id -> after.none { it.needId == id } }
        val z = ds.zoneById[zone]
        val what = if (z?.hasPower == true) "${z.streets} has power" else "${z?.streets ?: zone} is dark"
        showToast(if (changed == 0) "$what · no matches changed" else "$what · $changed ${if (changed == 1) "match" else "matches"} changed")
    }

    fun resetZones() = repo.resetZones()

    fun setClock(t: LocalDateTime) {
        repo.reconcile(t)
        AppClock.set(t)
    }
    fun resetClock() = setClock(AppClock.DEFAULT)

    fun confirmByEva(card: CardUi) {
        val confirmed = card.resource?.let { repo.confirm(card.need.needId, it) } == true
        showToast(if (confirmed) "Match confirmed" else "Match changed. Review it again.")
    }

    fun undoConfirm(needId: String) = repo.undoConfirm(needId)

    val intakeConfigured get() = AppGraph.ai.hasKey

    suspend fun understand(text: String): IntakeReview? {
        if (!network.online.value || !intakeConfigured || text.isBlank()) return null
        return NeedIntake.request(text, AppGraph.ai::complete)
    }

    /** Resident posts a need: it's active now and matching runs immediately. Returns the new need id. */
    fun postNeed(householdId: String, type: String, details: String, lifeCritical: Boolean): String {
        val id = repo.nextNeedId()
        repo.addNeed(
            Need(
                needId = id,
                householdId = householdId,
                needType = type,
                lifeCritical = lifeCritical,
                details = details.trim(),
                activeWhen = "now",
                reportedAt = Times.format(AppClock.now.value),
            ),
        )
        return id
    }

    fun showToast(text: String) { _toast.value = Toast(text, System.nanoTime()) }
    fun clearToast(t: Toast) { if (_toast.value == t) _toast.value = null }
}

data class Toast(val text: String, val id: Long)
