package com.mega.blackoutbuddy.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.mega.blackoutbuddy.ui.theme.LocalReducedMotion
import com.mega.blackoutbuddy.ui.theme.Motion
import kotlinx.coroutines.delay

/** Press state: scale to 0.97 with a quick spring. */
@Composable
fun Modifier.pressScale(interaction: MutableInteractionSource): Modifier {
    val pressed by interaction.collectIsPressedAsState()
    val reduced = LocalReducedMotion.current
    val s by animateFloatAsState(
        targetValue = if (pressed && !reduced) Motion.PRESS_SCALE else 1f,
        animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.8f, stiffness = 900f),
        label = "press",
    )
    return this.graphicsLayer { scaleX = s; scaleY = s }
}

/** List entrance: fade + slide 8dp in, staggered 30 ms per index. Plays once per item. */
@Composable
fun Modifier.staggerIn(index: Int): Modifier {
    val reduced = LocalReducedMotion.current
    var shown by rememberSaveable { mutableStateOf(false) }
    val p = remember { Animatable(if (shown || reduced) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!shown) {
            delay(Motion.STAGGER_MS.toLong() * index.coerceAtMost(10))
            p.animateTo(1f, Motion.default())
            shown = true
        }
    }
    return this.graphicsLayer {
        alpha = p.value.coerceIn(0f, 1f)
        translationY = (1f - p.value) * 8.dp.toPx()
    }
}
