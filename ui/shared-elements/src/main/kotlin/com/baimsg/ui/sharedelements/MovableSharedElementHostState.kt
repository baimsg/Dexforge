package com.baimsg.ui.sharedelements

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha

/**
 * 按 shared element key 维护唯一的 `movableContentOf` 实例
 *
 * 普通共享元素动画只会追踪 bounds，不会保证两个端点渲染的是同一个 composable 实例
 * 对图片、图标这类需要拖拽跟手或在多个 pane/scene 间保持内部状态的元素，source 与 target
 * 如果各自重新组合，容易出现初始跳变、状态丢失或退场副本残留
 *
 * 该 host 用 `movableContentOf` 解决这个问题：同一个 shared element key 只创建一个可移动
 * content 实例，真正持有方负责渲染它，其它端点只渲染普通副本用于 bounds tracking
 *
 * 这个类刻意不理解 pane、Nav3 或业务页面调用方负责判断当前位置是否应该：
 *
 * - 参与 shared element bounds tracking
 * - 持有真正的 movable content
 * - 只作为退场/入场副本显示
 *
 * host 只负责保留 composable 身份，并在目标位置已经匹配后隐藏退场 decoy
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Stable
public open class MovableSharedElementHostState(
    private val sharedElementTransitionScope: SharedElementTransitionScope,
) : SharedElementTransitionScope by sharedElementTransitionScope {

    private val elements = mutableStateMapOf<Any, MovableSharedElementState<*>>()

    /**
     * 当前 key 是否已经在目标位置找到匹配项
     *
     * 当 target 端已经被 Compose SharedTransition 匹配到时，source 端的普通退场副本可以隐藏，
     * 避免屏幕上同时出现 movable content 和 decoy 内容
     */
    public fun shouldHideOutgoing(sharedContentState: SharedTransitionScope.SharedContentState): Boolean =
        elements.containsKey(sharedContentState.key) &&
            elements[sharedContentState.key]?.sharedContentState?.isMatchFound == true

    /**
     * 渲染一个可移动共享元素端点
     *
     * [useMovableContent] 为 true 的端点会持有真正的 `movableContentOf` 内容；其它端点会
     * 渲染 [alternateOutgoingSharedElement] 或 [sharedElement] 作为普通副本副本仍可参与
     * shared element bounds tracking，但不会拥有 movable content 的内部状态
     *
     * @param sharedContentState Compose shared transition 用于匹配两端的状态
     * @param state 传给实际元素内容的数据
     * @param useMovableContent 当前端点是否持有唯一 movable content
     * @param sharedElement 实际绘制元素的内容
     * @param modifier 应用到元素内容上的布局修饰符
     * @param alternateOutgoingSharedElement 可选退场副本，用于 source 和 target 绘制形态不完全一致时
     */
    @Composable
    public fun <T> MinConstraintBoxScope.MovableSharedElement(
        sharedContentState: SharedTransitionScope.SharedContentState,
        state: T,
        useMovableContent: () -> Boolean,
        sharedElement: @Composable (T, Modifier) -> Unit,
        modifier: Modifier = Modifier.fillParentAxisIfFixedOrWrap(),
        alternateOutgoingSharedElement: (@Composable (T, Modifier) -> Unit)? = null,
    ) {
        if (useMovableContent()) {
            key(sharedContentState.key) {
                @Suppress("UNCHECKED_CAST")
                val elementState =
                    elements.getOrPut(sharedContentState.key) {
                        MovableSharedElementState(
                            sharedContentState = sharedContentState,
                            sharedElement = sharedElement,
                            onRemoved = { elements.remove(sharedContentState.key) },
                        )
                    } as MovableSharedElementState<T>

                elementState.sharedContentState = sharedContentState
                elementState.content(state, modifier)
            }
        } else {
            (alternateOutgoingSharedElement ?: sharedElement)(
                state,
                modifier.alpha(if (shouldHideOutgoing(sharedContentState)) 0f else 1f),
            )
        }
    }
}

/**
 * 单个 shared element key 对应的 movable content 缓存
 *
 * [composedRefCount] 记录该 movable content 当前被组合树引用的次数所有端点离开组合后，
 * host 会移除缓存，避免长期持有已经不再使用的 UI 内容
 */
@Stable
private class MovableSharedElementState<T>(
    sharedContentState: SharedTransitionScope.SharedContentState,
    sharedElement: @Composable (T, Modifier) -> Unit,
    private val onRemoved: () -> Unit,
) {
    var sharedContentState by mutableStateOf(sharedContentState)
    private var composedRefCount by mutableIntStateOf(0)

    /** 被 Compose 移动的实际内容，引用计数归零时从 host 缓存中移除 */
    val content: @Composable (T, Modifier) -> Unit =
        movableContentOf { state, modifier ->
            sharedElement(state, modifier)

            DisposableEffect(Unit) {
                composedRefCount++
                onDispose {
                    composedRefCount--
                    if (composedRefCount <= 0) onRemoved()
                }
            }
        }
}
