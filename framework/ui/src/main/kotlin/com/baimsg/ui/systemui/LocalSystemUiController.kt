package com.baimsg.ui.systemui

import android.view.View
import android.view.Window
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider

/**
 * Create by Baimsg on 2025/2/13
 *
 */
public val LocalSystemUiController: ProvidableCompositionLocal<SystemUiController> =
    compositionLocalOf {
        error("No SystemUiController provided")
    }

@Composable
public fun rememberSystemUiController(): SystemUiController {
    val view = LocalView.current
    val window = view.findWindow()

    return remember(window, view) {
        AndroidSystemUiControllerImpl(window, view)
    }
}

@Composable
private fun View.findWindow(): Window? =
    (this.parent as? DialogWindowProvider)?.window ?: LocalView.current.context.findWindow()
