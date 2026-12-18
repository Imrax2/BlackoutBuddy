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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.mega.blackoutbuddy.ui.components.TrustBadge
import com.mega.blackoutbuddy.ui.components.pressScale
import com.mega.blackoutbuddy.ui.theme.BB
import com.mega.blackoutbuddy.ui.theme.Motion

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NeedScreen(state: UiState, vm: MainViewModel, onOpenMatch: (String) -> Unit) {
    val households = state.ds.households.filter { it.kind != "place" }
    var who by rememberSaveable { mutableStateOf("H-115") }
    var type by rememberSaveable { mutableStateOf<String?>(null) }
    var details by rememberSaveable { mutableStateOf("") }
    var critical by rememberSaveable { mutableStateOf(false) }
    var posted by rememberSaveable { mutableStateOf<String?>(null) }
    var menu by remember { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val me = state.ds.householdById[who]

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
    ) {
        Text("Post a need", style = MaterialTheme.typography.headlineMedium)
        Text("Tell Eva what you need. Matching runs right away.", style = MaterialTheme.typography.bodySmall, color = BB.textDim)
        Spacer(Modifier.height(16.dp))

        // Who
        Box {
            Row(
                Modifier
                    .clip(CircleShape)
                    .background(BB.surface)
                    .clickable { menu = true }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Posting as ", style = MaterialTheme.typography.bodySmall, color = BB.textDim)
                Text("${me?.name ?: who} · ${me?.address ?: "address unknown"}", style = MaterialTheme.typography.bodySmall)
                Text("  ▾", color = BB.textDim)
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, containerColor = BB.surfaceHigh) {
                households.forEach { h ->
                    DropdownMenuItem(
                        text = { Text("${h.name} · ${h.address}") },
                        onClick = { who = h.householdId; menu = false },
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        Text("What do you need?", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(10.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ResourceTypes.forEach { t -> TypeChip(t, selected = t == type) { type = t } }
        }

        Spacer(Modifier.height(20.dp))
        OutlinedTextField(
            value = details,
            onValueChange = { details = it },
            label = { Text("Details, in your words") },
            placeholder = { Text("e.g. Oxygen concentrator, 300 W") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 2,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = BB.amber,
                unfocusedBorderColor = BB.line,
                focusedLabelColor = BB.amber,
                cursorColor = BB.amber,
            ),
        )

        Spacer(Modifier.height(16.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(BB.surface)
                .clickable { critical = !critical }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("Life-critical", style = MaterialTheme.typography.titleSmall)
                Text("Medicine, a medical device, or someone at risk. Eva confirms by phone.", style = MaterialTheme.typography.bodySmall, color = BB.textDim)
            }
            Switch(
                checked = critical,
                onCheckedChange = { critical = it },
                colors = SwitchDefaults.colors(checkedTrackColor = BB.critical, checkedThumbColor = Color.White),
            )
        }

        Spacer(Modifier.height(20.dp))
        val canSubmit = type != null && details.isNotBlank()
        val interaction = remember { MutableInteractionSource() }
        val bg by animateColorAsState(if (canSubmit) BB.amber else BB.surfaceHigh, Motion.default(), label = "submit")
        Text(
            "Submit",
            style = MaterialTheme.typography.labelLarge,
            color = if (canSubmit) Color.Black else BB.textDim,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .pressScale(interaction)
                .fillMaxWidth()
                .clip(CircleShape)
                .background(bg)
                .clickable(interaction, indication = null, enabled = canSubmit) {
                    focus.clearFocus()
                    posted = vm.postNeed(who, type!!, details, critical)
                    details = ""
                    critical = false
                    type = null
                }
                .padding(vertical = 16.dp),
        )

        Spacer(Modifier.height(20.dp))
        val card = posted?.let { id -> state.cards.firstOrNull { it.need.needId == id } }
        AnimatedContent(
            targetState = card,
            transitionSpec = { (fadeIn(Motion.default()) + slideInVertically(Motion.default()) { it / 6 }) togetherWith fadeOut(Motion.default()) },
            contentKey = { it?.need?.needId },
            label = "result",
        ) { c -> if (c != null) ResultCard(c) { onOpenMatch(c.need.needId) } }
    }
}

@Composable
private fun TypeChip(label: String, selected: Boolean, onClick: () -> Unit) {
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
    val interaction = remember { MutableInteractionSource() }
    Column(
        Modifier
            .pressScale(interaction)
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(BB.surface)
            .clickable(interaction, indication = null, onClick = onOpen)
            .padding(16.dp),
    ) {
        Text(headline(c), style = MaterialTheme.typography.titleMedium)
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
        Text("See details", style = MaterialTheme.typography.labelLarge, color = BB.amber)
    }
}
