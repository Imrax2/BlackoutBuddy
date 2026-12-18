package com.mega.blackoutbuddy.ui.board

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.mega.blackoutbuddy.ui.MainViewModel
import com.mega.blackoutbuddy.ui.UiState
import com.mega.blackoutbuddy.ui.components.MatchCard
import com.mega.blackoutbuddy.ui.detail.MatchDetail
import com.mega.blackoutbuddy.ui.theme.BB
import com.mega.blackoutbuddy.ui.theme.LocalReducedMotion
import com.mega.blackoutbuddy.ui.theme.Motion

/**
 * Board + match detail. The detail opens by expanding the tapped card in place
 * (shared-bounds morph); the board behind blurs and fades back.
 * With reduced motion the morph is replaced by a quick fade.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun BoardScreen(state: UiState, vm: MainViewModel, selectedNeedId: String?, onPostNeed: () -> Unit) {
    val reduced = LocalReducedMotion.current
    var debugOpen by remember { mutableStateOf(false) }
    val open = selectedNeedId != null
    val density = LocalDensity.current

    BackHandler(enabled = open) { vm.select(null) }
    LaunchedEffect(selectedNeedId, state.cards) {
        if (selectedNeedId != null && state.cards.none { it.need.needId == selectedNeedId }) vm.select(null)
    }

    val blur by animateDpAsState(if (open && !reduced) 14.dp else 0.dp, Motion.default(), label = "blur")
    val fade by animateFloatAsState(if (open) 0.45f else 1f, Motion.default(), label = "fade")

    SharedTransitionLayout(Modifier.fillMaxSize()) {
        BoardList(
            state = state,
            onOpen = vm::select,
            onPostNeed = onPostNeed,
            onClockTap = { debugOpen = true },
            modifier = Modifier
                .blur(blur)
                .graphicsLayer { alpha = fade },
            renderCard = { _, card, form, mod ->
                var h by remember { mutableIntStateOf(0) }
                Box(mod.heightIn(min = with(density) { h.toDp() })) {
                    AnimatedVisibility(
                        visible = card.need.needId != selectedNeedId,
                        enter = fadeIn(Motion.default()),
                        exit = fadeOut(Motion.default()),
                    ) {
                        MatchCard(
                            card = card,
                            onClick = { vm.select(card.need.needId) },
                            compact = form == CardForm.COMPACT,
                            action = if (form == CardForm.URGENT) "Review and confirm" else null,
                            modifier = Modifier
                                .onSizeChanged { h = it.height }
                                .then(
                                    if (reduced) Modifier else Modifier.sharedBounds(
                                        sharedContentState = rememberSharedContentState("card-${card.need.needId}"),
                                        animatedVisibilityScope = this@AnimatedVisibility,
                                        boundsTransform = { _, _ -> Motion.morph() },
                                    ),
                                ),
                        )
                    }
                }
            },
        )

        AnimatedVisibility(visible = open, enter = fadeIn(Motion.default()), exit = fadeOut(Motion.default())) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(BB.bg.copy(alpha = 0.35f))
                    .clickable(remember { MutableInteractionSource() }, indication = null) { vm.select(null) },
            )
        }

        AnimatedContent(
            targetState = selectedNeedId,
            transitionSpec = { fadeIn(Motion.default()) togetherWith fadeOut(Motion.default()) },
            label = "detail",
        ) { id ->
            val card = id?.let { s -> state.cards.firstOrNull { it.need.needId == s } }
            if (card != null) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    MatchDetail(
                        card = card,
                        state = state,
                        ai = state.ai[card.need.needId],
                        onClose = { vm.select(null) },
                        onConfirm = { vm.confirmByEva(card.need.needId) },
                        onUndo = { vm.undoConfirm(card.need.needId) },
                        modifier = if (reduced) Modifier else Modifier.sharedBounds(
                            sharedContentState = rememberSharedContentState("card-${card.need.needId}"),
                            animatedVisibilityScope = this@AnimatedContent,
                            boundsTransform = { _, _ -> Motion.morph() },
                        ),
                    )
                }
            }
        }
    }

    if (debugOpen) DebugSheet(state = state, vm = vm, onDismiss = { debugOpen = false })
}
