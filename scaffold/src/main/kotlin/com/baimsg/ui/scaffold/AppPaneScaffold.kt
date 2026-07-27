package com.baimsg.ui.scaffold

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FabPosition
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.baimsg.scaffold.AppPaneScaffoldState
import com.baimsg.ui.composable.NestedScaffold
import com.baimsg.ui.pane.navigation3.AppPaneInteractionHints
import com.baimsg.ui.pane.navigation3.AppPaneInteractionState
import com.baimsg.ui.pane.navigation3.LocalAppPaneInteractionState
import com.baimsg.ui.theme.DexforgeTheme

/**
 * 窗格专用的内层 Scaffold
 *
 * 在多窗格（Multi-pane）环境下，每个窗格独立拥有自己的 [AppPaneScaffold]
 * 它扩展了标准的 [NestedScaffold]，并在多栏并存时自动应用视觉装饰（如 8dp 间距和圆角裁剪）
 *
 * @param state 窗格级支架状态
 * @param modifier 容器修饰符
 * @param topBar 窗格顶栏
 * @param bottomBar 窗格底栏
 * @param snackbarHost 消息提醒容器
 * @param floatingActionButton 浮动按钮
 */
@Composable
public fun AppPaneScaffold(
    state: AppPaneScaffoldState,
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    snackbarHost: @Composable () -> Unit = {
        SnackbarHost(hostState = state.snackbarHostState)
    },
    floatingActionButton: @Composable () -> Unit = {},
    floatingActionButtonPosition: FabPosition = FabPosition.End,
    containerColor: Color = DexforgeTheme.colorScheme.background0,
    contentColor: Color = DexforgeTheme.colorScheme.text,
    contentWindowInsets: WindowInsets = ScaffoldDefaults.contentWindowInsets,
    content: @Composable (PaddingValues) -> Unit,
) {
    NestedScaffold(
        modifier = modifier.then(state.paneScaffoldModifier()),
        topBar = topBar,
        bottomBar = bottomBar,
        snackbarHost = snackbarHost,
        floatingActionButton = floatingActionButton,
        floatingActionButtonPosition = floatingActionButtonPosition,
        containerColor = containerColor,
        contentColor = contentColor,
        contentWindowInsets = contentWindowInsets,
        content = content,
    )
}

/**
 * 根据交互提示动态应用视觉修饰符
 *
 * 参考 Heron：当窗格被拖拽滑动时，横向边距会动态坍塌到 0，产生无缝过渡
 */
@Composable
private fun AppPaneScaffoldState.paneScaffoldModifier(): Modifier =
    if (!hasSiblings) Modifier
    else run {
        val interactionHints = rememberInteractionHints()
        val horizontalPadding by animateDpAsState(
            targetValue = if (interactionHints.shouldCollapseScaffoldPadding) 0.dp else 8.dp,
            label = "AppPaneScaffold.horizontalPadding",
        )
        Modifier
            .padding(horizontal = horizontalPadding)
            .clip(
                shape = RoundedCornerShape(
                    topStart = 16.dp,
                    topEnd = 16.dp,
                )
            )
    }

@Composable
private fun AppPaneScaffoldState.rememberInteractionHints(
    interactionState: AppPaneInteractionState? = LocalAppPaneInteractionState.current,
): AppPaneInteractionHints = remember(
    pane,
    isActive,
    hasSiblings,
    paneCount,
    isInPredictiveBack,
    interactionState?.dismissBehavior,
) {
    interactionState?.hints(
        pane = pane,
        isActive = isActive,
        hasSiblings = hasSiblings,
        paneCount = paneCount,
        isInPredictiveBack = isInPredictiveBack,
        hasPaneAnchor = true,
        hasEntry = true,
    ) ?: AppPaneInteractionHints(
        canDragToPop = false,
        canPredictiveCloseSecondary = false,
        shouldCollapseScaffoldPadding = false,
    )
}
