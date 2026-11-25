package com.baimsg.ui.composable

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.ZeroCornerSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.baimsg.ui.ktx.layout.roundedShape
import kotlinx.coroutines.launch

/**
 * Create by Baimsg on 2025/4/20
 *
 */
public object BottomSheetDefaults {

    public val windowInsets: WindowInsets
        @Composable get() = WindowInsets.safeDrawing.only(WindowInsetsSides.Top)
            .add(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))

    public val ExpandedShape: Shape
        @Composable get() = 12.dp.roundedShape.copy(
            bottomStart = ZeroCornerSize,
            bottomEnd = ZeroCornerSize
        )

    public val ContainerColor: Color
        @Composable get() = MaterialTheme.colorScheme.surface

    public val Elevation: Dp = 1.0.dp

    public val ScrimColor: Color
        @Composable get() = MaterialTheme.colorScheme.scrim

    private val DragHandleVerticalPadding = 22.dp

    @Composable
    public fun DragHandle(
        modifier: Modifier = Modifier,
        width: Dp = 42.dp,
        height: Dp = 6.dp,
        shape: Shape = 28.dp.roundedShape,
        color: Color = MaterialTheme.colorScheme.primaryContainer.copy(.72f),
    ) {
        val scalingRatio = remember { Animatable(initialValue = 1f) }
        val scope = rememberCoroutineScope()

        Surface(
            modifier = modifier
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event: PointerEvent = awaitPointerEvent()
                            event.changes.forEach { _: PointerInputChange ->
                                when (event.type) {
                                    PointerEventType.Press -> {
                                        scope.launch {
                                            scalingRatio.animateTo(1.28f, tween(80))
                                        }
                                    }

                                    PointerEventType.Release -> {
                                        scope.launch {
                                            scalingRatio.animateTo(1f, tween(80))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                .padding(vertical = DragHandleVerticalPadding)
                .graphicsLayer {
                    this.scaleY = scalingRatio.value
                    this.scaleX = scalingRatio.value
                }, color = color, shape = shape
        ) {
            Box(Modifier.size(width = width, height = height))
        }
    }

}