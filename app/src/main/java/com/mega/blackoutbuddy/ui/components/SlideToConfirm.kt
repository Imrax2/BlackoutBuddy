package com.mega.blackoutbuddy.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.mega.blackoutbuddy.ui.theme.BB
import com.mega.blackoutbuddy.ui.theme.Motion
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Slide to confirm: 64dp pill (#1A1A1A, 1dp #333), amber 52dp knob with an arrow.
 * Release past 85% to confirm; otherwise it springs back. Screen readers get a plain button.
 */
@Composable
fun SlideToConfirm(label: String, onConfirm: () -> Unit, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    val x = remember { Animatable(0f) }
    val thumb = 52.dp
    val inset = 6.dp
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(64.dp)
            .clip(CircleShape)
            .background(BB.surfaceHigh)
            .border(1.dp, BB.line, CircleShape)
            .semantics {
                role = Role.Button
                onClick(label) { onConfirm(); true }
            },
    ) {
        val max = with(density) { (maxWidth - thumb - inset * 2).toPx() }.coerceAtLeast(1f)
        val progress = (x.value / max).coerceIn(0f, 1f)

        // Amber trail behind the knob.
        Box(
            Modifier
                .fillMaxHeight()
                .width(with(density) { x.value.toDp() } + thumb + inset * 2)
                .graphicsLayer { alpha = progress }
                .background(BB.amberTint),
        )
        Text(
            label,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = MaterialTheme.typography.titleSmall.fontSize),
            color = BB.text.copy(alpha = 1f - progress * 0.8f),
            maxLines = 1,
            modifier = Modifier.align(Alignment.Center).padding(start = thumb + inset * 2, end = 16.dp),
        )
        Box(
            Modifier
                .padding(inset)
                .offset { IntOffset(x.value.roundToInt(), 0) }
                .size(thumb)
                .glowCircle(BB.amberGlow, 10.dp)
                .clip(CircleShape)
                .background(BB.amber)
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { d -> scope.launch { x.snapTo((x.value + d).coerceIn(0f, max)) } },
                    onDragStopped = {
                        if (x.value / max > 0.85f) {
                            x.animateTo(max, Motion.default())
                            onConfirm()
                        } else {
                            x.animateTo(0f, Motion.default())
                        }
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Color.Black)
        }
    }
}
