package com.mega.blackoutbuddy.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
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

/** Badge look: status colour behind (16-20%), readable text colour in front. */
data class BadgeLook(val label: String, val fill: Color, val text: Color)

fun badgeLook(trust: Trust, lifeCritical: Boolean, evaConfirmed: Boolean): BadgeLook = when {
    evaConfirmed -> BadgeLook("Confirmed by Eva", BB.confirmed.copy(alpha = 0.18f), BB.confirmedText)
    trust == Trust.EVA_MUST_CONFIRM -> BadgeLook("Eva must confirm", BB.amberTint, BB.amber)
    trust == Trust.CONFIRMED -> BadgeLook("Confirmed", BB.confirmed.copy(alpha = 0.18f), BB.confirmedText)
    trust == Trust.LEAD -> BadgeLook("Lead · not promised", BB.lead.copy(alpha = 0.18f), BB.leadText)
    trust == Trust.UNCLEAR -> BadgeLook("Unclear", BB.unclear.copy(alpha = 0.16f), BB.unclearText)
    lifeCritical -> BadgeLook("No match", BB.critical.copy(alpha = 0.18f), BB.criticalText)
    else -> BadgeLook("No match", BB.surfaceHigh, BB.textDim)
}

/** Old shape kept for callers that only need label + a colour. */
fun badgeFor(trust: Trust, lifeCritical: Boolean, evaConfirmed: Boolean): Pair<String, Color> =
    badgeLook(trust, lifeCritical, evaConfirmed).let { it.label to it.text }

/** Trust badge pill, 13sp 600. Crossfades when the trust changes. Colour is never alone: it always has a word. */
@Composable
fun TrustBadge(trust: Trust, lifeCritical: Boolean, evaConfirmed: Boolean, modifier: Modifier = Modifier) {
    val look = badgeLook(trust, lifeCritical, evaConfirmed)
    val fill by animateColorAsState(look.fill, Motion.default(), label = "badgeFill")
    val text by animateColorAsState(look.text, Motion.default(), label = "badgeText")
    Box(
        modifier
            .clip(CircleShape)
            .background(fill)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        AnimatedContent(
            targetState = look.label,
            transitionSpec = { fadeIn(Motion.default()) togetherWith fadeOut(Motion.default()) },
            label = "badgeLabel",
        ) { Text(it, color = text, style = MaterialTheme.typography.labelMedium) }
    }
}

/** Generic pill: [color] at 18% behind, [textColor] in front. */
@Composable
fun Pill(color: Color, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.18f))
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) { content() }
}

@Composable
fun SmallPill(text: String, color: Color, modifier: Modifier = Modifier, textColor: Color = color) {
    Pill(color, modifier) { Text(text, color = textColor, style = MaterialTheme.typography.labelMedium) }
}
