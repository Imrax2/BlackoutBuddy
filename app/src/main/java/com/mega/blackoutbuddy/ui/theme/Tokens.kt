package com.mega.blackoutbuddy.ui.theme

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Colour tokens, exactly as in DESIGN.md. */
object BB {
    val bg = Color(0xFF08090A)
    val surface = Color(0xFF1C1C1E)
    val surfaceHigh = Color(0xFF2C2C2E)
    val line = Color(0xFF545458).copy(alpha = 0.6f)
    val text = Color(0xFFF2EFEA)
    val textDim = Color(0xFFEBEBF5).copy(alpha = 0.6f)
    val amber = Color(0xFFFF9F0A)
    val critical = Color(0xFFFF453A)
    val confirmed = Color(0xFF30D158)
    val lead = Color(0xFF0A84FF)
    val unclear = Color(0xFFFFD60A)
    val powerOff = Color(0xFF2B2D33)
}

/** Spacing 8 / 12 / 16 / 24. */
object Space {
    val xs = 8.dp
    val s = 12.dp
    val m = 16.dp
    val l = 24.dp
}

object Radius {
    val card = 20.dp
}

/**
 * Springs, not tweens. Compose takes a damping *ratio*:
 * ratio = damping / (2 * sqrt(stiffness)), mass 1.
 * Default: stiffness 400, damping 30 -> 0.75. Morph: stiffness 300, damping 28 -> 0.81.
 */
object Motion {
    fun <T> default(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.75f, stiffness = 400f)
    fun <T> morph(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.81f, stiffness = 300f)
    const val PRESS_SCALE = 0.97f
    const val STAGGER_MS = 30
    const val ZONE_FADE_MS = 600
    const val PULSE_MS = 1400
}
