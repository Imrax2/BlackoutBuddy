package com.mega.blackoutbuddy.ui.board

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.dp
import com.mega.blackoutbuddy.ui.CardUi
import com.mega.blackoutbuddy.ui.UiState
import com.mega.blackoutbuddy.ui.components.Counters
import com.mega.blackoutbuddy.ui.components.Dot
import com.mega.blackoutbuddy.ui.components.EmptyState
import com.mega.blackoutbuddy.ui.components.MatchCard
import com.mega.blackoutbuddy.ui.components.OfflinePill
import com.mega.blackoutbuddy.ui.components.staggerIn
import com.mega.blackoutbuddy.ui.theme.BB
import com.mega.blackoutbuddy.ui.theme.Motion
import java.time.format.DateTimeFormatter
import java.util.Locale

private val clockFmt = DateTimeFormatter.ofPattern("EEE d MMM · HH:mm", Locale.UK)

@Composable
fun BoardList(
    state: UiState,
    onOpen: (String) -> Unit,
    onPostNeed: () -> Unit,
    onClockTap: () -> Unit,
    cardModifier: @Composable (CardUi) -> Modifier = { Modifier },
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier,
) {
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = top + 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (!state.online) {
            item(key = "offline") { OfflinePill(state.dataAsOf, Modifier.animateItem()) }
        }
        item(key = "header") { Header(state, onClockTap) }
        item(key = "counters") {
            Counters(
                listOf(
                    Triple("Active needs", state.counts.active, BB.text),
                    Triple("Matched", state.counts.matched, BB.text),
                    Triple("Need Eva", state.counts.needEva, if (state.counts.needEva > 0) BB.amber else BB.text),
                ),
            )
        }
        if (state.cards.isEmpty()) {
            item(key = "empty") {
                EmptyState("No active needs right now", "Post a need", onPostNeed)
            }
        }
        itemsIndexed(state.cards, key = { _, c -> c.need.needId }) { i, card ->
            MatchCard(
                card = card,
                onClick = { onOpen(card.need.needId) },
                modifier = Modifier
                    .animateItem()
                    .staggerIn(i)
                    .then(cardModifier(card)),
            )
        }
        item(key = "waiting") { Waiting(state, Modifier.animateItem()) }
    }
}

@Composable
private fun Header(state: UiState, onClockTap: () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Linden Hill", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            Text(
                state.now.format(clockFmt),
                style = MaterialTheme.typography.labelMedium,
                color = BB.textDim,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(BB.surface)
                    .clickable(onClick = onClockTap)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
        Spacer(Modifier.height(6.dp))
        state.statusLines.forEach { line ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Dot(if (state.anyDark) BB.textDim else BB.amber)
                Spacer(Modifier.width(8.dp))
                Text(line, style = MaterialTheme.typography.bodySmall, color = BB.textDim)
            }
        }
    }
}

@Composable
private fun Waiting(state: UiState, modifier: Modifier = Modifier) {
    var open by rememberSaveable { mutableStateOf(false) }
    val angle by animateFloatAsState(if (open) 180f else 0f, Motion.default(), label = "chevron")
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(BB.surface),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(interaction, indication = null) { open = !open }
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("Waiting · ${state.waiting.size}", style = MaterialTheme.typography.titleMedium)
                Text("Needed only if their street loses power", style = MaterialTheme.typography.bodySmall, color = BB.textDim)
            }
            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = if (open) "Collapse" else "Expand", tint = BB.textDim, modifier = Modifier.rotate(angle))
        }
        AnimatedVisibility(
            visible = open,
            enter = expandVertically(Motion.default()) + fadeIn(Motion.default()),
            exit = shrinkVertically(Motion.default()) + fadeOut(Motion.default()),
        ) {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (state.waiting.isEmpty()) {
                    Text("Nothing waiting.", style = MaterialTheme.typography.bodySmall, color = BB.textDim)
                }
                state.waiting.forEach { (need, h) ->
                    val zone = h?.let { state.ds.zoneById[it.zone] }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Dot(if (need.lifeCritical) BB.critical else BB.textDim)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("${h?.name ?: need.householdId} · ${need.needType}", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "${need.details.ifBlank { "No details" }} · ${zone?.streets ?: "zone unknown"} has power",
                                style = MaterialTheme.typography.bodySmall,
                                color = BB.textDim,
                            )
                        }
                    }
                }
            }
        }
    }
}

