package com.baimsg.ui.theme

/**
 * Create by Baimsg on 2026/3/13
 *
 */

import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils

@Suppress("NOTHING_TO_INLINE")
@JvmInline
public value class Hsl(@PublishedApi internal val raw: FloatArray) {
    public object Saver : androidx.compose.runtime.saveable.Saver<Hsl, FloatArray> {
        override fun restore(value: FloatArray): Hsl = value.hsl
        override fun SaverScope.save(value: Hsl): FloatArray = value.raw
    }

    init {
        assert(raw.size == 3) { "Invalid Hsl value! Expected size: 3, actual size: ${raw.size}" }
    }

    public inline val hue: Float get() = raw[0]
    public inline val saturation: Float get() = raw[1]
    public inline val lightness: Float get() = raw[2]

    public inline val color: Color
        get() = Color.hsl(
            hue = hue,
            saturation = saturation,
            lightness = lightness
        )

    public inline operator fun component1(): Float = hue
    public inline operator fun component2(): Float = saturation
    public inline operator fun component3(): Float = lightness
}

public val FloatArray.hsl: Hsl get() = Hsl(raw = this)
public val Color.hsl: Hsl
    get() = FloatArray(3)
        .apply { ColorUtils.colorToHSL(this@hsl.toArgb(), this) }
        .hsl