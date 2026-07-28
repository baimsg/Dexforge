package com.baimsg.ui.compositionlocal

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Create by Baimsg on 2025/4/6
 *
 */
public val LocalScrollConfig: ProvidableCompositionLocal<ScrollConfig> = staticCompositionLocalOf {
    ScrollConfig()
}

@Immutable
public data class ScrollConfig(
    val springStiff: Float = 150f,
    val springDamp: Float = 0.86f,
    val dragP: Float = 50f
)