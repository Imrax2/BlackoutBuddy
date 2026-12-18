package com.mega.blackoutbuddy.ui.detail

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.mega.blackoutbuddy.ai.AiView
import com.mega.blackoutbuddy.data.Times
import com.mega.blackoutbuddy.data.Trust
import com.mega.blackoutbuddy.domain.SmsDraft
import com.mega.blackoutbuddy.ui.CardUi
import com.mega.blackoutbuddy.ui.UiState
import com.mega.blackoutbuddy.ui.components.SlideToConfirm
import com.mega.blackoutbuddy.ui.components.SmallPill
import com.mega.blackoutbuddy.ui.components.TrustBadge
import com.mega.blackoutbuddy.ui.theme.BB
import com.mega.blackoutbuddy.ui.theme.Motion

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MatchDetail(
    card: CardUi,
    state: UiState,
    ai: AiView?,
    onClose: () -> Unit,
    onConfirm: () -> Unit,
    onUndo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val m = card.match
    val need = card.need
    val h = card.household
    val r = card.resource
    val o = card.owner
    var smsOpen by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current

    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(BB.surfaceHigh)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TrustBadge(m.trust, card.lifeCritical, card.evaConfirmed)
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onClose) { Icon(Icons.Filled.Close, contentDescription = "Close", tint = BB.textDim) }
        }
        Spacer(Modifier.height(8.dp))

        // Need block
        Block(label = "Need · ${need.needId}", accent = if (card.lifeCritical) BB.critical else null) {
            Text(h?.name ?: need.householdId, style = MaterialTheme.typography.titleMedium)
            Text(listOf(h?.address ?: "address unknown", h?.phone?.ifBlank { null } ?: "phone unknown").joinToString(" · "),
                style = MaterialTheme.typography.bodySmall, color = BB.textDim)
            Spacer(Modifier.height(8.dp))
            Text(need.needType, style = MaterialTheme.typography.labelMedium, color = BB.textDim)
            Text(need.details.ifBlank { "No details given" }, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (card.lifeCritical) SmallPill("Life-critical", BB.critical)
                SmallPill("Reported ${card.since} ago", BB.textDim)
            }
        }

        Text("↓", color = BB.textDim, modifier = Modifier.padding(vertical = 6.dp).align(Alignment.CenterHorizontally))

        // Resource block
        if (r != null) {
            Block(label = "Offer · ${r.resourceId}") {
                Text(o?.name ?: r.householdId, style = MaterialTheme.typography.titleMedium)
                Text(listOf(o?.address ?: "address unknown", o?.phone?.ifBlank { null } ?: "phone unknown").joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall, color = BB.textDim)
                Spacer(Modifier.height(8.dp))
                Field("Capacity", r.capacity.ifBlank { "unknown" })
                Field("Power", when (r.powerSource) {
                    "generator" -> "generator, until ${if (r.availableUntil.isBlank()) "unknown" else Times.short(r.availableUntil, state.now)}"
                    "grid" -> "grid (${o?.let { state.ds.zoneById[it.zone]?.streets } ?: "zone unknown"})"
                    "none" -> "needs no power"
                    else -> r.powerSource.ifBlank { "unknown" }
                })
                Field(
                    "Confirmed",
                    if (r.confirmed) listOf("yes", r.confirmedBy.ifBlank { null }, r.confirmedAt.ifBlank { null }?.let { Times.short(it, state.now) })
                        .filterNotNull().joinToString(" · ")
                    else "no, a lead, not a promise",
                )
                if (r.notes.isNotBlank()) Field("Notes", r.notes)
            }
        } else {
            Block(label = if (m.duplicateOf != null) "Possible duplicate" else "No offer") {
                Text(
                    if (m.duplicateOf != null) "Check with the household before sending anything twice." else "Nothing of this type works right now.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // Reason (AI if it passed validation, else the rule engine's)
        Text("Why", style = MaterialTheme.typography.labelMedium, color = BB.textDim)
        Spacer(Modifier.height(4.dp))
        val aiOk = ai as? AiView.Ok
        AnimatedContent(
            targetState = aiOk?.reason ?: m.reason,
            transitionSpec = { fadeIn(Motion.default()) togetherWith fadeOut(Motion.default()) },
            label = "reason",
        ) { Text(it, style = MaterialTheme.typography.bodyMedium) }
        Spacer(Modifier.height(4.dp))
        val note = when (ai) {
            is AiView.Ok -> "AI explanation · checked against the fields"
            AiView.Pending -> "Rule check · AI is writing an explanation"
            is AiView.Fallback -> "Rule check · ${ai.note}"
            null -> "Rule check"
        }
        Text(note, style = MaterialTheme.typography.labelSmall, color = BB.textDim)

        // Evidence chips
        Spacer(Modifier.height(14.dp))
        Text("Evidence", style = MaterialTheme.typography.labelMedium, color = BB.textDim)
        Spacer(Modifier.height(6.dp))
        val cited = (m.citedFields + (aiOk?.citedFields ?: emptyList())).distinct()
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            cited.forEach { Chip(it) }
        }

        // Warnings
        val warnings = (m.warnings + (aiOk?.warnings ?: emptyList())).distinct()
        if (warnings.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                warnings.forEach { w ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.foundation.layout.Box(Modifier.size(6.dp).clip(CircleShape).background(BB.unclear))
                        Spacer(Modifier.width(8.dp))
                        Text(w.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.bodySmall, color = BB.unclear)
                    }
                }
            }
        }

        if (m.alternatives.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Text(
                "Also possible: " + m.alternatives.joinToString(", ") { id ->
                    val alt = state.ds.resourceById[id]
                    "$id ${alt?.let { state.ds.householdOf(it)?.name } ?: ""}".trim()
                },
                style = MaterialTheme.typography.bodySmall,
                color = BB.textDim,
            )
        }

        Spacer(Modifier.height(20.dp))

        // Actions
        val canConfirm = r != null && m.trust != Trust.CONFIRMED
        if (canConfirm && !card.evaConfirmed) {
            SlideToConfirm("Confirm by phone", onConfirm)
            Spacer(Modifier.height(10.dp))
        } else if (card.evaConfirmed) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Eva confirmed this by phone.", style = MaterialTheme.typography.bodySmall, color = BB.confirmed, modifier = Modifier.weight(1f))
                Text("Undo", style = MaterialTheme.typography.labelLarge, color = BB.amber,
                    modifier = Modifier.clip(CircleShape).clickable(onClick = onUndo).padding(horizontal = 12.dp, vertical = 6.dp))
            }
            Spacer(Modifier.height(10.dp))
        }

        Text(
            if (smsOpen) "Hide SMS draft" else "Draft SMS",
            style = MaterialTheme.typography.labelLarge,
            color = BB.amber,
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .border(1.dp, BB.amber.copy(alpha = 0.5f), CircleShape)
                .clickable { smsOpen = !smsOpen }
                .padding(vertical = 14.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        AnimatedVisibility(
            visible = smsOpen,
            enter = expandVertically(Motion.morph()) + fadeIn(Motion.default()),
            exit = shrinkVertically(Motion.morph()) + fadeOut(Motion.default()),
        ) {
            val text = SmsDraft.forNeed(need, h, r, o, if (card.evaConfirmed) Trust.CONFIRMED else m.trust, state.now)
            Column(Modifier.padding(top = 12.dp)) {
                Text("To ${h?.phone?.ifBlank { null } ?: "unknown number"} (${h?.name ?: need.householdId}) · not sent",
                    style = MaterialTheme.typography.labelMedium, color = BB.textDim)
                Spacer(Modifier.height(6.dp))
                Text(text, style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(BB.surface).padding(14.dp))
                Spacer(Modifier.height(6.dp))
                Text("Copy text", style = MaterialTheme.typography.labelLarge, color = BB.amber,
                    modifier = Modifier.clip(CircleShape).clickable { clipboard.setText(AnnotatedString(text)) }.padding(horizontal = 12.dp, vertical = 6.dp))
            }
        }
    }
}

@Composable
private fun Block(label: String, accent: Color? = null, content: @Composable () -> Unit) {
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

@Composable
private fun Field(label: String, value: String) {
    Row(Modifier.padding(vertical = 2.dp)) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = BB.textDim, modifier = Modifier.width(84.dp))
        Text(value, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun Chip(text: String) {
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
