package com.baimsg.ui.composable.topbar

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.baimsg.ui.theme.DexforgeTheme

/**
 * Create by Baimsg on 2025/3/4
 *
 */
public object SearchTopBarDefaults {

    public val SearchTopBarExpandedHeight: Dp = 64.0.dp

    /** Default insets to be used and consumed by the top app bars */
    public val windowInsets: WindowInsets
        @Composable
        get() =
            WindowInsets.safeDrawing.only(
                WindowInsetsSides.Horizontal + WindowInsetsSides.Top
            )

    @Composable
    public fun searchTopBarColors(): SearchTopBarColors = SearchTopBarColors(
        containerColor = DexforgeTheme.colorScheme.surfaceContainer,
        scrolledContainerColor = DexforgeTheme.colorScheme.surface,
        navigationIconContentColor = DexforgeTheme.colorScheme.onSurface,
        titleContentColor = DexforgeTheme.colorScheme.onSurface,
        actionIconContentColor = DexforgeTheme.colorScheme.onSurface,
        searchTextFieldContainerColor = DexforgeTheme.colorScheme.secondaryContainer,
        searchTextContentColor = DexforgeTheme.colorScheme.onSecondaryContainer,
    )

}