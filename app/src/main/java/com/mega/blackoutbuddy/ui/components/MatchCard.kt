package com.mega.blackoutbuddy.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mega.blackoutbuddy.data.Trust
import com.mega.blackoutbuddy.ui.CardUi
import com.mega.blackoutbuddy.ui.theme.BB
import com.mega.blackoutbuddy.ui.theme.LocalReducedMotion
import com.mega.blackoutbuddy.ui.theme.MonoStyle
import com.mega.blackoutbuddy.ui.theme.Motion
import com.mega.blackoutbuddy.ui.theme.Radius

/** Old one-line offer text, kept for callers outside the card. */
fun offerLine(card: CardUi): String = offerName(card).replaceFirstChar { it.uppercase() }

/** 1 -> 0.45 alpha every 1.4 s while a life-critical match waits for Eva. 1f when off. */
@Composable
fun criticalPulse(active: Boolean): Float {
    val reduced = LocalReducedMotion.current
    if (!active || reduced) return 1f
    return rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 1f,
        targetValue = 0.45f,
        animationSpec = infiniteRepeatable(tween(Motion.PULSE_MS / 2), RepeatMode.Reverse),
        label = "pulseAlpha",
    ).value
}

/** Status dot + its word. Colour is never alone. */
@Composable
fun StatusLine(card: CardUi, modifier: Modifier = Modifier) {
    val pulsing = card.lifeCritical && !card.evaConfirmed
    val a = criticalPulse(pulsing)
    val (dot, word, wordColor) = when {
        card.lifeCritical -> Triple(if (card.evaConfirmed) BB.confirmed else BB.critical, "Life-critical", BB.criticalText)
        card.match.trust == Trust.LEAD -> Triple(BB.lead, typeLabel(card.need.needType), BB.textDim)
        card.match.resourceId == null -> Triple(BB.textDim, typeLabel(card.need.needType), BB.textDim)
        else -> Triple(BB.blue, typeLabel(card.need.needType), BB.textDim)
    }
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(8.dp)
                .then(if (pulsing) Modifier.glowCircle(BB.critical.copy(alpha = 0.5f), 8.dp, a) else Modifier)
                .graphicsLayer { alpha = a }
                .clip(CircleShape)
                .background(dot),
        )
        Spacer(Modifier.width(8.dp))
        val text = if (card.lifeCritical) "Life-critical" else word
        Text(text, style = MaterialTheme.typography.labelMedium, color = wordColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * Match card. Full form: status + age, sentence title, From → To, badge + place.
 * Compact form (second and later critical cards): status, title and age on two short rows.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MatchCard(
    card: CardUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    /** Big blue button at the bottom ("Review and confirm"). Opens the same detail. */
    action: String? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val reduced = LocalReducedMotion.current

    // Brief highlight when a recompute changed this card.
    val flash = remember { Animatable(0f) }
    LaunchedEffect(card.match.resourceId, card.match.trust) {
        if (card.changed && !reduced) {
            flash.snapTo(1f)
            flash.animateTo(0f, tween(600))
        }
    }
    val shape = RoundedCornerShape(Radius.card)
    val border = if (card.lifeCritical && !card.evaConfirmed) BB.criticalBorder else Color.Transparent

    Column(
        modifier
            .pressScale(interaction)
            .fillMaxWidth()
            .clip(shape)
            .background(lerp(BB.surface, BB.surfaceHigh, flash.value))
            .border(1.dp, border, shape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = if (compact) 14.dp else 16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StatusLine(card, Modifier.weight(1f))
            Text(card.since, style = MonoStyle.meta)
        }
        Spacer(Modifier.height(if (compact) 4.dp else 8.dp))
        Text(
            linkedNames(needTitle(card), card.household),
            style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (compact) {
            Spacer(Modifier.height(2.dp))
            Text(
                linkedNames(offerName(card).replaceFirstChar { it.uppercase() }, card.owner),
                style = MaterialTheme.typography.bodySmall,
                color = BB.textDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            return@Column
        }
        Spacer(Modifier.height(4.dp))
        Text(linkedNames(fromTo(card), card.household, card.owner), style = MaterialTheme.typography.bodySmall, color = if (card.lost) BB.text else BB.textDim)
        Spacer(Modifier.height(12.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            TrustBadge(card.match.trust, card.lifeCritical, card.evaConfirmed)
            val place = offerPlace(card)
            if (place.isNotEmpty()) Text(place, style = MonoStyle.meta)
        }
        if (action != null) {
            Spacer(Modifier.height(14.dp))
            PrimaryButton(action, onClick = onClick)
        }
    }
}
