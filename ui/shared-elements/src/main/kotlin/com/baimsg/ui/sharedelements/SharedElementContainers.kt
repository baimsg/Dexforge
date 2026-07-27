package com.baimsg.ui.sharedelements

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionDefaults
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout

/**
 * sandwich 容器内容的布局作用域
 *
 * “sandwich” 结构会创建两个层级：一个用于 shared element bounds tracking，
 * 一个用于真实内容绘制为了让 tracking 层与真实内容在固定宽高父布局中完全重合，
 * 这里提供 [fillParentAxisIfFixedOrWrap] 帮助 tracking 层在固定轴上填满父级
 */
@Stable
public sealed interface MinConstraintBoxScope {
    /**
     * 当父约束在某个轴上是固定尺寸时填满该轴，否则保持 wrap content
     *
     * 该修饰符主要用于 shared element tracking 层它避免固定尺寸 pane/card 中的追踪节点
     * 因内容尺寸较小而只包裹内容，从而导致共享元素 bounds 与真实布局 bounds 不一致
     */
    public fun Modifier.fillParentAxisIfFixedOrWrap(): Modifier
}

/**
 * 带 `propagateMinConstraints = true` 的基础容器
 *
 * Compose 默认不会把父级 min constraints 传给子内容，而 shared element sandwich 需要子层
 * 能看到固定父尺寸，才能决定是否填满父轴因此这里统一使用该容器承载 tracking 层和内容层
 */
@Composable
public inline fun MinConstraintBox(
    modifier: Modifier = Modifier,
    crossinline content: @Composable MinConstraintBoxScope.() -> Unit,
) {
    Box(
        modifier = modifier,
        propagateMinConstraints = true,
    ) {
        MinConstraintBoxScopeInstance.content()
    }
}

/**
 * 通用 shared element sandwich 容器
 *
 * 当 [animatedVisibilityScope] 的目标状态可见时，内容放在 shared element 追踪层中；
 * 否则内容作为兄弟节点普通渲染，从而把 bounds tracking 和真实绘制解耦
 *
 * 这种结构用于解决“退场端点已经离开 shared element 追踪层，但仍需要把实际内容绘制出来”
 * 的问题目标可见时 tracking 层持有内容；目标不可见时，tracking 层只负责上报 bounds，
 * 真实内容放到兄弟节点绘制，避免共享元素 overlay 与页面普通绘制互相抢内容
 *
 * @param modifier 应用在 sandwich 外层的修饰符
 * @param sharedContentState shared element 匹配状态
 * @param animatedVisibilityScope 当前端点所属的动画作用域
 * @param boundsTransform bounds 动画曲线
 * @param placeholderSize Compose shared transition 的占位尺寸策略
 * @param renderInOverlayDuringTransition 转场期间是否渲染到 shared transition overlay
 * @param zIndexInOverlay overlay 内层级
 * @param content 真正绘制的元素内容
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
public inline fun SharedTransitionScope.SharedElementContainer(
    modifier: Modifier,
    sharedContentState: SharedTransitionScope.SharedContentState,
    animatedVisibilityScope: AnimatedVisibilityScope,
    boundsTransform: BoundsTransform = SharedTransitionDefaults.BoundsTransform,
    placeholderSize: SharedTransitionScope.PlaceholderSize =
        SharedTransitionScope.PlaceholderSize.ContentSize,
    renderInOverlayDuringTransition: Boolean = true,
    zIndexInOverlay: Float = 0f,
    crossinline content: @Composable MinConstraintBoxScope.() -> Unit,
) {
    MinConstraintBox(modifier = modifier) {
        val boundsTracked =
            animatedVisibilityScope.transition.targetState == EnterExitState.Visible
        MinConstraintBox(
            modifier =
                Modifier
                    .sharedElement(
                        sharedContentState = sharedContentState,
                        animatedVisibilityScope = animatedVisibilityScope,
                        boundsTransform = boundsTransform,
                        placeholderSize = placeholderSize,
                        renderInOverlayDuringTransition = renderInOverlayDuringTransition,
                        zIndexInOverlay = zIndexInOverlay,
                    )
                    .fillParentAxisIfFixedOrWrap(),
        ) {
            if (boundsTracked) content()
        }
        if (!boundsTracked) content()
    }
}

/**
 * 由调用方决定是否追踪 bounds 的 shared element sandwich 容器
 *
 * 适用于 sticky shared element 或大屏多副本场景：policy 可以让某些副本只显示、不参与匹配
 * 例如横屏双栏时 Primary 和 Secondary 可能同时绘制同一个图标，只有当前策略允许的一端
 * 应参与 bounds tracking；另一端只作为普通 UI 存在，避免 Compose 找到多个同 key 端点
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
public inline fun SharedTransitionScope.SharedElementWithCallerManagedVisibilityContainer(
    modifier: Modifier,
    sharedContentState: SharedTransitionScope.SharedContentState,
    placeholderSize: SharedTransitionScope.PlaceholderSize =
        SharedTransitionScope.PlaceholderSize.ContentSize,
    renderInOverlayDuringTransition: Boolean = true,
    zIndexInOverlay: Float = 0f,
    crossinline areBoundsTracked: () -> Boolean,
    crossinline content: @Composable MinConstraintBoxScope.() -> Unit,
) {
    MinConstraintBox(modifier = modifier) {
        val boundsTracked = areBoundsTracked()
        MinConstraintBox(
            modifier =
                Modifier
                    .sharedElementWithCallerManagedVisibility(
                        sharedContentState = sharedContentState,
                        visible = boundsTracked,
                        placeholderSize = placeholderSize,
                        renderInOverlayDuringTransition = renderInOverlayDuringTransition,
                        zIndexInOverlay = zIndexInOverlay,
                    )
                    .fillParentAxisIfFixedOrWrap(),
        ) {
            if (boundsTracked) content()
        }
        if (!boundsTracked) content()
    }
}

/**
 * [MinConstraintBoxScope] 的单例实现
 *
 * 该对象只暴露布局修饰符，不持有状态，因此可以安全复用
 */
@PublishedApi
internal data object MinConstraintBoxScopeInstance : MinConstraintBoxScope {
    override fun Modifier.fillParentAxisIfFixedOrWrap(): Modifier =
        layout { measurable, constraints ->
            val placeable =
                measurable.measure(
                    constraints.copy(
                        minWidth =
                            if (constraints.hasBoundedWidth && constraints.hasFixedWidth) {
                                constraints.maxWidth
                            } else {
                                constraints.minWidth
                            },
                        minHeight =
                            if (constraints.hasBoundedHeight && constraints.hasFixedHeight) {
                                constraints.maxHeight
                            } else {
                                constraints.minHeight
                            },
                    )
                )
            layout(placeable.width, placeable.height) {
                placeable.place(0, 0)
            }
        }
}
