package com.mega.blackoutbuddy.domain

import com.mega.blackoutbuddy.data.Household
import com.mega.blackoutbuddy.data.Need
import com.mega.blackoutbuddy.data.Resource
import com.mega.blackoutbuddy.data.Times
import com.mega.blackoutbuddy.data.Trust
import java.time.LocalDateTime

/** Prefilled SMS text from real fields only. The app never sends it. */
object SmsDraft {
    /** Ask the offer owner about their offer without disclosing a neighbour's medical details. */
    fun forHelper(owner: Household, resource: Resource, evaConfirmed: Boolean): String {
        val greeting = if (owner.kind == "place") "Hello" else "Hi ${owner.name.substringBefore(" ")}"
        val intro = "$greeting, this is Eva from Linden Hill."
        if (evaConfirmed) return "$intro Thanks for confirming your help with ${resource.resourceType}. Please tell me if anything changes."
        val capacity = resource.capacity.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
        return "$intro Can you still help with ${resource.resourceType}$capacity? Please let me know before anyone heads over."
    }

    fun forNeed(
        need: Need,
        household: Household?,
        resource: Resource?,
        owner: Household?,
        trust: Trust,
        now: LocalDateTime,
    ): String {
        val first = household?.name?.split(" ")?.firstOrNull()?.takeIf { household.kind != "place" } ?: "there"
        val hello = "Hi $first, this is Eva from Linden Hill."
        if (resource == null || owner == null) {
            return "$hello I'm still looking for ${need.needType} for you. I'll call you as soon as I have something."
        }
        val cap = resource.capacity.ifBlank { null }?.let { " ($it)" } ?: ""
        val until = Times.parse(resource.availableUntil)?.let { " until ${Times.short(resource.availableUntil, now)}" } ?: ""
        val offer = "${owner.name} at ${owner.address}"
        return when (trust) {
            Trust.LEAD -> "$hello $offer may be able to help with ${need.needType}$cap. It isn't confirmed yet, so please wait for my call before going over."
            Trust.CONFIRMED -> "$hello $offer can help with ${need.needType}$cap$until. Reply here if anything changes."
            else -> "$hello $offer may help with ${need.needType}$cap$until. I'll call you to confirm before you rely on it."
        }
    }
}
