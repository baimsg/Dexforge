package com.baimsg.ui.theme

import android.os.Build
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RippleConfiguration
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.window.core.layout.WindowSizeClass
import com.baimsg.model.theme.Theme
import com.baimsg.type.theme.BuiltInFontFamily
import com.baimsg.type.theme.ColorMode
import com.baimsg.type.theme.ColorSource
import com.baimsg.ui.systemui.LocalSystemUiController
import com.baimsg.ui.systemui.rememberSystemUiController
import com.baimsg.ui.systemui.setSystemBarsColor
import com.valentinilk.shimmer.LocalShimmerTheme

private val DarkColorScheme = darkColorScheme(
    primary = Purple80,
    secondary = PurpleGrey80,
    tertiary = Pink80
)

private val LightColorScheme = lightColorScheme(
    primary = Purple40,
    secondary = PurpleGrey40,
    tertiary = Pink40
)

@Composable
public fun DexforgeTheme(
    theme: Theme = Theme(
        colorMode = ColorMode.System,
        colorSource = ColorSource.Default,
        fontFamily = BuiltInFontFamily.System
    ),
    content: @Composable () -> Unit
) {
    val windowSizeClass = currentWindowAdaptiveInfoV2().windowSizeClass
    val dimension by remember(windowSizeClass) {
        mutableStateOf(
            when {
                windowSizeClass.isWidthAtLeastBreakpoint(
                    WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND,
                ) -> expandedDimension

                windowSizeClass.isWidthAtLeastBreakpoint(
                    WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND,
                ) -> mediumDimension

                else -> compactDimension
            },
        )
    }

    val systemUiController = rememberSystemUiController()

    val isSystemInDarkTheme = isSystemInDarkTheme()

    val isDark = remember(theme.colorMode, isSystemInDarkTheme) {
        theme.colorMode == ColorMode.Dark || (theme.colorMode == ColorMode.System && isSystemInDarkTheme)
    }

    DisposableEffect(isDark) {
        systemUiController.setSystemBarsColor(
            color = Color.Transparent,
            darkIcons = isDark,
        )
        onDispose {}
    }

    val context = LocalContext.current

    val colorScheme = when {
        theme.colorSource.isDynamic() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(
            context
        )

        else -> if (isDark) DarkColorScheme else LightColorScheme
    }

    CompositionLocalProvider(
        LocalSystemUiController provides systemUiController,
        LocalIndication provides ripple(bounded = true),
        LocalOverscrollFactory provides null,
        LocalRippleConfiguration provides RippleConfiguration(color = colorScheme.outlineVariant),
        LocalDimension provides dimension,
        LocalLayoutDirection provides LayoutDirection.Ltr,
        LocalTextSelectionColors provides TextSelectionColors(
            handleColor = colorScheme.primary,
            backgroundColor = colorScheme.primaryContainer,
        ),
        LocalShimmerTheme provides shimmerTheme(),
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typographyOf(theme.fontFamily),
            content = content
        )
    }

}
