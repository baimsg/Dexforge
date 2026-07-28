package com.baimsg.ui.overlay

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterExitState.PostExit
import androidx.compose.animation.EnterExitState.PreEnter
import androidx.compose.animation.EnterExitState.Visible
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.ExperimentalTransitionApi
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.createChildTransition
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.baimsg.ui.sharedelements.ProvideAnimatedTransitionScope
import com.baimsg.ui.sharedelements.SharedElementTransitionScope.AnimatedScope
import kotlin.math.abs

/**
 * 渲染给定的 [content] 并支持在其上显示覆盖层这是通过
 * 通过 [LocalOverlayHost] 暴露 [OverlayHost] 来实现的
 *
 * @param modifier 应用于布局的修饰符
 * @param overlayHost 用于管理覆盖层的 [OverlayHost]
 * @param content 要渲染的常规内容任何覆盖层都将渲染在其上方
 */
@Composable
public fun ContentWithOverlays(
    modifier: Modifier = Modifier,
    overlayHost: OverlayHost = rememberOverlayHost(),
    content: @Composable () -> Unit,
) {
    val overlayHostData by rememberUpdatedState(overlayHost.currentOverlayData)
    val overlayState by remember {
        derivedStateOf { overlayHostData?.let { OverlayState.SHOWING } ?: OverlayState.HIDDEN }
    }
    CompositionLocalProvider(
        LocalOverlayHost provides overlayHost,
        LocalOverlayState provides overlayState,
    ) {
        Box(modifier) {
            val seekableTransitionState = remember { SeekableTransitionState(overlayHostData) }
            val transitionController =
                remember { SeekableTransitionController(seekableTransitionState) }
            LaunchedEffect(overlayHostData) { seekableTransitionState.animateTo(overlayHostData) }
            val transition =
                rememberTransition(seekableTransitionState, label = "OverlayHostData transition")
            ProvideAnimatedTransitionScope(
                AnimatedScope.Overlay,
                transition.animatedVisibilityScope { it == null }) {
                content()
            }
            // 渲染覆盖层内容
            transition.AnimatedContent(
                transitionSpec = {
                    val enter =
                        (targetState?.overlay as? AnimatedOverlay)?.enterTransition
                            ?: EnterTransition.None
                    val exit =
                        (initialState?.overlay as? AnimatedOverlay)?.exitTransition
                            ?: ExitTransition.None
                    val sizeTransform =
                        if (targetState != null) SizeTransform { _, _ -> snap(0) } else null
                    (enter togetherWith exit).using(sizeTransform).also {
                        it.targetContentZIndex = targetState?.let { 1f } ?: -1f
                    }
                },
                contentAlignment = Alignment.Center,
            ) { data ->
                ProvideAnimatedTransitionScope(AnimatedScope.Overlay, this) {
                    when (val overlay = data?.overlay) {
                        null -> Unit
                        is AnimatedOverlay ->
                            with(overlay) { AnimatedContent(data::finish, transitionController) }

                        else -> overlay.Content(data::finish)
                    }
                }
            }
        }
    }
}

/**
 * [SeekableTransitionController] 实现 [OverlayTransitionController]，
 * 用于通过 [SeekableTransitionState] 手动控制覆盖层的过渡进度
 */
private class SeekableTransitionController(
    private val seekableTransitionState: SeekableTransitionState<OverlayHostData<Any>?>
) : OverlayTransitionController {
    override suspend fun seek(progress: Float) {
        // 将进度映射到 seekableTransitionState，范围 [0, 1]
        seekableTransitionState.seekTo(abs(progress).coerceIn(0f, 1f), null)
    }

    override suspend fun cancel() {
        // 取消时快照到当前状态
        seekableTransitionState.snapTo(seekableTransitionState.currentState)
    }
}

/** 
 * 为给定的 [OverlayState] 创建 [AnimatedVisibilityScope] 
 * 
 * 此扩展函数通过创建一个子转场来模拟 [AnimatedVisibility] 的作用域，
 * 使得非覆盖层内容能够感知到覆盖层的出现/消失状态，并据此执行协同动画
 */
@OptIn(ExperimentalTransitionApi::class)
@Composable
private fun Transition<OverlayHostData<Any>?>.animatedVisibilityScope(
    visible: (OverlayHostData<Any>?) -> Boolean
): AnimatedVisibilityScope {
    val childTransition =
        createChildTransition(label = "Overlay transition") { overlayState ->
            targetEnterExit(visible, overlayState)
        }
    return remember(childTransition) { SimpleAnimatedVisibilityScope(childTransition) }
}

/** 
 * [AnimatedVisibilityScope] 的简单实现，仅包裹一个 [Transition]
 * 
 * @property transition 输入的转场状态
 */
private data class SimpleAnimatedVisibilityScope(
    override val transition: Transition<EnterExitState>
) : AnimatedVisibilityScope

/**
 * 将泛型转场状态 [T] 转换为 [EnterExitState]
 * 
 * 此函数用于确定当前状态是处于 PreEnter、Visible 还是 PostExit
 * 
 * @param visible 判断给定状态下内容是否可见的谓词
 * @param targetState 目标转场状态
 */
@Composable
private fun <T> Transition<T>.targetEnterExit(
    visible: (T) -> Boolean,
    targetState: T,
): EnterExitState =
    key(this) {
        if (this.isSeeking) {
            // 在寻迹（手势操作）过程中
            if (visible(targetState)) {
                Visible
            } else {
                if (visible(this.currentState)) {
                    PostExit
                } else {
                    PreEnter
                }
            }
        } else {
            // 在普通转场过程中
            val hasBeenVisible = remember { mutableStateOf(false) }
            if (visible(currentState)) {
                hasBeenVisible.value = true
            }
            if (visible(targetState)) {
                Visible
            } else {
                // 如果从未可见，visible = false 表示 PreEnter，否则表示 PostExit
                if (hasBeenVisible.value) {
                    PostExit
                } else {
                    PreEnter
                }
            }
        }
    }