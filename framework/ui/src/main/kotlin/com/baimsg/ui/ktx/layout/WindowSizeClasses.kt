package com.baimsg.ui.ktx.layout

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.adaptive.WindowAdaptiveInfo
import androidx.compose.runtime.Stable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowSizeClass

/**
 * Create by Baimsg on 2025/10/25
 *
 */

private object PanePaddings {
    private val compactCompact = PaddingValues(horizontal = 16.dp, vertical = 16.dp)
    private val compactExpanded = PaddingValues(horizontal = 16.dp, vertical = 24.dp)
    private val expandedCompact = PaddingValues(horizontal = 24.dp, vertical = 16.dp)

    @Stable
    fun get(windowSizeClass: WindowSizeClass): PaddingValues {
        val widthIsCompact = windowSizeClass.isWidthCompact
        val heightIsCompact = windowSizeClass.isHeightCompact
        return when {
            widthIsCompact && heightIsCompact -> compactCompact
            widthIsCompact && !heightIsCompact -> compactExpanded
            !widthIsCompact && heightIsCompact -> expandedCompact
            else -> PaddingValues(horizontal = 24.dp, vertical = 24.dp)
        }
    }
}

public inline val WindowAdaptiveInfo.isWidthCompact: Boolean
    get() = windowSizeClass.isWidthCompact

public inline val WindowAdaptiveInfo.isWidthAtLeastMedium: Boolean
    get() = windowSizeClass.isWidthAtLeastMedium

public inline val WindowAdaptiveInfo.isWidthAtLeastExpanded: Boolean
    get() = windowSizeClass.isWidthAtLeastExpanded

public inline val WindowAdaptiveInfo.isHeightCompact: Boolean
    get() = windowSizeClass.isHeightCompact

public inline val WindowAdaptiveInfo.isHeightAtLeastMedium: Boolean
    get() = windowSizeClass.isHeightAtLeastMedium


public val WindowSizeClass.isWidthCompact: Boolean
    get() = !isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)

public val WindowSizeClass.isWidthAtLeastMedium: Boolean
    get() = isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)

public val WindowSizeClass.isWidthAtLeastExpanded: Boolean
    get() = isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND)

public val WindowSizeClass.isHeightCompact: Boolean
    get() = !isHeightAtLeastBreakpoint(WindowSizeClass.HEIGHT_DP_MEDIUM_LOWER_BOUND)

public val WindowSizeClass.isHeightAtLeastMedium: Boolean
    get() = isHeightAtLeastBreakpoint(WindowSizeClass.HEIGHT_DP_MEDIUM_LOWER_BOUND)


public val WindowSizeClass.isHeightAtLeastExpanded: Boolean
    get() = isHeightAtLeastBreakpoint(WindowSizeClass.HEIGHT_DP_EXPANDED_LOWER_BOUND)


@Stable
public val WindowSizeClass.panePadding: PaddingValues
    get() = PanePaddings.get(this)

@Stable
public val WindowSizeClass.paneHorizontalPadding: Dp
    get() = if (isWidthCompact) 16.dp else 24.dp

@Stable
public val WindowSizeClass.paneVerticalPadding: Dp
    get() = if (isHeightCompact) 16.dp else 24.dp

/**
 * 在一个主要的滚动列表中卡片的间距
 */
@Stable
public val WindowSizeClass.cardHorizontalPadding: Dp
    get() = if (isWidthCompact) 16.dp else 20.dp

/**
 * 在一个主要的滚动列表中卡片的间距
 */
@Stable
public val WindowSizeClass.cardVerticalPadding: Dp
    get() = if (isHeightCompact) 16.dp else 20.dp

private val zeroInsets = WindowInsets(0.dp) // single instance to be shared

@Stable
public val WindowInsets.Companion.Zero: WindowInsets
    get() = zeroInsets
