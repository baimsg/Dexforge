@file:OptIn(ExperimentalHazeMaterialsApi::class)

package com.baimsg.ui.composable

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.FabPosition
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.baimsg.ui.theme.DexforgeTheme
import dev.chrisbanes.haze.HazeEffectScope
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials

/**
 * Create by Baimsg on 2024/12/30
 *
 */
@Composable
public fun HazeScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    floatingActionButtonPosition: FabPosition = FabPosition.End,
    containerColor: Color = DexforgeTheme.colorScheme.surface,
    contentColor: Color = DexforgeTheme.colorScheme.onSurface,
    contentWindowInsets: WindowInsets = ScaffoldDefaults.contentWindowInsets,
    hazeState: HazeState = remember { HazeState() },
    blurTopBar: Boolean = false,
    blurBottomBar: Boolean = false,
    topBarStyle: HazeStyle = HazeMaterials.regular(DexforgeTheme.colorScheme.surface),
    bottomBarStyle: HazeStyle = topBarStyle,
    topBarBlur: (HazeEffectScope.() -> Unit)? = null,
    bottomBarBlur: (HazeEffectScope.() -> Unit)? = null,
    content: @Composable (PaddingValues) -> Unit,
) {
    NestedScaffold(
        modifier = modifier,
        topBar = {
            if (blurTopBar) {
                // 如果我们要进行模糊处理，我们明确只想添加一个 Box.
                // Scaffold 具有根据“bottomBar”是否包含布局节点而改变的逻辑.
                Box(
                    modifier = Modifier
                        .hazeEffect(state = hazeState, style = topBarStyle, block = topBarBlur),
                ) {
                    topBar()
                }
            } else {
                topBar()
            }
        },
        bottomBar = {
            if (blurBottomBar) {
                // 我们明确地只想在模糊时添加一个框.
                // Scaffold 具有根据“bottomBar”是否包含布局节点而改变的逻辑.
                Box(
                    modifier = Modifier
                        .hazeEffect(
                            state = hazeState,
                            style = bottomBarStyle,
                            block = bottomBarBlur
                        ),
                ) {
                    bottomBar()
                }
            } else {
                bottomBar()
            }
        },
        snackbarHost = snackbarHost,
        floatingActionButton = floatingActionButton,
        floatingActionButtonPosition = floatingActionButtonPosition,
        containerColor = containerColor,
        contentColor = contentColor,
        contentWindowInsets = contentWindowInsets,
    ) { contentPadding ->
        Box(Modifier.hazeSource(state = hazeState)) {
            content(contentPadding)
        }
    }
}
