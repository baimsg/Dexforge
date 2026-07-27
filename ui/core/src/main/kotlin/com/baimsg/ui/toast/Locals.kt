package com.baimsg.ui.toast

import androidx.compose.foundation.BorderStroke
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp

/**
 * Composition local to get the content color within the toast slots.
 */
public val LocalToastContentColor: ProvidableCompositionLocal<Color> = compositionLocalOf { Color.Black }

/**
 * Composition local to get the border stroke within the toast slots.
 */
public val LocalToastBorderStroke: ProvidableCompositionLocal<BorderStroke> = compositionLocalOf { BorderStroke(1.dp, Color.LightGray) }

/**
 * Composition local to get the background brush within the toast slots.
 */
public val LocalToastBackground: ProvidableCompositionLocal<Brush> = compositionLocalOf {
    SolidColor(Color.White)
}