package com.mega.blackoutbuddy.domain

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalDateTime

/** "Now" for the whole app. Starts at 2026-12-18 09:30; changed by the time slider and the debug sheet. */
object AppClock {
    val DEFAULT: LocalDateTime = LocalDateTime.of(2026, 12, 18, 9, 30)
    private val _now = MutableStateFlow(DEFAULT)
    val now: StateFlow<LocalDateTime> = _now

    fun set(t: LocalDateTime) { _now.value = t }
    fun reset() { _now.value = DEFAULT }
}
