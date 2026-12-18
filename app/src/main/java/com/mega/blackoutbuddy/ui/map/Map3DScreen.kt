package com.mega.blackoutbuddy.ui.map

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import kotlinx.coroutines.launch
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mega.blackoutbuddy.AppGraph
import com.mega.blackoutbuddy.data.Times
import com.mega.blackoutbuddy.ui.MainViewModel
import com.mega.blackoutbuddy.ui.UiState
import com.mega.blackoutbuddy.ui.components.PrimaryButton
import com.mega.blackoutbuddy.ui.components.RoundButton
import com.mega.blackoutbuddy.ui.components.SecondaryButton
import com.mega.blackoutbuddy.ui.components.TextAction
import com.mega.blackoutbuddy.ui.components.backText
import com.mega.blackoutbuddy.ui.theme.BB
import com.mega.blackoutbuddy.ui.theme.LocalReducedMotion
import com.mega.blackoutbuddy.ui.theme.MonoStyle
import com.mega.blackoutbuddy.ui.theme.Radius

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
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
    val json = remember(state.ds, state.cards, reduced) { map3dState(state, reduced) }
    val zone = state.ds.zoneById[zoneId] ?: return
    val house = state.ds.householdById[householdId]
    val sheet = rememberStandardBottomSheetState(initialValue = SheetValue.Expanded, skipHiddenState = true)
    val scope = rememberCoroutineScope()
    val expanded = sheet.targetValue == SheetValue.Expanded
    var cover by remember { mutableIntStateOf(44) }
    fun show(id: String, selected: String?) {
        zoneId = id
        householdId = selected
        scope.launch { sheet.expand() }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val maxSheet = maxHeight * 0.78f
        val screenHeight = constraints.maxHeight.coerceAtLeast(1)
        val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        BottomSheetScaffold(
            scaffoldState = rememberBottomSheetScaffoldState(bottomSheetState = sheet),
            containerColor = BB.bg,
            sheetContainerColor = BB.sheet,
            sheetShape = RoundedCornerShape(topStart = Radius.sheet, topEnd = Radius.sheet),
            sheetPeekHeight = 166.dp + bottom,
            sheetDragHandle = null,
            sheetContent = {
                Column(
                    Modifier.fillMaxWidth().heightIn(max = maxSheet).onGloballyPositioned {
                        cover = (100 - 100 * it.positionInRoot().y / screenHeight).toInt().coerceIn(0, 100)
                    }.padding(horizontal = 18.dp),
                ) {
                    Column(Modifier.fillMaxWidth().clickable(onClickLabel = if (expanded) "Expand map" else "Show details") {
                        scope.launch { if (expanded) sheet.partialExpand() else sheet.expand() }
                    }) {
                        Box(Modifier.align(Alignment.CenterHorizontally).padding(top = 10.dp)
                            .size(40.dp, 5.dp).clip(CircleShape).background(BB.line))
                        Row(Modifier.heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(house?.name ?: zone.streets,
                                style = if (expanded) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleSmall,
                                maxLines = if (expanded) 3 else 1, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).semantics { heading() })
                            Icon(Icons.Filled.KeyboardArrowDown, null, Modifier.rotate(if (expanded) 0f else 180f), tint = BB.blue)
                        }
                    }
                    key(zone.zone, householdId, sheet.currentValue) {
                        // Keep the measured height for the drag anchors, but hide the body behind the nav pill.
                        val body = if (expanded) Modifier else Modifier.alpha(0f).clearAndSetSemantics { }
                        Column(body.verticalScroll(rememberScrollState(), enabled = expanded).navigationBarsPadding().padding(bottom = 104.dp)) {
                            if (house == null) {
                                val since = zone.offSince.takeIf { it.isNotBlank() }?.let { " since ${Times.short(it, state.now)}" }.orEmpty()
                                Text("Zone ${zone.zone} · " + if (zone.hasPower) "Power on" else "No power$since", style = MonoStyle.meta)
                                if (!zone.hasPower) Text("Back ${backText(zone)}", style = MonoStyle.meta)
                            } else {
                                HouseholdInfo(house, zone, state)
                            }
                            Spacer(Modifier.height(14.dp))
                            SheetTiles(state, zone, house, onOpenMatch)
                            Spacer(Modifier.height(14.dp))
                            if (house != null) {
                                // Flats can share one roof. Make every household there reachable.
                                state.ds.households.filter {
                                    it.zone == zone.zone && it != house && it.address.isNotBlank() &&
                                        it.address.substringBefore(",").equals(house.address.substringBefore(","), true)
                                }.forEach { other ->
                                    TextAction("${other.name} · ${other.address}") { show(zone.zone, other.householdId) }
                                }
                                SecondaryButton("Show ${zone.streets}", Modifier.fillMaxWidth()) { show(zone.zone, null) }
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    PrimaryButton("Show needs", modifier = Modifier.weight(1f), onClick = onShowNeeds)
                                    SecondaryButton(if (zone.hasPower) "If power goes out" else "If power returns", Modifier.weight(1f)) { vm.toggleZone(zone.zone) }
                                }
                                if (state.ds.zones != AppGraph.repository.baseZones) {
                                    TextAction("Reset streets to the real power status") { vm.resetZones() }
                                }
                            }
                        }
                    }
                }
            },
        ) {
            Box(Modifier.fillMaxSize().background(BB.bg)) {
                Map3DView(
                    stateJson = json,
                    coverPercent = cover,
                    recenterTick = recenter,
                    onSelect = { id -> state.ds.householdById[id]?.let { show(it.zone, id) } },
                    onZone = { z -> if (z in state.ds.zoneById) show(z, null) },
                    onFail = { onFail() },
                    modifier = Modifier.fillMaxSize(),
                )
                Row(
                    Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FlowRow(
                        Modifier.weight(1f)
                            .clip(RoundedCornerShape(20.dp)).background(Color(0xEB111111))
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
            }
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
