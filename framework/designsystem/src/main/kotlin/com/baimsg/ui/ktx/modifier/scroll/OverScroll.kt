package com.baimsg.ui.ktx.modifier.scroll

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.GraphicsLayerScope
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
 * 抛物线越界滚动阻尼曲线（Damping Easing）。
 *
 * 随着越界偏移量 [currentOffset] 的增大，新增滑动增量 [newOffset] 的转化比例 `ratio` 按抛物线平方根倒数递减，
 * 从而模拟真实弹簧“拉得越远、阻力越大”的物理手感。
 *
 * 1. 拉伸阻尼系数 p（在 parabolaScrollEasing 中，默认 50f）
 *
 *   决定手指拖拽越界时的阻力大小（即手指滑 100px，页面实际能跟着移多少 px）。
 *
 *   • 有效可调范围：15f ~ 120f
 *       • 15f ~ 30f（紧致/重阻尼）：拉动一点点阻力就迅速变大，页面最多只能拉出很小一段距离（适合小卡片、弹窗内部或紧凑列表）。
 *       • 40f ~ 60f（均衡，默认 50f）：前半段跟手，越往后阻力越明显，接近 MIUI / 澎湃OS 设置页的拉伸幅度。
 *       • 70f ~ 120f（轻盈/大幅度）：阻力很轻，手指一拉就能拉出很大一片空白（接近早期 MIUI 或夸张橡皮筋效果）。
 *       • 注：< 10f 会几乎拉不动；> 150f 则接近无阻尼的 1:1 线性移动。
 *
 *   ──────
 *   2. 回弹弹簧刚度 springStiff（默认 180f）
 *
 *   决定松手后弹回原点的速度与力量感（Compose 标准常量参考：Spring.StiffnessVeryLow = 50f，StiffnessLow = 200f，StiffnessMediumLow = 400f）。
 *
 *   • 有效可调范围：100f ~ 450f
 *       • 100f ~ 140f（慢速柔和）：松手后慢悠悠地飘回原点，有比较明显的悬浮感。
 *       • 150f ~ 250f（自然顺滑，默认 180f）：既有弹簧的缓冲感，又不会让人觉得拖沓，最符合 iOS / 主流 Android 定制系统的回弹节奏。
 *       • 280f ~ 450f（干脆利落/紧绷）：松手瞬间迅速吸附回原位，适合高频快速翻页的列表。
 *       • 注：> 600f 会像硬碰撞一样瞬间弹回，失去弹性过渡感。
 *
 *   ──────
 *   3. 回弹弹簧阻尼比 springDamp（默认 1.0f）
 *
 *   决定回弹到达原点 0 时的收敛方式（是否越过原点反向回晃）。
 *
 *   • 有效可调范围：0.65f ~ 1.2f
 *       • 1.0f（临界阻尼 Spring.DampingRatioNoBouncy，默认值 · 最推荐）：
 *       以最快速度回到 0 点并干脆贴合停止，绝不越过 0 点反向弹出。iOS 原生 UIScrollView 与 MIUI 列表均采用临界阻尼。
 *       • 0.75f ~ 0.90f（微欠阻尼，例如之前的 0.86f）：
 *       弹回 0 点时会稍微越过原点往反方向弹一点点（几像素到十几像素），再吸回 0 点，带有轻微的“果冻晃动感”。
 *       • 0.55f ~ 0.70f（高弹果冻，Spring.DampingRatioLowBouncy）：
 *       松手后在 0 点上下往复震荡 2~3 次才停下，适合需要强调趣味动效的卡片，不建议用于常规长列表。
 *
 * 数学模型：
 * - 当 `currentOffset == 0f`（首帧拉出）或 `sign(currentOffset) == sign(newOffset)`（继续向外拉伸）时：
 *   $$\text{ratio} = \min\left(1, \frac{p \cdot \text{density}}{\sqrt{p \cdot \text{density} \cdot |\text{currentOffset} + \text{newOffset} / 2|}}\right)$$
 *   $$\text{nextOffset} = \text{currentOffset} + \text{newOffset} \cdot \text{ratio}$$
 * - 当滑动方向与当前越界偏移相反（向原点推回）时：
 *   采用 1:1 线性叠加（$\text{currentOffset} + \text{newOffset}$），保证推回时紧贴手指无滞后。
 *
 * @param currentOffset 当前已产生的越界偏移量（px）
 * @param newOffset 本次手势新增的未消费滑动增量（px）
 * @param p 抛物线曲率基准系数，值越大阻尼越轻（可拉伸距离越远），值越小阻尼越重，默认 `35f`
 * @param density 屏幕像素密度（`LocalDensity.current.density`），用于保证不同分辨率设备上的物理拉伸手感一致
 * @return 经过阻尼衰减后的新越界偏移量（px）
 */
@Stable
public fun parabolaScrollEasing(
    currentOffset: Float,
    newOffset: Float,
    p: Float = 35f,
    density: Float = 4f,
): Float {
    val realP = p * density
    val ratio =
        (realP / (sqrt(realP * abs(currentOffset + newOffset / 2).coerceAtLeast(Float.MIN_VALUE)))).coerceIn(
            Float.MIN_VALUE,
            1f
        )
    return if (currentOffset == 0f || sign(currentOffset) == sign(newOffset)) {
        currentOffset + newOffset * ratio
    } else {
        currentOffset + newOffset
    }
}

/**
 * 1:1 线性越界滚动映射函数（无阻尼衰减）。
 */
public val LinearScrollEasing: (currentOffset: Float, newOffset: Float) -> Float =
    { currentOffset, newOffset -> currentOffset + newOffset }

/**
 * 越界回弹弹簧的默认刚度系数（Stiffness）。
 */
internal const val OutBoundSpringStiff: Float = 240f

/**
 * 越界回弹弹簧的默认阻尼比（Damping Ratio）。
 *
 * 默认采用临界阻尼 [Spring.DampingRatioNoBouncy]（`1.0f`），使视图平滑迅速回到 `0` 原点并干脆贴合停止，
 * 避免欠阻尼（`< 1.0f`）在越过原点时产生反向过冲白边和尾部震荡帧。
 */
internal const val OutBoundSpringDamp: Float = Spring.DampingRatioNoBouncy

/**
 * 为垂直滚动容器添加 iOS / MIUI 风格的物理位移越界回弹（Bounce Overscroll）效果。
 *
 * ### 使用注意（Modifier 顺序）
 * 本修饰符通过 [NestedScrollConnection] 接收内部滚动容器未消费的越界滑动与惯性冲量，
 * 因此**必须声明在滚动修饰符（如 `verticalScroll`）的外层（前面）**，或直接作用在 `LazyColumn` 上：
 * ```kotlin
 * Column(
 *     modifier = Modifier
 *         .fillMaxSize()
 *         .overScrollVertical()        // 1. 外层：拦截并响应越界嵌套滚动
 *         .verticalScroll(scrollState) // 2. 内层：常规内容滚动
 * ) { ... }
 * ```
 *
 * @param nestedScrollToParent 是否将嵌套滚动事件继续向上层父级 [NestedScrollConnection] 传递，默认 `true`
 * @param scrollEasing 自定义拉伸阻尼曲线函数；为 `null` 时默认采用 [parabolaScrollEasing]
 * @param springStiff 松手或惯性撞墙回弹时的弹簧刚度系数，默认 [OutBoundSpringStiff]（`180f`）
 * @param springDamp 松手或惯性撞墙回弹时的弹簧阻尼比，默认 [OutBoundSpringDamp]（临界阻尼 `1.0f`）
 * @param drawOverlay 越界过程中的可选自定义前景绘制回调（参数 `offset` 为当前像素偏移量）；默认 `null` 不触发重绘
 */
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

/**
 * 为水平滚动容器添加 iOS / MIUI 风格的物理位移越界回弹（Bounce Overscroll）效果。
 *
 * 注意：在 Modifier 链中必须放在 `horizontalScroll` 的外层（前面），或直接作用在 `LazyRow` 上。
 *
 * @param nestedScrollToParent 是否将嵌套滚动事件继续向上层父级 [NestedScrollConnection] 传递，默认 `true`
 * @param scrollEasing 自定义拉伸阻尼曲线函数；为 `null` 时默认采用 [parabolaScrollEasing]
 * @param springStiff 松手或惯性撞墙回弹时的弹簧刚度系数，默认 [OutBoundSpringStiff]（`180f`）
 * @param springDamp 松手或惯性撞墙回弹时的弹簧阻尼比，默认 [OutBoundSpringDamp]（临界阻尼 `1.0f`）
 * @param drawOverlay 越界过程中的可选自定义前景绘制回调（参数 `offset` 为当前像素偏移量）；默认 `null` 不触发重绘
 */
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
 * 可滚动 Composable 的通用越界回弹（OverScroll）修饰符。
 *
 * 核心设计亮点：
 * 1. **Always Bounce 支持**：通过 [NestedScrollConnection] 承接子容器未消费的 `onPostScroll` / `onPostFling`，
 *    即便页面内容不满一屏（`canScrollForward == false && canScrollBackward == false`），依然能响应下拉/上拉回弹。
 * 2. **纯 GPU 图层位移**：通过 [LayoutModifierNode] 的 `placeWithLayer` + `SnapshotState` 驱动硬件渲染层（`RenderNode`）
 *    平移，越界与回弹全程 **0 子组件重新测量（Measure）、0 画布重绘（Draw）、0 每帧闭包分配**。
 *
 * @param isVertical `true` 为纵向越界回弹（平移 Y 轴），`false` 为横向越界回弹（平移 X 轴）
 * @param nestedScrollToParent 是否将嵌套滚动事件继续向上层父级传递，默认 `true`
 * @param scrollEasing 自定义拉伸阻尼函数；为 `null` 时默认采用自适应屏幕密度的 [parabolaScrollEasing]
 * @param springStiff 回弹弹簧刚度系数，默认 [OutBoundSpringStiff]
 * @param springDamp 回弹弹簧阻尼比，默认 [OutBoundSpringDamp]
 * @param drawOverlay 越界过程中的可选自定义前景绘制回调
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

/**
 * 用于创建和更新 [OverScrollNode] 的 [ModifierNodeElement]。
 */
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
 * 越界回弹效果的核心 [Modifier.Node] 实现。
 *
 * 组合了以下四种能力：
 * - [DelegatingNode]：在构造阶段委托挂载 [nestedScrollModifierNode]，接入 Compose 嵌套滚动树；
 * - [CompositionLocalConsumerModifierNode]：按需直接读取当前布局树中的 [LocalDensity]，无需外部手动传参；
 * - [LayoutModifierNode]：在 `measure` 中通过 `placeWithLayer` 将越界偏移量映射为硬件图层的 `translationX / translationY`；
 * - [DrawModifierNode]：在配置了 [drawOverlay] 时，于内容之上叠加绘制自定义越界特效。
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

    /**
     * 禁用 `update(node)` 后的框架自动重测量与重绘。
     * 所有布局放置与绘制刷新均由节点在 [update] 和 [updateOffset] 中按需精确控制。
     */
    override val shouldAutoInvalidate: Boolean = false

    /**
     * 嵌套滚动事件分发器，用于在 [nestedScrollToParent] 为 `true` 时向更高层父级转发未消费的滚动与 Fling。
     */
    private val dispatcher = NestedScrollDispatcher()

    /**
     * 当前越界平移像素偏移量。
     *
     * 声明为 Compose `SnapshotState`（[mutableFloatStateOf]）：
     * 当 [layerBlock] 被复用（同一函数引用）时，Compose 底层的 `NodeCoordinator.updateLayerParameters`
     * 会通过 `OwnerSnapshotObserver` 自动观察该状态的读取；每当 [offset] 变更，底层会自动触发硬件图层参数更新。
     */
    private var offset by mutableFloatStateOf(0f)

    /**
     * 当前正在执行的弹簧回弹动画实例。
     *
     * 同时充当并发世代令牌（Generation Token）：当用户手指再次按下触发 [stopFlingAnimator] 时，
     * 会立即同步将此引用置为 `null`，使尚未被协程调度器取消的在途动画帧回调立即失效，防止画面闪跳。
     */
    private var lastFlingAnimator: Animatable<Float, AnimationVector1D>? = null

    /**
     * 判定偏移量已归零及弹簧收敛的像素阈值（`0.5px`）。
     */
    private val visibilityThreshold = 0.5f

    /**
     * 复用的硬件图层变换闭包，在每次回弹帧中避免重复分配 Lambda 对象。
     */
    private val layerBlock: GraphicsLayerScope.() -> Unit = {
        if (isVertical) translationY = offset else translationX = offset
    }

    init {
        // 在节点初始化时完成一次嵌套滚动节点委托，由 DelegatingNode 自动管理其 attach/detach 生命周期
        delegate(nestedScrollModifierNode(this, dispatcher))
    }

    override fun onDetach() {
        // 节点从布局树卸载时，立即终止在途回弹动画并复位偏移量
        stopFlingAnimator()
        offset = 0f
    }

    /**
     * 响应外部重组传入的新参数。
     */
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
        val overlayChanged = this.drawOverlay !== drawOverlay
        this.isVertical = isVertical
        this.nestedScrollToParent = nestedScrollToParent
        this.scrollEasing = scrollEasing
        this.springStiff = springStiff
        this.springDamp = springDamp
        this.drawOverlay = drawOverlay
        if (overlayChanged || drawOverlay != null) {
            invalidateDraw()
        }
    }

    /**
     * 计算向外拉伸时的下一个阻尼偏移量。
     */
    private fun calculateNextOffset(current: Float, delta: Float): Float {
        scrollEasing?.let { return it(current, delta) }
        val density = currentValueOf(LocalDensity).density
        return parabolaScrollEasing(current, delta, density = density)
    }

    /**
     * 同步失效当前回弹动画引用，并异步请求协程停止动画。
     */
    private fun stopFlingAnimator() {
        val animator = lastFlingAnimator
        lastFlingAnimator = null
        if (animator != null && animator.isRunning && isAttached) {
            coroutineScope.launch { animator.stop() }
        }
    }

    /**
     * 更新越界偏移量并按需刷新硬件图层与自定义 Overlay。
     */
    private fun updateOffset(newOffset: Float) {
        if (offset != newOffset) {
            offset = newOffset
            invalidatePlacement() // 仅更新放置阶段，不触发子组件测量（Measure）
            if (drawOverlay != null) {
                invalidateDraw()  // 仅当配置了自定义 Overlay 时才触发画布重绘（Draw）
            }
        }
    }

    // --- Layout Handling ---

    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints
    ): MeasureResult {
        val placeable = measurable.measure(constraints)
        return layout(placeable.width, placeable.height) {
            placeable.placeWithLayer(0, 0, layerBlock = layerBlock)
        }
    }

    // --- Drawing Handling ---

    override fun ContentDrawScope.draw() {
        drawContent()
        drawOverlay?.invoke(this, offset)
    }

    // --- Nested Scroll Connection ---

    /**
     * 子容器处理滚动**之前**的拦截阶段：
     * - 当视图已经处于越界拉伸状态（`|offset| > 0.5px`），且用户手指往相反方向推回时，
     *   由当前节点优先消费滑动量使视图向原点恢复，归零后若有剩余增量再交还给子容器正常滚动。
     */
    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput) {
            return dispatcher.dispatchPreScroll(available, source)
        }

        // 用户手指发生拖拽，立即打断正在进行的回弹动画
        stopFlingAnimator()

        val realAvailable = if (nestedScrollToParent) {
            available - dispatcher.dispatchPreScroll(available, source)
        } else {
            available
        }

        val delta = if (isVertical) realAvailable.y else realAvailable.x
        val isSameDirection = sign(delta) == sign(offset)

        // 若当前未处于越界状态，或滑动方向是继续向外拉，则先交给子容器消费
        if (abs(offset) <= visibilityThreshold || isSameDirection) {
            return available - realAvailable
        }

        // 往回推（向原点恢复）固定采用 1:1 线性跟手，保证归零消耗量 consumedDelta = -offset 严格自洽
        val nextOffset = offset + delta

        return if (sign(offset) != sign(nextOffset)) {
            // 本次推回恰好跨过了原点 0：仅消费抵消当前 offset 所需的部分，剩余部分留给子容器滚动
            val consumedDelta = -offset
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
            // 尚未推回原点 0：本次增量全部用于缩减越界偏移
            updateOffset(nextOffset)
            if (isVertical) {
                Offset(x = available.x - realAvailable.x, y = available.y)
            } else {
                Offset(x = available.x, y = available.y - realAvailable.y)
            }
        }
    }

    /**
     * 子容器处理滚动**之后**的承接阶段：
     * - 当子容器已滑到顶部或底部（或内容不满一屏无法滚动），未消费的剩余增量 [available] 会传递至此；
     * - 通过阻尼函数 [calculateNextOffset] 将剩余增量转化为越界拉伸位移。
     */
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
            updateOffset(calculateNextOffset(offset, delta))
        }

        return if (isVertical) {
            Offset(x = available.x - realAvailable.x, y = available.y)
        } else {
            Offset(x = available.x, y = available.y - realAvailable.y)
        }
    }

    /**
     * 子容器开始惯性滑动（Fling）**之前**的拦截阶段：
     * - 若用户松手瞬间已处于越界状态，且甩动初速度方向指向原点（往回甩），
     *   先由弹簧动画带着该初速度回弹至 `0`，若到达原点时速度仍未耗尽，再将剩余速度交给子容器继续 Fling。
     */
    override suspend fun onPreFling(available: Velocity): Velocity {
        val previousAnimator = lastFlingAnimator
        lastFlingAnimator = null
        if (previousAnimator != null && previousAnimator.isRunning) {
            previousAnimator.stop()
        }

        val parentConsumed = if (nestedScrollToParent) {
            dispatcher.dispatchPreFling(available)
        } else {
            Velocity.Zero
        }

        val realAvailable = available - parentConsumed
        var leftVelocity = if (isVertical) realAvailable.y else realAvailable.x

        if (abs(offset) >= visibilityThreshold && sign(leftVelocity) != sign(offset)) {
            val animator = Animatable(offset, visibilityThreshold).also { lastFlingAnimator = it }
            // 设置边界为 0f，一旦在高速回甩中撞击原点立即结束动画并提取剩余速度
            if (leftVelocity < 0) {
                animator.updateBounds(lowerBound = 0f)
            } else if (leftVelocity > 0) {
                animator.updateBounds(upperBound = 0f)
            }
            leftVelocity = animator.animateTo(
                0f,
                spring(springDamp, springStiff, visibilityThreshold),
                leftVelocity
            ) {
                if (lastFlingAnimator === this) {
                    updateOffset(value)
                }
            }.endState.velocity
            if (lastFlingAnimator === animator) {
                lastFlingAnimator = null
                updateOffset(0f)
            }
        }

        return if (isVertical) {
            Velocity(parentConsumed.x, y = available.y - leftVelocity)
        } else {
            Velocity(available.x - leftVelocity, y = parentConsumed.y)
        }
    }

    /**
     * 子容器完成惯性滑动（Fling）**之后**的收尾回弹阶段：
     * - 承接两种回弹场景：
     *   1. 用户拖拽越界后直接松手（`offset != 0f`），视图从当前越界位置平滑弹回原点 `0`；
     *   2. 列表在高速惯性滑动中撞击顶部或底部边界，子容器无法继续消费的剩余冲量 [available] 传入此处，
     *      驱动弹簧先向外产生惯性冲量拉伸，再平滑回弹至原点 `0`。
     */
    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        val realAvailable = if (nestedScrollToParent) {
            available - dispatcher.dispatchPostFling(consumed, available)
        } else {
            available
        }

        val initialVelocity = if (isVertical) realAvailable.y else realAvailable.x

        // 正常列表内滚动停止且无越界偏移/剩余冲量时，直接短路返回，避免无谓创建 Animatable
        if (abs(offset) <= visibilityThreshold && abs(initialVelocity) <= 1f) {
            updateOffset(0f)
            return if (isVertical) {
                Velocity(x = available.x - realAvailable.x, y = available.y)
            } else {
                Velocity(x = available.x, y = available.y - realAvailable.y)
            }
        }

        val animator = Animatable(offset, visibilityThreshold).also { lastFlingAnimator = it }
        animator.animateTo(
            0f,
            spring(springDamp, springStiff, visibilityThreshold),
            initialVelocity
        ) {
            if (lastFlingAnimator === this) {
                updateOffset(value)
            }
        }
        // 动画正常收敛结束后强制归零为 0.0f，避免停留在 (-0.5f, +0.5f) 阈值内的亚像素位置导致文字发虚
        if (lastFlingAnimator === animator) {
            lastFlingAnimator = null
            updateOffset(0f)
        }

        return if (isVertical) {
            Velocity(x = available.x - realAvailable.x, y = available.y)
        } else {
            Velocity(x = available.x, y = available.y - realAvailable.y)
        }
    }
}
