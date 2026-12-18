package com.mega.blackoutbuddy.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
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

/** Plain slide-to-confirm. Release past 85% to confirm; otherwise it springs back. */
@Composable
fun SlideToConfirm(label: String, onConfirm: () -> Unit, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    val x = remember { Animatable(0f) }
    val thumb = 48.dp
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(CircleShape)
            .background(BB.surface)
            .semantics {
                role = Role.Button
                onClick(label) { onConfirm(); true }
            },
    ) {
        val max = with(density) { (maxWidth - thumb - 8.dp).toPx() }.coerceAtLeast(1f)
        val progress = (x.value / max).coerceIn(0f, 1f)

        Box(
            Modifier
                .fillMaxWidth()
                .height(56.dp)
                .graphicsLayer { alpha = progress }
                .background(BB.amber.copy(alpha = 0.18f)),
        )
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = BB.text.copy(alpha = 1f - progress * 0.8f),
            modifier = Modifier.align(Alignment.Center),
        )
        Box(
            Modifier
                .padding(4.dp)
                .offset { IntOffset(x.value.roundToInt(), 0) }
                .size(thumb)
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
