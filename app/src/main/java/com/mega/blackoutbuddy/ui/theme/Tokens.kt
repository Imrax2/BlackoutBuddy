package com.mega.blackoutbuddy.ui.theme

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Colour tokens, exactly as in DESIGN_v2.md. */
object BB {
    /** True black: OLED pixels off. */
    val bg = Color(0xFF000000)
    val surface = Color(0xFF111111)
    val surfaceHigh = Color(0xFF1A1A1A)
    /** Secondary button / pill fill. */
    val surfaceButton = Color(0xFF151515)
    val sheet = Color(0xFF111111)
    val sheetLine = Color(0xFF2A2A2A)
    val line = Color(0xFF333333)
    val text = Color(0xFFEEEEEE)
    /** Passes AA on #000 and #111. */
    val textDim = Color(0xFFB4B4B4)

    val amber = Color(0xFFFF9230)
    val amberGlow = amber.copy(alpha = 0.45f)
    val amberTint = amber.copy(alpha = 0.16f)
    /** Selected NeedTile fill. */
    val amberDeep = Color(0xFF1E1206)

    val critical = Color(0xFFE5484D)
    val criticalText = Color(0xFFFF9592)
    /** 1dp border on life-critical cards. */
    val criticalBorder = Color(0xFF2A1414)
    val confirmed = Color(0xFF30A46C)
    val confirmedText = Color(0xFF3DD68C)
    val lead = Color(0xFF0090FF)
    val leadText = Color(0xFF70B8FF)
    val unclear = Color(0xFFFFE629)
    val unclearText = Color(0xFFF5E147)

    /** No power: a dark window, and a dark zone. */
    val powerOff = Color(0xFF1A1A1A)
    val powerOffZone = Color(0xFF2A2A2A)
}

/** Spacing 8 / 12 / 16 / 24. */
object Space {
    val xs = 8.dp
    val s = 12.dp
    val m = 16.dp
    val l = 24.dp
}

object Radius {
    val card = 22.dp
    val sheet = 28.dp
    val chip = 10.dp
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
