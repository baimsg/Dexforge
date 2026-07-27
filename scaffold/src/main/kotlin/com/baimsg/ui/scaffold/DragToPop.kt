package com.baimsg.scaffold

import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventInput
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import com.baimsg.ui.dragtodismiss.DragToDismissState
import com.baimsg.ui.dragtodismiss.dragToDismiss
import com.baimsg.ui.dragtodismiss.rememberUpdatedDragToDismissState
import com.baimsg.ui.pane.navigation3.AppPaneInteractionHints
import com.baimsg.ui.pane.navigation3.AppPaneInteractionState
import com.baimsg.ui.pane.navigation3.LocalAppPaneInteractionState
import com.baimsg.ui.pane.navigation3.LocalAppPaneScope
import com.baimsg.ui.pane.shared.LocalAppPaneSharedTransitionScope
import kotlin.math.min
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

/**
 * 启用“拖拽弹出”功能的修饰符
 *
 * 当应用在活动窗格（Active Pane）上时，该修饰符允许用户通过从边缘向右拖动页面来触发
 * 返回（Pop）操作它与全局导航分发器联动，能够驱动预测性返回的视觉预览
 */
@Composable
public fun Modifier.dragToPop(): Modifier {
    val paneScope = LocalAppPaneSharedTransitionScope.current ?: LocalAppPaneScope.current ?: return this
    val interactionState = LocalAppPaneInteractionState.current ?: return this
    val interactionHints = rememberDragToPopInteractionHints(
        paneScope = paneScope,
        interactionState = interactionState,
    )
    val density = LocalDensity.current
    val dismissThreshold = remember(density) {
        with(density) { 200.dp.toPx().let { it * it } }
    }
    val dragToDismissState = rememberUpdatedDragToDismissState(
        enabled = interactionHints.canDragToPop,
    )
    val dispatcher = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher
    val navigationEventInput = remember { DragToPopNavigationEventInput() }

    DisposableEffect(dispatcher, navigationEventInput) {
        if (dispatcher != null) {
            dispatcher.addInput(navigationEventInput)
        }
        onDispose {
            if (dispatcher != null) {
                dispatcher.removeInput(navigationEventInput)
            }
        }
    }

    LaunchedEffect(interactionState.dismissBehavior, dispatcher) {
        if (dispatcher == null) return@LaunchedEffect
        val offsetFlow = when (interactionState.dismissBehavior) {
            com.baimsg.ui.pane.navigation3.AppPaneDismissBehavior.Drag ->
                snapshotFlow(dragToDismissState::offset)
            com.baimsg.ui.pane.navigation3.AppPaneDismissBehavior.None,
            com.baimsg.ui.pane.navigation3.AppPaneDismissBehavior.Slide,
            -> null
        } ?: return@LaunchedEffect

        delay(10)
        navigationEventInput.dispatchStarted(
            dragToDismissState.navigationEvent(progress = 0f),
        )
        offsetFlow.collectLatest { offset ->
            navigationEventInput.dispatchProgressed(
                dragToDismissState.navigationEvent(
                    progress = min(1f, offset.getDistanceSquared() / dismissThreshold),
                )
            )
        }
    }

    return dragToDismiss(
        state = dragToDismissState,
        shouldDismiss = { offset, _ ->
            offset.getDistanceSquared() > dismissThreshold
        },
        onStart = {
            if (!interactionHints.canDragToPop) return@dragToDismiss
            interactionState.beginDrag()
        },
        onCancelled = cancelled@{ hasResetOffset ->
            if (!hasResetOffset) {
                navigationEventInput.dispatchCancelled()
            }
            interactionState.reset()
        },
        onDismissed = {
            navigationEventInput.dispatchCompleted()
            interactionState.reset()
        },
    )
        .offset { dragToDismissState.offset.round() }
}

@Composable
private fun rememberDragToPopInteractionHints(
    paneScope: com.baimsg.ui.pane.navigation3.AppPaneScope,
    interactionState: AppPaneInteractionState,
): AppPaneInteractionHints = remember(
    paneScope.pane,
    paneScope.isActive,
    paneScope.hasSiblings,
    paneScope.paneCount,
    paneScope.isInPredictiveBack,
    interactionState.dismissBehavior,
) {
    interactionState.hints(
        pane = paneScope.pane,
        isActive = paneScope.isActive,
        hasSiblings = paneScope.hasSiblings,
        paneCount = paneScope.paneCount,
        isInPredictiveBack = paneScope.isInPredictiveBack,
        hasPaneAnchor = true,
        hasEntry = true,
    )
}

private fun DragToDismissState.navigationEvent(
    progress: Float,
) = NavigationEvent(
    touchX = offset.x,
    touchY = offset.y,
    progress = progress,
    swipeEdge = NavigationEvent.EDGE_LEFT,
)

private class DragToPopNavigationEventInput : NavigationEventInput() {
    fun dispatchStarted(event: NavigationEvent) {
        dispatchOnBackStarted(event)
    }

    fun dispatchProgressed(event: NavigationEvent) {
        dispatchOnBackProgressed(event)
    }

    fun dispatchCancelled() {
        dispatchOnBackCancelled()
    }

    fun dispatchCompleted() {
        dispatchOnBackCompleted()
    }
}
