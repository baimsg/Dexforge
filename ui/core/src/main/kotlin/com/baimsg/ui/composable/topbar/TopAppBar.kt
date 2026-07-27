package com.baimsg.ui.composable.topbar

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.baimsg.ui.theme.DexforgeTheme

/**
 * Create by Baimsg on 2026/3/24
 *
 */
@Composable
public fun TopAppBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    expandedHeight: Dp = TopAppBarDefaults.TopAppBarExpandedHeight,
    windowInsets: WindowInsets = TopAppBarDefaults.windowInsets,
    colors: TopAppBarColors = TopAppBarDefaults.topAppBarColors(
        containerColor = DexforgeTheme.colorScheme.background0,
        scrolledContainerColor = DexforgeTheme.colorScheme.background1,
        navigationIconContentColor = DexforgeTheme.colorScheme.text,
        titleContentColor = DexforgeTheme.colorScheme.text,
        actionIconContentColor = DexforgeTheme.colorScheme.text,
        subtitleContentColor = DexforgeTheme.colorScheme.textSecondary
    ),
    scrollBehavior: TopAppBarScrollBehavior? = null,
    contentPadding: PaddingValues = TopAppBarDefaults.ContentPadding,
): Unit = androidx.compose.material3.TopAppBar(
    title = title,
    modifier = modifier,
    navigationIcon = navigationIcon,
    actions = actions,
    expandedHeight = expandedHeight,
    windowInsets = windowInsets,
    colors = colors,
    scrollBehavior = scrollBehavior,
    contentPadding = contentPadding
)