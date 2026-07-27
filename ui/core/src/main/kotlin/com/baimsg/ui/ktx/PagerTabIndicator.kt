package com.baimsg.ui.ktx


import androidx.compose.material3.TabPosition
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.lerp
import kotlin.math.abs

/**
 * Create by Baimsg on 2025/5/5
 *
 */

public fun MeasureScope.measureTabIndicatorOffset(
    tabPositions: List<TabPosition>,
    currentPage: Int,
    fraction: Float,
    measurable: Measurable,
    constraints: Constraints,
    useFullWidth: Boolean = false,
): MeasureResult {
    val currentTab = tabPositions[currentPage]
    val previousTab = tabPositions.getOrNull(currentPage - 1)
    val nextTab = tabPositions.getOrNull(currentPage + 1)

    val width = lerp(
        currentTab.getWidth(useFullWidth),
        getTab(previousTab, currentTab, nextTab, fraction).getWidth(useFullWidth),
        abs(fraction),
    )

    val offset = lerp(
        currentTab.getOffset(useFullWidth),
        getTab(previousTab, currentTab, nextTab, fraction).getOffset(useFullWidth),
        abs(fraction),
    )

    val placeable = measurable.measure(
        Constraints(
            minWidth = width.roundToPx(),
            maxWidth = width.roundToPx(),
            minHeight = 0,
            maxHeight = constraints.maxHeight
        )
    )

    return layout(maxOf(placeable.width, constraints.maxWidth), maxOf(placeable.height, constraints.minHeight)) {
        placeable.placeRelative(
            offset.roundToPx(),
            maxOf(constraints.minHeight - placeable.height, 0)
        )
    }
}

private fun getTab(
    previousTab: TabPosition?,
    currentTab: TabPosition,
    nextTab: TabPosition?,
    fraction: Float,
): TabPosition {
    return when {
        fraction > 0 && nextTab != null -> nextTab
        fraction < 0 && previousTab != null -> previousTab
        else -> currentTab
    }
}

private fun TabPosition.getOffset(useFullWidth: Boolean = false) =
    if (useFullWidth) left else midOffset

private fun TabPosition.getWidth(useFullWidth: Boolean = false) =
    if (useFullWidth) width else contentWidth

private val TabPosition.midOffset: Dp
    get() = left + (width - contentWidth) / 2
