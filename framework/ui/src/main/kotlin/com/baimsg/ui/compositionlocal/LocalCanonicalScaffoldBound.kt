package com.baimsg.ui.compositionlocal

import androidx.compose.runtime.compositionLocalOf

internal data class CanonicalScaffoldBound(
    val start: Boolean = false,
    val top: Boolean = false,
    val end: Boolean = false,
    val bottom: Boolean = false,
)

internal val LocalCanonicalScaffoldBound = compositionLocalOf { CanonicalScaffoldBound() }
