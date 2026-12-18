package com.mega.blackoutbuddy.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mega.blackoutbuddy.ui.theme.BB
import com.mega.blackoutbuddy.ui.theme.MonoStyle
import com.mega.blackoutbuddy.ui.theme.Motion
import com.mega.blackoutbuddy.ui.theme.Radius

/** Shared building blocks (DESIGN_v2). Screens compose these instead of one-off layouts. */

/** Surface card: #111, 22dp corners, 16dp padding. */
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

/**
 * Labelled card inside a sheet ("Needs" / "Can help"). [lit] adds the amber inner border
 * and a soft amber glow: the thing that has power or help.
 */
@Composable
fun InfoBlock(
    label: String,
    accent: Color? = null,
    lit: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(Radius.card)
    val borderColor = when {
        lit -> BB.amber.copy(alpha = 0.45f)
        accent != null -> accent.copy(alpha = 0.5f)
        else -> Color.Transparent
    }
    Column(
        modifier
            .fillMaxWidth()
            .then(if (lit) Modifier.glow(BB.amber.copy(alpha = 0.12f), 28.dp, Radius.card) else Modifier)
            .clip(shape)
            .background(BB.surface)
            .border(1.dp, borderColor, shape)
            .padding(16.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = accent ?: BB.textDim)
        Spacer(Modifier.height(4.dp))
        content()
    }
}

/** "Label   value" row. Pass "unknown" for blanks; never fill. */
@Composable
fun FieldRow(label: String, value: String) {
    Row(Modifier.padding(vertical = 3.dp)) {
        // Label column grows with the text size so "Capacity" never breaks mid-word.
        val w = 96.dp * LocalDensity.current.fontScale.coerceIn(1f, 1.8f)
        Text(label, style = MaterialTheme.typography.bodySmall, color = BB.textDim, softWrap = false, modifier = Modifier.width(w).padding(end = 8.dp))
        Text(value, style = MaterialTheme.typography.bodySmall)
    }
}

/** Evidence chip for a cited field: mono 12sp on #1A1A1A, 1dp #333, radius 10. */
@Composable
fun EvidenceChip(text: String) {
    Text(
        text,
        style = MonoStyle.chip,
        modifier = Modifier
            .clip(RoundedCornerShape(Radius.chip))
            .background(BB.surfaceHigh)
            .border(1.dp, BB.line, RoundedCornerShape(Radius.chip))
            .padding(horizontal = 9.dp, vertical = 6.dp),
    )
}

/** Warning: unclear yellow at 8% fill, 35% border, a triangle icon, 15sp text. */
@Composable
fun WarningRow(text: String, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(BB.unclear.copy(alpha = 0.08f))
            .border(1.dp, BB.unclear.copy(alpha = 0.35f), shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        WarningTriangle(BB.unclearText, Modifier.padding(top = 2.dp))
        Spacer(Modifier.width(10.dp))
        Text(text.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.bodySmall, color = BB.unclearText)
    }
}

@Composable
fun WarningTriangle(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(18.dp)) {
        val w = size.width
        val s = Stroke(2.dp.toPx(), cap = StrokeCap.Round)
        val p = Path().apply { moveTo(w * 0.5f, w * 0.12f); lineTo(w * 0.92f, w * 0.88f); lineTo(w * 0.08f, w * 0.88f); close() }
        drawPath(p, color, style = s)
        drawLine(color, Offset(w * 0.5f, w * 0.42f), Offset(w * 0.5f, w * 0.62f), s.width, StrokeCap.Round)
        drawLine(color, Offset(w * 0.5f, w * 0.75f), Offset(w * 0.5f, w * 0.76f), s.width, StrokeCap.Round)
    }
}

/** Stat tile: mono 30sp number, 13sp dim label. Amber number only for "need Eva". */
@Composable
fun StatTile(
    value: Int,
    label: String,
    modifier: Modifier = Modifier,
    color: Color = BB.text,
    background: Color = BB.surface,
    numberSize: Int = 30,
) {
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(background)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        AnimatedContent(
            targetState = value,
            transitionSpec = {
                val up = targetState > initialState
                (slideInVertically(Motion.default()) { if (up) it else -it } + fadeIn(Motion.default())) togetherWith
                    (slideOutVertically(Motion.default()) { if (up) -it else it } + fadeOut(Motion.default()))
            },
            label = "stat",
        ) { Text("$it", style = MonoStyle.of(numberSize, androidx.compose.ui.text.font.FontWeight.Bold, color)) }
        Text(label, style = MaterialTheme.typography.labelMedium, color = BB.textDim)
    }
}

/** Selectable pill chip. Amber when selected. */
@Composable
fun SelectChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val bg by animateColorAsState(if (selected) BB.amberTint else BB.surface, Motion.default(), label = "chipBg")
    val fg by animateColorAsState(if (selected) BB.amber else BB.text, Motion.default(), label = "chipFg")
    Text(
        label,
        style = MaterialTheme.typography.labelLarge,
        color = fg,
        modifier = Modifier
            .pressScale(interaction)
            .defaultMinSize(minHeight = 48.dp)
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, if (selected) BB.amber.copy(alpha = 0.6f) else BB.line, CircleShape)
            .clickable(interaction, indication = null, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
    )
}

/** Small amber text button ("Undo", "Copy text", "Now"). 48dp tall touch target. */
@Composable
fun TextAction(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Text(
        label,
        style = MaterialTheme.typography.labelLarge,
        color = BB.amber,
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
    )
}

/** The one amber action on a screen. Full width, 56dp (pass 60 for "Send to Eva"). */
@Composable
fun PrimaryButton(
    label: String,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    height: Dp = 56.dp,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val bg by animateColorAsState(if (enabled) BB.amber else BB.surfaceHigh, Motion.default(), label = "primaryBg")
    Text(
        label,
        style = MaterialTheme.typography.labelLarge.copy(fontSize = MaterialTheme.typography.titleSmall.fontSize),
        color = if (enabled) Color.Black else BB.textDim,
        textAlign = TextAlign.Center,
        modifier = modifier
            .pressScale(interaction)
            .fillMaxWidth()
            .defaultMinSize(minHeight = height)
            .then(if (enabled) Modifier.glow(BB.amber.copy(alpha = 0.18f), 18.dp, height / 2) else Modifier)
            .clip(CircleShape)
            .background(bg)
            .clickable(interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = (height - 22.dp) / 2),
    )
}

/** Secondary button: #151515, 1dp #333, 56dp. Never amber, so it can sit next to the primary. */
@Composable
fun SecondaryButton(label: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Text(
        label,
        style = MaterialTheme.typography.labelLarge,
        color = if (enabled) BB.text else BB.textDim,
        textAlign = TextAlign.Center,
        modifier = modifier
            .pressScale(interaction)
            .defaultMinSize(minHeight = 56.dp)
            .clip(CircleShape)
            .background(BB.surfaceButton)
            .border(1.dp, BB.line, CircleShape)
            .clickable(interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 17.dp),
    )
}

/** Old name for the full-width secondary button. */
@Composable
fun OutlineButton(label: String, onClick: () -> Unit) = SecondaryButton(label, Modifier.fillMaxWidth(), onClick = onClick)

/** Round 44dp icon-ish button ("Aa", back, recenter). Content is drawn by the caller. */
@Composable
fun RoundButton(
    contentDescription: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    androidx.compose.foundation.layout.Box(
        modifier
            .pressScale(interaction)
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(CircleShape)
            .background(BB.surfaceButton)
            .border(1.dp, BB.line, CircleShape)
            .clickable(interaction, indication = null, onClick = onClick)
            .semantics { role = Role.Button; this.contentDescription = contentDescription }
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** "Aa" toggle: bumps the app's own text size to 1.15x and back. Saved between launches. */
@Composable
fun TextSizeButton(modifier: Modifier = Modifier) {
    val scale = com.mega.blackoutbuddy.ui.theme.LocalTextScale.current
    val interaction = remember { MutableInteractionSource() }
    val bg by animateColorAsState(if (scale.isLarge) BB.amberTint else BB.surfaceButton, Motion.default(), label = "aaBg")
    Text(
        "Aa",
        style = MaterialTheme.typography.bodySmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold),
        color = if (scale.isLarge) BB.amber else BB.text,
        textAlign = TextAlign.Center,
        modifier = modifier
            .pressScale(interaction)
            .defaultMinSize(minWidth = 56.dp, minHeight = 48.dp)
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, if (scale.isLarge) BB.amber.copy(alpha = 0.6f) else BB.line, CircleShape)
            .clickable(interaction, indication = null, role = Role.Switch, onClickLabel = if (scale.isLarge) "Normal text size" else "Larger text") { scale.toggle() }
            .semantics { contentDescription = if (scale.isLarge) "Larger text, on" else "Larger text, off" }
            .padding(horizontal = 16.dp, vertical = 13.dp),
    )
}
