package com.mega.blackoutbuddy.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mega.blackoutbuddy.ui.UiState
import com.mega.blackoutbuddy.ui.theme.BB
import com.mega.blackoutbuddy.ui.theme.LocalReducedMotion
import com.mega.blackoutbuddy.ui.theme.Motion

/** One street: its name and one bar per household (cap 8). */
data class StreetRow(val zone: String, val streets: String, val hasPower: Boolean, val bars: List<Bar>, val extra: Int)

/** A household bar. [critical] = it has a life-critical need Eva hasn't confirmed. */
data class Bar(val householdId: String, val critical: Boolean)

/** Street rows from zones + households, in zone order. */
fun streetRows(state: UiState, cap: Int = 8): List<StreetRow> {
    val criticalHouses = state.cards.filter { it.lifeCritical && !it.evaConfirmed }.map { it.need.householdId }.toSet()
    return state.ds.zones.map { z ->
        val homes = state.ds.households.filter { it.zone == z.zone }
        StreetRow(
            zone = z.zone,
            streets = z.streets,
            hasPower = z.hasPower,
            bars = homes.take(cap).map { Bar(it.householdId, it.householdId in criticalHouses) },
            extra = (homes.size - cap).coerceAtLeast(0),
        )
    }
}

/**
 * Board B power strip: 10dp rounded bars filling the width. On = amber with glow, off = #1A1A1A,
 * life-critical = red, pulsing until Eva confirms. When a street's power changes the bars
 * light up left to right, 30 ms apart, each fading in under 600 ms.
 */
@Composable
fun StreetBars(rows: List<StreetRow>, modifier: Modifier = Modifier) {
    val summary = rows.joinToString("; ") { "${it.streets} ${if (it.hasPower) "has power" else "has no power"}" }
    Column(
        modifier.fillMaxWidth().semantics { contentDescription = "Power by street: $summary" },
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        // Global bar index so the light-up runs left to right, row after row.
        var offset = 0
        rows.forEach { row ->
            val base = offset
            offset += row.bars.size
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    row.streets,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Normal),
                    color = BB.textDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    // Grows with the text size so "Harbour Road" never gets cut at 1.3x.
                    modifier = Modifier.width(92.dp * LocalDensity.current.fontScale.coerceIn(1f, 1.8f)),
                )
                if (row.bars.isEmpty()) {
                    Box(Modifier.weight(1f).height(10.dp).clip(RoundedCornerShape(5.dp)).background(BB.powerOff))
                }
                row.bars.forEachIndexed { i, bar -> PowerBar(row.hasPower, bar.critical, base + i, Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun PowerBar(on: Boolean, critical: Boolean, index: Int, modifier: Modifier) {
    val reduced = LocalReducedMotion.current
    val delay = if (reduced) 0 else index * Motion.STAGGER_MS
    val dur = if (reduced) 120 else Motion.ZONE_FADE_MS - Motion.STAGGER_MS * 7
    // First show: every bar starts dark and lights up in turn (skipped with reduced motion).
    var shown by rememberSaveable { mutableStateOf(reduced) }
    LaunchedEffect(Unit) { shown = true }
    val target = when {
        !shown -> BB.powerOff
        critical -> BB.critical
        on -> BB.amber
        else -> BB.powerOff
    }
    val color by animateColorAsState(target, tween(dur, delay), label = "bar")
    val glow by animateFloatAsState(if (shown && (on || critical)) 1f else 0f, tween(dur, delay), label = "barGlow")
    val pulse = criticalPulse(critical)
    Box(
        modifier
            .height(10.dp)
            .glow(if (critical) BB.critical.copy(alpha = 0.5f) else BB.amberGlow, 8.dp, 5.dp, glow * pulse)
            .graphicsLayer { alpha = if (critical) pulse else 1f }
            .clip(RoundedCornerShape(5.dp))
            .background(color),
    )
}
