package com.mega.blackoutbuddy.ui.board

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import com.mega.blackoutbuddy.R
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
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
import com.mega.blackoutbuddy.ui.theme.LocalReducedMotion
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mega.blackoutbuddy.ui.CardUi
import com.mega.blackoutbuddy.ui.UiState
import com.mega.blackoutbuddy.ui.components.Dot
import com.mega.blackoutbuddy.ui.components.EmptyState
import com.mega.blackoutbuddy.ui.components.MatchCard
import com.mega.blackoutbuddy.ui.components.OfflinePill
import com.mega.blackoutbuddy.ui.components.NoticeBanner
import com.mega.blackoutbuddy.ui.components.StormNotice
import com.mega.blackoutbuddy.ui.components.StreetBars
import com.mega.blackoutbuddy.ui.components.linkedNames
import com.mega.blackoutbuddy.ui.components.firstName
import com.mega.blackoutbuddy.ui.components.pressScale
import com.mega.blackoutbuddy.ui.components.staggerIn
import com.mega.blackoutbuddy.ui.components.streetRows
import com.mega.blackoutbuddy.ui.components.typeLabel
import com.mega.blackoutbuddy.ui.theme.BB
import com.mega.blackoutbuddy.ui.theme.MonoStyle
import com.mega.blackoutbuddy.ui.theme.Motion
import java.time.format.DateTimeFormatter
import java.util.Locale

private val clockFmt = DateTimeFormatter.ofPattern("EEE d MMM · HH:mm", Locale.UK)

/** How a card is drawn on Board B. */
enum class CardForm { URGENT, COMPACT, LIST }

/** The Board B pieces, worked out from UiState. Read-only. */
data class BoardPlan(
    val needEva: List<CardUi>,
    val urgent: CardUi?,
    val next: CardUi?,
    val rest: List<CardUi>,
)

fun boardPlan(state: UiState): BoardPlan {
    val needEva = state.cards.filter { it.needsEva }
    val urgent = needEva.firstOrNull()
    val next = needEva.drop(1).firstOrNull { it.lifeCritical }
    val shown = setOfNotNull(urgent?.need?.needId, next?.need?.needId)
    return BoardPlan(needEva, urgent, next, state.cards.filter { it.need.needId !in shown })
}

/** "Both are life-critical. Start with Mira." Built from the real cards only. */
private fun heroLine(plan: BoardPlan): String {
    val n = plan.needEva.size
    if (n == 0) return "Every match is confirmed or doesn't need you."
    val critical = plan.needEva.count { it.lifeCritical }
    val start = plan.urgent?.let { "Start with ${firstName(it.household, it.need.householdId)}." }.orEmpty()
    return when {
        critical == 0 -> "None are life-critical. $start"
        critical == n && n == 1 -> "It's life-critical. $start"
        critical == n && n == 2 -> "Both are life-critical. $start"
        critical == n -> "All are life-critical. $start"
        else -> "$critical ${if (critical == 1) "is" else "are"} life-critical. $start"
    }.trim()
}

@Composable
fun BoardList(
    state: UiState,
    onOpen: (String) -> Unit,
    onPostNeed: () -> Unit,
    onClockTap: () -> Unit,
    renderCard: @Composable (index: Int, card: CardUi, form: CardForm, modifier: Modifier) -> Unit = { _, card, form, mod ->
        MatchCard(
            card = card,
            onClick = { onOpen(card.need.needId) },
            modifier = mod,
            compact = form == CardForm.COMPACT,
            action = if (form == CardForm.URGENT) "Review and confirm" else null,
        )
    },
    listState: LazyListState = rememberLazyListState(),
    topBarEnd: @Composable () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val plan = boardPlan(state)
    var expanded by rememberSaveable { mutableStateOf(false) }

    Box(modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = top + 12.dp, bottom = 128.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (!state.online) {
                item(key = "offline") { OfflinePill(state.dataAsOf, Modifier.animateItem()) }
            }
            item(key = "top") { TopRow(state, onClockTap, topBarEnd) }
            if (!state.now.isBefore(StormNotice.at)) {
                item(key = "notice") { NoticeBanner(StormNotice, Modifier.animateItem().padding(top = 4.dp, bottom = 8.dp)) }
            }
            item(key = "hero") { Hero(plan, heroLine(plan)) }
            item(key = "streets") { StreetBars(streetRows(state), Modifier.padding(top = 16.dp, bottom = 14.dp)) }
    
            if (state.cards.isEmpty()) {
                item(key = "empty") { EmptyState("No active needs right now", "Post a need", onPostNeed) }
            }
            plan.urgent?.let { c ->
                item(key = c.need.needId) { renderCard(0, c, CardForm.URGENT, Modifier.animateItem().staggerIn(0)) }
            }
            plan.next?.let { c ->
                item(key = c.need.needId) { renderCard(1, c, CardForm.COMPACT, Modifier.animateItem().staggerIn(1)) }
            }
            item(key = "summary") {
                SummaryRow(
                    matched = state.counts.matched,
                    waiting = state.waiting.size,
                    more = plan.rest.size,
                    expanded = expanded,
                    onToggle = { expanded = !expanded },
                    modifier = Modifier.animateItem(),
                )
            }
            if (expanded) {
                itemsIndexed(plan.rest, key = { _, c -> c.need.needId }) { i, card ->
                    renderCard(i + 2, card, CardForm.LIST, Modifier.animateItem().staggerIn(i))
                }
                item(key = "waiting") { Waiting(state, Modifier.animateItem()) }
            }
        }
        // Keep scrolled cards out from under the status bar.
        Box(Modifier.fillMaxWidth().height(top).background(BB.bg))
    }
}

@Composable
private fun TopRow(state: UiState, onClockTap: () -> Unit, end: @Composable () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(colorResource(R.color.mascot_lime))) {
            Image(painterResource(R.drawable.ic_launcher_foreground), "BlackoutBuddy", Modifier.fillMaxSize().scale(1.5f))
        }
        Spacer(Modifier.width(10.dp))
        // Title and clock share a FlowRow: at large text sizes the clock drops under the title.
        @OptIn(ExperimentalLayoutApi::class)
        FlowRow(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
        Text(
            "Linden Hill",
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold),
            softWrap = false,
            modifier = Modifier.padding(end = 12.dp).defaultMinSize(minHeight = 48.dp).wrapContentHeight(Alignment.CenterVertically),
        )
        // Demo clock. Tapping it opens the debug sheet (time travel + AI log).
        Text(
            state.now.format(clockFmt),
            style = MonoStyle.meta,
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .clip(CircleShape)
                .clickable(onClickLabel = "Open demo clock", role = Role.Button, onClick = onClockTap)
                .padding(horizontal = 10.dp, vertical = 15.dp),
        )
        }
        Spacer(Modifier.width(6.dp))
        end()
    }
}

/** HeroNumber: 112sp mono. Blue with a soft glow when someone needs Eva, text colour at zero. */
@Composable
private fun Hero(plan: BoardPlan, line: String) {
    val n = plan.needEva.size
    val reduced = LocalReducedMotion.current
    val color by animateColorAsState(if (n > 0) BB.blue else BB.text, Motion.default(), label = "heroColor")
    val glow by animateFloatAsState(if (n > 0) 1f else 0f, Motion.default(), label = "heroGlow")
    Column(Modifier.fillMaxWidth().padding(top = 22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        AnimatedContent(
            targetState = n,
            transitionSpec = {
                if (reduced) return@AnimatedContent fadeIn(tween(120)) togetherWith fadeOut(tween(120))
                val up = targetState > initialState
                (slideInVertically(Motion.default()) { if (up) it / 3 else -it / 3 } + fadeIn(Motion.default())) togetherWith
                    (slideOutVertically(Motion.default()) { if (up) -it / 3 else it / 3 } + fadeOut(Motion.default()))
            },
            label = "hero",
        ) { value ->
            Text(
                "$value",
                style = MonoStyle.hero.copy(
                    color = color,
                    shadow = Shadow(BB.blueGlow.copy(alpha = BB.blueGlow.alpha * glow), blurRadius = 60f),
                ),
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            when (n) {
                0 -> "Nobody needs you right now"
                1 -> "person needs you now"
                else -> "people need you now"
            },
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(6.dp))
        Text(line, style = MaterialTheme.typography.bodySmall, color = BB.textDim, textAlign = TextAlign.Center)
    }
}

/** "5 matched · 3 waiting if power goes out". Tap opens the full list and the Waiting section. */
@Composable
private fun SummaryRow(matched: Int, waiting: Int, more: Int, expanded: Boolean, onToggle: () -> Unit, modifier: Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val angle by animateFloatAsState(if (expanded) 180f else 0f, Motion.default(), label = "chevron")
    Row(
        modifier
            .padding(top = 4.dp)
            .pressScale(interaction)
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(CircleShape)
            .clickable(interaction, indication = null, role = Role.Button, onClickLabel = if (expanded) "Hide the full list" else "Show the full list", onClick = onToggle)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Text(
            "$matched confirmed · $waiting waiting if power goes out",
            style = MaterialTheme.typography.bodySmall,
            color = BB.textDim,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (more > 0 || waiting > 0) {
            Spacer(Modifier.width(6.dp))
            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = BB.textDim, modifier = Modifier.rotate(angle))
        }
    }
}

@Composable
private fun Waiting(state: UiState, modifier: Modifier = Modifier) {
    var open by rememberSaveable { mutableStateOf(false) }
    val angle by animateFloatAsState(if (open) 180f else 0f, Motion.default(), label = "chevron")
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(BB.surface),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(interaction, indication = null, role = Role.Button) { open = !open }
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Waiting", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.width(8.dp))
                    Text("${state.waiting.size}", style = MonoStyle.meta)
                }
                Text("Needed only if their street loses power", style = MaterialTheme.typography.bodySmall, color = BB.textDim)
            }
            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = if (open) "Collapse" else "Expand", tint = BB.textDim, modifier = Modifier.rotate(angle))
        }
        AnimatedVisibility(
            visible = open,
            enter = expandVertically(Motion.default()) + fadeIn(Motion.default()),
            exit = shrinkVertically(Motion.default()) + fadeOut(Motion.default()),
        ) {
            Column(Modifier.padding(start = 18.dp, end = 18.dp, bottom = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (state.waiting.isEmpty()) {
                    Text("Nothing waiting.", style = MaterialTheme.typography.bodySmall, color = BB.textDim)
                }
                state.waiting.forEach { (need, h) ->
                    val zone = h?.let { state.ds.zoneById[it.zone] }
                    Row(verticalAlignment = Alignment.Top) {
                        Dot(if (need.lifeCritical) BB.critical else BB.textDim, Modifier.padding(top = 8.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                linkedNames("${firstName(h, need.householdId)} · ${typeLabel(need.needType)}", h),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Text(
                                "${need.details.ifBlank { "No details" }} · ${zone?.streets ?: "zone unknown"} has power now",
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
