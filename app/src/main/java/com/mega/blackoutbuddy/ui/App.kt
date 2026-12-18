package com.mega.blackoutbuddy.ui

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.mega.blackoutbuddy.ui.board.BoardScreen
import com.mega.blackoutbuddy.ui.components.HouseLinks
import com.mega.blackoutbuddy.ui.components.PillNav
import com.mega.blackoutbuddy.ui.components.ToastHost
import com.mega.blackoutbuddy.ui.theme.BB
import com.mega.blackoutbuddy.ui.theme.Motion

object Routes {
    const val BOARD = "board"
    const val MAP = "map"
    const val NEED = "need"
    val tabs = listOf(BOARD, MAP, NEED)
    val labels = listOf("Board", "Map", "Need")
}

@Composable
fun BlackoutBuddyApp(vm: MainViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val selected by vm.selectedNeedId.collectAsStateWithLifecycle()
    val toast by vm.toast.collectAsStateWithLifecycle()
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route ?: Routes.BOARD

    fun go(r: String) {
        nav.navigate(r) {
            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Box(Modifier.fillMaxSize().background(BB.bg)) {
        NavHost(
            navController = nav,
            startDestination = Routes.BOARD,
            enterTransition = { fadeIn(Motion.default()) },
            exitTransition = { fadeOut(Motion.default()) },
        ) {
            composable(Routes.BOARD) {
                HouseLinks(state, onOpenMatch = vm::select) {
                    BoardScreen(state = state, vm = vm, selectedNeedId = selected, onPostNeed = { go(Routes.NEED) })
                }
            }
            composable(Routes.MAP) {
                com.mega.blackoutbuddy.ui.map.MapScreen(
                    state = state,
                    vm = vm,
                    onShowNeeds = { go(Routes.BOARD) },
                    onOpenMatch = { id -> vm.select(id); go(Routes.BOARD) },
                )
            }
            composable(Routes.NEED) {
                com.mega.blackoutbuddy.ui.need.NeedScreen(state, vm)
            }
        }

        val detailOpen = selected != null && route == Routes.BOARD
        androidx.compose.animation.AnimatedVisibility(
            visible = !detailOpen,
            enter = fadeIn(Motion.default()),
            exit = fadeOut(Motion.default()),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            PillNav(
                labels = Routes.labels,
                selected = Routes.tabs.indexOf(route).coerceAtLeast(0),
                onSelect = { go(Routes.tabs[it]) },
            )
        }
        ToastHost(toast, onDone = vm::clearToast, modifier = Modifier.align(Alignment.TopCenter))
    }
}
