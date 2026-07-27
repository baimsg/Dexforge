package com.baimsg.ui.toast

import androidx.compose.ui.Alignment

/**
 * 仅支持内置对齐.
 */
internal fun Alignment.isBottomAlign(): Boolean {
    return this == Alignment.BottomCenter ||
            this == Alignment.BottomStart ||
            this == Alignment.BottomEnd
}