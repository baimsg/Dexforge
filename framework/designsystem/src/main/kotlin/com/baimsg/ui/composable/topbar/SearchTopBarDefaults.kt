package com.baimsg.ui.composable.topbar

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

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
        containerColor = MaterialTheme.colorScheme.surface,
        scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        actionIconContentColor = MaterialTheme.colorScheme.onSurface,
        searchTextFieldContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        searchTextContentColor = MaterialTheme.colorScheme.onSurface,
    )

}