package com.baimsg.ui.overlay

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import com.baimsg.ui.composable.BottomSheet
import com.baimsg.ui.composable.BottomSheetDefaults
import com.baimsg.ui.composable.rememberBottomSheetState
import kotlinx.coroutines.async
import kotlinx.coroutines.launch

/**
 * [BottomSheetMenuOverlay] 是 [Overlay] 的一个实现，它在屏幕底部显示一个菜单样式的底部工作表
 * 它使用自定义的 [BottomSheet] 组件，并带有半透明的背景遮罩（Scrim）
 *
 * @param Model 传递给内容的可组合项的模型类型
 * @param Result 覆盖层完成时返回的结果类型
 * @property model 要传递给 [content] 的数据模型
 * @property onDismiss 当用户通过点击遮罩或向下滑动取消底部工作表时调用的回调，返回默认结果
 * @property content 用于渲染底部工作表内容的可组合函数
 */
public class BottomSheetMenuOverlay<Model : Any, Result : Any>(
    private val model: Model,
    private val onDismiss: () -> Result,
    private val content: @Composable (Model, OverlayNavigator<Result>) -> Unit,
) : Overlay<Result> {

    /**
     * 渲染底部工作表的内容
     *
     * @param navigator 用于向 [OverlayHost] 发送结果并关闭覆盖层的导航器
     */
    @OptIn(ExperimentalFoundationApi::class)
    @Composable
    override fun Content(navigator: OverlayNavigator<Result>): Unit =
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val coroutineScope = rememberCoroutineScope()
            // 计算最大高度，减去窗口内边距的顶部高度
            val height =
                this.maxHeight - BottomSheetDefaults.windowInsets.asPaddingValues()
                    .calculateTopPadding()
            val bottomSheetState = rememberBottomSheetState(
                dismissedBound = -height,
                expandedBound = height,
            )

            /** 执行动画并关闭覆盖层 */
            val animateToDismiss: () -> Unit = {
                coroutineScope
                    .launch { bottomSheetState.collapseSoft() }
                    .invokeOnCompletion {
                        if (bottomSheetState.expanded.not()) {
                            navigator.finish(onDismiss())
                        }
                    }
            }

            // 背景遮罩动画
            AnimatedVisibility(
                visible = bottomSheetState.dismissed.not(),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Scrim(
                    open = bottomSheetState.dismissed.not(),
                    onClose = animateToDismiss,
                    fraction = {
                        calculateFraction(
                            bottomSheetState.dismissedBound.value,
                            bottomSheetState.expandedBound.value,
                            bottomSheetState.value.value
                        )
                    },
                    color = BottomSheetDefaults.ScrimColor,
                )
            }

            CompositionLocalProvider(LocalOverscrollFactory provides null) {
                if (!bottomSheetState.dismissed) BottomSheet(
                    state = bottomSheetState,
                    collapsedContent = { },
                    onDismissRequest = {
                        navigator.finish(onDismiss())
                    },
                    onCollapseRequest = {
                        navigator.finish(onDismiss())
                    },
                    indication = null,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                ) {
                    // 渲染实际内容，并提供处理结果的回调
                    content(model) { result ->
                        // 当内容发出结果时，先执行收起动画再结束导航
                        coroutineScope.launch {
                            val del = async {
                                bottomSheetState.dismissSoft()
                            }
                            del.await()
                            navigator.finish(result)
                        }
                    }
                }
            }

            // 初始显示时自动展开
            LaunchedEffect(Unit) { bottomSheetState.expandSoft() }

        }

}

/** 计算当前的透明度/比例 */
private fun calculateFraction(a: Float, b: Float, pos: Float) =
    ((pos - a) / (b - a)).coerceIn(0f, 1f)

/**
 * 渲染背景遮罩
 *
 * @param open 是否处于打开状态
 * @param onClose 点击遮罩时的回调
 * @param fraction 计算透明度的函数
 * @param color 遮罩的颜色
 */
@Composable
private fun Scrim(open: Boolean, onClose: () -> Unit, fraction: () -> Float, color: Color) {
    val dismissDrawer =
        if (open) {
            Modifier
                .pointerInput(onClose) { detectTapGestures { onClose() } }
                .semantics(mergeDescendants = true) {
                    contentDescription = "Menu Scrim Close"
                    onClick {
                        onClose()
                        true
                    }
                }
        } else {
            Modifier
        }

    Canvas(
        Modifier
            .fillMaxSize()
            .then(dismissDrawer)
    ) {
        drawRect(color, alpha = fraction())
    }
}

/**
 * 在菜单样式的底部工作表中显示内容
 * 这是一个便捷函数，它创建一个 [BottomSheetMenuOverlay] 并通过 [OverlayHost] 显示
 *
 * @param content 要在底部工作表中显示的 UI 内容
 */
public suspend fun OverlayHost.showInBottomSheetMenu(
    content: @Composable (OverlayNavigator<Unit>) -> Unit,
): Unit = show(
    BottomSheetMenuOverlay(
        model = Unit,
        onDismiss = {},
    ) { _, navigator ->
        content(navigator)
    },
)