package com.mega.blackoutbuddy.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mega.blackoutbuddy.ui.theme.BB
import com.mega.blackoutbuddy.ui.theme.Motion
import com.mega.blackoutbuddy.ui.theme.Radius

/** Shared building blocks. Screens compose these instead of one-off layouts. */

/** Surface card with the standard 20dp corners and 16dp padding. */
@Composable
fun SurfaceCard(
    modifier: Modifier = Modifier,
    color: Color = BB.surface,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier
            .then(if (onClick != null) Modifier.pressScale(interaction) else Modifier)
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.card))
            .background(color)
            .then(if (onClick != null) Modifier.clickable(interaction, indication = null, onClick = onClick) else Modifier)
            .padding(16.dp),
        content = content,
    )
}

/** Labelled block inside a sheet (need / offer). Optional accent border. */
@Composable
fun InfoBlock(label: String, accent: Color? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(BB.surface)
            .then(if (accent != null) Modifier.border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(16.dp)) else Modifier)
            .padding(14.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = accent ?: BB.textDim)
        Spacer(Modifier.height(4.dp))
        content()
    }
}

/** "Label   value" row. Pass "unknown" for blanks; never fill. */
@Composable
fun FieldRow(label: String, value: String) {
    Row(Modifier.padding(vertical = 2.dp)) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = BB.textDim, modifier = Modifier.width(84.dp))
        Text(value, style = MaterialTheme.typography.bodySmall)
    }
}

/** Evidence chip for a cited field, e.g. "R-03.capacity = 1 device, up to 500 W". */
@Composable
fun EvidenceChip(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = BB.text,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(BB.surface)
            .border(0.5.dp, BB.line, RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp),
    )
}

/** Yellow warning line (unclear, duplicate, may not fit). */
@Composable
fun WarningRow(text: String) {
    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        Dot(BB.unclear, Modifier)
        Spacer(Modifier.width(8.dp))
        Text(text.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.bodySmall, color = BB.unclear)
    }
}

/** Selectable pill chip (need types). Amber when selected. */
@Composable
fun SelectChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val bg by animateColorAsState(if (selected) BB.amber.copy(alpha = 0.2f) else BB.surface, Motion.default(), label = "chipBg")
    val fg by animateColorAsState(if (selected) BB.amber else BB.text, Motion.default(), label = "chipFg")
    Text(
        label,
        style = MaterialTheme.typography.labelLarge,
        color = fg,
        modifier = Modifier
            .pressScale(interaction)
            .clip(CircleShape)
            .background(bg)
            .border(0.5.dp, if (selected) BB.amber.copy(alpha = 0.6f) else BB.line, CircleShape)
            .clickable(interaction, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
    )
}

/** Small amber text button ("Undo", "Copy text", "Now"). */
@Composable
fun TextAction(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Text(
        label,
        style = MaterialTheme.typography.labelLarge,
        color = BB.amber,
        modifier = modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    )
}

/** Full-width amber button. Greyed out when disabled. */
@Composable
fun PrimaryButton(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val bg by animateColorAsState(if (enabled) BB.amber else BB.surfaceHigh, Motion.default(), label = "primaryBg")
    Text(
        label,
        style = MaterialTheme.typography.labelLarge,
        color = if (enabled) Color.Black else BB.textDim,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .pressScale(interaction)
            .fillMaxWidth()
            .clip(CircleShape)
            .background(bg)
            .clickable(interaction, indication = null, enabled = enabled, onClick = onClick)
            .padding(vertical = 16.dp),
    )
}

/** Full-width outlined amber button ("Draft SMS"). */
@Composable
fun OutlineButton(label: String, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Text(
        label,
        style = MaterialTheme.typography.labelLarge,
        color = BB.amber,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .pressScale(interaction)
            .fillMaxWidth()
            .clip(CircleShape)
            .border(1.dp, BB.amber.copy(alpha = 0.5f), CircleShape)
            .clickable(interaction, indication = null, onClick = onClick)
            .padding(vertical = 14.dp),
    )
}
