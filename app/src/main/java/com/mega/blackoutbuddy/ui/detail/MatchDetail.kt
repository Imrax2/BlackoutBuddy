package com.mega.blackoutbuddy.ui.detail

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.mega.blackoutbuddy.ai.AiView
import com.mega.blackoutbuddy.data.Times
import com.mega.blackoutbuddy.data.Trust
import com.mega.blackoutbuddy.domain.SmsDraft
import com.mega.blackoutbuddy.ui.CardUi
import com.mega.blackoutbuddy.ui.UiState
import com.mega.blackoutbuddy.ui.components.EvidenceChip
import com.mega.blackoutbuddy.ui.components.FieldRow
import com.mega.blackoutbuddy.ui.components.InfoBlock
import com.mega.blackoutbuddy.ui.components.RoundButton
import com.mega.blackoutbuddy.ui.components.SecondaryButton
import com.mega.blackoutbuddy.ui.components.SlideToConfirm
import com.mega.blackoutbuddy.ui.components.SmallPill
import com.mega.blackoutbuddy.ui.components.TextAction
import com.mega.blackoutbuddy.ui.components.TrustBadge
import com.mega.blackoutbuddy.ui.components.WarningRow
import com.mega.blackoutbuddy.ui.components.firstName
import com.mega.blackoutbuddy.ui.components.backText
import com.mega.blackoutbuddy.ui.components.stormWarnings
import com.mega.blackoutbuddy.ui.components.waterLine
import com.mega.blackoutbuddy.ui.components.linkedNames
import com.mega.blackoutbuddy.ui.components.needTitle
import com.mega.blackoutbuddy.ui.components.powerWord
import com.mega.blackoutbuddy.ui.components.typeLabel
import com.mega.blackoutbuddy.ui.theme.BB
import com.mega.blackoutbuddy.ui.theme.MonoStyle
import com.mega.blackoutbuddy.ui.theme.Motion

/**
 * Match detail (DESIGN_v2): back, critical pill + age, sentence title, Needs card -> connector ->
 * Can help card (blue glow), the reason as one sentence, evidence chips, warnings.
 * SlideToConfirm + Call / Draft SMS are pinned to the bottom.
 */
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
    resident: Boolean = false,
) {
    val m = card.match
    val need = card.need
    val h = card.household
    val r = card.resource
    val o = card.owner
    var smsOpen by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val scroll = rememberScrollState()
    val helper = firstName(o, r?.householdId ?: "them")
    val canConfirm = r != null && m.trust != Trust.CONFIRMED && !card.evaConfirmed

    LaunchedEffect(smsOpen) { if (smsOpen) scroll.animateScrollTo(scroll.maxValue) }

    Box(modifier.fillMaxSize().background(BB.bg)) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .statusBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 400.dp),
        ) {
            // Back + status pill
            Row(verticalAlignment = Alignment.CenterVertically) {
                RoundButton("Back to board", onClick = onClose) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = BB.text)
                }
                Spacer(Modifier.weight(1f))
                if (card.lifeCritical) {
                    SmallPill("Life-critical · ${card.since}", BB.critical, textColor = BB.criticalText)
                } else {
                    Text(card.since, style = MonoStyle.meta)
                }
            }

            Spacer(Modifier.height(18.dp))
            Text(linkedNames(needTitle(card), h), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
            Spacer(Modifier.height(10.dp))
            TrustBadge(m.trust, card.lifeCritical, card.evaConfirmed)
            Spacer(Modifier.height(18.dp))

            // Needs
            InfoBlock(label = "Needs") {
                Text(linkedNames(h?.name ?: need.householdId, h), style = MaterialTheme.typography.titleMedium)
                Text(
                    "${h?.address?.ifBlank { null } ?: "address unknown"} · ${powerWord(card.needZone)}" +
                        if (card.needZone?.hasPower == false) "\nPower back ${backText(card.needZone)}" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = BB.textDim,
                )
                Spacer(Modifier.height(8.dp))
                Text(typeLabel(need.needType), style = MaterialTheme.typography.labelMedium, color = BB.textDim)
                Text(need.details.ifBlank { "No details given" }, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(4.dp))
                if (!resident) Text("Phone ${h?.phone?.ifBlank { null } ?: "unknown"}", style = MonoStyle.meta)
            }

            Connector(card)

            // Can help
            if (r != null) {
                InfoBlock(
                    label = if (m.trust == Trust.LEAD) "Might help · a lead, not promised" else "Can help",
                    lit = m.trust != Trust.LEAD,
                ) {
                    Text(
                        linkedNames("${o?.name ?: r.householdId} · ${r.resourceType}", o),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        "${o?.address?.ifBlank { null } ?: "address unknown"} · ${when (r.powerSource) {
                            "generator" -> "own generator"
                            "none" -> "needs no power"
                            else -> powerWord(card.ownerZone)
                        }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = BB.textDim,
                    )
                    Spacer(Modifier.height(8.dp))
                    FieldRow("Capacity", r.capacity.ifBlank { "unknown" })
                    FieldRow("Power", when (r.powerSource) {
                        "generator" -> "generator, until ${if (r.availableUntil.isBlank()) "unknown" else Times.short(r.availableUntil, state.now)}"
                        "grid" -> "grid, ${powerWord(card.ownerZone)}"
                        "none" -> "needs no power"
                        else -> r.powerSource.ifBlank { "unknown" }
                    })
                    FieldRow(
                        "Confirmed",
                        if (r.confirmed) listOf("yes", r.confirmedBy.ifBlank { null }, r.confirmedAt.ifBlank { null }?.let { Times.short(it, state.now) })
                            .filterNotNull().joinToString(" · ")
                        else "no, a lead, not a promise",
                    )
                    if (r.notes.isNotBlank()) FieldRow("Notes", r.notes)
                    if (!resident) Text("Phone ${o?.phone?.ifBlank { null } ?: "unknown"}", style = MonoStyle.meta, modifier = Modifier.padding(top = 4.dp))
                }
            } else {
                InfoBlock(label = if (m.duplicateOf != null) "Possible duplicate" else "No offer yet") {
                    Text(
                        if (m.duplicateOf != null) "Check with the household before sending anything twice." else "Nothing of this type works right now.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }

            // Reason: the AI sentence if it passed every check, else the rule engine's.
            Spacer(Modifier.height(18.dp))
            val aiOk = ai as? AiView.Ok
            AnimatedContent(
                targetState = aiOk?.reason ?: m.reason,
                transitionSpec = { fadeIn(Motion.default()) togetherWith fadeOut(Motion.default()) },
                label = "reason",
            ) { Text(it, style = MaterialTheme.typography.bodyLarge) }
            Spacer(Modifier.height(4.dp))
            Text(
                when (ai) {
                    is AiView.Ok -> "AI explanation · checked against the fields"
                    AiView.Pending -> "Rule check · AI is writing an explanation"
                    is AiView.Fallback -> "Rule check · ${ai.note}"
                    null -> "Rule check"
                },
                style = MaterialTheme.typography.labelSmall,
                color = BB.textDim,
            )

            // Evidence
            val cited = (m.citedFields + (aiOk?.citedFields ?: emptyList())).distinct()
            if (!resident && cited.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    cited.forEach { EvidenceChip(it) }
                }
            }

            // Warnings
            waterLine(card, state.now)?.let {
                Spacer(Modifier.height(10.dp))
                Text(it, style = MonoStyle.of(13, color = BB.textDim))
            }
            val warnings = (m.warnings + (aiOk?.warnings ?: emptyList()) + stormWarnings(card, state.now)).distinct()
            if (warnings.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { warnings.forEach { WarningRow(it) } }
            }
            if (card.lifeCritical && !card.evaConfirmed) {
                Spacer(Modifier.height(8.dp))
                WarningRow("Life-critical. Eva must confirm by phone. Nothing is promised until she does.")
            }

            if (m.alternatives.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                Text(
                    "Also possible: " + m.alternatives.joinToString(", ") { id ->
                        val alt = state.ds.resourceById[id]
                        "${alt?.let { state.ds.householdOf(it)?.name } ?: id} ($id)"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = BB.textDim,
                )
            }

            if (card.evaConfirmed) {
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Eva confirmed this by phone.", style = MaterialTheme.typography.bodySmall, color = BB.confirmedText, modifier = Modifier.weight(1f))
                    if (!resident) TextAction("Undo", onClick = onUndo)
                }
            }

            // SMS draft (never sent from here)
            AnimatedVisibility(
                visible = smsOpen,
                enter = expandVertically(Motion.morph()) + fadeIn(Motion.default()),
                exit = shrinkVertically(Motion.morph()) + fadeOut(Motion.default()),
            ) {
                val text = SmsDraft.forNeed(need, h, r, o, if (card.evaConfirmed) Trust.CONFIRMED else m.trust, state.now)
                Column(Modifier.padding(top = 18.dp)) {
                    Text(
                        "SMS to ${h?.phone?.ifBlank { null } ?: "unknown number"} (${firstName(h, need.householdId)}) · not sent",
                        style = MaterialTheme.typography.labelMedium,
                        color = BB.textDim,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(BB.surface).padding(14.dp),
                    )
                    Row {
                        TextAction("Copy text") { clipboard.setText(AnnotatedString(text)) }
                        TextAction("Hide") { smsOpen = false }
                    }
                }
            }
        }

        // Keep scrolled text out from under the status bar.
        Box(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(BB.bg))

        // Pinned actions
        if (!resident) Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Brush.verticalGradient(0f to BB.bg.copy(alpha = 0f), 0.18f to BB.bg))
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // At large text sizes the slide label gets shorter and the two buttons stack.
            val phone = o?.phone?.ifBlank { null } ?: h?.phone?.ifBlank { null }
            val callWho = if (o?.phone.isNullOrBlank()) firstName(h, need.householdId) else helper
            val big = LocalDensity.current.fontScale > 1.2f || callWho.length > 10
            if (canConfirm) SlideToConfirm(if (big || helper.length > 8) "Slide on their yes" else "Slide when $helper says yes", onConfirm)
            val call: @Composable (Modifier) -> Unit = { m ->
                SecondaryButton("Call $callWho", m, enabled = phone != null) {
                    // Opens the dialer with the number filled in; nothing is dialled automatically.
                    phone?.let { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$it"))) }
                }
            }
            val sms: @Composable (Modifier) -> Unit = { m ->
                SecondaryButton(if (smsOpen) "Hide SMS" else "Draft SMS", m) { smsOpen = !smsOpen }
            }
            if (big) {
                call(Modifier.fillMaxWidth()); sms(Modifier.fillMaxWidth())
            } else Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                call(Modifier.weight(1f)); sms(Modifier.weight(1f))
            }
        }
    }
}

/** Line between the two cards, with where the help is. No distance: we have no real one. */
@Composable
private fun Connector(card: CardUi) {
    val text = when {
        card.resource == null -> "No offer to connect yet"
        card.ownerZone != null && card.ownerZone.zone == card.needZone?.zone -> "Same street · ${card.ownerZone.streets}"
        card.ownerZone != null -> "${card.ownerZone.streets} · ${powerWord(card.ownerZone)}"
        else -> "Street unknown"
    }
    Row(Modifier.padding(horizontal = 22.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .width(2.dp)
                .height(34.dp)
                .background(Brush.verticalGradient(listOf(BB.sheetLine, if (card.resource != null) BB.blue else BB.sheetLine))),
        )
        Spacer(Modifier.width(12.dp))
        Text(text, style = MonoStyle.of(13, color = if (card.resource != null) BB.blue else BB.textDim))
    }
}
