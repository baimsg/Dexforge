package com.baimsg.scaffold

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.baimsg.ui.navigation.LocalNavigator
import com.baimsg.ui.pane.layout.AppPane
import com.baimsg.ui.pane.navigation3.LocalAppPaneInteractionState
import com.baimsg.ui.pane.layout.LocalPaneAnchorState
import kotlinx.coroutines.flow.collectLatest

/**
 * 副窗格专用的关闭手势处理器
 *
 * 当处于多窗格模式且焦点在副窗格（详情页）时，该处理器负责：
 * 1. **预测性关闭动画**：当用户执行返回手势时，联动 [PaneAnchorState] 实时扩大主窗格宽度，
 *    从而产生副窗格被“挤出”屏幕的视觉预览效果
 * 2. **导航回退**：手势完成后，触发真正的 `navigator.goBack()`
 *
 * @param enabled 是否启用此处理器默认仅在副窗格处于活跃且有兄弟窗格时开启
 */
@Composable
public fun AppPaneScaffoldState.SecondaryPaneCloseBackHandler(
    enabled: Boolean = pane == AppPane.Secondary && isActive && hasSiblings,
) {
    val navigator = LocalNavigator.current
    val paneAnchorState = LocalPaneAnchorState.current
    val interactionState = LocalAppPaneInteractionState.current
    val gestureState = rememberNavigationEventState(NavigationEventInfo.None)
    val interactionHints = remember(
        pane,
        isActive,
        hasSiblings,
        paneCount,
        isInPredictiveBack,
        paneAnchorState,
        interactionState?.dismissBehavior,
    ) {
        interactionState?.hints(
            pane = pane,
            isActive = isActive,
            hasSiblings = hasSiblings,
            paneCount = paneCount,
            isInPredictiveBack = isInPredictiveBack,
            hasPaneAnchor = paneAnchorState != null,
            hasEntry = true,
        )
    }
    val predictiveCloseEnabled = enabled && interactionHints?.canPredictiveCloseSecondary == true
    var widthAtStart by remember(paneAnchorState) { mutableIntStateOf(0) }
    var started by remember(paneAnchorState) { mutableStateOf(false) }
    var desiredPaneWidth by remember(paneAnchorState) { mutableFloatStateOf(0f) }

    NavigationBackHandler(
        state = gestureState,
        isBackEnabled = enabled,
        onBackCompleted = navigator::goBack,
    )

    if (!predictiveCloseEnabled) {
        return
    }
    val resolvedPaneAnchorState = paneAnchorState ?: return

    LaunchedEffect(gestureState, resolvedPaneAnchorState) {
        snapshotFlow { gestureState.transitionState }
            .collectLatest { transitionState ->
                when (transitionState) {
                    is NavigationEventTransitionState.InProgress -> {
                        if (!started) {
                            widthAtStart = resolvedPaneAnchorState.currentWidthPx
                            started = true
                            interactionState?.beginSlide()
                        }
                        val distanceToCover = resolvedPaneAnchorState.layoutWidth - widthAtStart
                        desiredPaneWidth =
                            (transitionState.latestEvent.progress * distanceToCover) + widthAtStart
                        resolvedPaneAnchorState.dispatch(
                            delta = desiredPaneWidth - resolvedPaneAnchorState.currentWidthPx.toFloat(),
                        )
                    }

                    else -> {
                        if (!started) return@collectLatest
                        started = false
                        desiredPaneWidth = resolvedPaneAnchorState.currentWidthPx.toFloat()
                        resolvedPaneAnchorState.settle()
                        interactionState?.reset()
                    }
                }
            }
    }
}
