package com.mega.blackoutbuddy.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mega.blackoutbuddy.ui.theme.BB

/**
 * Soft light around something that has power or help. Drawn as stacked, fading rounded
 * rects behind the content, so it works on every API level (no blur filter needed).
 * [strength] 0..1 lets callers animate the glow in and out.
 */
fun Modifier.glow(
    color: Color = BB.amberGlow,
    radius: Dp = 24.dp,
    corner: Dp = 22.dp,
    strength: Float = 1f,
): Modifier = if (strength <= 0f) this else drawBehind {
    val steps = 8
    val r = radius.toPx()
    val c = corner.toPx()
    for (i in steps downTo 1) {
        val t = i / steps.toFloat()
        val spread = r * t
        // Outer rings fade out: gives a blur-like falloff.
        val a = color.alpha * strength * (1f - t) * (1f - t) * 0.55f
        drawRoundRect(
            color = color.copy(alpha = a),
            topLeft = Offset(-spread, -spread),
            size = Size(size.width + spread * 2, size.height + spread * 2),
            cornerRadius = CornerRadius(c + spread),
        )
    }
}

/** Round glow, for dots, knobs and pins. */
fun Modifier.glowCircle(color: Color = BB.amberGlow, radius: Dp = 18.dp, strength: Float = 1f): Modifier =
    if (strength <= 0f) this else drawBehind {
        val steps = 8
        val base = size.minDimension / 2f
        for (i in steps downTo 1) {
            val t = i / steps.toFloat()
            val a = color.alpha * strength * (1f - t) * (1f - t) * 0.6f
            drawCircle(color.copy(alpha = a), radius = base + radius.toPx() * t)
        }
    }
