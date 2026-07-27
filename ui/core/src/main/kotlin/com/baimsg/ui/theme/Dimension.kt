package com.baimsg.ui.theme

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.Stable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Stable
public data class Dimension(
    val margin: Dp,
    val spacer: Dp,
    val targetSpacing: Dp = 8.dp,
    val minPadding: Dp = 4.dp,
    val padding: Dp = 8.dp,
)

public val compactDimension: Dimension = Dimension(
    16.dp,
    16.dp,
)

public val mediumDimension: Dimension = Dimension(
    20.dp,
    20.dp,
)

public val expandedDimension: Dimension = Dimension(
    24.dp,
    24.dp,
)

public val LocalDimension: ProvidableCompositionLocal<Dimension> = staticCompositionLocalOf {
    compactDimension
}
