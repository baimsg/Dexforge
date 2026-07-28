package com.baimsg.ui.ktx.painter

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.core.graphics.drawable.toBitmap
import com.baimsg.ui.icon.DebuggingIcons
import com.baimsg.ui.icon.LauncherMonochrome

/**
 * Create by Baimsg on 2024/11/15
 *
 */
@Composable
public fun Any?.toPainter(): Painter {
    return asPainter { rememberVectorPainter(DebuggingIcons.LauncherMonochrome) }
}

@Composable
public fun Any?.asPainter(defaultVale: @Composable (Any?) -> Painter): Painter =
    asPainterOrNull() ?: defaultVale(this)

@SuppressLint("ComposeUnstableReceiver")
@Composable
public fun Any?.asPainterOrNull(): Painter? = when (this) {
    is Int -> painterResource(id = this)
    is ImageVector -> rememberVectorPainter(image = this)
    is ImageBitmap -> remember(this) {
        BitmapPainter(this)
    }

    is Bitmap -> remember(this) {
        BitmapPainter(this.asImageBitmap())
    }

    is Drawable -> remember(this) {
        BitmapPainter((this.toBitmap()).asImageBitmap())
    }

    else -> null
}