package com.baimsg.ui.composable.scrollbar

import android.annotation.SuppressLint
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import kotlin.math.roundToInt

/**
 * 记住一个函数来对 [LazyListState] 的 [Scrollbar] 拇指位置位移做出反应
 * @param itemsAvailable 列表中的项目数量.
 */
@Composable
public fun LazyListState.rememberDraggableScroller(
    itemsAvailable: Int,
): (Float) -> Unit = rememberDraggableScroller(
    itemsAvailable = itemsAvailable,
    scroll = ::scrollToItem,
)

/**
 * 记住一个函数来对 [LazyGridState] 的 [Scrollbar] 拇指位置位移做出反应
 * @param itemsAvailable 网格中的项目数量.
 */
@Composable
public fun LazyGridState.rememberDraggableScroller(
    itemsAvailable: Int,
): (Float) -> Unit = rememberDraggableScroller(
    itemsAvailable = itemsAvailable,
    scroll = ::scrollToItem,
)

/**
 * 记住一个函数来对 [LazyStaggeredGridState] 的 [Scrollbar] 拇指位置位移做出反应
 * @param itemsAvailable 交错网格中的项目数量.
 */
@SuppressLint("ComposeUnstableReceiver")
@Composable
public fun LazyStaggeredGridState.rememberDraggableScroller(
    itemsAvailable: Int,
): (Float) -> Unit = rememberDraggableScroller(
    itemsAvailable = itemsAvailable,
    scroll = ::scrollToItem,
)

/**
 * 在惰性布局中对 [Scrollbar] 拇指位移做出反应的通用函数.
 * @param itemsAvailable 布局中可滚动的项目总数.
 * @param scroll 当索引被识别为滚动时要调用的函数.
 */
@Composable
private inline fun rememberDraggableScroller(
    itemsAvailable: Int,
    crossinline scroll: suspend (index: Int) -> Unit,
): (Float) -> Unit {
    var percentage by remember { mutableFloatStateOf(Float.NaN) }
    val itemCount by rememberUpdatedState(itemsAvailable)

    LaunchedEffect(percentage) {
        if (percentage.isNaN()) return@LaunchedEffect
        val indexToFind = (itemCount * percentage).roundToInt()
        scroll(indexToFind)
    }
    return remember {
        { newPercentage -> percentage = newPercentage }
    }
}
