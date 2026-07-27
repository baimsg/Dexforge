package com.baimsg.ui.ktx.modifier

import android.graphics.BlurMaskFilter
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PaintingStyle
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativePaint
import kotlin.math.pow

/**
 * Create by Baimsg on 2026/1/27
 *
 */
/**
 * 在前景中绘制垂直渐变网格.
 *
 * @param color 渐变色纱布的颜色.
 * @param decay 应用于渐变的指数衰减默认为“3.0f”，即三次衰减.
 * @param numStops 渐变中绘制的颜色停止点数数字越大，视觉质量越高，但绘制性能会降低默认为 `16`.
 */
public fun Modifier.drawForegroundGradientScrim(
    color: Color,
    decay: Float = 3.0f,
    numStops: Int = 16,
    startY: Float = 0f,
    endY: Float = 1f,
): Modifier = composed {
    val colors = remember(color, numStops) {
        val baseAlpha = color.alpha
        List(numStops) { i ->
            val x = i * 1f / (numStops - 1)
            val opacity = x.pow(decay)
            color.copy(alpha = baseAlpha * opacity)
        }
    }

    drawWithContent {
        drawContent()
        drawRect(
            topLeft = Offset(x = 0f, y = startY * size.height),
            size = size.copy(height = (endY - startY) * size.height),
            brush = Brush.verticalGradient(colors = colors),
        )
    }
}

public fun DrawScope.drawCircle(
    color: Color,
    shadow: Shadow = Shadow.None,
    radius: Float = size.minDimension / 2.0f,
    center: Offset = this.center,
    alpha: Float = 1.0f,
    style: PaintingStyle = PaintingStyle.Fill,
    colorFilter: ColorFilter? = null,
    blendMode: BlendMode = DrawScope.DefaultBlendMode
) {
    drawIntoCanvas { canvas ->
        // 1. Draw shadow if requested
        if (shadow != Shadow.None) {
            val shadowPaint = Paint().apply {
                this.color = shadow.color
                this.alpha = alpha * shadow.color.alpha
                this.blendMode = blendMode
                this.colorFilter = colorFilter
                this.style = style
                if (shadow.blurRadius > 0f) {
                    applyBlur(shadow.blurRadius)
                }
            }
            canvas.drawCircle(center + shadow.offset, radius, shadowPaint)
        }

        // 2. Draw the main circle
        val paint = Paint().apply {
            this.color = color
            this.alpha = alpha
            this.blendMode = blendMode
            this.colorFilter = colorFilter
            this.style = style
        }
        canvas.drawCircle(center, radius, paint)
    }
}

public fun Paint.applyBlur(blurRadius: Float) {
    if (blurRadius > 0f) {
        this.nativePaint.maskFilter = BlurMaskFilter(blurRadius, BlurMaskFilter.Blur.NORMAL)
    } else {
        nativePaint.maskFilter = null
    }
}