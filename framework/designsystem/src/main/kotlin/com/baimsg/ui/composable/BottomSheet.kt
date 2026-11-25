package com.baimsg.ui.composable

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Indication
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.DragScope
import androidx.compose.foundation.gestures.DraggableState
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.min

/**
 * Create by Baimsg on 2025/4/19
 *
 */
@Composable
public fun BottomSheet(
    state: BottomSheetState,
    modifier: Modifier = Modifier,
    onDismissRequest: (() -> Unit)? = null,
    onCollapseRequest: (() -> Unit)? = null,
    backHandlerEnabled: Boolean = true,
    sheetGesturesEnabled: Boolean = true,
    indication: Indication? = LocalIndication.current,
    shape: Shape = BottomSheetDefaults.ExpandedShape,
    containerColor: Color = BottomSheetDefaults.ContainerColor,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    tonalElevation: Dp = BottomSheetDefaults.Elevation,
    contentWindowInsets: @Composable () -> WindowInsets = { BottomSheetDefaults.windowInsets },
    collapsedContent: @Composable BoxScope.(Modifier) -> Unit,
    dragHandle: @Composable (() -> Unit)? = { BottomSheetDefaults.DragHandle() },
    content: @Composable ColumnScope.() -> Unit
) {
    val coroutineScope = rememberCoroutineScope()

    val animateToDismiss: () -> Unit = {
        coroutineScope
            .launch { state.collapseSoft() }
            .invokeOnCompletion {
                if (state.collapsed) {
                    onCollapseRequest?.invoke()
                } else if (state.dismissed) {
                    onDismissRequest?.invoke()
                }
            }
    }

    val settleToDismiss: (velocity: Float) -> Unit = {
        coroutineScope
            .launch { state.fling(it) }
            .invokeOnCompletion {
                if (state.collapsed) {
                    onCollapseRequest?.invoke()
                } else if (state.dismissed) {
                    onDismissRequest?.invoke()
                }
            }
    }

    Box(
        modifier = modifier
            .offset {
                IntOffset(
                    x = 0,
                    y = (state.expandedBound - state.value).coerceAtLeast(0.dp).toPx().toInt()
                )
            }
            .let {
                if (sheetGesturesEnabled) {
                    it
                        .pointerInput(state) {
                            val velocityTracker = VelocityTracker()
                            detectVerticalDragGestures(
                                onVerticalDrag = { change, dragAmount ->
                                    velocityTracker.addPointerInputChange(change)
                                    state.dispatchRawDelta(dragAmount)
                                },
                                onDragCancel = {
                                    velocityTracker.resetTracking()
                                    state.snapTo(state.collapsedBound)
                                },
                                onDragEnd = {
                                    val velocity = -velocityTracker.calculateVelocity().y
                                    velocityTracker.resetTracking()
                                    coroutineScope.launch {
                                        state.fling(velocity)
                                    }.invokeOnCompletion {
                                        if (state.collapsed) {
                                            onCollapseRequest?.invoke()
                                        } else if (state.dismissed) {
                                            onDismissRequest?.invoke()
                                        }
                                    }
                                }
                            )
                        }
                        .nestedScroll(
                            connection = remember(state) {
                                PreUpPostDownNestedScrollConnection(state, settleToDismiss)
                            }
                        )
                } else {
                    it
                }
            }


    ) {

        val predictiveBackProgress = remember { Animatable(initialValue = 0f) }

        if (state.value > state.collapsedBound) CallbackPredictiveBackHandler(
            enabled = !state.collapsing && backHandlerEnabled,
            onStart = { },
            onProgress = {
                predictiveBackProgress.snapTo(PredictiveBack.transform(it))
            },
            onFinish = {
                animateToDismiss()
                predictiveBackProgress.snapTo(0f)
            },
            onCancel = {
                predictiveBackProgress.snapTo(0f)
            }
        )

        BottomSheetContent(
            state = state,
            coroutineScope = coroutineScope,
            predictiveBackProgress = predictiveBackProgress,
            indication = indication,
            shape = shape,
            containerColor = containerColor,
            contentColor = contentColor,
            tonalElevation = tonalElevation,
            contentWindowInsets = contentWindowInsets,
            dragHandle = dragHandle,
            collapsedContent = collapsedContent,
            content = content
        )

    }
}


@Composable
internal fun BoxScope.BottomSheetContent(
    state: BottomSheetState,
    coroutineScope: CoroutineScope,
    predictiveBackProgress: Animatable<Float, AnimationVector1D>,
    indication: Indication?,
    shape: Shape,
    containerColor: Color,
    contentColor: Color,
    tonalElevation: Dp,
    contentWindowInsets: @Composable () -> WindowInsets,
    dragHandle: @Composable (() -> Unit)?,
    collapsedContent: @Composable BoxScope.(Modifier) -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = Modifier
            .windowInsetsPadding(contentWindowInsets())
            .graphicsLayer {
                val sheetOffset = state.value.value
                val sheetHeight = size.height
                if (!sheetHeight.isNaN() && sheetHeight != 0f) {
                    val progress = predictiveBackProgress.value
                    scaleX = calculatePredictiveBackScaleX(progress)
                    scaleY = calculatePredictiveBackScaleY(progress)
                    transformOrigin =
                        TransformOrigin(0.5f, (sheetOffset + sheetHeight) / sheetHeight)
                }
            },
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
        tonalElevation = tonalElevation,
    ) {
        Column(
            modifier = Modifier
                .graphicsLayer {
                    val progress = predictiveBackProgress.value
                    val predictiveBackScaleX = calculatePredictiveBackScaleX(progress)
                    val predictiveBackScaleY = calculatePredictiveBackScaleY(progress)
                    // 保留子内容的原始纵横比和对齐方式.
                    scaleY =
                        if (predictiveBackScaleY != 0f) predictiveBackScaleX / predictiveBackScaleY else 1f
                    transformOrigin = PredictiveBackChildTransformOrigin
                }
        ) {
            if (dragHandle != null) {
                Box(
                    modifier =
                        Modifier
                            .align(Alignment.CenterHorizontally),
                ) {
                    dragHandle()
                }
            }
            if (!state.dismissed && !state.collapsed) content()
        }

        if (!state.expanded && !state.dismissed) Box(
            modifier = Modifier
                .graphicsLayer {
                    alpha = 1f - (state.progress * 16).coerceAtMost(1f)
                }
                .fillMaxWidth()
                .height(state.collapsedBound)
        ) {
            collapsedContent(
                Modifier.clickable(
                    onClick = {
                        coroutineScope.launch {
                            state.expandSoft()
                        }
                    },
                    indication = indication,
                    interactionSource = remember { MutableInteractionSource() }
                )
            )
        }
    }

}

@Stable
public class BottomSheetState internal constructor(
    density: Density,
    initialValue: Dp,
    private val coroutineScope: CoroutineScope,
    private val onAnchorChanged: (Anchor) -> Unit,
    public val dismissedBound: Dp,
    public val collapsedBound: Dp,
    public val expandedBound: Dp
) : DraggableState {

    private val animatable: Animatable<Dp, AnimationVector1D> = Animatable(
        initialValue = initialValue,
        typeConverter = Dp.VectorConverter
    )

    public val value: Dp by animatable.asState()

    private val draggableState: DraggableState = DraggableState { delta ->
        coroutineScope.launch {
            animatable.snapTo(animatable.value - with(density) { delta.toDp() })
        }
    }

    override suspend fun drag(
        dragPriority: MutatePriority,
        block: suspend DragScope.() -> Unit
    ): Unit =
        draggableState.drag(dragPriority, block)

    override fun dispatchRawDelta(delta: Float): Unit = draggableState.dispatchRawDelta(delta)

    public val dismissed: Boolean by derivedStateOf { value == dismissedBound }
    public val collapsed: Boolean by derivedStateOf { value == collapsedBound }
    public val expanded: Boolean by derivedStateOf { value == expandedBound }

    public val collapsing: Boolean by derivedStateOf {
        animatable.targetValue == collapsedBound || animatable.targetValue == dismissedBound
    }

    public val progress: Float by derivedStateOf { 1f - (expandedBound - value) / (expandedBound - collapsedBound) }

    private suspend fun deferAnimateTo(
        newValue: Dp,
        spec: AnimationSpec<Dp> = spring()
    ) = animatable.animateTo(newValue, spec)

    /**
     * 关闭
     */
    private suspend fun dismiss(spec: AnimationSpec<Dp> = spring()) {
        onAnchorChanged(Anchor.Dismissed)
        deferAnimateTo(dismissedBound, spec)
    }

    /**
     * 折叠
     */
    private suspend fun collapse(spec: AnimationSpec<Dp> = spring()) {
        onAnchorChanged(Anchor.Collapsed)
        deferAnimateTo(collapsedBound, spec)
    }

    /**
     * 扩展
     */
    private suspend fun expand(spec: AnimationSpec<Dp> = spring()) {
        onAnchorChanged(Anchor.Expanded)
        deferAnimateTo(expandedBound, spec)
    }

    public suspend fun collapseSoft(): Unit = collapse(tween(300))
    public suspend fun expandSoft(): Unit = expand(tween(300))
    public suspend fun dismissSoft(): Unit = dismiss(tween(300))

    public fun snapTo(value: Dp): Job = coroutineScope.launch {
        animatable.snapTo(value)
    }

    public suspend fun fling(velocity: Float): Unit = when {
        velocity > 250 -> expand()
        velocity < -250 -> {
            if (value < collapsedBound) {
                dismiss()
            } else {
                collapse()
            }
        }

        else -> {
            val l1 = (collapsedBound - dismissedBound) / 2
            val l2 = (expandedBound - collapsedBound) / 2

            when (value) {
                in dismissedBound..l1 -> dismiss()

                in l1..l2 -> collapse()


                in l2..expandedBound -> expand()

                else -> Unit
            }
        }
    }

    @JvmInline
    public value class Anchor private constructor(internal val value: Int) {
        public companion object {
            public val Dismissed: Anchor = Anchor(value = 0)
            public val Collapsed: Anchor = Anchor(value = 1)
            public val Expanded: Anchor = Anchor(value = 2)
        }

        internal object Saver : androidx.compose.runtime.saveable.Saver<Anchor, Int> {
            override fun restore(value: Int) = when (value) {
                0 -> Dismissed
                1 -> Collapsed
                2 -> Expanded
                else -> error("Anchor $value does not exist!")
            }

            override fun SaverScope.save(value: Anchor) = value.value
        }
    }

}

internal class PreUpPostDownNestedScrollConnection(
    private val state: BottomSheetState,
    private val onFling: (velocity: Float) -> Unit
) : NestedScrollConnection {
    var isTopReached = false

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (state.expanded && available.y < 0) isTopReached = false

        return if (isTopReached && available.y < 0 && source == NestedScrollSource.UserInput) {
            state.dispatchRawDelta(available.y)
            available
        } else Offset.Zero
    }

    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource
    ): Offset {
        if (!isTopReached) isTopReached = consumed.y == 0f && available.y > 0

        return if (isTopReached && source == NestedScrollSource.UserInput) {
            state.dispatchRawDelta(available.y)
            available
        } else Offset.Zero
    }

    override suspend fun onPreFling(available: Velocity) = if (isTopReached) {
        val velocity = -available.y
        onFling(velocity)
        available
    } else Velocity.Zero

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        isTopReached = false
        return Velocity.Zero
    }
}

@Composable
public fun rememberBottomSheetState(
    dismissedBound: Dp,
    expandedBound: Dp,
    key: Any? = Unit,
    collapsedBound: Dp = dismissedBound,
    initialAnchor: BottomSheetState.Anchor = BottomSheetState.Anchor.Dismissed,
    onAnchorChanged: ((BottomSheetState.Anchor) -> Unit)? = null,
): BottomSheetState {
    val density = LocalDensity.current

    val coroutineScope = rememberCoroutineScope()

    var previousAnchor by rememberSaveable(stateSaver = BottomSheetState.Anchor.Saver) {
        mutableStateOf(initialAnchor)
    }

    return remember(
        key,
        dismissedBound,
        expandedBound,
        collapsedBound,
        onAnchorChanged,
        coroutineScope
    ) {
        BottomSheetState(
            density = density,
            onAnchorChanged = {
                previousAnchor = it
                onAnchorChanged?.invoke(it)
            },
            coroutineScope = coroutineScope,
            dismissedBound = dismissedBound.coerceAtMost(expandedBound),
            collapsedBound = collapsedBound,
            expandedBound = expandedBound,
            initialValue = when (previousAnchor) {
                BottomSheetState.Anchor.Dismissed -> dismissedBound
                BottomSheetState.Anchor.Collapsed -> collapsedBound
                BottomSheetState.Anchor.Expanded -> expandedBound
                else -> error("Unknown BottomSheet anchor")
            }
        )
    }
}

@Composable
public fun CallbackPredictiveBackHandler(
    enabled: Boolean,
    onStart: suspend () -> Unit,
    onProgress: suspend (Float) -> Unit,
    onFinish: suspend () -> Unit,
    onCancel: suspend () -> Unit
): Unit = PredictiveBackHandler(enabled = enabled) { progress ->
    onStart()
    try {
        progress.collect {
            onProgress(it.progress)
        }
        onFinish()
    } catch (_: CancellationException) {
        onCancel()
    }
}

private fun GraphicsLayerScope.calculatePredictiveBackScaleX(progress: Float): Float {
    val width = size.width
    return if (width.isNaN() || width == 0f) {
        1f
    } else {
        1f - lerp(0f, min(PredictiveBackMaxScaleYDistance.toPx(), width), progress) / width
    }
}

private fun GraphicsLayerScope.calculatePredictiveBackScaleY(progress: Float): Float {
    val height = size.height
    return if (height.isNaN() || height == 0f) {
        1f
    } else {
        1f - lerp(0f, min(PredictiveBackMaxScaleXDistance.toPx(), height), progress) / height
    }
}

internal object PredictiveBack {
    internal fun transform(progress: Float) = PredictiveBackEasing.transform(progress)
}

private val PredictiveBackMaxScaleXDistance = 48.dp
private val PredictiveBackMaxScaleYDistance = 24.dp
private val PredictiveBackChildTransformOrigin = TransformOrigin(0.5f, 0f)
private val PredictiveBackEasing: Easing = CubicBezierEasing(0.1f, 0.1f, 0f, 1f)