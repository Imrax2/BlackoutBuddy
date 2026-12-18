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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import com.mega.blackoutbuddy.ui.Toast
import com.mega.blackoutbuddy.ui.theme.BB
import com.mega.blackoutbuddy.ui.theme.LocalReducedMotion
import com.mega.blackoutbuddy.ui.theme.MonoStyle
import com.mega.blackoutbuddy.ui.theme.Motion
import com.mega.blackoutbuddy.ui.theme.Radius
import kotlinx.coroutines.delay

/**
 * Floating pill nav, centred 22dp above the bottom. rgba(30,30,30,.92) with a 1dp #333 line.
 * One solid amber pill slides between tabs on the default spring.
 */
@Composable
fun PillNav(labels: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val itemW = 88.dp
    val itemH = 48.dp
    val reduced = LocalReducedMotion.current
    val x by animateDpAsState(
        itemW * selected,
        if (reduced) androidx.compose.animation.core.snap() else Motion.default(),
        label = "navHighlight",
    )
    Box(
        modifier
            .navigationBarsPadding()
            .padding(bottom = 22.dp)
            .clip(CircleShape)
            .background(Color(0xEB1E1E1E))
            .border(1.dp, BB.line, CircleShape)
            .padding(6.dp),
    ) {
        Box(
            Modifier
                .offset(x = x)
                .size(itemW, itemH)
                .clip(CircleShape)
                .background(BB.amber),
        )
        Row(Modifier.selectableGroup()) {
            labels.forEachIndexed { i, label ->
                val c by animateColorAsState(if (i == selected) Color.Black else BB.text, Motion.default(), label = "navText")
                val interaction = remember { MutableInteractionSource() }
                Box(
                    Modifier
                        .pressScale(interaction)
                        .size(itemW, itemH)
                        .clip(CircleShape)
                        .selectable(i == selected, interaction, indication = null, role = Role.Tab) { onSelect(i) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label,
                        color = c,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = if (i == selected) FontWeight.Bold else FontWeight.SemiBold,
                        ),
                        maxLines = 1,
                    )
                }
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

/** "Offline · synced 09:28", mono 12sp, 1dp #3A3A3A. */
@Composable
fun OfflinePill(asOf: String, modifier: Modifier = Modifier) {
    Row(
        modifier
            .clip(CircleShape)
            .border(1.dp, Color(0xFF3A3A3A), CircleShape)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(BB.textDim))
        Spacer(Modifier.width(8.dp))
        Text("Offline · synced $asOf", style = MonoStyle.of(12, color = BB.textDim))
    }
}

/** Counter row of StatTiles. Each number animates when it changes. */
@Composable
fun Counters(items: List<Triple<String, Int, Color>>, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { (label, value, color) -> StatTile(value, label, Modifier.weight(1f), color) }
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
