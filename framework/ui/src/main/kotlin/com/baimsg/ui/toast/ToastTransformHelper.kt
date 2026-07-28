package com.baimsg.ui.toast

import androidx.compose.runtime.Stable
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp

/**
 * 用于计算 Toast 项转换的辅助类.
 */
@Stable
internal class ToastTransformHelper(
    private val density: Density,
    private val maxVisibleToasts: Int,
) {
    fun calcScale(layoutIndex: Int): Float {
        val index = layoutIndex.coerceIn(0, maxVisibleToasts)
        return 1f - 0.4f * (index / maxVisibleToasts.toFloat())
    }

    fun calcTranslationY(
        itemHeightProvider: ItemHeightProvider,
        isBottomAlign: Boolean,
        expanded: Boolean,
        layoutIndex: Int,
    ): Float {
        val index = layoutIndex.coerceIn(0, maxVisibleToasts)
        if (index == 0) {
            // 前一项无偏移
            return 0f
        }
        val frontItemHeight = itemHeightProvider.get(0)
        val factor = if (isBottomAlign) -1f else 1f
        return if (expanded) {
            val impactOffset = with(density) { ((-16).dp).toPx() }
            var tranY = 0f
            // 只需将物品的高度相加即可
            for (i in 0..<index) {
                tranY += itemHeightProvider.get(0) + impactOffset
            }
            tranY * factor
        } else {
            val maxOffset = with(density) { 12.dp.toPx() }
            val scale = 1f - 0.3f * (index / maxVisibleToasts.toFloat())
            val diff = if (frontItemHeight > 0) {
                // 应用当前项目高度和前一个项目高度之间的差异，否则如果当前项目的高度不同，它们将会重叠.
                frontItemHeight - itemHeightProvider.get(index)
            } else {
                0
            }
            (maxOffset * index + diff) * scale * factor
        }
    }
}