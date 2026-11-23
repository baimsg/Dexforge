package com.baimsg.common.strings

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.intl.Locale

/**
 * Create by Baimsg on 2024/2/21
 *
 **/
public abstract class Strings<T : Strings<T>>(
    private val bindings: StringsBindings<T>,
) {
    @Composable
    public fun asString(vararg args: Any?): String {
        return asString(LocalAppLang.current, *args)
    }

    public fun asString(lang: Lang, vararg args: Any?): String {
        val value = bindings.getString(lang, this)
        return if (args.isEmpty()) {
            value
        } else {
            value.format(*args)
        }
    }
}

public abstract class StringsBindings<T : Strings<T>>(
    vararg mapPairs: Pair<Lang, (T, StringsBindings<T>) -> String>,
) {
    private val localeMap: Map<Lang, (T, StringsBindings<T>) -> String> = mapOf(*mapPairs)

    private fun findBinding(lang: Lang): (T, StringsBindings<T>) -> String {
        val lang1 = when (lang) {
            Lang.FOLLOW_SYSTEM -> Locale.current.asLang()
            else -> lang
        }
        return requireNotNull(localeMap[lang1])
    }

    @Suppress("UNCHECKED_CAST")
    public fun getString(lang: Lang, item: Strings<T>): String {
        val binding = findBinding(lang)
        return binding(item as T, this)
    }
}


internal fun Locale.asLang() = when (this.language) {
    Lang.SIMPLIFIED_CHINESE.language -> Lang.SIMPLIFIED_CHINESE
    Lang.TRADITIONAL_CHINESE.language -> Lang.TRADITIONAL_CHINESE
    Lang.ENGLISH.language -> Lang.ENGLISH
    else -> {
        val lang = this.language.lowercase()
        if (lang == "zh") {
            val script = this.script.lowercase()
            val region = this.region.uppercase()
            // 繁体中文判定：显式声明为 Hant 脚本，或地区为台湾/香港/澳门
            if (script.contains("hant") || region in setOf("TW", "HK", "MO")) {
                Lang.TRADITIONAL_CHINESE
            } else {
                Lang.SIMPLIFIED_CHINESE
            }
        } else {
            Lang.ENGLISH
        }
    }
}

