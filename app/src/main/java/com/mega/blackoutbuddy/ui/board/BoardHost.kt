package com.mega.blackoutbuddy.ui.board

import androidx.compose.runtime.Composable
import com.mega.blackoutbuddy.ui.MainViewModel
import com.mega.blackoutbuddy.ui.UiState

@Composable
fun BoardScreen(state: UiState, vm: MainViewModel, selectedNeedId: String?, onPostNeed: () -> Unit) {
    BoardList(state = state, onOpen = vm::select, onPostNeed = onPostNeed, onClockTap = {})
}
