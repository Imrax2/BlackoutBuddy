package com.mega.blackoutbuddy.ai

import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

data class AiLogEntry(
    val at: Long,
    val needId: String,
    val prompt: String,
    val response: String,
    val ms: Long,
    val outcome: String,
)

/** Every AI call: Logcat + an in-memory list for the team log (debug sheet). */
object AiLog {
    private const val TAG = "BlackoutAI"
    private val _entries = MutableStateFlow<List<AiLogEntry>>(emptyList())
    val entries: StateFlow<List<AiLogEntry>> = _entries

    fun add(e: AiLogEntry) {
        Log.d(TAG, "need=${e.needId} outcome=${e.outcome} ms=${e.ms}\nPROMPT: ${e.prompt}\nRESPONSE: ${e.response}")
        _entries.update { (listOf(e) + it).take(100) }
    }
}
