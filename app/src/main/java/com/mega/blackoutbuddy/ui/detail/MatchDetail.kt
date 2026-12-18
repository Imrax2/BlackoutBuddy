package com.mega.blackoutbuddy.ui.detail

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mega.blackoutbuddy.ai.AiView
import com.mega.blackoutbuddy.data.Times
import com.mega.blackoutbuddy.data.Trust
import com.mega.blackoutbuddy.domain.SmsDraft
import com.mega.blackoutbuddy.ui.CardUi
import com.mega.blackoutbuddy.ui.UiState
import com.mega.blackoutbuddy.ui.components.*
import com.mega.blackoutbuddy.ui.theme.BB
import com.mega.blackoutbuddy.ui.theme.MonoStyle
import com.mega.blackoutbuddy.ui.theme.Motion
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dateTime = DateTimeFormatter.ofPattern("d MMM, HH:mm", Locale.UK)
private fun date(raw: String) = Times.parse(raw)?.format(dateTime) ?: "unknown"
private fun possessive(name: String) = if (name.endsWith("s")) "$name’" else "$name’s"
private fun helperName(card: CardUi): String {
    val owner = card.owner
    return if (owner?.kind == "place" && owner.name.endsWith("Community Centre")) "Community Centre"
    else firstName(owner, "Helper")
}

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
    val match = card.match
    val aiOk = ai as? AiView.Ok
    val helper = helperName(card)
    val person = firstName(card.household, "Neighbour")
    Column(modifier.fillMaxSize().background(BB.bg).statusBarsPadding().navigationBarsPadding()) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RoundButton("Go back", onClick = onClose) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = BB.text)
                }
                Spacer(Modifier.weight(1f))
                if (card.lifeCritical) SmallPill("Life-critical · ${card.since}", BB.critical, textColor = BB.criticalText)
                else Text(card.since, style = MonoStyle.meta)
            }

            Spacer(Modifier.height(16.dp))
            Text(linkedNames(needTitle(card), card.household), style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.semantics { heading() })
            Spacer(Modifier.height(10.dp))
            if (card.evaConfirmed) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CheckCircle, null, tint = BB.confirmedText)
                    Spacer(Modifier.width(8.dp))
                    Text("Confirmed by Eva on the phone", style = MaterialTheme.typography.bodySmall,
                        color = BB.confirmedText, modifier = Modifier.weight(1f))
                    if (!resident) TextAction("Undo", onClick = onUndo)
                }
            } else TrustBadge(match.trust, card.lifeCritical, false)

            Spacer(Modifier.height(16.dp))
            Text(aiOk?.reason ?: match.reason, style = MaterialTheme.typography.bodyLarge)
            Text(
                when (ai) {
                    is AiView.Ok -> "Explained by AI · checked against the data"
                    AiView.Pending -> "Explained by rules · waiting for AI"
                    else -> "Explained by rules (AI unavailable)"
                },
                style = MaterialTheme.typography.labelMedium, color = BB.textDim,
                modifier = Modifier.padding(top = 6.dp),
            )
            if (card.lifeCritical && !card.evaConfirmed) {
                WarningRow(if (card.resource == null) "Eva needs to find help urgently."
                    else "Eva must confirm by phone. Nothing is promised until she does.", Modifier.padding(top = 14.dp))
            }
            val warnings = (match.warnings + aiOk?.warnings.orEmpty() + stormWarnings(card, state.now)).distinct()
            warnings.filterNot { card.lifeCritical && it == "life-critical: Eva must find help" }.forEach {
                WarningRow(it, Modifier.padding(top = 10.dp))
            }

            Spacer(Modifier.height(16.dp))
            Evidence(card, helper, (match.citedFields + aiOk?.citedFields.orEmpty()).distinct(), resident)
            waterLine(card, state.now)?.let { Text(it, style = MonoStyle.meta, modifier = Modifier.padding(top = 10.dp)) }
            val r = card.resource
            if (r != null && r.notes.isNotBlank() && !resident) {
                Spacer(Modifier.height(14.dp))
                InfoBlock(label = "$helper says") {
                    Text("“${r.notes}”", style = MaterialTheme.typography.bodyLarge)
                }
            }

            Spacer(Modifier.height(16.dp))
            InfoBlock(label = "Needs help") {
                Text(linkedNames(card.household?.name ?: person, card.household), style = MaterialTheme.typography.titleMedium)
                Text("${card.household?.address?.ifBlank { null } ?: "Address unknown"} · ${powerWord(card.needZone)}",
                    style = MaterialTheme.typography.bodySmall, color = BB.textDim)
                if (card.needZone?.hasPower == false) Text("Power back ${backText(card.needZone)}",
                    style = MaterialTheme.typography.bodySmall, color = BB.textDim)
                if (!resident && card.owner?.phone?.isNotBlank() == true) {
                    Text("${possessive(person)} phone ${card.household?.phone?.ifBlank { null } ?: "unknown"}",
                        style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
                }
            }
            if (r != null) {
                Spacer(Modifier.height(10.dp))
                InfoBlock(label = when {
                    !r.confirmed -> "Lead · not promised"
                    card.needsEva -> "May be able to help"
                    else -> "Can help"
                }, lit = r.confirmed) {
                    Text(linkedNames(card.owner?.name ?: helper, card.owner), style = MaterialTheme.typography.titleMedium)
                    Text("${card.owner?.address?.ifBlank { null } ?: "Address unknown"} · ${r.resourceType}",
                        style = MaterialTheme.typography.bodySmall, color = BB.textDim)
                    Text(when (r.powerSource) {
                        "generator" -> "Own generator"
                        "grid" -> "Grid · ${powerWord(card.ownerZone)}"
                        "none" -> "Needs no power"
                        else -> r.powerSource.ifBlank { "Power source unknown" }
                    }, style = MaterialTheme.typography.bodySmall, color = BB.textDim)
                }
            }
            if (match.alternatives.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                Text("Other possibilities", style = MaterialTheme.typography.titleSmall)
                match.alternatives.forEach { id ->
                    val other = state.ds.resourceById[id]?.let { state.ds.householdOf(it) }
                    Text(linkedNames(other?.name ?: id, other), style = MaterialTheme.typography.bodyMedium,
                        color = BB.textDim, modifier = Modifier.padding(vertical = 8.dp))
                }
            }
        }
        if (!resident) ContactActions(card, state, helper, person, onConfirm)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Evidence(card: CardUi, helper: String, cited: List<String>, resident: Boolean) {
    var showData by rememberSaveable(card.need.needId) { mutableStateOf(false) }
    val r = card.resource
    val details = card.need.details.ifBlank { typeLabel(card.need.needType) }
        .replace("Oxygen concentrator", "Oxygen machine", ignoreCase = true)
        .replace(", runs all day", ", all day", ignoreCase = true)
    SurfaceCard {
        Fact(Icons.Filled.Info, "Needs", details)
        if (r != null) {
            Fact(Icons.Filled.Home, if (r.confirmed) "$helper can give" else "$helper may be able to give",
                r.capacity.ifBlank { "Unknown · ask first" })
            if (r.availableUntil.isNotBlank() || r.powerSource == "generator") {
                Fact(Icons.Filled.DateRange, "Runs until", date(r.availableUntil))
            }
            val checker = when {
                !r.confirmed -> "Nobody yet · this is a lead"
                r.confirmedBy == "E. Moreau" -> "Eva (E. Moreau)"
                else -> r.confirmedBy.ifBlank { "Name unknown" }
            }
            Fact(Icons.Filled.Person, "Checked by", checker)
            if (r.confirmedAt.isNotBlank()) Fact(Icons.Filled.DateRange, "Checked on", date(r.confirmedAt))
        }
        if (card.lifeCritical) Fact(Icons.Filled.Warning, "Why it’s urgent", "Life-critical")
        if (!resident && cited.isNotEmpty()) {
            TextAction(if (showData) "Hide data fields" else "Show data fields") { showData = !showData }
            AnimatedVisibility(showData, enter = expandVertically(Motion.morph()), exit = shrinkVertically(Motion.morph())) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    cited.forEach { EvidenceChip(it) }
                }
            }
        }
    }
}

@Composable
private fun Fact(icon: ImageVector, label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(icon, null, tint = if (icon == Icons.Filled.Warning) BB.criticalText else BB.blue,
            modifier = Modifier.padding(top = 3.dp).size(21.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelMedium, color = BB.textDim)
            Text(value, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

private fun Context.openContact(intent: Intent) {
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(this, "No app on this device can open that.", Toast.LENGTH_SHORT).show()
    }
}

@Composable
private fun ContactActions(card: CardUi, state: UiState, helper: String, person: String, onConfirm: () -> Unit) {
    val context = LocalContext.current
    val owner = card.owner
    val offer = card.resource
    val toHelper = !owner?.phone.isNullOrBlank() && offer != null
    val phone = if (toHelper) owner?.phone else card.household?.phone?.ifBlank { null }
    val who = if (toHelper) helper else person
    val big = LocalDensity.current.fontScale > 1.25f || who.length > 11
    Column(
        Modifier.fillMaxWidth().background(BB.bg).padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (offer != null && card.needsEva) {
            SlideToConfirm(if (big || helper.length > 8) "Slide on their yes" else "Slide when $helper says yes", onConfirm)
        }
        Text("${possessive(who)} phone ${phone ?: "unknown"}", style = MaterialTheme.typography.bodyMedium)
        val call: @Composable (Modifier) -> Unit = { mod ->
            SecondaryButton("Call $who", mod, enabled = phone != null) {
                phone?.let { context.openContact(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", it, null))) }
            }
        }
        val sms: @Composable (Modifier) -> Unit = { mod ->
            SecondaryButton("Text $who", mod, enabled = phone != null) {
                val body = if (toHelper) SmsDraft.forHelper(owner, offer, card.evaConfirmed)
                else SmsDraft.forNeed(card.need, card.household, offer, owner,
                    if (card.evaConfirmed) Trust.CONFIRMED else card.match.trust, state.now)
                phone?.let {
                    context.openContact(Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", it, null)).putExtra("sms_body", body))
                }
            }
        }
        if (big) {
            call(Modifier.fillMaxWidth())
            sms(Modifier.fillMaxWidth())
        } else Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            call(Modifier.weight(1f))
            sms(Modifier.weight(1f))
        }
    }
}
