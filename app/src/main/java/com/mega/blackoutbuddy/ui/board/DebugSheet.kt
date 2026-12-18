package com.mega.blackoutbuddy.ui.board

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.mega.blackoutbuddy.ui.MainViewModel
import com.mega.blackoutbuddy.ui.UiState
import com.mega.blackoutbuddy.ui.theme.BB
import java.time.format.DateTimeFormatter
import java.util.Locale

private val fmt = DateTimeFormatter.ofPattern("EEE d MMM yyyy · HH:mm", Locale.UK)

/** Debug setting: edit the app clock. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebugSheet(state: UiState, vm: MainViewModel, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = BB.surfaceHigh) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 32.dp)) {
            Text("Clock", style = MaterialTheme.typography.titleMedium)
            Text(state.now.format(fmt), style = MaterialTheme.typography.bodyMedium, color = BB.textDim)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ClockButton("−1 h") { vm.setClock(state.now.minusHours(1)) }
                ClockButton("+1 h") { vm.setClock(state.now.plusHours(1)) }
                ClockButton("+1 day") { vm.setClock(state.now.plusDays(1)) }
                ClockButton("Reset") { vm.resetClock() }
            }
            AiLogSection()
        }
    }
}

@Composable
internal fun ClockButton(label: String, onClick: () -> Unit) {
    Text(
        label,
        style = MaterialTheme.typography.labelLarge,
        color = BB.amber,
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    )
}

@Composable
internal fun AiLogSection() = AiLogList()
