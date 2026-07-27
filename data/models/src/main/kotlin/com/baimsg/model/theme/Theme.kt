package com.baimsg.model.theme

import com.baimsg.type.theme.BuiltInFontFamily
import com.baimsg.type.theme.ColorMode
import com.baimsg.type.theme.ColorSource
import kotlinx.serialization.Serializable

/**
 * Create by Baimsg on 2025/11/13
 *
 */
@Serializable
public data class Theme(
    val colorMode: ColorMode,
    val colorSource: ColorSource,
    val fontFamily: BuiltInFontFamily,
) {
    public companion object Companion {
        public val Default: Theme = Theme(
            colorMode = ColorMode.System,
            colorSource = ColorSource.MaterialYou,
            fontFamily = BuiltInFontFamily.System,
        )
    }
}