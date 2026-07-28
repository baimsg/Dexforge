package com.baimsg.ui.dragtodismiss

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.Draggable2DState
import androidx.compose.foundation.gestures.draggable2D
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * State for [Modifier.dragToDismiss].
 */
@Stable
public class DragToDismissState(
    internal val coroutineScope: CoroutineScope,
    enabled: Boolean = true,
    animationSpec: AnimationSpec<Offset> = DefaultDragToDismissSpring,
) {
    public var enabled: Boolean by mutableStateOf(enabled)
    public var animationSpec: AnimationSpec<Offset> by mutableStateOf(animationSpec)
    public var offset: Offset by mutableStateOf(Offset.Zero)
        internal set

    internal val draggable2DState = Draggable2DState { dragAmount ->
        offset += dragAmount
    }

    internal var startDragImmediately by mutableStateOf(false)
}

/**
 * Remembers and updates a [DragToDismissState].
 */
@Composable
public fun rememberUpdatedDragToDismissState(
    enabled: Boolean = true,
    animationSpec: AnimationSpec<Offset> = DefaultDragToDismissSpring,
): DragToDismissState {
    val coroutineScope = rememberCoroutineScope()
    return remember {
        DragToDismissState(
            coroutineScope = coroutineScope,
            enabled = enabled,
            animationSpec = animationSpec,
        )
    }.also {
        it.enabled = enabled
        it.animationSpec = animationSpec
    }
}

/**
 * Drag a composable in two dimensions and either dismiss it or animate it back to its origin.
 */
public fun Modifier.dragToDismiss(
    state: DragToDismissState,
    shouldDismiss: (Offset, Velocity) -> Boolean,
    onStart: () -> Unit = {},
    onCancelled: (reset: Boolean) -> Unit = {},
    onDismissed: () -> Unit,
): Modifier = draggable2D(
    state = state.draggable2DState,
    startDragImmediately = state.startDragImmediately,
    enabled = state.enabled,
    onDragStarted = {
        onStart()
    },
    onDragStopped = { velocity ->
        if (shouldDismiss(state.offset, velocity)) {
            state.startDragImmediately = false
            onDismissed()
            state.offset = Offset.Zero
        } else {
            onCancelled(false)
            state.coroutineScope.launch {
                try {
                    state.startDragImmediately = true
                    state.draggable2DState.drag {
                        animate(
                            typeConverter = Offset.VectorConverter,
                            initialValue = state.offset,
                            targetValue = Offset.Zero,
                            initialVelocity = Offset(
                                x = velocity.x,
                                y = velocity.y,
                            ),
                            animationSpec = state.animationSpec,
                        ) { value, _ ->
                            dragBy(value - state.offset)
                        }
                    }
                    onCancelled(true)
                } finally {
                    state.startDragImmediately = false
                    if (!state.coroutineScope.isActive) state.offset = Offset.Zero
                }
            }
        }
    },
)

private val DefaultDragToDismissSpring = spring<Offset>()
