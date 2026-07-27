package com.baimsg.ui.ktx.ui

import android.content.res.Resources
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

public val Number.dp: Int get() = (toInt() * Resources.getSystem().displayMetrics.density).toInt()