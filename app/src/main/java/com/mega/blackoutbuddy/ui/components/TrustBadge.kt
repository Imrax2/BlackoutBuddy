package com.mega.blackoutbuddy.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.mega.blackoutbuddy.data.Trust
import com.mega.blackoutbuddy.ui.theme.BB
import com.mega.blackoutbuddy.ui.theme.Motion

fun badgeFor(trust: Trust, lifeCritical: Boolean, evaConfirmed: Boolean): Pair<String, Color> = when {
    evaConfirmed -> "Confirmed by Eva" to BB.confirmed
    trust == Trust.EVA_MUST_CONFIRM -> "Eva must confirm" to BB.critical
    trust == Trust.CONFIRMED -> "Confirmed" to BB.confirmed
    trust == Trust.LEAD -> "Lead · not promised" to BB.lead
    trust == Trust.UNCLEAR -> "Unclear" to BB.unclear
    lifeCritical -> "No match" to BB.critical
    else -> "No match" to BB.textDim
}

/** Badge: colour at 20% alpha behind, full colour text. Crossfades when the trust changes. */
@Composable
fun TrustBadge(trust: Trust, lifeCritical: Boolean, evaConfirmed: Boolean, modifier: Modifier = Modifier) {
    val (label, target) = badgeFor(trust, lifeCritical, evaConfirmed)
    val color by animateColorAsState(target, Motion.default(), label = "badge")
    Pill(color = color, modifier = modifier) {
        AnimatedContent(
            targetState = label,
            transitionSpec = { fadeIn(Motion.default()) togetherWith fadeOut(Motion.default()) },
            label = "badgeText",
        ) { Text(it, color = color, style = MaterialTheme.typography.labelMedium) }
    }
}

@Composable
fun Pill(color: Color, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    androidx.compose.foundation.layout.Box(
        modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.2f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) { content() }
}

@Composable
fun SmallPill(text: String, color: Color, modifier: Modifier = Modifier) {
    Pill(color, modifier) { Text(text, color = color, style = MaterialTheme.typography.labelMedium) }
}
