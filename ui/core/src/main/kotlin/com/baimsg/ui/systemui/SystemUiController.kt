package com.baimsg.ui.systemui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.View
import android.view.Window
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.baimsg.common.ktx.packageutils.isAtLeastAndroid10


public interface SystemUiController {
    public fun showStatusBars()
    public fun hideStatusBars()
    public fun showSystemBars()
    public fun hideSystemBars(systemBarsBehavior: Int)

    public fun setStatusBarColor(
        color: Color,
        darkIcons: Boolean = color.luminance() > 0.5f,
    )

    public fun setNavigationBarColor(
        color: Color,
        darkIcons: Boolean = color.luminance() > 0.5f,
    )
}

public fun SystemUiController.toggleStatusBars(show: Boolean) {
    if (show) showStatusBars() else hideStatusBars()
}

public fun SystemUiController.toggleSystemBars(show: Boolean) {
    if (show) showSystemBars() else hideSystemBars(DefaultSystemBarsBehavior)
}

public fun SystemUiController.setSystemBarsColor(color: Color, darkIcons: Boolean) {
    setStatusBarColor(color = color, darkIcons = darkIcons)
    setNavigationBarColor(color = color, darkIcons = darkIcons)
}


internal fun Context.findWindow(): Window? = when (this) {
    is Activity -> window
    is ContextWrapper -> baseContext.findWindow()
    else -> null
}

@Suppress("DEPRECATION")
internal class AndroidSystemUiControllerImpl(
    private val window: Window?,
    view: View,
) : SystemUiController {

    private val windowInsetsController = window?.let {
        WindowCompat.getInsetsController(it, view)
    }

    private var statusBarDarkContentEnabled: Boolean
        get() = windowInsetsController?.isAppearanceLightStatusBars == true
        set(value) {
            windowInsetsController?.isAppearanceLightStatusBars = value.not()
        }

    private var navigationBarDarkContentEnabled: Boolean
        get() = windowInsetsController?.isAppearanceLightNavigationBars == true
        set(value) {
            windowInsetsController?.isAppearanceLightNavigationBars = value.not()
        }

    private var isNavigationBarContrastEnforced: Boolean
        get() = isAtLeastAndroid10 && window?.isNavigationBarContrastEnforced == true
        set(value) {
            if (isAtLeastAndroid10) window?.isNavigationBarContrastEnforced = value
        }

    override fun showStatusBars() {
        windowInsetsController?.show(WindowInsetsCompat.Type.statusBars())
    }

    override fun hideStatusBars() {
        windowInsetsController?.hide(WindowInsetsCompat.Type.statusBars())
    }

    override fun showSystemBars() {
        windowInsetsController?.show(WindowInsetsCompat.Type.systemBars())
    }

    override fun hideSystemBars(systemBarsBehavior: Int) {
        windowInsetsController?.systemBarsBehavior = systemBarsBehavior
        windowInsetsController?.hide(WindowInsetsCompat.Type.systemBars())
    }

    override fun setStatusBarColor(color: Color, darkIcons: Boolean) {
        statusBarDarkContentEnabled = darkIcons

        window?.statusBarColor = when {
            darkIcons && !statusBarDarkContentEnabled -> {
                // 如果我们设置为使用深色图标，但我们的 windowInsetsController 调用没有成功
                // （通常是由于 API 级别），我们会改为转换颜色以保持对比度
                BlackScrimmed(color)
            }

            else -> color
        }.toArgb()
    }

    override fun setNavigationBarColor(
        color: Color,
        darkIcons: Boolean,
    ) {
        navigationBarDarkContentEnabled = darkIcons
        isNavigationBarContrastEnforced = false

        window?.navigationBarColor = when {
            darkIcons && !navigationBarDarkContentEnabled -> {
                // 如果我们设置为使用深色图标，但我们的 windowInsetsController 调用没有成功
                // （通常是由于 API 级别），我们会改为转换颜色以保持对比度
                BlackScrimmed(color)
            }

            else -> color
        }.toArgb()
    }

}

private val BlackScrim = Color(0f, 0f, 0f, 0.3f) // 30% opaque black
private val BlackScrimmed: (Color) -> Color = { original ->
    BlackScrim.compositeOver(original)
}

internal val DefaultSystemBarsBehavior: Int
    get() = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE