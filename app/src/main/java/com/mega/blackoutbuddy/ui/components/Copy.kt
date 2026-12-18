package com.mega.blackoutbuddy.ui.components

import com.mega.blackoutbuddy.data.Household
import com.mega.blackoutbuddy.data.Trust
import com.mega.blackoutbuddy.data.Zone
import com.mega.blackoutbuddy.ui.CardUi

/**
 * Plain-words copy built only from real fields. Names before IDs; never calls a lead available.
 */

/** "Ben" for a person, the full name for a place. Falls back to the household id. */
fun firstName(h: Household?, fallback: String): String = when {
    h == null -> fallback
    h.kind == "place" -> h.name
    else -> h.name.substringBefore(" ").ifBlank { h.name }
}

/** "Ben, 8 Birch Lane, flat 1". */
fun nameAndAddress(h: Household?, fallback: String): String =
    if (h == null) fallback else "${firstName(h, fallback)}, ${h.address.ifBlank { "address unknown" }}"

/** Need type with a capital first letter: "Medicine cooling". */
fun typeLabel(type: String): String = type.replaceFirstChar { it.uppercase() }

/** The card title, written as a sentence: "Mira's medicine must stay cold". */
fun needTitle(card: CardUi): String {
    val who = firstName(card.household, card.need.householdId)
    val pos = if (who.endsWith("s")) "$who'" else "$who's"
    return when (card.need.needType) {
        "medicine cooling" -> "$pos medicine must stay cold"
        "power for a medical device" -> "$pos medical device needs power"
        "food cooling" -> "$pos food needs a cold place"
        "phone charging" -> "$who needs to charge phones"
        "drinking water" -> "$who needs drinking water"
        "warm room" -> "$who needs a warm room"
        "hot meals" -> "$who needs hot meals"
        else -> "$who needs ${card.need.needType.ifBlank { "help" }}"
    }
}

/** Who can help, in words. A lead says so. */
fun offerName(card: CardUi): String {
    val m = card.match
    return when {
        m.duplicateOf != null -> "possible duplicate of ${m.duplicateOf}"
        card.resource == null -> if (card.lost) "lost its match" else "no offer works yet"
        m.trust == Trust.LEAD -> "lead: ${nameAndAddress(card.owner, card.resource.householdId)}"
        else -> nameAndAddress(card.owner, card.resource.householdId)
    }
}

/** "Mira, 6 Birch Lane → Ben, 8 Birch Lane, flat 1". */
fun fromTo(card: CardUi): String =
    "${nameAndAddress(card.household, card.need.householdId)} → ${offerName(card)}"

/** "Mill Street · power on". Empty when there's no offer. */
fun offerPlace(card: CardUi): String {
    val r = card.resource ?: return ""
    val z = card.ownerZone
    val street = z?.streets ?: "zone unknown"
    return when (r.powerSource) {
        "generator" -> "$street · generator"
        "none" -> "$street · needs no power"
        else -> "$street · ${powerWord(z)}"
    }
}

fun powerWord(z: Zone?): String = when {
    z == null -> "power unknown"
    z.hasPower -> "power on"
    else -> "no power"
}

/** "Unclear · may not fit" etc. are warnings; the compact card shows only the badge word. */
fun isLead(card: CardUi) = card.match.trust == Trust.LEAD
