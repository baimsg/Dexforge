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
)
@Preview(
    name = MultiThemePreviewDefinition.DarkMode.Name,
    group = MultiThemePreviewDefinition.Group,
    uiMode = MultiThemePreviewDefinition.DarkMode.UiMode,
)
public annotation class MultiThemePreviews


/**
 * Definitions for MultiLanguagePreviews
 */
@VisibleForTesting
public object MultiLanguagePreviewDefinition {
    public const val Group: String = "Language"

    public object Japanese {
        public const val Name: String = "Japanese"
        public const val Locale: String = "ja_JP"
        public const val Language: String = "ja"
    }

    public object English {
        public const val Name: String = "English"
        public const val Locale: String = "en_US"
        public const val Language: String = "en"
    }
}


/**
 * Annotation for previewing multiple languages.
 *
 * Note: locale param need to follow [locale qualifier](https://developer.android.com/guide/topics/resources/providing-resources#LocaleQualifier).
 */
@Preview(
    name = MultiLanguagePreviewDefinition.Japanese.Name,
    group = MultiLanguagePreviewDefinition.Group,
    locale = MultiLanguagePreviewDefinition.Japanese.Language,
)
@Preview(
    name = MultiLanguagePreviewDefinition.English.Name,
    group = MultiLanguagePreviewDefinition.Group,
    locale = MultiLanguagePreviewDefinition.English.Language,
)
public annotation class MultiLanguagePreviews
