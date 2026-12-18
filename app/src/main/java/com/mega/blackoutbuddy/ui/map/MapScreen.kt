package com.mega.blackoutbuddy.ui.map

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mega.blackoutbuddy.AppGraph
import com.mega.blackoutbuddy.data.Trust
import com.mega.blackoutbuddy.domain.AppClock
import com.mega.blackoutbuddy.domain.MatchEngine
import com.mega.blackoutbuddy.domain.Works
import com.mega.blackoutbuddy.ui.MainViewModel
import com.mega.blackoutbuddy.ui.UiState
import com.mega.blackoutbuddy.ui.components.Dot
import com.mega.blackoutbuddy.ui.components.SurfaceCard
import com.mega.blackoutbuddy.ui.components.TextAction
import com.mega.blackoutbuddy.ui.theme.BB
import com.mega.blackoutbuddy.ui.theme.LocalReducedMotion
import com.mega.blackoutbuddy.ui.theme.Motion
import java.time.Duration
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val BAND_H = 100.dp
private val BAND_GAP = 16.dp
private val SLIDER_START: LocalDateTime = LocalDateTime.of(2026, 12, 18, 6, 0)
private val SLIDER_END: LocalDateTime = LocalDateTime.of(2026, 12, 24, 12, 0)
private val clockFmt = DateTimeFormatter.ofPattern("EEE d MMM · HH:mm", Locale.UK)

/** Blue at 20% over bg, pre-composited so the band stays opaque. */
private val PoweredFill = Color(0xFF0F1C31)

/**
 * Map tab: the full-screen 3D map with a legend chip, recenter button and the ZoneSheet.
 * Falls back to the 2D street map if the WebView or WebGL fails.
 */
@Composable
fun MapScreen(state: UiState, vm: MainViewModel, onShowNeeds: () -> Unit, onOpenMatch: (String) -> Unit) {
    var failed by rememberSaveable { mutableStateOf(false) }
    if (failed) MapScreen2D(state, vm, onOpenMatch) else Map3DScreen(state, vm, onShowNeeds, onOpenMatch) { failed = true }
}

/** The previous 2D map, kept as the fallback. */
@Composable
fun MapScreen2D(state: UiState, vm: MainViewModel, onOpenMatch: (String) -> Unit) {
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    state.ds.householdById[selected]?.let { house ->
        HouseSheet(state, house, onDismiss = { selected = null }) { id -> selected = null; onOpenMatch(id) }
    }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
    ) {
        Text("Map", style = MaterialTheme.typography.headlineMedium)
        Text("Tap a pin to see a household. Tap the street to switch its power.", style = MaterialTheme.typography.bodySmall, color = BB.textDim)
        Spacer(Modifier.height(16.dp))
        StreetMap(state, onToggle = vm::toggleZone) { selected = it }
        Spacer(Modifier.height(12.dp))
        Legend()
        Spacer(Modifier.height(16.dp))
        TimeCard(state, vm)
        val edited = state.ds.zones != AppGraph.repository.baseZones
        if (edited) {
            Spacer(Modifier.height(12.dp))
            TextAction("Reset streets to the real power status") { vm.resetZones() }
        }
    }
}


@Composable
private fun StreetMap(state: UiState, onToggle: (String) -> Unit, onHouse: (String) -> Unit) {
    val reduced = LocalReducedMotion.current
    val zones = state.ds.zones
    val measurer = rememberTextMeasurer()
    val zonesState = rememberUpdatedState(zones)
    val toggle = rememberUpdatedState(onToggle)
    val selectHouse = rememberUpdatedState(onHouse)
    // Share the exact coordinates drawn on the canvas, including offsets for overlapping pins.
    val pins = remember(state.ds) { mutableMapOf<String, Offset>() }

    // One animated power fraction per zone (stable count: 4).
    val power: Map<String, State<Float>> = zones.associate { z ->
        z.zone to key(z.zone) {
            animateFloatAsState(
                targetValue = if (z.hasPower) 1f else 0f,
                animationSpec = if (reduced) tween(150) else spring(dampingRatio = 1f, stiffness = 200f),
                label = "zone${z.zone}",
            )
        }
    }
    val pulse by rememberInfiniteTransition(label = "lost").animateFloat(
        0.3f, 1f, infiniteRepeatable(tween(Motion.PULSE_MS / 2), RepeatMode.Reverse), label = "lostPulse",
    )

    val height = BAND_H * zones.size + BAND_GAP * (zones.size - 1).coerceAtLeast(0)
    val cards = state.cards.associateBy { it.need.needId }
    val waitingIds = state.waiting.map { it.first.needId }.toSet()

    Canvas(
        Modifier
            .fillMaxWidth()
            .height(height)
            .semantics { contentDescription = "Street map. " + zones.joinToString(". ") { "${it.streets} ${if (it.hasPower) "has power" else "is dark"}" } }
            .pointerInput(pins) {
                detectTapGestures { tap ->
                    val hit = pins.minByOrNull { (_, pos) -> (pos - tap).getDistanceSquared() }
                        ?.takeIf { (_, pos) -> (pos - tap).getDistance() <= 24.dp.toPx() }?.key
                    val id = state.ds.needById[hit]?.householdId ?: state.ds.resourceById[hit]?.householdId
                    if (id != null) {
                        selectHouse.value(id)
                        return@detectTapGestures
                    }
                    val bandH = BAND_H.toPx()
                    val gap = BAND_GAP.toPx()
                    zonesState.value.forEachIndexed { i, z ->
                        val top = i * (bandH + gap)
                        if (tap.y in top..(top + bandH)) toggle.value(z.zone)
                    }
                }
            },
    ) {
        val bandH = BAND_H.toPx()
        val gap = BAND_GAP.toPx()
        val w = size.width
        val padX = 20.dp.toPx()

        fun bandRect(i: Int) = Rect(Offset(0f, i * (bandH + gap)), Size(w, bandH))
        fun xFor(address: String): Float {
            val n = Regex("""^\s*(\d+)""").find(address)?.groupValues?.get(1)?.toFloatOrNull() ?: 8f
            return padX + 24.dp.toPx() + (n.coerceIn(0f, 18f) / 18f) * (w - padX * 2 - 24.dp.toPx())
        }

        // Pin positions (needs on the upper lane, resources on the lower lane).
        val pinPos = pins.apply { clear() }
        val used = mutableMapOf<String, Int>()
        fun place(id: String, zone: String, address: String, upper: Boolean) {
            val i = zones.indexOfFirst { it.zone == zone }.takeIf { it >= 0 } ?: return
            val r = bandRect(i)
            val baseX = xFor(address)
            val key = "$zone-${upper}-${(baseX / 10).toInt()}"
            val k = used.getOrDefault(key, 0)
            used[key] = k + 1
            val y = if (upper) r.top + bandH * 0.52f else r.top + bandH * 0.78f
            pinPos[id] = Offset(baseX + k * 14.dp.toPx(), y)
        }
        state.ds.needs.forEach { n ->
            val h = state.ds.householdOf(n) ?: return@forEach
            place(n.needId, h.zone, h.address, upper = true)
        }
        state.ds.resources.forEach { r ->
            val h = state.ds.householdOf(r) ?: return@forEach
            place(r.resourceId, h.zone, h.address, upper = false)
        }

        // Bands
        zones.forEachIndexed { i, z ->
            val p = power[z.zone]?.value ?: 0f
            val r = bandRect(i)
            val radius = CornerRadius(bandH / 2.6f)
            // Glow: a few expanding translucent strokes.
            if (p > 0.01f) {
                for (g in 1..4) {
                    val e = g * 3.dp.toPx()
                    drawRoundRect(
                        color = BB.blueGlow.copy(alpha = BB.blueGlow.alpha * p / 4),
                        topLeft = Offset(r.left - e, r.top - e),
                        size = Size(r.width + 2 * e, r.height + 2 * e),
                        cornerRadius = CornerRadius(radius.x + e),
                    )
                }
            }
            drawRoundRect(lerp(BB.powerOff, PoweredFill, p), r.topLeft, r.size, radius)
            drawRoundRect(lerp(BB.line, BB.blue.copy(alpha = 0.7f), p), r.topLeft, r.size, radius, style = Stroke(1.dp.toPx()))

            // Zone letter + street name
            val letterC = Offset(r.left + padX + 10.dp.toPx(), r.top + 22.dp.toPx())
            drawCircle(lerp(BB.surfaceHigh, BB.blue, p), 11.dp.toPx(), letterC)
            val letter = measurer.measure(z.zone, TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = if (p > 0.5f) BB.onBlue else BB.text))
            drawText(letter, topLeft = Offset(letterC.x - letter.size.width / 2f, letterC.y - letter.size.height / 2f))
            val name = measurer.measure(
                "${z.streets}  ·  ${if (z.hasPower) "power on" else "dark"}",
                TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium, color = lerp(BB.textDim, BB.text, p)),
            )
            drawText(name, topLeft = Offset(letterC.x + 18.dp.toPx(), letterC.y - name.size.height / 2f))
        }

        // Match lines (need -> resource), coloured by trust.
        state.cards.forEach { c ->
            val rid = c.match.resourceId ?: return@forEach
            val a = pinPos[c.need.needId] ?: return@forEach
            val b = pinPos[rid] ?: return@forEach
            val col = when {
                c.evaConfirmed -> BB.confirmed
                c.match.trust == Trust.EVA_MUST_CONFIRM -> BB.critical
                c.match.trust == Trust.CONFIRMED -> BB.confirmed
                c.match.trust == Trust.LEAD -> BB.lead
                else -> BB.unclear
            }
            drawMatchLine(a, b, col.copy(alpha = 0.55f))
        }

        // Resource pins
        val now = state.now
        state.ds.resources.forEach { r ->
            val pos = pinPos[r.resourceId] ?: return@forEach
            val works = MatchEngine.works(r, state.ds, now).works
            val col = when {
                works == Works.NO -> BB.textDim.copy(alpha = 0.35f)
                !r.confirmed -> BB.lead
                else -> BB.text
            }
            val rad = 9.dp.toPx()
            drawCircle(BB.bg.copy(alpha = 0.85f), rad, pos)
            drawCircle(col, rad, pos, style = Stroke(1.dp.toPx()))
            drawTypeGlyph(r.resourceType, pos, rad, col)
        }

        // Need pins: red = life-critical, white = other, hollow = waiting. Broken matches turn red.
        state.ds.needs.forEach { n ->
            val pos = pinPos[n.needId] ?: return@forEach
            val card = cards[n.needId]
            val rad = 5.dp.toPx()
            when {
                card?.lost == true -> {
                    drawCircle(BB.critical.copy(alpha = 0.35f * pulse), rad * 2.4f, pos)
                    drawCircle(BB.critical, rad, pos)
                }
                n.needId in waitingIds -> drawCircle(BB.textDim, rad, pos, style = Stroke(1.5.dp.toPx()))
                n.lifeCritical -> drawCircle(BB.critical, rad, pos)
                else -> drawCircle(BB.text, rad, pos)
            }
        }
    }
}

private fun DrawScope.drawMatchLine(a: Offset, b: Offset, color: Color) {
    val mid = Offset((a.x + b.x) / 2f, (a.y + b.y) / 2f)
    val bend = Offset(mid.x + (b.y - a.y) * 0.15f, mid.y - (b.x - a.x) * 0.05f)
    val p = Path().apply {
        moveTo(a.x, a.y)
        quadraticTo(bend.x, bend.y, b.x, b.y)
    }
    drawPath(p, color, style = Stroke(1.2.dp.toPx()))
}

@Composable
private fun Legend() {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        LegendItem(BB.critical, "Life-critical")
        LegendItem(BB.text, "Need")
        LegendItem(BB.lead, "Lead")
        LegendItem(BB.blue, "Power on")
    }
}

@Composable
private fun LegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Dot(color)
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = BB.textDim)
    }
}

@Composable
private fun TimeCard(state: UiState, vm: MainViewModel) {
    val total = Duration.between(SLIDER_START, SLIDER_END).toMinutes().toFloat()
    val value = Duration.between(SLIDER_START, state.now).toMinutes().toFloat().coerceIn(0f, total)
    SurfaceCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Time", style = MaterialTheme.typography.labelMedium, color = BB.textDim)
                Text(state.now.format(clockFmt), style = MaterialTheme.typography.titleMedium)
            }
            if (state.now != AppClock.DEFAULT) {
                TextAction("Now") { vm.resetClock() }
            }
        }
        Slider(
            value = value,
            onValueChange = { v ->
                val mins = (v / 30f).toLong() * 30L
                vm.setClock(SLIDER_START.plusMinutes(mins))
            },
            valueRange = 0f..total,
            colors = SliderDefaults.colors(
                thumbColor = BB.blue,
                activeTrackColor = BB.blue,
                inactiveTrackColor = BB.surfaceHigh,
            ),
        )
        Text(
            "Slide forward to see generators run out and matches change.",
            style = MaterialTheme.typography.bodySmall,
            color = BB.textDim,
        )
    }
}
