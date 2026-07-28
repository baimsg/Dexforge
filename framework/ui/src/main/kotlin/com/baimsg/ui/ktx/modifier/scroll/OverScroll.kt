package com.baimsg.ui.ktx.modifier.scroll

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.DecayAnimationSpec
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollDispatcher
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScrollModifierNode
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatingNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.node.invalidatePlacement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign
import kotlin.math.sqrt

/**
 * 抛物线滚动缓和曲线.
 */
@Stable
public fun parabolaScrollEasing(
    currentOffset: Float,
    newOffset: Float,
    p: Float = 50f,
    density: Float = 4f,
): Float {
    val realP = p * density
    val ratio =
        (realP / (sqrt(realP * abs(currentOffset + newOffset / 2).coerceAtLeast(Float.MIN_VALUE)))).coerceIn(
            Float.MIN_VALUE,
            1f
        )
    return if (sign(currentOffset) == sign(newOffset)) {
        currentOffset + newOffset * ratio
    } else {
        currentOffset + newOffset
    }
}

public val LinearScrollEasing: (currentOffset: Float, newOffset: Float) -> Float =
    { currentOffset, newOffset -> currentOffset + newOffset }

internal const val OutBoundSpringStiff = 150f
internal const val OutBoundSpringDamp = 0.86f

public fun Modifier.overScrollVertical(
    nestedScrollToParent: Boolean = true,
    scrollEasing: ((currentOffset: Float, newOffset: Float) -> Float)? = null,
    springStiff: Float = OutBoundSpringStiff,
    springDamp: Float = OutBoundSpringDamp,
    drawOverlay: (DrawScope.(offset: Float) -> Unit)? = null,
): Modifier = overScrollOutOfBound(
    isVertical = true,
    nestedScrollToParent = nestedScrollToParent,
    scrollEasing = scrollEasing,
    springStiff = springStiff,
    springDamp = springDamp,
    drawOverlay = drawOverlay
)

public fun Modifier.overScrollHorizontal(
    nestedScrollToParent: Boolean = true,
    scrollEasing: ((currentOffset: Float, newOffset: Float) -> Float)? = null,
    springStiff: Float = OutBoundSpringStiff,
    springDamp: Float = OutBoundSpringDamp,
    drawOverlay: (DrawScope.(offset: Float) -> Unit)? = null,
): Modifier = overScrollOutOfBound(
    isVertical = false,
    nestedScrollToParent = nestedScrollToParent,
    scrollEasing = scrollEasing,
    springStiff = springStiff,
    springDamp = springDamp,
    drawOverlay = drawOverlay
)

/**
 * 可滚动 Composable 的 OverScroll 效果.
 *
 * 结合了 [Modifier.Node] 的高性能架构和自定义绘制能力.
 */
public fun Modifier.overScrollOutOfBound(
    isVertical: Boolean = true,
    nestedScrollToParent: Boolean = true,
    scrollEasing: ((currentOffset: Float, newOffset: Float) -> Float)? = null,
    springStiff: Float = OutBoundSpringStiff,
    springDamp: Float = OutBoundSpringDamp,
    drawOverlay: (DrawScope.(offset: Float) -> Unit)? = null,
): Modifier = this
    .clipToBounds()
    .then(
        OverScrollNodeElement(
            isVertical = isVertical,
            nestedScrollToParent = nestedScrollToParent,
            scrollEasing = scrollEasing,
            springStiff = springStiff,
            springDamp = springDamp,
            drawOverlay = drawOverlay
        )
    )

private data class OverScrollNodeElement(
    val isVertical: Boolean,
    val nestedScrollToParent: Boolean,
    val scrollEasing: ((currentOffset: Float, newOffset: Float) -> Float)?,
    val springStiff: Float,
    val springDamp: Float,
    val drawOverlay: (DrawScope.(offset: Float) -> Unit)?,
) : ModifierNodeElement<OverScrollNode>() {
    override fun create(): OverScrollNode = OverScrollNode(
        isVertical = isVertical,
        nestedScrollToParent = nestedScrollToParent,
        scrollEasing = scrollEasing,
        springStiff = springStiff,
        springDamp = springDamp,
        drawOverlay = drawOverlay
    )

    override fun update(node: OverScrollNode) {
        node.update(
            isVertical = isVertical,
            nestedScrollToParent = nestedScrollToParent,
            scrollEasing = scrollEasing,
            springStiff = springStiff,
            springDamp = springDamp,
            drawOverlay = drawOverlay
        )
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "overScrollOutOfBound"
        properties["isVertical"] = isVertical
        properties["nestedScrollToParent"] = nestedScrollToParent
        properties["springStiff"] = springStiff
        properties["springDamp"] = springDamp
    }
}

/**
 * 过卷效果的核心 Node 实现.
 *
 * 采用 [DelegatingNode] 委托嵌套滚动逻辑，
 * 同时实现 [LayoutModifierNode] 控制偏移和 [DrawModifierNode] 处理 Overlay 绘制.
 */
private class OverScrollNode(
    var isVertical: Boolean,
    var nestedScrollToParent: Boolean,
    var scrollEasing: ((currentOffset: Float, newOffset: Float) -> Float)?,
    var springStiff: Float,
    var springDamp: Float,
    var drawOverlay: (DrawScope.(offset: Float) -> Unit)?,
) : DelegatingNode(),
    CompositionLocalConsumerModifierNode,
    LayoutModifierNode,
    DrawModifierNode,
    NestedScrollConnection {

    private val dispatcher = NestedScrollDispatcher()
    private var offset = 0f
    private var lastFlingAnimator: Animatable<Float, AnimationVector1D>? = null
    private val visibilityThreshold = 0.5f

    override fun onAttach() {
        // 使用委托来处理嵌套滚动，性能更好且逻辑解耦
        delegate(nestedScrollModifierNode(this, dispatcher))
    }

    fun update(
        isVertical: Boolean,
        nestedScrollToParent: Boolean,
        scrollEasing: ((currentOffset: Float, newOffset: Float) -> Float)?,
        springStiff: Float,
        springDamp: Float,
        drawOverlay: (DrawScope.(offset: Float) -> Unit)?,
    ) {
        if (this.isVertical != isVertical) {
            offset = 0f
            invalidatePlacement()
        }
        this.isVertical = isVertical
        this.nestedScrollToParent = nestedScrollToParent
        this.scrollEasing = scrollEasing
        this.springStiff = springStiff
        this.springDamp = springDamp
        this.drawOverlay = drawOverlay
        invalidateDraw()
    }

    private val actualEasing: (Float, Float) -> Float
        get() = scrollEasing ?: { current, new ->
            val density = currentValueOf(LocalDensity).density
            parabolaScrollEasing(current, new, density = density)
        }

    private fun updateOffset(newOffset: Float) {
        if (offset != newOffset) {
            offset = newOffset
            invalidatePlacement() // 仅触发放置，不触发测量
            invalidateDraw()      // 触发 Overlay 重绘
        }
    }

    // --- Layout Handling ---

    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints
    ): MeasureResult {
        val placeable = measurable.measure(constraints)
        return layout(placeable.width, placeable.height) {
            placeable.placeWithLayer(0, 0) {
                if (isVertical) translationY = offset else translationX = offset
            }
        }
    }

    // --- Drawing Handling ---

    override fun ContentDrawScope.draw() {
        drawContent()
        drawOverlay?.invoke(this, offset)
    }

    // --- Nested Scroll Connection ---

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput) {
            return dispatcher.dispatchPreScroll(available, source)
        }

        lastFlingAnimator?.let {
            if (it.isRunning) {
                coroutineScope.launch { it.stop() }
            }
        }

        val realAvailable = if (nestedScrollToParent) {
            available - dispatcher.dispatchPreScroll(available, source)
        } else {
            available
        }

        val delta = if (isVertical) realAvailable.y else realAvailable.x
        val isSameDirection = sign(delta) == sign(offset)

        if (abs(offset) <= visibilityThreshold || isSameDirection) {
            return available - realAvailable
        }

        val nextOffset = actualEasing(offset, delta)

        return if (sign(offset) != sign(nextOffset)) {
            // 越过了原点，计算归零所需的 delta 比例
            // 由于回弹方向通常是线性的 (LinearScrollEasing)，所以消耗量就是 abs(offset)
            val consumedDelta = -offset // 抵消掉当前的 offset
            updateOffset(0f)
            if (isVertical) {
                Offset(
                    x = available.x - realAvailable.x,
                    y = available.y - realAvailable.y + consumedDelta
                )
            } else {
                Offset(
                    x = available.x - realAvailable.x + consumedDelta,
                    y = available.y - realAvailable.y
                )
            }
        } else {
            updateOffset(nextOffset)
            if (isVertical) {
                Offset(x = available.x - realAvailable.x, y = available.y)
            } else {
                Offset(x = available.x, y = available.y - realAvailable.y)
            }
        }
    }

    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource
    ): Offset {
        if (source != NestedScrollSource.UserInput) {
            return dispatcher.dispatchPostScroll(consumed, available, source)
        }

        val realAvailable = if (nestedScrollToParent) {
            available - dispatcher.dispatchPostScroll(consumed, available, source)
        } else {
            available
        }

        val delta = if (isVertical) realAvailable.y else realAvailable.x
        if (abs(delta) > 0f) {
            updateOffset(actualEasing(offset, delta))
        }

        return if (isVertical) {
            Offset(x = available.x - realAvailable.x, y = available.y)
        } else {
            Offset(x = available.x, y = available.y - realAvailable.y)
        }
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        lastFlingAnimator?.let {
            if (it.isRunning) it.stop()
        }

        val parentConsumed = if (nestedScrollToParent) {
            dispatcher.dispatchPreFling(available)
        } else {
            Velocity.Zero
        }

        val realAvailable = available - parentConsumed
        var leftVelocity = if (isVertical) realAvailable.y else realAvailable.x

        if (abs(offset) >= visibilityThreshold && sign(leftVelocity) != sign(offset)) {
            val animator = Animatable(offset).also { lastFlingAnimator = it }
            animator.apply {
                if (leftVelocity < 0) updateBounds(lowerBound = 0f)
                else if (leftVelocity > 0) updateBounds(upperBound = 0f)
            }
            leftVelocity = animator.animateTo(
                0f,
                spring(springDamp, springStiff, visibilityThreshold),
                leftVelocity
            ) {
                updateOffset(value)
            }.endState.velocity
        }

        return if (isVertical) {
            Velocity(parentConsumed.x, y = available.y - leftVelocity)
        } else {
            Velocity(available.x - leftVelocity, y = parentConsumed.y)
        }
    }

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        val realAvailable = if (nestedScrollToParent) {
            available - dispatcher.dispatchPostFling(consumed, available)
        } else {
            available
        }

        val initialVelocity = if (isVertical) realAvailable.y else realAvailable.x

        val animator = Animatable(offset).also { lastFlingAnimator = it }
        animator.animateTo(
            0f,
            spring(springDamp, springStiff, visibilityThreshold),
            initialVelocity
        ) {
            updateOffset(value)
        }

        return if (isVertical) {
            Velocity(x = available.x - realAvailable.x, y = available.y)
        } else {
            Velocity(x = available.x, y = available.y - realAvailable.y)
        }
    }
}

/**
 * You should use it with [overScrollVertical]
 */
@Composable
public fun rememberOverscrollFlingBehavior(
    decaySpec: DecayAnimationSpec<Float> = exponentialDecay(),
    getScrollState: () -> ScrollableState,
): FlingBehavior = remember(decaySpec, getScrollState) {
    object : FlingBehavior {
        private val Float.canNotBeConsumed: Boolean
            get() {
                val state = getScrollState()
                return !(this < 0 && state.canScrollBackward || this > 0 && state.canScrollForward)
            }

        override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
            if (initialVelocity.canNotBeConsumed) {
                return initialVelocity
            }
            return if (abs(initialVelocity) > 1f) {
                var velocityLeft = initialVelocity
                var lastValue = 0f
                androidx.compose.animation.core.AnimationState(
                    initialValue = 0f,
                    initialVelocity = initialVelocity,
                ).animateDecay(decaySpec) {
                    val delta = value - lastValue
                    val consumed = scrollBy(delta)
                    lastValue = value
                    velocityLeft = this.velocity
                    if (abs(delta - consumed) > 0.5f || velocityLeft.canNotBeConsumed) {
                        cancelAnimation()
                    }
                }
                velocityLeft
            } else {
                initialVelocity
            }
        }
    }
}
