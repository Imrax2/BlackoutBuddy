package com.mega.blackoutbuddy.ui.map

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mega.blackoutbuddy.data.*
import com.mega.blackoutbuddy.ui.UiState
import com.mega.blackoutbuddy.ui.components.TrustBadge
import com.mega.blackoutbuddy.ui.components.firstName
import com.mega.blackoutbuddy.ui.components.typeLabel
import com.mega.blackoutbuddy.ui.theme.*

/** Includes waiting needs and unused offers. Coverage is only the engine's selected pairing. */
internal data class SheetItems(val needs: List<Need>, val offers: List<Resource>, val hasFirst: Boolean)

internal fun Dataset.sheetItems(zone: String, house: Household?): SheetItems {
    fun inside(id: String) = if (house != null) id == house.householdId else householdById[id]?.zone == zone
    return SheetItems(needs.filter { inside(it.householdId) }, resources.filter { inside(it.householdId) }, house?.kind == "place")
}

internal fun UiState.covering(offer: Resource) = cards.filter { it.match.resourceId == offer.resourceId }

internal fun Need.privateFor(residentId: String?) =
    residentId != null && lifeCritical && householdId != residentId

internal fun powerLine(zone: Zone, state: UiState): String {
    val since = if (zone.offSince.isBlank()) "" else " since ${Times.short(zone.offSince, state.now)}"
    return "${zone.streets} · " + if (zone.hasPower) "power on" else "no power$since"
}

@Composable
internal fun HouseholdInfo(h: Household, zone: Zone, state: UiState) {
    Text(h.address.ifBlank { "Address unknown" }, style = MaterialTheme.typography.bodyLarge)
    Text(powerLine(zone, state), style = MonoStyle.meta)
    val status = state.mapStatus(h.householdId)
    if (status != MapStatus.NONE) {
        Text(status.label, style = MaterialTheme.typography.labelLarge, color = when (status) {
            MapStatus.LEAD -> BB.leadText
            MapStatus.PENDING, MapStatus.UNCLEAR -> BB.unclearText
            MapStatus.CRITICAL -> BB.criticalText
            MapStatus.HELPER -> BB.blue
            else -> BB.text
        })
    }
}

private enum class Section { NEEDS, HAS }

@Composable
internal fun SheetTiles(
    state: UiState,
    zone: Zone,
    house: Household?,
    onOpenMatch: (String) -> Unit,
    residentId: String? = null,
) {
    val data = state.ds.sheetItems(zone.zone, house)
    var open by rememberSaveable(house?.householdId, zone.zone) { mutableStateOf<Section?>(null) }
    val sections = if (data.hasFirst) Section.entries.reversed() else Section.entries
    val reduced = LocalReducedMotion.current
    val shape = RoundedCornerShape(20.dp)
    Column(Modifier.fillMaxWidth().then(if (reduced) Modifier else Modifier.animateContentSize(Motion.morph()))) {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            for (section in sections) {
                val needs = section == Section.NEEDS
                val count = if (needs) data.needs.size else data.offers.size
                val title = when {
                    count == 0 -> if (needs) "Needs nothing" else "Offers nothing"
                    needs -> "Needs"
                    else -> "Has"
                }
                val active = open == section
                Column(
                    Modifier.weight(1f).fillMaxHeight().heightIn(min = 88.dp)
                        .clip(shape).background(if (active) BB.blueTint else BB.surfaceHigh)
                        .border(1.dp, if (active) BB.blue else BB.line, shape)
                        .then(if (count == 0) Modifier else Modifier.clickable(role = Role.Button) {
                            open = if (active) null else section
                        }).padding(14.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(title, style = MaterialTheme.typography.titleSmall, color = if (count > 0) BB.text else BB.textDim)
                    if (count > 0) Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("$count", style = MonoStyle.of(30, color = if (active) BB.blue else BB.text), modifier = Modifier.weight(1f))
                        Icon(Icons.Filled.KeyboardArrowDown, if (active) "Collapse" else "Expand", Modifier.rotate(if (active) 180f else 0f))
                    }
                }
            }
        }
        when (open) {
            Section.NEEDS -> data.needs.forEach { need ->
                NeedRow(state, need, residentId, onOpenMatch)
            }
            Section.HAS -> data.offers.forEach { offer ->
                key(offer.resourceId) { OfferRow(state, offer, residentId, onOpenMatch) }
            }
            null -> Unit
        }
    }
}

@Composable
private fun ItemRow(type: String?, title: String, action: (() -> Unit)?, content: @Composable ColumnScope.() -> Unit) {
    Row(
        Modifier.padding(top = 8.dp).fillMaxWidth().heightIn(min = 56.dp)
            .clip(RoundedCornerShape(16.dp)).background(BB.surfaceHigh)
            .then(if (action == null) Modifier else Modifier.clickable(role = Role.Button, onClick = action))
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (type != null) Canvas(Modifier.size(24.dp)) { drawTypeGlyph(type, center, size.minDimension / 2f, BB.blue) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            content()
        }
    }
}

@Composable
private fun NeedRow(state: UiState, n: Need, residentId: String?, onOpenMatch: (String) -> Unit) {
    val card = state.cards.firstOrNull { it.need.needId == n.needId }
    val hidden = n.privateFor(residentId)
    val who = firstName(state.ds.householdOf(n), n.householdId)
    val title = if (hidden) "Medical need" else typeLabel(n.needType)
    val action: (() -> Unit)? = if (card != null && !hidden) ({ onOpenMatch(n.needId) }) else null
    ItemRow(n.needType.takeUnless { hidden }, "$who · $title", action) {
        if (!hidden) Text(n.details.ifBlank { "No details" }, style = MaterialTheme.typography.bodyMedium)
        if (card == null) {
            Text("Waiting · no match until power goes out", color = BB.textDim, style = MaterialTheme.typography.bodySmall)
        } else {
            TrustBadge(card.match.trust, n.lifeCritical, card.evaConfirmed)
            if (!hidden) {
                val label = when {
                    card.owner == null -> "No match"
                    card.needsEva -> "Possible match · ${card.owner.name}"
                    else -> "Matched to ${card.owner.name}"
                }
                Text(label, style = MaterialTheme.typography.bodySmall, color = BB.textDim)
            }
        }
    }
}

@Composable
private fun OfferRow(state: UiState, r: Resource, residentId: String?, onOpenMatch: (String) -> Unit) {
    val covered = state.covering(r)
    var expanded by rememberSaveable { mutableStateOf(false) }
    val action: (() -> Unit)? = if (covered.isEmpty()) null else ({ expanded = !expanded })
    ItemRow(r.resourceType, typeLabel(r.resourceType), action) {
        Text(r.capacity.ifBlank { "unknown" }, style = MaterialTheme.typography.bodyMedium)
        TrustBadge(if (r.confirmed) Trust.CONFIRMED else Trust.LEAD, false, false)
        if (covered.isEmpty()) Text("Not used yet", style = MaterialTheme.typography.bodySmall, color = BB.textDim)
        else {
            for ((pending, group) in covered.groupBy { it.needsEva }) {
                val names = group.map {
                    if (it.need.privateFor(residentId)) "medical need" else firstName(it.household, it.need.householdId)
                }.distinct().joinToString()
                Text(if (pending) "Awaiting review · $names" else "Covering $names", style = MaterialTheme.typography.bodySmall, color = BB.textDim)
            }
            Text(if (expanded) "Hide needs" else "Show needs", style = MaterialTheme.typography.labelLarge, color = BB.blue)
        }
    }
    if (expanded) Column(Modifier.padding(start = 16.dp)) {
        covered.forEach { NeedRow(state, it.need, residentId, onOpenMatch) }
    }
}

/** The same household content for the 2D fallback and links outside the map. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HouseSheet(state: UiState, house: Household, residentId: String? = null, onDismiss: () -> Unit, onOpenMatch: (String) -> Unit) {
    val zone = state.ds.zoneOf(house) ?: return
    ModalBottomSheet(
        onDismissRequest = onDismiss, containerColor = BB.sheet,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = Radius.sheet, topEnd = Radius.sheet),
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
            Text(house.name, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
            HouseholdInfo(house, zone, state)
            Spacer(Modifier.height(16.dp))
            SheetTiles(state, zone, house, onOpenMatch, residentId)
        }
    }
}
