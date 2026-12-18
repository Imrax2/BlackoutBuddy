package com.mega.blackoutbuddy.ui.need
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.mega.blackoutbuddy.ai.IntakeReview
import com.mega.blackoutbuddy.ui.components.HouseLinks
import com.mega.blackoutbuddy.ui.components.linkedNames
import com.mega.blackoutbuddy.ui.components.EvidenceChip
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mega.blackoutbuddy.ui.detail.MatchDetail
import com.mega.blackoutbuddy.ui.components.SecondaryButton
import com.mega.blackoutbuddy.ui.components.WarningRow
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mega.blackoutbuddy.data.ResourceTypes
import com.mega.blackoutbuddy.data.Trust
import com.mega.blackoutbuddy.ui.CardUi
import com.mega.blackoutbuddy.ui.MainViewModel
import com.mega.blackoutbuddy.ui.UiState
import com.mega.blackoutbuddy.ui.components.PrimaryButton
import com.mega.blackoutbuddy.ui.components.SurfaceCard
import com.mega.blackoutbuddy.ui.components.TrustBadge
import com.mega.blackoutbuddy.ui.components.pressScale
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.sp
import com.mega.blackoutbuddy.ui.components.TextSizeButton
import com.mega.blackoutbuddy.ui.components.glow
import com.mega.blackoutbuddy.ui.map.drawTypeGlyph
import com.mega.blackoutbuddy.ui.theme.BB
import com.mega.blackoutbuddy.ui.theme.Motion

/** Plain words a resident would use for each need type. The stored type stays the data value. */
private fun tileLabel(type: String): String = when (type) {
    "medicine cooling" -> "Keep medicine cold"
    "power for a medical device" -> "Power a medical device"
    "food cooling" -> "Keep food cold"
    "phone charging" -> "Charge a phone"
    "drinking water" -> "Drinking water"
    "warm room" -> "A warm room"
    "hot meals" -> "A hot meal"
    else -> type.replaceFirstChar { it.uppercase() }
}

@Composable
fun NeedScreen(state: UiState, vm: MainViewModel) {
    var reading by rememberSaveable { mutableStateOf<String?>(null) }
    val households = state.ds.households.filter { it.kind != "place" }
    var who by rememberSaveable { mutableStateOf("H-115") }
    var type by rememberSaveable { mutableStateOf<String?>(null) }
    var details by rememberSaveable { mutableStateOf("") }
    var critical by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var posted by rememberSaveable { mutableStateOf<String?>(null) }
    var menu by remember { mutableStateOf(false) }
    var review by rememberSaveable { mutableStateOf<IntakeReview?>(null) }
    var pending by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val online = state.online && vm.intakeConfigured
    val scroll = rememberScrollState()
    val focus = LocalFocusManager.current
    val me = state.ds.householdById[who]

    fun editText(text: String) {
        pending = false
        failed = false
        if (review != null) {
            type = null
            critical = null
            review = null
        }
        posted = null
        details = text
    }

    // Changing the message, household, connectivity or manual choices cancels stale requests.
    LaunchedEffect(pending, details, who, online) {
        if (!pending) return@LaunchedEffect
        val result = if (online) vm.understand(details) else null
        pending = false
        failed = result == null
        review = result
        type = result?.needType
        critical = result?.treatAsCritical
    }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(scroll)
            .navigationBarsPadding()
            .imePadding()
            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 120.dp),
    ) {
        // Address line (tap to post as another household: demo only) + Aa
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                Text(
                    me?.address?.ifBlank { null } ?: "Address unknown",
                    style = MaterialTheme.typography.bodySmall,
                    color = BB.textDim,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(CircleShape)
                        .clickable(onClickLabel = "Post as another household") { menu = true }
                        .padding(vertical = 13.dp),
                )
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, containerColor = BB.surfaceHigh) {
                    households.forEach { h ->
                        DropdownMenuItem(
                            text = { Text("${h.name} · ${h.address}") },
                            onClick = { pending = false; posted = null; who = h.householdId; menu = false },
                        )
                    }
                }
            }
            TextSizeButton()
        }

        Spacer(Modifier.height(12.dp))
        val card = posted?.let { id -> state.cards.firstOrNull { it.need.needId == id } }
        LaunchedEffect(card?.need?.needId) {
            if (card != null && details.isEmpty()) scroll.scrollTo(0)
        }
        HouseLinks(state, who, onOpenMatch = { reading = it }) {
            AnimatedContent(
                targetState = card,
                transitionSpec = { (fadeIn(Motion.default()) + slideInVertically(Motion.default()) { it / 6 }) togetherWith fadeOut(Motion.default()) },
                contentKey = { it?.need?.needId },
                label = "result",
            ) { c -> if (c != null) ResultCard(c) { reading = c.need.needId } }
            state.cards.firstOrNull { it.need.needId == reading }?.let { selected ->
                Dialog(onDismissRequest = { reading = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
                    MatchDetail(selected, state, state.ai[selected.need.needId], onClose = { reading = null },
                        onConfirm = {}, onUndo = {}, resident = true)
                }
            }
        }
        if (card != null) Spacer(Modifier.height(20.dp))
        Text("What do you need?", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.semantics { heading() })
        Spacer(Modifier.height(14.dp))
        OutlinedTextField(
            value = details,
            onValueChange = ::editText,
            placeholder = { Text("Tell us what you need, in your own words", color = BB.textDim) },
            textStyle = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.fillMaxWidth(),
            minLines = 4,
            maxLines = 8,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = BB.blue,
                unfocusedBorderColor = BB.line,
                focusedContainerColor = BB.surface,
                unfocusedContainerColor = BB.surface,
                cursorColor = BB.blue,
            ),
        )

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            SpeechInput(
                onText = { editText(listOf(details.trimEnd(), it).filter(String::isNotBlank).joinToString(" ")) },
                onMessage = vm::showToast,
            )
        }
        if (!online || failed) WarningRow("AI offline, pick the type yourself")
        if (online) {
            SecondaryButton(
                if (pending) "Reading…" else "Understand",
                Modifier.fillMaxWidth().padding(vertical = 8.dp),
                enabled = !pending && details.isNotBlank(),
            ) {
                focus.clearFocus()
                pending = true
            }
        }
        review?.let { IntakeCard(it, type, critical) }
        Spacer(Modifier.height(12.dp))
        ResourceTypes.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(bottom = 10.dp)) {
                pair.forEach { t -> NeedTile(t, tileLabel(t), t == type, Modifier.weight(1f)) { pending = false; type = t } }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }

        Spacer(Modifier.height(10.dp))
        Text("Is someone's health at risk?", style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(10.dp))
        Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ChoicePill("Yes", critical == true, danger = true, modifier = Modifier.weight(1f)) { pending = false; critical = true }
            ChoicePill("No", critical == false, danger = false, modifier = Modifier.weight(1f)) { pending = false; critical = false }
        }
        if (critical == true) {
            Text(
                "Eva treats this as life-critical and calls you herself.",
                style = MaterialTheme.typography.bodySmall,
                color = BB.criticalText,
                modifier = Modifier.padding(top = 8.dp),
            )
        }

        Spacer(Modifier.height(22.dp))
        val canSubmit = !pending && type != null && details.isNotBlank() && critical != null
        PrimaryButton("Submit", enabled = canSubmit, height = 60.dp) {
            focus.clearFocus()
            posted = vm.postNeed(who, type!!, details, critical == true)
            review = null
            failed = false
            details = ""
            critical = null
            type = null
        }
        Spacer(Modifier.height(10.dp))
        Text(
            "Eva calls you back. Nothing is promised until she does.",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Normal),
            color = BB.textDim,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun IntakeCard(review: IntakeReview, type: String?, critical: Boolean?) {
    SurfaceCard {
        Text("Check your request", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(10.dp))
        Text("Need · ${type?.let(::tileLabel) ?: "Unclear"}", style = MaterialTheme.typography.bodyLarge)
        if (type == review.needType) review.typeQuote?.let { EvidenceChip("from: '$it'") }
        else Text("Chosen by you", style = MaterialTheme.typography.bodySmall, color = BB.textDim)
        Spacer(Modifier.height(10.dp))
        val safety = when {
            critical == false -> "No"
            review.lifeCritical == null -> "Unclear · treated as yes until Eva checks"
            else -> "Yes"
        }
        Text("Life-critical · $safety", style = MaterialTheme.typography.bodyLarge)
        if (critical == review.lifeCritical) review.riskQuote?.let { EvidenceChip("from: '$it'") }
        else if (critical != review.treatAsCritical) Text("Chosen by you", style = MaterialTheme.typography.bodySmall, color = BB.textDim)
        Spacer(Modifier.height(10.dp))
        Text("Details", style = MaterialTheme.typography.bodyLarge)
        EvidenceChip("from: '${review.details}'")
        review.question?.let {
            Text(
                it, style = MaterialTheme.typography.bodyLarge, color = BB.blue,
                modifier = Modifier.padding(top = 12.dp).background(BB.blueTint, RoundedCornerShape(16.dp)).padding(14.dp),
            )
        }
    }
}

/** NeedTile: 84dp, radius 20, icon top-left, 16sp 700 label bottom. Selected = 2dp blue border, blue tint, faint glow. */
@Composable
private fun NeedTile(type: String, label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(20.dp)
    val bg by animateColorAsState(if (selected) BB.blueTint else BB.surface, Motion.default(), label = "tileBg")
    val iconColor by animateColorAsState(if (selected) BB.blue else BB.textDim, Motion.default(), label = "tileIcon")
    Column(
        modifier
            .pressScale(interaction)
            .defaultMinSize(minHeight = 84.dp)
            .then(if (selected) Modifier.glow(BB.blueGlow, 22.dp, 20.dp) else Modifier)
            .clip(shape)
            .background(bg)
            .border(if (selected) 2.dp else 1.dp, if (selected) BB.blue else BB.sheetLine, shape)
            .selectable(selected, interaction, indication = null, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Canvas(Modifier.size(22.dp)) { drawTypeGlyph(type, center, size.minDimension / 2f, iconColor) }
        Spacer(Modifier.height(10.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 16.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, lineHeight = 20.sp))
    }
}

/** Yes / No pill. "Yes" to a health risk uses the critical style. */
@Composable
private fun ChoicePill(label: String, selected: Boolean, danger: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val bg by animateColorAsState(
        when {
            selected && danger -> Color(0xFF2A1213)
            selected -> BB.blueTint
            else -> BB.surface
        },
        Motion.default(),
        label = "pillBg",
    )
    val (border, text) = when {
        selected && danger -> BB.critical to BB.criticalText
        selected -> BB.blue to BB.blue
        else -> BB.line to BB.text
    }
    Text(
        label,
        style = MaterialTheme.typography.titleSmall,
        color = text,
        textAlign = TextAlign.Center,
        modifier = modifier
            .pressScale(interaction)
            .defaultMinSize(minHeight = 56.dp)
            .clip(CircleShape)
            .background(bg)
            .border(if (selected) 2.dp else 1.dp, border, CircleShape)
            .selectable(selected, interaction, indication = null, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 16.dp),
    )
}

/** "You're matched to Ben, flat 1" only for a confirmed, non-life-critical match. Otherwise "Eva is checking". */
private fun headline(c: CardUi): String {
    val o = c.owner
    if (c.match.trust == Trust.CONFIRMED && o != null) {
        val first = if (o.kind == "place") o.name else o.name.substringBefore(" ")
        val flat = o.address.substringAfter(", ", "").ifBlank { o.address }
        return "You're matched to $first, $flat"
    }
    return "Eva is checking"
}

@Composable
private fun ResultCard(c: CardUi, onOpen: () -> Unit) {
    SurfaceCard(onClick = onOpen) {
        Text(linkedNames(headline(c), c.owner), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        val sub = when {
            c.match.trust == Trust.CONFIRMED -> c.match.reason
            c.resource == null -> "No offer of this type works right now. Eva will call you."
            c.match.trust == Trust.LEAD -> "Someone may be able to help, but it isn't confirmed yet. Eva will call you."
            else -> "There's a possible match. Eva will call you to confirm before you rely on it."
        }
        Text(sub, style = MaterialTheme.typography.bodySmall, color = BB.textDim)
        Spacer(Modifier.height(10.dp))
        TrustBadge(c.match.trust, c.lifeCritical, c.evaConfirmed)
        Spacer(Modifier.height(8.dp))
        Text("See details", style = MaterialTheme.typography.labelLarge, color = BB.blue)
    }
}
