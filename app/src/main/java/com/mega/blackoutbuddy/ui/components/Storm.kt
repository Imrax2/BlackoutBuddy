package com.mega.blackoutbuddy.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mega.blackoutbuddy.data.Times
import com.mega.blackoutbuddy.data.Zone
import com.mega.blackoutbuddy.ui.CardUi
import com.mega.blackoutbuddy.ui.theme.BB
import com.mega.blackoutbuddy.ui.theme.MonoStyle
import java.time.Duration
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/*
 * Storm wording. The operator only gives an earliest time for power to come back,
 * so expected_back is always shown as "at the earliest", never as a promise.
 */

private val backFmt = DateTimeFormatter.ofPattern("d MMM, HH:mm", Locale.UK)

/** "21 Dec, 12:00 at the earliest", or "unknown". */
fun backText(z: Zone?): String {
    val t = z?.expectedBack?.let { Times.parse(it) } ?: return "unknown"
    return "${t.format(backFmt)} at the earliest"
}

/** "3d 0h" until power is back at the earliest, or null when unknown or already past. */
private fun untilBack(z: Zone?, now: LocalDateTime): Duration? {
    val t = z?.expectedBack?.let { Times.parse(it) } ?: return null
    val d = Duration.between(now, t)
    return if (d.isNegative) null else d
}

private fun Duration.words(): String {
    val d = toDays()
    val h = toHours() % 24
    return if (d > 0) "${d}d ${h}h" else "${h}h ${toMinutes() % 60}m"
}

private val PER_DAY = Regex("""(\d+)\s*(?:l|litres?|liters?)\s*(?:a|per|/)\s*day""", RegexOption.IGNORE_CASE)
private val LITRES = Regex("""(\d+)\s*(?:l|litres?|liters?)\b""", RegexOption.IGNORE_CASE)

/** Water: "Water lasts 4 days · power back in 3d 0h at the earliest". Null when not a water match or unknown. */
fun waterLine(card: CardUi, now: LocalDateTime): String? {
    val r = card.resource ?: return null
    if (r.resourceType != "drinking water") return null
    val perDay = PER_DAY.find(card.need.details)?.groupValues?.get(1)?.toIntOrNull() ?: return null
    val total = LITRES.find(r.capacity)?.groupValues?.get(1)?.toIntOrNull() ?: return null
    if (perDay <= 0) return null
    val days = total / perDay
    val back = untilBack(card.needZone, now)?.let { "power back in ${it.words()} at the earliest" } ?: "power back unknown"
    return "Water lasts $days ${if (days == 1) "day" else "days"} · $back"
}

/** Read-only extra warnings from the operator's earliest-back time. Never changes the match. */
fun stormWarnings(card: CardUi, now: LocalDateTime): List<String> {
    val r = card.resource ?: return emptyList()
    val out = mutableListOf<String>()
    val back = card.needZone?.takeIf { !it.hasPower }?.expectedBack?.let { Times.parse(it) }
    if (r.powerSource == "generator" && back != null) {
        val until = Times.parse(r.availableUntil)
        if (until != null && until.isBefore(back)) out += "Generator runs out before power is back"
    }
    if (r.resourceType == "drinking water" && back != null) {
        val perDay = PER_DAY.find(card.need.details)?.groupValues?.get(1)?.toIntOrNull()
        val total = LITRES.find(r.capacity)?.groupValues?.get(1)?.toIntOrNull()
        if (perDay != null && perDay > 0 && total != null) {
            val lastsUntil = now.plusHours(total.toLong() * 24 / perDay)
            if (lastsUntil.isBefore(back)) out += "Water runs out before power is back"
        }
    }
    return out
}

/** Operator notice shown on the Board once the clock reaches it. */
data class OperatorNotice(val at: LocalDateTime, val text: String)

val StormNotice = OperatorNotice(LocalDateTime.of(2026, 12, 18, 11, 30), "Storm Ilse: Mill Street lost power at 11:20")

@Composable
fun NoticeBanner(notice: OperatorNotice, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier
            .fillMaxWidth()
            .background(BB.amberDeep, shape)
            .border(1.dp, BB.amber.copy(alpha = 0.45f), shape)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .semantics(mergeDescendants = true) { contentDescription = "Operator notice ${Times.hhmm(notice.at)}. ${notice.text}" },
    ) {
        Text("Operator notice ${Times.hhmm(notice.at)}", style = MonoStyle.of(12, color = BB.amber))
        Text(notice.text, style = MaterialTheme.typography.bodyMedium, color = BB.text)
    }
}
