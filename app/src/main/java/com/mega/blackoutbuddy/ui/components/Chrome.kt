package com.mega.blackoutbuddy.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.mega.blackoutbuddy.ui.Toast
import com.mega.blackoutbuddy.ui.theme.BB
import com.mega.blackoutbuddy.ui.theme.Motion
import com.mega.blackoutbuddy.ui.theme.Radius
import kotlinx.coroutines.delay

/** Floating pill nav. One highlight pill slides between tabs. */
@Composable
fun PillNav(labels: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val itemW = 92.dp
    val x by animateDpAsState(itemW * selected, Motion.default(), label = "navHighlight")
    Box(
        modifier
            .navigationBarsPadding()
            .padding(bottom = 16.dp)
            .clip(CircleShape)
            .background(BB.surfaceHigh.copy(alpha = 0.94f))
            .border(0.5.dp, BB.line, CircleShape)
            .padding(5.dp),
    ) {
        Box(
            Modifier
                .offset(x = x)
                .size(itemW, 40.dp)
                .clip(CircleShape)
                .background(BB.amber.copy(alpha = 0.2f)),
        )
        Row {
            labels.forEachIndexed { i, label ->
                val c by animateColorAsState(if (i == selected) BB.amber else BB.textDim, Motion.default(), label = "navText")
                val interaction = remember { MutableInteractionSource() }
                Box(
                    Modifier
                        .pressScale(interaction)
                        .size(itemW, 40.dp)
                        .clip(CircleShape)
                        .clickable(interaction, indication = null) { onSelect(i) },
                    contentAlignment = Alignment.Center,
                ) { Text(label, color = c, style = MaterialTheme.typography.labelLarge) }
            }
        }
    }
}

/** Small, minimal toast with a tiny status icon. */
@Composable
fun ToastHost(toast: Toast?, onDone: (Toast) -> Unit, modifier: Modifier = Modifier) {
    LaunchedEffect(toast) {
        if (toast != null) {
            delay(2200)
            onDone(toast)
        }
    }
    AnimatedVisibility(
        visible = toast != null,
        enter = fadeIn(Motion.default()) + slideInVertically(Motion.default()) { -it / 2 },
        exit = fadeOut(Motion.default()) + slideOutVertically(Motion.default()) { -it / 2 },
        modifier = modifier.statusBarsPadding().padding(top = 8.dp),
    ) {
        Row(
            Modifier
                .clip(CircleShape)
                .background(BB.surfaceHigh)
                .border(0.5.dp, BB.line, CircleShape)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Canvas(Modifier.size(14.dp)) {
                drawCircle(BB.confirmed, style = Stroke(1.5.dp.toPx()))
                val w = size.width
                drawLine(BB.confirmed, Offset(w * 0.28f, w * 0.52f), Offset(w * 0.45f, w * 0.68f), 1.5.dp.toPx())
                drawLine(BB.confirmed, Offset(w * 0.45f, w * 0.68f), Offset(w * 0.74f, w * 0.36f), 1.5.dp.toPx())
            }
            Spacer(Modifier.width(8.dp))
            Text(toast?.text.orEmpty(), style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun OfflinePill(asOf: String, modifier: Modifier = Modifier) {
    Row(
        modifier
            .clip(CircleShape)
            .background(BB.surfaceHigh)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(BB.textDim))
        Spacer(Modifier.width(6.dp))
        Text("Offline · last synced $asOf", style = MaterialTheme.typography.labelMedium, color = BB.textDim)
    }
}

/** Counter row: number animates up/down when it changes. */
@Composable
fun Counters(items: List<Triple<String, Int, Color>>, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { (label, value, color) ->
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(Radius.card))
                    .background(BB.surface)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                AnimatedContent(
                    targetState = value,
                    transitionSpec = {
                        val up = targetState > initialState
                        (slideInVertically(Motion.default()) { if (up) it else -it } + fadeIn(Motion.default())) togetherWith
                            (slideOutVertically(Motion.default()) { if (up) -it else it } + fadeOut(Motion.default()))
                    },
                    label = "counter",
                ) { Text("$it", style = MaterialTheme.typography.headlineMedium, color = color) }
                Text(label, style = MaterialTheme.typography.labelMedium, color = BB.textDim)
            }
        }
    }
}

/** Empty state: a small drawn illustration you can tap for the next step. */
@Composable
fun EmptyState(title: String, action: String, onAction: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier
            .pressScale(interaction)
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.card))
            .background(BB.surface)
            .clickable(interaction, indication = null, onClick = onAction)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Canvas(Modifier.size(56.dp)) {
            val w = size.width
            // A little house with a lit window.
            val stroke = Stroke(2.dp.toPx())
            val roof = androidx.compose.ui.graphics.Path().apply {
                moveTo(w * 0.15f, w * 0.48f); lineTo(w * 0.5f, w * 0.18f); lineTo(w * 0.85f, w * 0.48f)
            }
            drawPath(roof, BB.textDim, style = stroke)
            drawRect(BB.textDim, Offset(w * 0.24f, w * 0.46f), androidx.compose.ui.geometry.Size(w * 0.52f, w * 0.38f), style = stroke)
            drawRect(BB.amber, Offset(w * 0.42f, w * 0.56f), androidx.compose.ui.geometry.Size(w * 0.16f, w * 0.14f))
        }
        Spacer(Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text(action, style = MaterialTheme.typography.labelLarge, color = BB.amber)
    }
}

@Composable
fun Dot(color: Color, modifier: Modifier = Modifier) {
    Box(modifier.size(8.dp).clip(CircleShape).background(color))
}
