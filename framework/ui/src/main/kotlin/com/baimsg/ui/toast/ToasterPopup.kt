package com.baimsg.ui.toast

import android.annotation.SuppressLint
import android.view.MotionEvent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.window.Popup

/**
 * Create by Baimsg on 2024/11/5
 *
 */
@OptIn(ExperimentalComposeUiApi::class)
@SuppressLint("ClickableViewAccessibility")
@Composable
internal fun ToasterPopup(
    alignment: Alignment,
    modifier: Modifier = Modifier,
    offset: IntOffset = IntOffset.Zero,
    content: @Composable () -> Unit,
) {
    val backView = LocalView.current

    Popup(alignment = alignment) {
        val innerView = LocalView.current

        var contentBounds by remember { mutableStateOf(Rect.Zero) }

        Box(
            modifier = Modifier
                // 这样可以防止内容大小改变时布局跳转
                // 原因：windowManager.updateViewLayout() 将对视图位置进行动画处理
                .fillMaxSize()
                .pointerInteropFilter {
                    val isTouchOnContent = contentBounds.contains(Offset(it.x, it.y))
                    if (isTouchOnContent && it.action == MotionEvent.ACTION_DOWN) {
                        // 我们将处理这些触摸事件
                        return@pointerInteropFilter false
                    }

                    val outerLocation = intArrayOf(0, 0)
                    val innerLocation = intArrayOf(0, 0)
                    backView.getLocationOnScreen(outerLocation)
                    innerView.getLocationOnScreen(innerLocation)
                    val offsetX = innerLocation[0] - outerLocation[0]
                    val offsetY = innerLocation[1] - outerLocation[1]

                    it.offsetLocation(offsetX.toFloat(), offsetY.toFloat())

                    // 将触摸事件发送到后台内容
                    backView.dispatchTouchEvent(it)
                }
                .offset { offset },
            contentAlignment = alignment,
        ) {
            Box(modifier = Modifier.onGloballyPositioned {
                contentBounds = Rect(offset = it.positionInRoot(), size = it.size.toSize())
            }) {
                content()
            }
        }
    }
}
