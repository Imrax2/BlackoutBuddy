package com.mega.blackoutbuddy.ui.map

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mega.blackoutbuddy.AppGraph
import com.mega.blackoutbuddy.data.Times
import com.mega.blackoutbuddy.data.Zone
import com.mega.blackoutbuddy.ui.MainViewModel
import com.mega.blackoutbuddy.ui.UiState
import com.mega.blackoutbuddy.ui.components.PrimaryButton
import com.mega.blackoutbuddy.ui.components.RoundButton
import com.mega.blackoutbuddy.ui.components.SecondaryButton
import com.mega.blackoutbuddy.ui.components.StatTile
import com.mega.blackoutbuddy.ui.components.TextAction
import com.mega.blackoutbuddy.ui.components.backText
import com.mega.blackoutbuddy.ui.components.firstName
import com.mega.blackoutbuddy.ui.theme.BB
import com.mega.blackoutbuddy.ui.theme.LocalReducedMotion
import com.mega.blackoutbuddy.ui.theme.MonoStyle
import com.mega.blackoutbuddy.ui.theme.Radius

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Map3DScreen(
    state: UiState,
    vm: MainViewModel,
    onShowNeeds: () -> Unit,
    onOpenMatch: (String) -> Unit,
    onFail: () -> Unit,
) {
    val reduced = LocalReducedMotion.current
    var zoneId by rememberSaveable { mutableStateOf(state.ds.zones.firstOrNull { !it.hasPower }?.zone ?: state.ds.zones.firstOrNull()?.zone) }
    var householdId by rememberSaveable { mutableStateOf<String?>(null) }
    var recenter by remember { mutableIntStateOf(0) }
    val json = remember(state, reduced) { map3dState(state, reduced) }

    Box(Modifier.fillMaxSize().background(BB.bg)) {
        Map3DView(
            stateJson = json,
            recenterTick = recenter,
            onSelect = { id ->
                householdId = id
                state.ds.householdById[id]?.zone?.let { zoneId = it }
            },
            onZone = { z -> zoneId = z; householdId = null },
            onFail = { onFail() },
            modifier = Modifier.fillMaxSize(),
        )

        // Legend + recenter
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FlowRow(
                Modifier.weight(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xEB111111))
                    .border(1.dp, BB.line, RoundedCornerShape(20.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                LegendDot(BB.critical, "Life-critical")
                LegendDot(BB.blue, "Confirmed")
                LegendDot(BB.leadText, "Lead", diamond = true)
                LegendDot(BB.unclear, "Review", diamond = true)
                LegendDot(BB.powerOffZone, "No power")
            }
            Spacer(Modifier.width(8.dp))
            RoundButton("Recenter map", onClick = { recenter++ }) {
                Icon(Icons.Filled.Refresh, contentDescription = null, tint = BB.text)
            }
        }

        val zone = state.ds.zones.firstOrNull { it.zone == zoneId }
        if (zone != null) {
            ZoneSheet(
                state = state,
                zone = zone,
                householdId = householdId,
                onShowNeeds = onShowNeeds,
                onOpenMatch = onOpenMatch,
                onToggle = { vm.toggleZone(zone.zone) },
                onReset = { vm.resetZones() },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String, diamond: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (diamond) Box(Modifier.size(9.dp).rotate(45f).background(color))
        else Box(Modifier.size(10.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = BB.text)
    }
}

/** ZoneSheet (DESIGN_v2): handle, zone, street status, since/back line, 3 stats, Show needs + what-if. */
@Composable
private fun ZoneSheet(
    state: UiState,
    zone: Zone,
    householdId: String?,
    onShowNeeds: () -> Unit,
    onOpenMatch: (String) -> Unit,
    onToggle: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(topStart = Radius.sheet, topEnd = Radius.sheet)
    val here = state.cards.filter { it.needZone?.zone == zone.zone }
    val critical = here.count { it.lifeCritical && !it.evaConfirmed }
    val helpers = state.ds.households.count { it.zone == zone.zone && state.mapStatus(it.householdId) == MapStatus.HELPER }
    val h = householdId?.let { state.ds.householdById[it] }
    val hCard = h?.let { hh -> state.cards.firstOrNull { it.need.householdId == hh.householdId } }

    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(BB.sheet)
            .border(1.dp, BB.sheetLine, shape)
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 96.dp),
    ) {
        Box(Modifier.align(Alignment.CenterHorizontally).size(width = 40.dp, height = 5.dp).clip(CircleShape).background(BB.line))
        Spacer(Modifier.height(12.dp))
        Text("Zone ${zone.zone}", style = MaterialTheme.typography.labelMedium, color = BB.textDim)
        Text(
            if (zone.hasPower) "${zone.streets} has power" else "${zone.streets} has no power",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.semantics { heading() },
        )
        if (!zone.hasPower) {
            val since = if (zone.offSince.isBlank()) "unknown" else Times.short(zone.offSince, state.now)
            Text("since $since · back ${backText(zone)}", style = MonoStyle.meta)
        }
        if (h != null) {
            Spacer(Modifier.height(8.dp))
            val status = state.mapStatus(h.householdId)
            if (status != MapStatus.NONE) {
                Text(status.label, style = MaterialTheme.typography.titleSmall, color = when (status) {
                    MapStatus.LEAD -> BB.leadText
                    MapStatus.PENDING, MapStatus.UNCLEAR -> BB.unclearText
                    MapStatus.CRITICAL -> BB.criticalText
                    MapStatus.HELPER -> BB.blue
                    else -> BB.text
                })
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${firstName(h, h.householdId)}, ${h.address.ifBlank { "address unknown" }}",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f),
                )
                if (hCard != null) TextAction("Open match") { onOpenMatch(hCard.need.needId) }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile(here.size, "needs", Modifier.weight(1f), background = BB.surfaceHigh)
            StatTile(critical, "critical", Modifier.weight(1f), color = if (critical > 0) BB.criticalText else BB.text, background = BB.surfaceHigh)
            StatTile(helpers, "helpers here", Modifier.weight(1f), background = BB.surfaceHigh)
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PrimaryButton("Show needs", modifier = Modifier.weight(1f), onClick = onShowNeeds)
            SecondaryButton(if (zone.hasPower) "If power goes out" else "If power returns", Modifier.weight(1f), onClick = onToggle)
        }
        if (state.ds.zones != AppGraph.repository.baseZones) {
            TextAction("Reset streets to the real power status", onClick = onReset)
        }
    }
}
