package com.baimsg.common.strings

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf

/**
 * Create by Baimsg on 2025/3/8
 *
 */
public val LocalAppLang: ProvidableCompositionLocal<Lang> = compositionLocalOf { Lang.FOLLOW_SYSTEM }