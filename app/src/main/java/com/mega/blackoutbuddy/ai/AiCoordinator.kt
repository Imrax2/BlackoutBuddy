package com.mega.blackoutbuddy.ai

import com.mega.blackoutbuddy.data.Dataset
import com.mega.blackoutbuddy.data.Match
import com.mega.blackoutbuddy.data.Times
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDateTime

/**
 * Asks the AI to explain matches, one call at a time, in the background. Never blocks the UI.
 * Results are cached in memory by the exact input, so a zone toggled back reuses the old answer.
 */
class AiCoordinator(private val client: AnthropicClient, scope: CoroutineScope) {

    private val cache = mutableMapOf<String, AiView>()          // payload -> result
    private val keyByNeed = mutableMapOf<String, String>()      // needId -> current payload
    private val _views = MutableStateFlow<Map<String, AiView>>(emptyMap())
    val views: StateFlow<Map<String, AiView>> = _views

    private data class Job(val needId: String, val payload: String, val ds: Dataset, val match: Match)
    private val queue = Channel<Job>(Channel.UNLIMITED)
    private val queued = mutableSetOf<String>()

    init {
        scope.launch {
            for (job in queue) {
                val stale = synchronized(cache) {
                    queued.remove(job.payload)
                    keyByNeed[job.needId] != job.payload
                }
                if (stale) { publish(); continue }
                val result = run(job)
                synchronized(cache) { cache[job.payload] = result }
                publish()
            }
        }
    }

    /** Call after every recompute. */
    fun update(matches: List<Match>, ds: Dataset, now: LocalDateTime, online: Boolean) {
        val nowText = Times.format(now)
        synchronized(cache) {
            keyByNeed.clear()
            for (m in matches) {
                val need = ds.needById[m.needId] ?: continue
                val payload = AiPrompt.payload(need, m, ds, nowText)
                keyByNeed[m.needId] = payload
                if (payload in cache || payload in queued) continue
                when {
                    !client.hasKey -> cache[payload] = AiView.Fallback("AI off: no API key")
                    !online -> Unit // shown as "AI offline"; retried when back online
                    else -> { queued += payload; queue.trySend(Job(m.needId, payload, ds, m)) }
                }
            }
        }
        publish(online)
    }

    private var lastOnline = true
    private fun publish(online: Boolean = lastOnline) {
        lastOnline = online
        val map = synchronized(cache) {
            keyByNeed.mapValues { (_, p) -> cache[p] ?: if (p in queued) AiView.Pending else AiView.Fallback("AI offline") }
        }
        _views.value = map
    }

    private suspend fun run(job: Job): AiView {
        val need = job.ds.needById[job.needId] ?: return AiView.Fallback("AI offline")
        val started = System.currentTimeMillis()
        val res = client.complete(AiPrompt.SYSTEM, job.payload, AiPrompt.SCHEMA)
        val ms = System.currentTimeMillis() - started
        return when (res) {
            is AnthropicClient.Result.Failed -> {
                AiLog.add(AiLogEntry(started, job.needId, job.payload, res.raw.ifBlank { res.why }, ms, "error: ${res.why}"))
                AiView.Fallback("AI offline")
            }
            is AnthropicClient.Result.Text -> when (val c = AiPrompt.validate(res.text, need, job.match, job.ds, job.payload)) {
                is AiPrompt.Check.Valid -> {
                    AiLog.add(AiLogEntry(started, job.needId, job.payload, res.text, ms, "ok"))
                    c.view
                }
                is AiPrompt.Check.Invalid -> {
                    AiLog.add(AiLogEntry(started, job.needId, job.payload, res.text, ms, "rejected: ${c.why}"))
                    AiView.Fallback("AI answer failed checks")
                }
            }
        }
    }
}
