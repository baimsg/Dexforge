package com.baimsg.ui.ktx.layout

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp

/**
 * Create by Baimsg on 2024/11/14
 *
 */
public inline val Dp.px: Int
    @Composable @ReadOnlyComposable inline get() = with(LocalDensity.current) { roundToPx() }

public inline val Dp.roundedShape: RoundedCornerShape get() = RoundedCornerShape(this)
