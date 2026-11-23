package com.baimsg.ui.preview

import android.content.res.Configuration
import androidx.annotation.VisibleForTesting
import androidx.compose.ui.tooling.preview.Preview

/**
 * Create by Baimsg on 2024/2/23
 *
 **/


/**
 * Definitions for MultiThemePreviews
 */
@VisibleForTesting
public object MultiThemePreviewDefinition {
    public const val Group: String = "Theme"

    public object DarkMode {
        public const val Name: String = "DarkMode"
        public const val UiMode: Int = Configuration.UI_MODE_NIGHT_YES
    }

    public object LightMode {
        public const val Name: String = "LightMode"
        public const val UiMode: Int = Configuration.UI_MODE_NIGHT_NO
    }
}

/**
 * Annotation for previewing multiple themes.
 */
@Preview(
    name = MultiThemePreviewDefinition.LightMode.Name,
    group = MultiThemePreviewDefinition.Group,
    uiMode = MultiThemePreviewDefinition.LightMode.UiMode,
    locale = "zh-rCN",
)
@Preview(
    name = MultiThemePreviewDefinition.DarkMode.Name,
    group = MultiThemePreviewDefinition.Group,
    uiMode = MultiThemePreviewDefinition.DarkMode.UiMode,
    locale = "zh-rCN",
)
public annotation class MultiThemePreviews


/**
 * Definitions for MultiLanguagePreviews
 */
@VisibleForTesting
public object MultiLanguagePreviewDefinition {
    public const val GROUP: String = "Language"

    public object Japanese {
        public const val NAME: String = "Japanese"
        public const val LOCALE: String = "ja"
    }

    public object English {
        public const val NAME: String = "English"
        public const val LOCALE: String = "en"
    }

    public object TraditionalChinese {
        public const val NAME: String = "繁體中文"
        public const val LOCALE: String = "zh-rTW"
    }
}


/**
 * Annotation for previewing multiple languages.
 *
 * Note: locale param need to follow [locale qualifier](https://developer.android.com/guide/topics/resources/providing-resources#LocaleQualifier).
 */
@Preview(
    name = MultiLanguagePreviewDefinition.TraditionalChinese.NAME,
    group = MultiLanguagePreviewDefinition.GROUP,
    locale = MultiLanguagePreviewDefinition.TraditionalChinese.LOCALE,
)
@Preview(
    name = MultiLanguagePreviewDefinition.English.NAME,
    group = MultiLanguagePreviewDefinition.GROUP,
    locale = MultiLanguagePreviewDefinition.English.LOCALE,
)
public annotation class MultiLanguagePreviews
