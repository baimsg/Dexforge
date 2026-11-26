package com.baimsg.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

public val LocalIsDarkTheme: ProvidableCompositionLocal<Boolean> = staticCompositionLocalOf { false }

/**
 * Create by Baimsg on 2025/11/20
 *
 */
public object DexforgeTheme {

    public val isDarkTheme: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalIsDarkTheme.current

    public val dimension: Dimension
        @Composable
        @ReadOnlyComposable
        get() {
            return LocalDimension.current
        }

    public val colorScheme: ColorScheme
        @Composable
        @ReadOnlyComposable
        get() {
            return MaterialTheme.colorScheme
        }

    public val motionScheme: MotionScheme
        @Composable
        @ReadOnlyComposable
        get() = MaterialTheme.motionScheme

    public val typography: Typography
        @Composable
        @ReadOnlyComposable
        get() = MaterialTheme.typography

}

public val MaterialTheme.dimension: Dimension
    @Composable
    @ReadOnlyComposable
    get() {
        return LocalDimension.current
    }