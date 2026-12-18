package com.mega.blackoutbuddy.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mega.blackoutbuddy.data.Trust
import com.mega.blackoutbuddy.ui.CardUi
import com.mega.blackoutbuddy.ui.theme.BB
import com.mega.blackoutbuddy.ui.theme.LocalReducedMotion
import com.mega.blackoutbuddy.ui.theme.Motion
import com.mega.blackoutbuddy.ui.theme.Radius

/** "Offered by …" line. Never presents a lead as available. */
fun offerLine(card: CardUi): String {
    val m = card.match
    val owner = card.owner
    return when {
        m.duplicateOf != null -> "Possible duplicate of ${m.duplicateOf}"
        card.resource == null -> if (card.lost) "Lost its match" else "No offer works right now"
        m.trust == Trust.LEAD -> "Lead from ${owner?.name ?: card.resource.householdId}, ${owner?.address ?: "address unknown"}"
        else -> "Offered by ${owner?.name ?: card.resource.householdId}, ${owner?.address ?: "address unknown"}"
    }
}

@Composable
fun MatchCard(card: CardUi, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val reduced = LocalReducedMotion.current
    val pulsing = card.lifeCritical && !card.evaConfirmed

    val pulse = if (pulsing && !reduced) {
        rememberInfiniteTransition(label = "pulse").animateFloat(
            initialValue = 1f,
            targetValue = 0.3f,
            animationSpec = infiniteRepeatable(tween(Motion.PULSE_MS / 2), RepeatMode.Reverse),
            label = "pulseAlpha",
        ).value
    } else 1f

    // Brief highlight when a recompute changed this card.
    val flash = remember { Animatable(0f) }
    LaunchedEffect(card.match.resourceId, card.match.trust) {
        if (card.changed && !reduced) {
            flash.snapTo(1f)
            flash.animateTo(0f, tween(600))
        }
    }

    Row(
        modifier
            .pressScale(interaction)
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(Radius.card))
            .background(lerp(BB.surface, BB.surfaceHigh, flash.value))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
    ) {
        if (card.lifeCritical) {
            Box(
                Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(if (card.evaConfirmed) BB.confirmed else BB.critical.copy(alpha = pulse)),
            )
        }
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    card.household?.name ?: card.need.householdId,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (card.lifeCritical) {
                    Text(card.since, style = MaterialTheme.typography.labelMedium, color = BB.critical)
                }
            }
            Text(card.household?.address ?: "address unknown", style = MaterialTheme.typography.bodySmall, color = BB.textDim)
            Spacer(Modifier.height(8.dp))
            Text(card.need.needType, style = MaterialTheme.typography.labelMedium, color = BB.textDim)
            Text(card.need.details.ifBlank { "No details given" }, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("→", color = BB.textDim, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.width(8.dp))
                Text(offerLine(card), style = MaterialTheme.typography.bodySmall, color = if (card.lost) BB.text else BB.textDim)
            }
            Spacer(Modifier.height(12.dp))
            TrustBadge(card.match.trust, card.lifeCritical, card.evaConfirmed)
        }
    }
}
