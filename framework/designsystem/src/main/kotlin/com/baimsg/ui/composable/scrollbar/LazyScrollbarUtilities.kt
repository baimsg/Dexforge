package com.baimsg.ui.composable.scrollbar

import androidx.compose.foundation.gestures.ScrollableState
import kotlin.math.abs

/**
 * 对于可见项列表 [visibleItems]，线性插值第一个可见项的索引值，实现流畅的滚动条进度.
 * @param visibleItems 当前可见项目列表.
 * @param itemSize 获取项目尺寸的函数.
 * @param offset 查找项目相对于可视区域起始位置偏移量的函数.
 * @param nextItemOnMainAxis 获取滚动方向上主轴的下一个项目.
 * @param itemIndex 布局中项目索引相对于可用项目总数的查找函数.
 *
 * @return [firstItemPosition..nextItemPosition) 范围内的 [Float]，其中 nextItemPosition 是沿长轴的连续项目的索引.
 * */
internal inline fun <LazyState : ScrollableState, LazyStateItem> LazyState.interpolateFirstItemIndex(
    visibleItems: List<LazyStateItem>,
    crossinline itemSize: LazyState.(LazyStateItem) -> Int,
    crossinline offset: LazyState.(LazyStateItem) -> Int,
    crossinline nextItemOnMainAxis: LazyState.(LazyStateItem) -> LazyStateItem?,
    crossinline itemIndex: (LazyStateItem) -> Int,
): Float {
    if (visibleItems.isEmpty()) return 0f

    val firstItem = visibleItems.first()
    val firstItemIndex = itemIndex(firstItem)

    if (firstItemIndex < 0) return Float.NaN

    val firstItemSize = itemSize(firstItem)
    if (firstItemSize == 0) return Float.NaN

    val itemOffset = offset(firstItem).toFloat()
    val offsetPercentage = abs(itemOffset) / firstItemSize

    val nextItem = nextItemOnMainAxis(firstItem) ?: return firstItemIndex + offsetPercentage

    val nextItemIndex = itemIndex(nextItem)

    return firstItemIndex + ((nextItemIndex - firstItemIndex) * offsetPercentage)
}

/**
 * 返回项目在视口中可见的百分比
 * @param itemSize 项目的大小
 * @param itemStartOffset 项目相对于视口起始位置的偏移量
 * @param viewportStartOffset 视口相对于容器起始位置的偏移量
 * @param viewportEndOffset 视口相对于容器结束位置的偏移量
 */
internal fun itemVisibilityPercentage(
    itemSize: Int,
    itemStartOffset: Int,
    viewportStartOffset: Int,
    viewportEndOffset: Int,
): Float {
    if (itemSize == 0) return 0f
    val itemEnd = itemStartOffset + itemSize
    val startOffset = when {
        itemStartOffset > viewportStartOffset -> 0
        else -> abs(abs(viewportStartOffset) - abs(itemStartOffset))
    }
    val endOffset = when {
        itemEnd < viewportEndOffset -> 0
        else -> abs(abs(itemEnd) - abs(viewportEndOffset))
    }
    val size = itemSize.toFloat()
    return (size - startOffset - endOffset) / size
}
